package com.sameerasw.essentials.island.remote

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import com.sameerasw.island.sdk.IIslandProvider
import com.sameerasw.island.sdk.IslandIdentity
import com.sameerasw.island.sdk.IslandSchema
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

enum class PairingResult { Granted, Refused, Unreachable, Unverified }

/** Binder calls can finish after their UI has gone away. Serialize grants and rollback per provider. */
internal object ProviderCalls {
    private val workers = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(4))
    private val pending = ConcurrentHashMap<String, CompletableDeferred<Unit>>()

    suspend fun request(
        packageName: String,
        authorized: () -> Boolean,
        grant: () -> Boolean,
        revoke: () -> Unit,
        commit: () -> Boolean,
    ): PairingResult {
        val done = CompletableDeferred<Unit>()
        if (pending.putIfAbsent(packageName, done) != null) return PairingResult.Unreachable
        val reply = CompletableDeferred<PairingResult>()
        val accepted = CompletableDeferred<Boolean>()
        workers.launch {
            try {
                if (accepted.isCompleted) return@launch
                val previous = authorized()
                if (accepted.isCompleted) return@launch
                val granted = grant()
                reply.complete(if (granted) PairingResult.Granted else PairingResult.Refused)
                // Never revoke a pre-existing permission on cancellation or a failed local pin.
                if (granted && !previous && !accepted.await()) revoke()
            } catch (_: Exception) {
                reply.complete(PairingResult.Unreachable)
            } finally {
                pending.remove(packageName, done)
                done.complete(Unit)
            }
        }
        var committed = false
        return try {
            val result = reply.await()
            if (result != PairingResult.Granted) result else {
                committed = commit()
                if (committed) PairingResult.Granted else PairingResult.Unverified
            }
        } finally {
            accepted.complete(committed)
        }
    }

    suspend fun revoke(packageName: String, revoke: () -> Unit) {
        val done = CompletableDeferred<Unit>()
        val previous = pending.put(packageName, done)
        workers.launch {
            try {
                previous?.await()
                revoke()
            } catch (_: Exception) {
                // Local trust was already removed. A disconnected provider cannot confirm revocation.
            } finally {
                pending.remove(packageName, done)
                done.complete(Unit)
            }
        }
        done.await()
    }
}

object ProviderPairing {
    private const val TIMEOUT_MS = 5_000L

    suspend fun grant(context: Context, info: ProviderInfo, trust: ProviderTrustStore): PairingResult {
        val expected = IslandIdentity.fingerprint(context, info.packageName) ?: return PairingResult.Unverified
        return call(context, info) { remote ->
            ProviderCalls.request(info.packageName, { remote.isHostAuthorized }, remote::grantHost, remote::revokeHost) {
                trust.enable(context, info.packageName, expected)
            }
        } ?: PairingResult.Unreachable
    }

    suspend fun revoke(context: Context, info: ProviderInfo) {
        call(context, info) { remote ->
            ProviderCalls.revoke(info.packageName, remote::revokeHost)
            Unit
        }
    }

    private suspend fun <T> call(context: Context, info: ProviderInfo, block: suspend (IIslandProvider) -> T): T? {
        val app = context.applicationContext
        var connection: ServiceConnection? = null
        return try {
            withTimeoutOrNull(TIMEOUT_MS) {
                val provider = suspendCancellableCoroutine<IIslandProvider?> { cont ->
                    val callback = object : ServiceConnection {
                        override fun onServiceConnected(name: ComponentName, service: IBinder) {
                            if (cont.isActive) cont.resume(IIslandProvider.Stub.asInterface(service))
                        }

                        override fun onServiceDisconnected(name: ComponentName) {}

                        override fun onBindingDied(name: ComponentName) {
                            if (cont.isActive) cont.resume(null)
                        }

                        override fun onNullBinding(name: ComponentName) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                    val intent = Intent(IslandSchema.SERVICE_ACTION).setComponent(info.component)
                    connection = callback
                    val bound = try {
                        app.bindService(intent, callback, Context.BIND_AUTO_CREATE)
                    } catch (_: SecurityException) {
                        false
                    }
                    if (!bound && cont.isActive) cont.resume(null)
                }
                provider?.let { block(it) }
            }
        } finally {
            connection?.let {
                try {
                    app.unbindService(it)
                } catch (_: IllegalArgumentException) {
                }
            }
        }
    }
}
