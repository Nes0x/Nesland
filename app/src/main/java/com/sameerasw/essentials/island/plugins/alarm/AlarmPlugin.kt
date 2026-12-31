package com.sameerasw.essentials.island.plugins.alarm

import com.sameerasw.essentials.island.ui.components.islandAccent

import com.sameerasw.essentials.island.IslandTimeFormat
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Process
import android.os.SystemClock
import android.os.UserHandle
import android.provider.AlarmClock
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.ExpandedContent
import com.sameerasw.essentials.island.model.IslandExpandedScope
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.plugins.BaseIslandPlugin
import com.sameerasw.essentials.island.plugins.sendPendingIntent
import com.sameerasw.essentials.island.ui.IslandTextStyles
import com.sameerasw.essentials.island.ui.components.CameraRow
import com.sameerasw.essentials.island.ui.components.ConnectedButtonRow
import com.sameerasw.essentials.island.ui.components.ConnectedItem
import com.sameerasw.essentials.island.ui.components.ConnectedTextLabel
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.island.ui.components.MarqueeText
import com.sameerasw.essentials.utils.CalendarEventUtil
import com.sameerasw.essentials.utils.ClockLauncher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.time.Instant
import java.time.ZoneId

class AlarmPlugin : BaseIslandPlugin() {
    override val id = "alarm"

    override val settingKeys = setOf(
        SettingsRepository.KEY_ISLAND_SHOW_ALARM,
        SettingsRepository.KEY_ISLAND_ALARM_WINDOW_HOURS,
        SettingsRepository.KEY_ISLAND_ALARM_HIDE_TIME,
        SettingsRepository.KEY_ISLAND_ALARM_SHOW_REMAINING,
        SettingsRepository.KEY_ISLAND_TIME_FORMAT,
        SettingsRepository.KEY_ISLAND_TIME_LEADING_ZERO,
        SettingsRepository.KEY_ISLAND_TIME_PERIOD,
    )

    private var registered = false
    private var lookup: Job? = null
    private var manualObserver: Job? = null
    private var publishedAlarm: AlarmPresentation? = null
    private val recheck = Runnable { render() }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) { NextAlarm.requestRefresh() }
    }

    override fun onStart() {
        val owner = ctx ?: return
        manualObserver = owner.scope.launch {
            combine(NextAlarm.manualRecovery, NextAlarm.refreshRevision) { manual, revision -> manual to revision }.drop(1).collect {
                if (ctx === owner && settings.isIslandShowAlarmEnabled()) render()
            }
        }
        try {
            context.registerReceiver(
                receiver,
                IntentFilter().apply {
                    addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
                    addAction(Intent.ACTION_TIME_CHANGED)
                    addAction(Intent.ACTION_TIMEZONE_CHANGED)
                },
            )
            registered = true
        } catch (_: Exception) {
        }
    }

    override fun onStop() {
        manualObserver?.cancel()
        manualObserver = null
        lookup?.cancel()
        lookup = null
        publishedAlarm = null
        ctx?.mainHandler?.removeCallbacks(recheck)
        if (registered) {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
            registered = false
        }
    }

    override fun onScreenStateChanged() {
        if (context.getSystemService(android.os.PowerManager::class.java)?.isInteractive == true) {
            NextAlarm.requestRefresh()
        }
    }

    override fun refresh() {
        ctx ?: return
        render()
    }

    private fun render() {
        val owner = ctx ?: return
        owner.mainHandler.removeCallbacks(recheck)
        lookup?.cancel()
        lookup = null
        if (!settings.isIslandShowAlarmEnabled()) {
            publishedAlarm = null
            publish(null)
            return
        }
        // Public API remains immediate. A verified Tasker-masked recovery is shared
        // with Brief, but its privileged work must never block the accessibility thread.
        val immediate = NextAlarm.publicAlarm(context)
        if (immediate != null) {
            renderResolved(immediate, masked = false)
            return
        }
        if (!NextAlarm.canUsePrivilegedFallback(context)) {
            NextAlarm.noteNoAlarm()
            renderResolved(null, masked = false)
            return
        }
        // Keep the last verified presentation during a normal recheck. Removing it
        // before every read causes a false exit/entrance animation when the alarm
        // has not changed. Expired/out-of-window alarms or lost access still clear.
        if (!canRetainAlarmDuringRefresh(
                publishedAlarm?.alarm?.triggerTime,
                System.currentTimeMillis(),
                settings.getIslandAlarmWindowHours() * HOUR_MS,
                AlarmPrivilegedReader.hasAccess(context),
            )) {
            publishedAlarm = null
            publish(null)
        }
        lookup = owner.scope.launch {
            val info = NextAlarm.resolveAlarm(context)
            if (ctx === owner && settings.isIslandShowAlarmEnabled()) {
                renderResolved(info, masked = NextAlarm.canUsePrivilegedFallback(context))
            }
        }
    }

    private fun renderResolved(info: ResolvedClockAlarm?, masked: Boolean) {
        val c = ctx ?: return
        c.mainHandler.removeCallbacks(recheck)
        val windowMs = settings.getIslandAlarmWindowHours() * HOUR_MS
        val now = System.currentTimeMillis()
        // Android may not broadcast a change to an alarm hidden by Tasker. Check
        // more often only while a clock app is being edited, not in every app.
        fun recheckAfter(ms: Long) = c.mainHandler.postDelayed(recheck,
            if (masked) minOf(ms, NextAlarm.verifiedRefreshIntervalMs()) else ms)

        if (info == null || info.triggerTime <= now) {
            publishedAlarm = null
            publish(null)
            if (masked) c.mainHandler.postDelayed(recheck, NextAlarm.retryDelayMs())
            return
        }
        val untilWindow = info.triggerTime - windowMs - now
        if (untilWindow > 0) {
            recheckAfter(untilWindow + 1_000L)
            publishedAlarm = null
            publish(null)
            return
        }
        val untilAlarm = info.triggerTime - now
        val shortTime = NextAlarm.format(context, info.triggerTime, withPeriod = false)
        val fullTime = NextAlarm.format(context, info.triggerTime, withPeriod = true)
        val hideTime = settings.getBoolean(SettingsRepository.KEY_ISLAND_ALARM_HIDE_TIME, false)
        val remaining = if (settings.isIslandAlarmShowRemainingEnabled()) {
            CalendarEventUtil.formatRelativeTimeCompact(context, info.triggerTime, now)
        } else null
        recheckAfter(untilAlarm % 60_000L + 50L)
        val title = context.getString(R.string.island_show_alarm_title)
        val remainingFull = CalendarEventUtil.formatRelativeTime(context, info.triggerTime, now)
        val compactText = remaining ?: shortTime.takeUnless { hideTime }
        val lineEnd = listOfNotNull(
            fullTime.takeUnless { hideTime },
            remaining?.let { context.getString(R.string.status_glance_calendar_event_in_time, it) },
        ).joinToString(" · ")
        val presentation = AlarmPresentation(info, title, compactText, lineEnd, fullTime, remainingFull)
        // Equality covers both the rendered text and the real alarm action. A
        // countdown or new PendingIntent can still update the existing item.
        if (publishedAlarm == presentation) return
        publishedAlarm = presentation
        publish(
            IslandItem(
                key = ITEM_KEY,
                chipLabel = compactText,
                priority = IslandPriority.ALARM,
                placement = CompactPlacement.Dynamic,
                compact = buildList {
                    add(CompactCell("alarm.icon") { IslandIcon(R.drawable.rounded_alarm_24, size = 18.dp, tint = islandAccent()) })
                    if (compactText != null) add(CompactCell("alarm.time") { Text(compactText, style = IslandTextStyles.compact) })
                },
                line = LineContent(
                    icon = { IslandIcon(R.drawable.rounded_alarm_24, tint = islandAccent()) },
                    start = title,
                    end = lineEnd,
                ),
                expanded = ExpandedContent { scope ->
                    AlarmExpanded(title, fullTime, remainingFull, scope) { info.open(context) }
                },
                onOpen = { info.open(context) },
            ),
        )
    }

    @Composable
    private fun AlarmExpanded(title: String, time: String, remaining: String, scope: IslandExpandedScope, open: () -> Unit) {
        val spec = scope.spec
        val sidePadding = spec.expandedPadding + spec.expandedCorner * 0.35f
        Box(propagateMinConstraints = true) {
            Column(Modifier.fillMaxWidth().padding(spec.expandedOutset)) {
                Spacer(Modifier.height(spec.expandedTopPadding))
                scope.CameraRow(
                    title = title,
                    start = {
                        IslandIcon(R.drawable.rounded_alarm_24, size = 20.dp, tint = islandAccent())
                    },
                    end = { Text(time, style = IslandTextStyles.title) },
                )
                Spacer(Modifier.height(4.dp))
                MarqueeText(
                    text = remaining,
                    style = IslandTextStyles.body,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = sidePadding),
                )
                Spacer(Modifier.height(16.dp))
                ConnectedButtonRow(
                    height = 44.dp,
                    modifier = Modifier.padding(horizontal = sidePadding).padding(bottom = spec.expandedBottomPadding),
                    container = Color.White.copy(alpha = 0.2f),
                    items = listOf(
                        ConnectedItem({
                            open()
                            scope.collapse()
                        }) { ConnectedTextLabel(stringResource(R.string.island_progress_open)) },
                    ),
                )
            }
        }
    }

    companion object {
        const val ITEM_KEY = "alarm"
        private const val HOUR_MS = 3_600_000L
    }
}

/** Tasker can use alarm-clock events to wake automation profiles, not ring a clock. */
internal fun isAutomationAlarmSource(packageName: String?): Boolean =
    packageName == "net.dinglisch.android.taskerm"

internal fun mayRecoverAlarm(hasPublicAlarm: Boolean, automationMasked: Boolean, manualRequest: Boolean, manualActive: Boolean): Boolean =
    automationMasked || (!hasPublicAlarm && (manualRequest || manualActive))

internal fun canRetainAlarmDuringRefresh(triggerTime: Long?, now: Long, windowMs: Long, hasAccess: Boolean): Boolean =
    hasAccess && triggerTime != null && triggerTime > now && triggerTime - now <= windowMs

internal data class AlarmPresentation(
    val alarm: ResolvedClockAlarm,
    val title: String,
    val compactText: String?,
    val lineEnd: String,
    val fullTime: String,
    val remainingFull: String,
)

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

object NextAlarm {
    private val diagnosticState = MutableStateFlow(AlarmReadStatus.NOT_CHECKED)
    internal val diagnostic = diagnosticState.asStateFlow()
    private val manualState = MutableStateFlow(false)
    internal val manualRecovery = manualState.asStateFlow()
    private val revisionState = MutableStateFlow(0L)
    internal val refreshRevision = revisionState.asStateFlow()

    @Volatile private var knownClockPackages: Set<String> = emptySet()
    @Volatile private var foregroundPackage: String? = null

    internal fun requestRefresh() {
        revisionState.update { it + 1 }
    }

    /** Clock apps may replace a hidden alarm without changing the public next-alarm value. */
    internal fun onForegroundChanged(packageName: String?) {
        val previous = foregroundPackage
        foregroundPackage = packageName
        if (previous != packageName &&
            (previous != null && previous in knownClockPackages || packageName != null && packageName in knownClockPackages)) requestRefresh()
    }

    internal fun verifiedRefreshIntervalMs(): Long =
        alarmRefreshIntervalMs(foregroundPackage?.let { it in knownClockPackages } == true)


    internal fun canUsePrivilegedFallback(context: Context): Boolean {
        val current = systemAlarm(context)
        return mayRecoverAlarm(current != null, isAutomationAlarmSource(current?.showIntent?.creatorPackage), false, manualState.value)
    }

    internal fun retryDelayMs(): Long = when (diagnosticState.value) {
        AlarmReadStatus.FOUND -> verifiedRefreshIntervalMs()
        AlarmReadStatus.NOT_CHECKED -> 5_000L
        AlarmReadStatus.READ_FAILED, AlarmReadStatus.PROFILE_UNVERIFIED -> if (manualState.value) 60_000L else 5 * 60_000L
        AlarmReadStatus.NO_VERIFIED_ALARM -> verifiedRefreshIntervalMs()
        else -> 5 * 60_000L
    }

    private fun systemAlarm(context: Context): AlarmManager.AlarmClockInfo? =
        try {
            context.getSystemService(AlarmManager::class.java)?.nextAlarmClock
        } catch (_: Exception) {
            null
        }

    fun isMaskedByAutomation(context: Context): Boolean = try {
        isAutomationAlarmSource(systemAlarm(context)?.showIntent?.creatorPackage)
    } catch (_: Exception) {
        false
    }

    fun get(context: Context): AlarmManager.AlarmClockInfo? {
        val info = systemAlarm(context) ?: return null
        return try {
            info.takeIf {
                displayableAlarmTime(it.triggerTime, it.showIntent?.creatorPackage, System.currentTimeMillis()) != null
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun publicAlarm(context: Context): ResolvedClockAlarm? = runCatching {
        get(context)?.let {
            ResolvedClockAlarm(it.triggerTime, it.showIntent?.creatorPackage, it.showIntent)
        }
    }.getOrNull()?.also {
        diagnosticState.value = AlarmReadStatus.FOUND
    }

    internal fun noteNoAlarm() {
        diagnosticState.value = AlarmReadStatus.NO_ALARM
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

    /**
     * Recover a genuine clock alarm when Tasker masks the public API, or on an
     * explicit request when no public alarm exists. Never request privileges.
     */
    suspend fun resolveTime(context: Context, tryPrivilegedWhenMissing: Boolean = false): Long? {
        val result = resolveAlarm(context, tryPrivilegedWhenMissing)?.triggerTime
        if (tryPrivilegedWhenMissing && manualState.value) requestRefresh()
        return result
    }

    internal suspend fun resolveAlarm(context: Context, tryPrivilegedWhenMissing: Boolean = false): ResolvedClockAlarm? =
        readAlarmSafely(onFailure = { unavailable(AlarmReadStatus.READ_FAILED) }) {
            resolveOnIo(context, tryPrivilegedWhenMissing)
        }

    private fun unavailable(status: AlarmReadStatus): ResolvedClockAlarm? {
        // An empty or changing alarm store is not a request to stop an explicitly
        // enabled recovery session. Otherwise deleting/replacing an alarm can
        // permanently stop listening when Android's public alarm remains null.
        diagnosticState.value = status
        return null
    }

    private suspend fun resolveOnIo(context: Context, manualRequest: Boolean): ResolvedClockAlarm? =
        withContext(Dispatchers.IO) {
            publicAlarm(context)?.let { return@withContext it }
            val initial = systemAlarm(context)
            if (!mayRecoverAlarm(initial != null, isAutomationAlarmSource(initial?.showIntent?.creatorPackage),
                    manualRequest, manualState.value))
                return@withContext unavailable(AlarmReadStatus.NO_ALARM)
            if (!AlarmPrivilegedReader.hasAccess(context))
                return@withContext unavailable(AlarmReadStatus.SHIZUKU_REQUIRED)

            fallbackMutex.withLock {
                publicAlarm(context)?.let { return@withLock it }
                val masked = systemAlarm(context)
                if (!mayRecoverAlarm(masked != null, isAutomationAlarmSource(masked?.showIntent?.creatorPackage),
                        manualRequest, manualState.value))
                    return@withLock unavailable(AlarmReadStatus.NO_ALARM)
                val key = masked?.triggerTime
                val revision = revisionState.value
                if (!AlarmPrivilegedReader.hasAccess(context)) {
                    fallbackCache = null
                    return@withLock unavailable(AlarmReadStatus.SHIZUKU_REQUIRED)
                }
                val ownerOnly = Process.myUserHandle() == UserHandle.getUserHandleForUid(0) &&
                    AlarmPrivilegedReader.profiles(context) == AlarmPrivilegedReader.ProfileCheck.OwnerOnly
                val zone = ZoneId.systemDefault()
                val now = SystemClock.elapsedRealtime()
                // A failed/unavailable read contains no private data and can be
                // cached longer. An explicit health check can always retry it.
                val cached = fallbackCache?.takeIf {
                    val ttl = when (it.recovery.status) {
                        AlarmReadStatus.FOUND, AlarmReadStatus.NO_VERIFIED_ALARM -> 5_000L
                        AlarmReadStatus.NOT_CHECKED -> 0L
                        AlarmReadStatus.READ_FAILED, AlarmReadStatus.PROFILE_UNVERIFIED -> if (manualState.value) 5_000L else 5 * 60_000L
                        else -> 5 * 60_000L
                    }
                    it.key == key && it.zone == zone && it.ownerOnly == ownerOnly &&
                        isAlarmCacheFresh(it.revision, revision, now - it.checked, ttl, manualRequest)
                }?.recovery
                if (cached != null && cached.status !in setOf(AlarmReadStatus.FOUND, AlarmReadStatus.NO_VERIFIED_ALARM))
                    return@withLock unavailable(cached.status)

                val recovery = cached ?: recoverClock(context, zone, ownerOnly)

                // Do not publish a result for a changed user list, revoked permission, changed
                // public alarm or timezone. A real public alarm always wins over a recovered one.
                publicAlarm(context)?.let { return@withLock it }
                if (!AlarmPrivilegedReader.hasAccess(context)) {
                    fallbackCache = null
                    return@withLock unavailable(AlarmReadStatus.SHIZUKU_REQUIRED)
                }
                if (ownerOnly && AlarmPrivilegedReader.profiles(context) != AlarmPrivilegedReader.ProfileCheck.OwnerOnly ||
                    !ownerOnly && recovery.alarm != null &&
                    (recovery.creatorUid == null || recovery.alarm.sourcePackage?.let { installedUid(context, it) } != recovery.creatorUid)) {
                    fallbackCache = null
                    return@withLock unavailable(AlarmReadStatus.PROFILE_UNVERIFIED)
                }
                val current = systemAlarm(context)
                val unchanged = if (key == null) current == null else current != null && current.triggerTime == key &&
                    isAutomationAlarmSource(current.showIntent?.creatorPackage)
                if (!unchanged || zone != ZoneId.systemDefault() || revision != revisionState.value) {
                    fallbackCache = null
                    return@withLock unavailable(AlarmReadStatus.NOT_CHECKED)
                }
                if (cached == null) fallbackCache = FallbackCache(
                    key, zone, SystemClock.elapsedRealtime(), ownerOnly, revision, recovery,
                )
                val alarm = recovery.alarm?.takeIf { it.triggerTime > System.currentTimeMillis() }
                diagnosticState.value = if (alarm == null && recovery.status == AlarmReadStatus.FOUND)
                    AlarmReadStatus.NO_VERIFIED_ALARM else recovery.status
                manualState.value = keepManualRecovery(manualState.value, manualRequest, alarm != null)
                alarm
            }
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
            return Recovery(ResolvedClockAlarm(clock.triggerTime, clock.sourcePackage), AlarmReadStatus.FOUND)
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
        return Recovery(ResolvedClockAlarm(clock.triggerTime, clock.sourcePackage), AlarmReadStatus.FOUND, uid)
    }

    fun format(context: Context, millis: Long, withPeriod: Boolean): String =
        IslandTimeFormat.format(context, SettingsRepository(context), millis, period = withPeriod)

    fun formatBrief(context: Context, millis: Long, now: Long): String {
        val time = format(context, millis, withPeriod = true)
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
