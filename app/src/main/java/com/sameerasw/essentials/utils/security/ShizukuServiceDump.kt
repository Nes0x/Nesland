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
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper
import java.io.ByteArrayOutputStream

/** Read a bounded service dump under the currently authorized Shizuku/Porter identity. */
internal object ShizukuServiceDump {
    fun hasAccess(context: Context): Boolean = runCatching {
        ShellUtils.usesShizukuBinder(context) && ShizukuUtils.isShizukuAvailable() &&
            ShizukuUtils.hasPermission()
    }.getOrDefault(false)

    suspend fun read(
        context: Context, service: String, args: Array<String>, maxBytes: Int, timeoutMs: Long,
    ): String? {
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
                ParcelFileDescriptor.AutoCloseInputStream(read).use { input ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val remaining = timeoutMs - (SystemClock.elapsedRealtime() - start)
                        if (remaining <= 0L || !hasAccess(context)) return null
                        // A short poll lets coroutine cancellation and authorization loss stop promptly.
                        if (Os.poll(arrayOf(fd), remaining.coerceAtMost(100L).toInt()) <= 0) continue
                        val bytes = input.read(buffer)
                        if (bytes < 0) break
                        if (output.size() + bytes > maxBytes) return null
                        output.write(buffer, 0, bytes)
                    }
                }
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
