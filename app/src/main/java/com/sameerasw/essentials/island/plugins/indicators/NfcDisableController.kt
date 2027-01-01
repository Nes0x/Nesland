package com.sameerasw.essentials.island.plugins.indicators

import android.content.Context
import android.nfc.NfcAdapter
import android.nfc.NfcManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.sameerasw.essentials.shizuku.ShizukuProcessHelper
import com.sameerasw.essentials.utils.ShizukuServiceDump
import com.sameerasw.essentials.utils.ShizukuUtils
import java.lang.reflect.InvocationTargetException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper

internal enum class NfcDisableRequest { Accepted, Unavailable, Rejected, Uncertain }
internal enum class NfcDisableResult { Disabled, Failed, Cancelled }

/** A fixed, explicitly authorized NFC operation. No permission grants or general commands. */
internal object NfcDisableController {
    private const val TAG = "NfcDisable"
    private const val INTERFACE = "android.nfc.INfcAdapter"
    private const val SHELL_UID = 2000
    private const val CONFIRM_INTERVAL_MS = 200L
    private const val CONFIRM_TIMEOUT_MS = 6_000L

    fun hasAccess(context: Context) = ShizukuServiceDump.hasAccess(context)

    private fun nfcService(): Pair<Class<*>, Any>? {
        val binder = SystemServiceHelper.getSystemService(Context.NFC_SERVICE) ?: return null
        if (binder.interfaceDescriptor != INTERFACE) return null
        val proxy = Class.forName("$INTERFACE\$Stub")
            .getMethod("asInterface", IBinder::class.java)
            .invoke(null, ShizukuBinderWrapper(binder)) ?: return null
        return Class.forName(INTERFACE) to proxy
    }

    private fun state(context: Context): Int? {
        val adapter = runCatching { context.getSystemService(NfcManager::class.java)?.defaultAdapter }
            .getOrNull() ?: return null
        // isEnabled() also returns false while turning off. Query the actual service state.
        val exact = runCatching {
            NfcAdapter::class.java.getMethod("getAdapterState").invoke(adapter) as? Int
        }.getOrNull() ?: runCatching {
            // Some OEMs hide the adapter getter; the already-authorized binder can read it.
            if (!hasAccess(context)) return null
            val (serviceClass, proxy) = nfcService() ?: return@runCatching null
            serviceClass.getMethod("getState").invoke(proxy) as? Int
        }.getOrNull()
        val known = exact?.takeIf {
            it == NfcAdapter.STATE_ON || it == NfcAdapter.STATE_OFF ||
                it == NfcAdapter.STATE_TURNING_ON || it == NfcAdapter.STATE_TURNING_OFF
        }
        // Public isEnabled=true establishes ON even if a vendor hides the full getter.
        // Never mistake its false result for confirmation of OFF.
        return known ?: NfcAdapter.STATE_ON.takeIf { runCatching { adapter.isEnabled }.getOrDefault(false) }
    }

    private fun requestBinder(): NfcDisableRequest {
        if (!ShizukuUtils.isShizukuAvailable() || !ShizukuUtils.hasPermission()) return NfcDisableRequest.Rejected
        return try {
            val caller = when (Shizuku.getUid()) {
                SHELL_UID -> "com.android.shell"
                0 -> "root"
                else -> return NfcDisableRequest.Rejected
            }
            val (serviceClass, service) = nfcService() ?: return NfcDisableRequest.Unavailable
            val bool = Boolean::class.javaPrimitiveType!!
            // Recent AOSP requires the package matching the actual shell/root calling identity.
            val modern = try {
                serviceClass.getMethod("disable", bool, String::class.java)
            } catch (_: NoSuchMethodException) {
                null
            }
            val accepted = if (modern != null) modern.invoke(service, true, caller)
            else serviceClass.getMethod("disable", bool).invoke(service, true)
            if (accepted == true) NfcDisableRequest.Accepted else NfcDisableRequest.Rejected
        } catch (e: InvocationTargetException) {
            // A real service denial is final. Do not retry around Android's permission policy.
            Log.w(TAG, "NFC binder request failed", e.cause ?: e)
            if (e.cause is SecurityException) NfcDisableRequest.Rejected else NfcDisableRequest.Uncertain
        } catch (e: ReflectiveOperationException) {
            Log.w(TAG, "NFC binder interface unavailable", e)
            NfcDisableRequest.Unavailable
        } catch (e: SecurityException) {
            Log.w(TAG, "NFC binder permission denied", e)
            NfcDisableRequest.Rejected
        } catch (e: Exception) {
            Log.w(TAG, "NFC binder unavailable", e)
            NfcDisableRequest.Unavailable
        }
    }

    private fun requestShell(command: Array<String>): NfcDisableRequest {
        if (!ShizukuUtils.isShizukuAvailable() || !ShizukuUtils.hasPermission()) return NfcDisableRequest.Rejected
        // The helper cannot tell an absent API from a lost reply after dispatch.
        val process = ShizukuProcessHelper.newProcess(command) ?: return NfcDisableRequest.Uncertain
        return try {
            if (!process.waitFor(5, TimeUnit.SECONDS)) NfcDisableRequest.Uncertain
            else when (process.exitValue()) {
                0 -> NfcDisableRequest.Accepted
                127 -> NfcDisableRequest.Unavailable
                else -> NfcDisableRequest.Rejected
            }
        } catch (e: Exception) {
            Log.w(TAG, "NFC shell request uncertain", e)
            NfcDisableRequest.Uncertain
        } finally {
            runCatching { process.destroy() }
        }
    }

    suspend fun disable(context: Context, mayContinue: suspend () -> Boolean): NfcDisableResult = disable(
        state = { state(context) },
        mayContinue = { mayContinue() && hasAccess(context) },
        requests = listOf(
            ::requestBinder,
            // Android 15's NFC service exposes its own permission-checked persistent command.
            {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM)
                    requestShell(arrayOf("cmd", "nfc", "disable-nfc", "[persist]"))
                else NfcDisableRequest.Unavailable
            },
            { requestShell(arrayOf("svc", "nfc", "disable")) },
        ),
    )

    internal suspend fun disable(
        state: () -> Int?,
        mayContinue: suspend () -> Boolean,
        requests: List<() -> NfcDisableRequest>,
        pause: suspend (Long) -> Unit = { delay(it) },
    ): NfcDisableResult {
        for (request in requests) {
            currentCoroutineContext().ensureActive()
            if (!mayContinue()) return NfcDisableResult.Cancelled
            val observed = state()
            currentCoroutineContext().ensureActive()
            if (!mayContinue()) return NfcDisableResult.Cancelled
            when (observed) {
                NfcAdapter.STATE_OFF -> return NfcDisableResult.Disabled
                NfcAdapter.STATE_ON -> Unit
                // Do not issue another command while a transition is already in progress.
                else -> return NfcDisableResult.Failed
            }
            when (request()) {
                NfcDisableRequest.Unavailable -> continue
                NfcDisableRequest.Rejected -> return NfcDisableResult.Failed
                NfcDisableRequest.Accepted, NfcDisableRequest.Uncertain -> return confirmOff(state, mayContinue, pause)
            }
        }
        return NfcDisableResult.Failed
    }

    // Never retry a dispatched command. The user could change NFC independently.
    private suspend fun confirmOff(
        state: () -> Int?,
        mayContinue: suspend () -> Boolean,
        pause: suspend (Long) -> Unit,
    ): NfcDisableResult {
        val attempts = (CONFIRM_TIMEOUT_MS / CONFIRM_INTERVAL_MS).toInt()
        for (attempt in 0..attempts) {
            if (attempt > 0) pause(CONFIRM_INTERVAL_MS)
            currentCoroutineContext().ensureActive()
            if (!mayContinue()) return NfcDisableResult.Cancelled
            val observed = state()
            currentCoroutineContext().ensureActive()
            if (!mayContinue()) return NfcDisableResult.Cancelled
            if (observed == NfcAdapter.STATE_OFF) return NfcDisableResult.Disabled
        }
        return NfcDisableResult.Failed
    }
}
