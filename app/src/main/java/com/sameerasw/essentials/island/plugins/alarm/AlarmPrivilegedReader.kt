package com.sameerasw.essentials.island.plugins.alarm

import android.content.Context
import android.os.IBinder
import android.os.Parcel
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import com.sameerasw.essentials.utils.ShellUtils
import com.sameerasw.essentials.utils.ShizukuUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper
import java.io.ByteArrayOutputStream

/** Bounded, read-only service diagnostics. Never expose raw diagnostic output. */
internal object AlarmPrivilegedReader {
    private const val MAX_BYTES = 2_000_000
    private const val TIMEOUT_MS = 3_000L
    private const val END_MARKER = "NESLAND_ALARM_READ_COMPLETE"

    enum class ProfileCheck { OwnerOnly, OtherProfiles, Unavailable }

    fun hasAccess(context: Context): Boolean = runCatching {
        ShellUtils.usesShizukuBinder(context) && ShizukuUtils.isShizukuAvailable() &&
            ShizukuUtils.hasPermission()
    }.getOrDefault(false)

    fun profiles(context: Context): ProfileCheck {
        if (!hasAccess(context)) return ProfileCheck.Unavailable
        // Newer Shizuku versions need not provide the legacy newProcess API. Query the
        // complete user list directly, including partial, dying and pre-created users.
        val users = runCatching {
            val binder = SystemServiceHelper.getSystemService(Context.USER_SERVICE)
                ?: return@runCatching null
            val service = Class.forName("android.os.IUserManager\$Stub")
                .getMethod("asInterface", IBinder::class.java)
                .invoke(null, ShizukuBinderWrapper(binder)) ?: return@runCatching null
            val bool = Boolean::class.javaPrimitiveType!!
            val list = Class.forName("android.os.IUserManager")
                .getMethod("getUsers", bool, bool, bool)
                .invoke(service, false, false, false) as? List<*> ?: return@runCatching null
            list.takeIf { it.isNotEmpty() }?.map { user ->
                requireNotNull(user).javaClass.getField("id").getInt(user)
            }
        }.getOrNull()
        if (users != null) return if (users == listOf(0)) ProfileCheck.OwnerOnly else ProfileCheck.OtherProfiles
        val output = commandOutput(context, "cmd user list --all") ?: return ProfileCheck.Unavailable
        if (PendingClockAlarm.isSingleOwner(output)) return ProfileCheck.OwnerOnly
        return if (output.lineSequence().count { it.trimStart().startsWith("UserInfo{") } > 1)
            ProfileCheck.OtherProfiles else ProfileCheck.Unavailable
    }

    suspend fun dump(context: Context): String? {
        if (!hasAccess(context)) return null
        // Forward the same permission-checked Binder dump transaction as dumpsys. The
        // wrapper's dump() method itself delegates to the original (unprivileged) binder.
        return binderDump(context, Context.ALARM_SERVICE, emptyArray(), "Current Alarm Manager state:")
            ?: commandOutput(context, "dumpsys -t 3 alarm")
    }

    suspend fun pendingIntentOwners(context: Context, packageName: String): Map<String, Int>? {
        // Only installed clock packages chosen by the resolver are passed here.
        if (!packageName.matches(Regex("[A-Za-z0-9_.]+"))) return null
        val dump = binderDump(
            context, Context.ACTIVITY_SERVICE, arrayOf("-a", "intents", packageName),
            "ACTIVITY MANAGER PENDING INTENTS (dumpsys activity intents)",
        ) ?: commandOutput(context, "dumpsys -t 3 activity -a intents $packageName") ?: return null
        return ClockPendingIntentOwners.parse(dump, packageName)
    }

    private fun commandOutput(context: Context, command: String): String? {
        if (!hasAccess(context)) return null
        return ShellUtils.runCommandWithOutput(
            context, "$command && printf '\\n$END_MARKER\\n'",
            notifyOnError = false,
        )?.takeIf { it.endsWith("\n$END_MARKER") }?.removeSuffix("\n$END_MARKER")
    }

    private suspend fun binderDump(
        context: Context, service: String, args: Array<String>, expectedHeader: String,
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
                        val remaining = TIMEOUT_MS - (SystemClock.elapsedRealtime() - start)
                        if (remaining <= 0L || !hasAccess(context)) return null
                        // A short poll lets coroutine cancellation and authorization loss stop promptly.
                        if (Os.poll(arrayOf(fd), remaining.coerceAtMost(100L).toInt()) <= 0) continue
                        val bytes = input.read(buffer)
                        if (bytes < 0) break
                        if (output.size() + bytes > MAX_BYTES) return null
                        output.write(buffer, 0, bytes)
                    }
                }
                output.toString(Charsets.UTF_8.name()).takeIf {
                    it.startsWith(expectedHeader) &&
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
