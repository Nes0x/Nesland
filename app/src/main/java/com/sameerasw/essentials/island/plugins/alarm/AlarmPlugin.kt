package com.sameerasw.essentials.island.plugins.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.ExpandedContent
import com.sameerasw.essentials.island.model.IslandExpandedScope
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.plugins.BaseIslandPlugin
import com.sameerasw.essentials.island.ui.IslandTextStyles
import com.sameerasw.essentials.island.ui.components.CameraRow
import com.sameerasw.essentials.island.ui.components.ConnectedButtonRow
import com.sameerasw.essentials.island.ui.components.ConnectedItem
import com.sameerasw.essentials.island.ui.components.ConnectedTextLabel
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.island.ui.components.MarqueeText
import com.sameerasw.essentials.island.ui.components.islandAccent
import com.sameerasw.essentials.utils.CalendarEventUtil
import com.sameerasw.essentials.island.IslandTimeFormat
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import pl.nes0x.nesland.R
import com.sameerasw.essentials.translation.translatedStringResource as stringResource

internal data class AlarmPresentation(
    val alarm: ResolvedClockAlarm,
    val title: String,
    val compactText: String?,
    val lineEnd: String,
    val fullTime: String,
    val remainingFull: String,
)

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
    private var refreshObserver: Job? = null
    private var publishedAlarm: AlarmPresentation? = null
    private val recheck = Runnable { render() }
    private val expire = Runnable {
        publishedAlarm = null
        publish(null)
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) { NextAlarm.requestRefresh() }
    }

    override fun onStart() {
        val owner = ctx ?: return
        refreshObserver = owner.scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            NextAlarm.refreshRevision.drop(1).collect {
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
        refreshObserver?.cancel()
        refreshObserver = null
        cancelLookup()
        publishedAlarm = null
        ctx?.mainHandler?.removeCallbacks(expire)
        if (registered) {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
            registered = false
        }
    }

    override fun onScreenStateChanged() {
        if (interactive()) NextAlarm.requestRefresh() else cancelLookup()
    }

    private fun interactive() = context.getSystemService(android.os.PowerManager::class.java)?.isInteractive == true

    private fun cancelLookup() {
        ctx?.mainHandler?.removeCallbacks(recheck)
        lookup?.cancel()
        lookup = null
    }

    override fun onSuppressionChanged(suppressed: Boolean) {
        if (suppressed) cancelLookup() else render()
    }

    override fun refresh() = render()

    private fun render() {
        val owner = ctx ?: return
        cancelLookup()
        if (!settings.isIslandShowAlarmEnabled()) {
            owner.mainHandler.removeCallbacks(expire)
            expire.run()
            return
        }
        val previous = publishedAlarm?.alarm
        if (previous != null && !canRetainAlarmDuringRefresh(
                previous.triggerTime, System.currentTimeMillis(), settings.getIslandAlarmWindowHours() * HOUR_MS,
                !previous.recovered || AlarmPrivilegedReader.hasAccess(context),
            )) expire.run()
        if (!interactive() || owner.isContentSuppressed()) return

        lookup = owner.scope.launch {
            val result = NextAlarm.read(owner.service)
            if (ctx === owner && settings.isIslandShowAlarmEnabled()) renderResolved(result)
        }
    }

    private fun renderResolved(result: AlarmReading) {
        val c = ctx ?: return
        val info = result.alarm
        val windowMs = settings.getIslandAlarmWindowHours() * HOUR_MS
        val now = System.currentTimeMillis()
        fun recheckAfter(ms: Long) = c.mainHandler.postDelayed(recheck, minOf(ms, result.retryMs ?: ms))
        c.mainHandler.removeCallbacks(expire)
        if (info == null || info.triggerTime <= now) {
            expire.run()
            result.retryMs?.let { recheckAfter(it) }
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
        // The alarm must expire even if a privileged refresh is still in flight.
        c.mainHandler.postDelayed(expire, untilAlarm)
        recheckAfter(alarmPresentationDelayMs(untilAlarm))
        val presentation = alarmPresentation(context, settings, info, now)
        // Equality covers both the rendered text and the real alarm action. A
        // countdown or new PendingIntent can still update the existing item.
        if (publishedAlarm == presentation) return
        publishedAlarm = presentation
        publish(alarmIslandItem(presentation) {
            if (ctx === c && !c.isContentSuppressed() && publishedAlarm?.alarm == info &&
                settings.isIslandShowAlarmEnabled() && info.triggerTime > System.currentTimeMillis() &&
                (!info.recovered || AlarmPrivilegedReader.hasAccess(context))
            ) info.open(context)
        })
    }

    companion object {
        const val ITEM_KEY = "alarm"
        private const val HOUR_MS = 3_600_000L
    }
}

internal fun alarmPresentation(
    context: Context, settings: SettingsRepository, info: ResolvedClockAlarm, now: Long,
): AlarmPresentation {
    val shortTime = IslandTimeFormat.format(context, settings, info.triggerTime, period = false)
    val fullTime = IslandTimeFormat.format(context, settings, info.triggerTime, period = true)
    val hideTime = settings.getBoolean(SettingsRepository.KEY_ISLAND_ALARM_HIDE_TIME, false)
    val remaining = if (settings.isIslandAlarmShowRemainingEnabled()) {
        CalendarEventUtil.formatRelativeTimeCompact(context, info.triggerTime, now)
    } else null
    val title = context.getString(R.string.island_show_alarm_title)
    val remainingFull = CalendarEventUtil.formatRelativeTime(context, info.triggerTime, now)
    val compactText = remaining ?: shortTime.takeUnless { hideTime }
    val lineEnd = listOfNotNull(
        fullTime.takeUnless { hideTime },
        remaining?.let { context.getString(R.string.status_glance_calendar_event_in_time, it) },
    ).joinToString(" · ")
    return AlarmPresentation(info, title, compactText, lineEnd, fullTime, remainingFull)
}

internal fun alarmIslandItem(presentation: AlarmPresentation, onOpen: (() -> Unit)? = null): IslandItem = with(presentation) {
    IslandItem(
        key = AlarmPlugin.ITEM_KEY,
        priorityGroup = AlarmPlugin.ITEM_KEY,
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
            AlarmExpanded(title, fullTime, remainingFull, scope) { onOpen?.invoke() }
        },
        onOpen = onOpen,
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
