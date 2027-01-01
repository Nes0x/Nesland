package com.sameerasw.essentials.utils

import android.content.Context
import android.os.IBinder
import android.os.Parcel
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import rikka.shizuku.SystemServiceHelper
import java.io.ByteArrayOutputStream

/** Read a bounded service dump under the currently authorized Shizuku/Porter identity. */
internal object ShizukuServiceDump {
    fun hasAccess(context: Context): Boolean = runCatching {
        ShizukuUtils.isShizukuAvailable() && ShizukuUtils.hasPermission() && ShellUtils.usesShizukuBinder(context)
    }.getOrDefault(false)

    /** A single registration lives for the Island service session. Initial reads happen on plugin start. */
    val accessChanges = callbackFlow<Unit> {
        val received = Shizuku.OnBinderReceivedListener { trySend(Unit) }
        val dead = Shizuku.OnBinderDeadListener { trySend(Unit) }
        val permission = Shizuku.OnRequestPermissionResultListener { _, _ -> trySend(Unit) }
        runCatching { Shizuku.addBinderReceivedListener(received) }
        runCatching { Shizuku.addBinderDeadListener(dead) }
        runCatching { Shizuku.addRequestPermissionResultListener(permission) }
        awaitClose {
            runCatching { Shizuku.removeBinderReceivedListener(received) }
            runCatching { Shizuku.removeBinderDeadListener(dead) }
            runCatching { Shizuku.removeRequestPermissionResultListener(permission) }
        }
    }.conflate()

    suspend fun read(
        context: Context, service: String, args: Array<String>, maxBytes: Int, timeoutMs: Long,
    ): String? {
        currentCoroutineContext().ensureActive()
        if (!hasAccess(context)) return null
        return try {
            val binder = SystemServiceHelper.getSystemService(service) ?: return null
            val pipe = ParcelFileDescriptor.createPipe()
            val read = pipe[0]
            val write = pipe[1]
            try {
                val data = Parcel.obtain()
                try {
                    data.writeFileDescriptor(write.fileDescriptor)
                    data.writeStringArray(args)
                    if (!ShizukuBinderWrapper(binder).transact(
                            IBinder.DUMP_TRANSACTION, data, null, IBinder.FLAG_ONEWAY,
                        )
                    ) return null
                } finally {
                    data.recycle()
                    write.close()
                }
                val start = SystemClock.elapsedRealtime()
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                val fd = StructPollfd().apply {
                    this.fd = read.fileDescriptor
                    events = (OsConstants.POLLIN or OsConstants.POLLHUP).toShort()
                }
                val pollSet = arrayOf(fd)
                ParcelFileDescriptor.AutoCloseInputStream(read).use { input ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val remaining = timeoutMs - (SystemClock.elapsedRealtime() - start)
                        if (remaining <= 0L) return null
                        // Poll in short intervals for cancellation. Recheck access before using any output.
                        if (Os.poll(pollSet, remaining.coerceAtMost(100L).toInt()) <= 0) continue
                        val bytes = input.read(buffer)
                        if (bytes < 0) break
                        if (output.size() + bytes > maxBytes) return null
                        output.write(buffer, 0, bytes)
                    }
                }
                if (!hasAccess(context)) return null
                output.toString(Charsets.UTF_8.name()).takeIf {
                    !it.contains("Exception occurred while dumping:") &&
                        !it.contains("Permission Denial:")
                }
            } finally {
                runCatching { write.close() }
                runCatching { read.close() }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } catch (_: LinkageError) {
            null
        }
    }
}
