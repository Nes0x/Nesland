package com.sameerasw.essentials.island.plugins.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Process
import android.os.SystemClock
import android.os.UserHandle
import android.provider.AlarmClock
import android.text.format.DateFormat
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.IslandTimeFormat
import com.sameerasw.essentials.island.plugins.sendPendingIntent
import com.sameerasw.essentials.utils.ClockLauncher
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Date
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.R

/** Tasker can use alarm-clock events to wake automation profiles, not ring a clock. */
internal fun isAutomationAlarmSource(packageName: String?): Boolean =
    packageName == "net.dinglisch.android.taskerm"

internal fun mayRecoverAlarm(hasPublicAlarm: Boolean, automationMasked: Boolean, manualRequest: Boolean, manualActive: Boolean): Boolean =
    automationMasked || (!hasPublicAlarm && (manualRequest || manualActive))

internal fun canRetainAlarmDuringRefresh(triggerTime: Long?, now: Long, windowMs: Long, hasAccess: Boolean): Boolean =
    hasAccess && triggerTime != null && triggerTime > now && triggerTime - now <= windowMs

internal fun alarmRefreshIntervalMs(clockInForeground: Boolean): Long =
    if (clockInForeground) 5_000L else 60_000L

internal fun keepManualRecovery(active: Boolean, explicitCheck: Boolean, verifiedRecovery: Boolean): Boolean =
    active || (explicitCheck && verifiedRecovery)

internal fun isAlarmCacheFresh(cachedRevision: Long, currentRevision: Long, ageMs: Long, ttlMs: Long, manualRequest: Boolean): Boolean =
    !manualRequest && cachedRevision == currentRevision && ageMs in 0 until ttlMs

internal fun displayableAlarmTime(triggerTime: Long, source: String?, now: Long): Long? =
    triggerTime.takeIf { it > now && !isAutomationAlarmSource(source) }

/** An optional device service or its output must not terminate the Island or its settings. */
internal suspend fun <T> readAlarmSafely(onFailure: () -> Unit = {}, read: suspend () -> T?): T? = try {
    read()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    onFailure()
    null
} catch (_: LinkageError) {
    // Vendor builds or different privileged-service versions can lack an API.
    onFailure()
    null
}

internal enum class AlarmDay { TODAY, TOMORROW, LATER }

internal fun alarmDay(triggerTime: Long, now: Long, zone: ZoneId): AlarmDay {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val due = Instant.ofEpochMilli(triggerTime).atZone(zone).toLocalDate()
    return when (due) {
        today -> AlarmDay.TODAY
        today.plusDays(1) -> AlarmDay.TOMORROW
        else -> AlarmDay.LATER
    }
}

internal data class ResolvedClockAlarm(
    val triggerTime: Long,
    val sourcePackage: String?,
    val showIntent: PendingIntent? = null,
    val recovered: Boolean = false,
) {
    fun open(context: Context) {
        if (showIntent != null && sendPendingIntent(context, showIntent)) return
        sourcePackage?.let { ClockLauncher.openAlarmSource(context, it) }
    }
}

/** Diagnostics contain only an outcome, never the source package, time or raw dump. */
internal enum class AlarmReadStatus {
    NOT_CHECKED, NO_ALARM, FOUND, SHIZUKU_REQUIRED, PROFILE_UNVERIFIED,
    NO_CLOCK_APP, READ_FAILED, NO_VERIFIED_ALARM,
}

internal fun alarmPresentationDelayMs(remaining: Long): Long =
    minOf(remaining, remaining % 60_000L + 50L)

internal data class AlarmReading(val alarm: ResolvedClockAlarm?, val retryMs: Long?)

object NextAlarm {
    private val diagnosticState = MutableStateFlow(AlarmReadStatus.NOT_CHECKED)
    internal val diagnostic = diagnosticState.asStateFlow()
    @Volatile private var manualActive = false
    private val invalidation = AtomicLong()
    private val revisionState = MutableStateFlow(0L)
    internal val refreshRevision = revisionState.asStateFlow()

    @Volatile private var knownClockPackages: Set<String> = emptySet()
    @Volatile private var foregroundPackage: String? = null

    internal fun requestRefresh() {
        invalidation.incrementAndGet()
        revisionState.update { it + 1 }
    }

    /** Clock apps may replace a hidden alarm without changing the public next-alarm value. */
    internal fun onForegroundChanged(packageName: String?) {
        val previous = foregroundPackage
        foregroundPackage = packageName
        if (previous != packageName &&
            (previous != null && previous in knownClockPackages || packageName != null && packageName in knownClockPackages)) requestRefresh()
    }

    private fun retryDelay(status: AlarmReadStatus): Long = when (status) {
        AlarmReadStatus.FOUND, AlarmReadStatus.NO_VERIFIED_ALARM ->
            alarmRefreshIntervalMs(foregroundPackage?.let { it in knownClockPackages } == true)
        AlarmReadStatus.NOT_CHECKED -> 5_000L
        AlarmReadStatus.READ_FAILED, AlarmReadStatus.PROFILE_UNVERIFIED -> if (manualActive) 60_000L else FAILURE_BACKOFF_MS
        else -> FAILURE_BACKOFF_MS
    }

    private const val FAILURE_BACKOFF_MS = 5 * 60_000L

    private fun systemAlarm(context: Context): ResolvedClockAlarm? {
        val info = context.getSystemService(AlarmManager::class.java)?.nextAlarmClock ?: return null
        if (info.triggerTime <= System.currentTimeMillis()) return null
        return ResolvedClockAlarm(info.triggerTime, info.showIntent?.creatorPackage, info.showIntent)
    }

    private val fallbackMutex = Mutex()
    private data class Recovery(
        val alarm: ResolvedClockAlarm?, val status: AlarmReadStatus, val creatorUid: Int? = null,
    )
    private data class FallbackCache(
        val key: Long?, val zone: ZoneId, val checked: Long, val ownerOnly: Boolean,
        val revision: Long, val recovery: Recovery,
    )
    private var fallbackCache: FallbackCache? = null

    /** An explicit check bypasses the cache. Notify both views without invalidating the result just read. */
    internal suspend fun check(context: Context) {
        val reading = read(context, manualRequest = true)
        if (manualActive || reading.alarm != null) revisionState.update { it + 1 }
    }

    internal suspend fun read(context: Context, manualRequest: Boolean = false): AlarmReading {
        val revision = invalidation.get()
        val result = readAlarmSafely {
            withContext(Dispatchers.IO) {
                val initial = systemAlarm(context)
                if (!shouldRecover(initial, manualRequest)) return@withContext publicReading(initial)
                fallbackMutex.withLock {
                    if (revision != invalidation.get()) return@withLock Recovery(null, AlarmReadStatus.NOT_CHECKED)
                    val current = systemAlarm(context)
                    if (!shouldRecover(current, manualRequest)) return@withLock publicReading(current)
                    val recovered = verifiedRecovery(context, current?.triggerTime, revision, manualRequest)
                    currentCoroutineContext().ensureActive()
                    if (revision != invalidation.get()) return@withLock Recovery(null, AlarmReadStatus.NOT_CHECKED)
                    manualActive = keepManualRecovery(manualActive, manualRequest, recovered.alarm?.recovered == true)
                    recovered
                }
            }
        } ?: Recovery(null, AlarmReadStatus.READ_FAILED)
        // A broadcast, a changed clock app or lost binder can supersede an IO
        // result before it returns to the main thread. Never publish the old status.
        if (revision != invalidation.get()) return AlarmReading(null, retryDelay(AlarmReadStatus.NOT_CHECKED))
        diagnosticState.value = result.status
        val retry = if (result.status == AlarmReadStatus.NO_ALARM || result.alarm?.recovered == false) null
            else retryDelay(result.status)
        return AlarmReading(result.alarm, retry)
    }

    private fun shouldRecover(current: ResolvedClockAlarm?, manualRequest: Boolean) =
        mayRecoverAlarm(current != null, isAutomationAlarmSource(current?.sourcePackage), manualRequest, manualActive)

    private fun publicReading(alarm: ResolvedClockAlarm?): Recovery {
        val valid = alarm?.takeIf { displayableAlarmTime(it.triggerTime, it.sourcePackage, System.currentTimeMillis()) != null }
        return Recovery(valid, if (valid == null) AlarmReadStatus.NO_ALARM else AlarmReadStatus.FOUND)
    }

    private fun FallbackCache.ttlMs(): Long = when (recovery.status) {
        AlarmReadStatus.FOUND, AlarmReadStatus.NO_VERIFIED_ALARM -> 5_000L
        AlarmReadStatus.NOT_CHECKED -> 0L
        AlarmReadStatus.READ_FAILED, AlarmReadStatus.PROFILE_UNVERIFIED -> if (manualActive) 5_000L else FAILURE_BACKOFF_MS
        else -> FAILURE_BACKOFF_MS
    }

    private suspend fun verifiedRecovery(context: Context, key: Long?, revision: Long, manualRequest: Boolean): Recovery {
        fun unavailable(status: AlarmReadStatus): Recovery {
            fallbackCache = null
            return Recovery(null, status)
        }
        if (!AlarmPrivilegedReader.hasAccess(context)) return unavailable(AlarmReadStatus.SHIZUKU_REQUIRED)
        val ownerOnly = Process.myUserHandle() == UserHandle.getUserHandleForUid(0) &&
            AlarmPrivilegedReader.profiles(context) == AlarmPrivilegedReader.ProfileCheck.OwnerOnly
        val zone = ZoneId.systemDefault()
        val cached = fallbackCache?.takeIf {
            it.key == key && it.zone == zone && it.ownerOnly == ownerOnly &&
                isAlarmCacheFresh(it.revision, revision, SystemClock.elapsedRealtime() - it.checked, it.ttlMs(), manualRequest) &&
                (it.recovery.alarm?.triggerTime ?: Long.MAX_VALUE) > System.currentTimeMillis()
        }
        var recovery = cached?.recovery ?: recoverClock(context, zone, ownerOnly)
        // The clock app can replace its records between the two dumps. Retry once
        // without publishing an intermediate empty presentation.
        if (recovery.status == AlarmReadStatus.NOT_CHECKED && revision == invalidation.get()) {
            currentCoroutineContext().ensureActive()
            recovery = recoverClock(context, zone, ownerOnly)
        }
        currentCoroutineContext().ensureActive()
        val alarm = recovery.alarm
        val verified = when {
            alarm == null -> true
            ownerOnly -> cached != null || AlarmPrivilegedReader.profiles(context) == AlarmPrivilegedReader.ProfileCheck.OwnerOnly
            else -> recovery.creatorUid != null && alarm.sourcePackage?.let { installedUid(context, it) } == recovery.creatorUid
        }
        // Public data wins, even if the privileged check failed or a profile changed.
        currentCoroutineContext().ensureActive()
        val current = systemAlarm(context)
        if (current != null && !isAutomationAlarmSource(current.sourcePackage)) return publicReading(current)
        if (current?.triggerTime != key || zone != ZoneId.systemDefault() || revision != invalidation.get() ||
            (alarm != null && alarm.triggerTime <= System.currentTimeMillis())) return unavailable(AlarmReadStatus.NOT_CHECKED)
        if (!AlarmPrivilegedReader.hasAccess(context)) return unavailable(AlarmReadStatus.SHIZUKU_REQUIRED)
        if (!verified) return unavailable(AlarmReadStatus.PROFILE_UNVERIFIED)
        if (cached == null) fallbackCache = FallbackCache(key, zone, SystemClock.elapsedRealtime(), ownerOnly, revision, recovery)
        return recovery
    }

    private fun installedUid(context: Context, packageName: String): Int? =
        runCatching { context.packageManager.getApplicationInfo(packageName, 0).uid }
            .getOrNull()?.takeIf { UserHandle.getUserHandleForUid(it) == Process.myUserHandle() }

    private suspend fun recoverClock(context: Context, zone: ZoneId, ownerOnly: Boolean): Recovery {
        val clockPackages = runCatching {
            fun handlers(action: String) = context.packageManager.queryIntentActivities(Intent(action), 0)
                .map { it.activityInfo.packageName }.toSet()
            handlers(AlarmClock.ACTION_SHOW_ALARMS).intersect(handlers(AlarmClock.ACTION_SET_ALARM))
        }.getOrNull().orEmpty().filterNot(::isAutomationAlarmSource).toSet()
        knownClockPackages = clockPackages
        if (clockPackages.isEmpty()) return Recovery(null, AlarmReadStatus.NO_CLOCK_APP)
        val dump = AlarmPrivilegedReader.dump(context)
            ?: return Recovery(null, AlarmReadStatus.READ_FAILED)
        val now = System.currentTimeMillis()
        val candidates = PendingClockAlarm.candidates(dump, clockPackages, now, zone)
            ?: return Recovery(null, AlarmReadStatus.READ_FAILED)
        if (candidates.isEmpty()) return Recovery(null, AlarmReadStatus.NO_VERIFIED_ALARM)
        if (ownerOnly) {
            val clock = candidates.minBy { it.alarm.triggerTime }.alarm
            return Recovery(ResolvedClockAlarm(clock.triggerTime, clock.sourcePackage, recovered = true), AlarmReadStatus.FOUND)
        }

        // A system with work/private/secondary profiles may contain the same clock
        // package several times. Verify both PendingIntent creators against the local
        // package UID, never infer a profile from the package or profile list alone.
        val groups = candidates.groupBy { it.alarm.sourcePackage }
        if (groups.size > 8) return Recovery(null, AlarmReadStatus.PROFILE_UNVERIFIED)
        val verified = mutableListOf<Pair<PendingClockAlarm.ClockAlarm, Int>>()
        suspend fun unverified(): Recovery {
            val current = AlarmPrivilegedReader.dump(context)?.let {
                PendingClockAlarm.candidates(it, clockPackages, now, zone)
            }
            return Recovery(null, if (current != null && current.toSet() != candidates.toSet())
                AlarmReadStatus.NOT_CHECKED else AlarmReadStatus.PROFILE_UNVERIFIED)
        }
        for ((source, records) in groups) {
            val uid = installedUid(context, source) ?: return unverified()
            val owners = AlarmPrivilegedReader.pendingIntentOwners(context, source)
                ?: return unverified()
            for (record in records) {
                when (ClockPendingIntentOwners.profile(record, owners, uid)) {
                    ClockPendingIntentOwners.Profile.Current -> verified += record.alarm to uid
                    ClockPendingIntentOwners.Profile.Other -> Unit
                    ClockPendingIntentOwners.Profile.Unverified -> return unverified()
                }
            }
        }
        // Verify the store again after correlating the transient record identities.
        // On expiry or concurrent replacement, discard instead of displaying stale data.
        val confirmed = AlarmPrivilegedReader.dump(context)?.let {
            PendingClockAlarm.candidates(it, clockPackages, now, zone)
        }
        if (confirmed == null) return Recovery(null, AlarmReadStatus.READ_FAILED)
        if (confirmed.toSet() != candidates.toSet())
            return Recovery(null, AlarmReadStatus.NOT_CHECKED)
        val (clock, uid) = verified.minByOrNull { it.first.triggerTime }
            ?: return Recovery(null, AlarmReadStatus.NO_VERIFIED_ALARM)
        return Recovery(ResolvedClockAlarm(clock.triggerTime, clock.sourcePackage, recovered = true), AlarmReadStatus.FOUND, uid)
    }

    fun formatBrief(context: Context, settings: SettingsRepository, millis: Long, now: Long): String {
        val time = IslandTimeFormat.format(context, settings, millis, period = true)
        return when (alarmDay(millis, now, ZoneId.systemDefault())) {
            AlarmDay.TODAY -> time
            AlarmDay.TOMORROW -> context.getString(R.string.island_brief_tomorrow, time)
            AlarmDay.LATER -> {
                val locale = context.resources.configuration.locales[0]
                val date = SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale).format(Date(millis))
                "$date, $time"
            }
        }
    }
}
