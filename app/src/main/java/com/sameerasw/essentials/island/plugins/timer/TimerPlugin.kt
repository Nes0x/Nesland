package com.sameerasw.essentials.island.plugins.timer

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import com.sameerasw.essentials.island.model.IslandLiveCard
import com.sameerasw.essentials.island.state.IslandStillness
import com.sameerasw.essentials.island.ui.components.islandAccent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import com.sameerasw.essentials.island.ui.components.IslandBitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.ExpandedContent
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.model.PluginRequest
import com.sameerasw.essentials.island.plugins.BaseIslandPlugin
import com.sameerasw.essentials.island.plugins.launchPackage
import com.sameerasw.essentials.island.plugins.sendPendingIntent
import com.sameerasw.essentials.island.ui.IslandTextStyles
import com.sameerasw.essentials.island.ui.components.CameraRow
import com.sameerasw.essentials.island.ui.components.ConnectedButtonRow
import com.sameerasw.essentials.island.ui.components.ConnectedItem
import com.sameerasw.essentials.island.ui.components.ConnectedTextLabel
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.island.ui.components.MarqueeText
import com.sameerasw.essentials.island.ui.components.RollingText
import com.sameerasw.essentials.utils.chronometer.ChronometerEntry
import com.sameerasw.essentials.utils.chronometer.ChronometerRepository
import com.sameerasw.essentials.utils.chronometer.timerSeconds
import com.sameerasw.essentials.utils.chronometer.ChronometerTimer
import com.sameerasw.essentials.utils.chronometer.TimerLabels
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.sameerasw.essentials.island.islandLocale
import com.sameerasw.essentials.island.islandTextContext

/** Countdown text rounds up, elapsed text rounds down. Allow a small wake-up margin. */
internal fun nextCounterTickMs(millis: Long, countDown: Boolean): Long {
    val remainder = millis.coerceAtLeast(0L) % 1_000L
    return (if (countDown && remainder != 0L) remainder else 1_000L - remainder) + 2L
}

internal enum class IslandTimerStatus { Idle, Waiting, Filtered, Available }

class TimerPlugin : BaseIslandPlugin() {
    override val id = "timer"

    override val settingKeys = setOf(
        SettingsRepository.KEY_ISLAND_SHOW_TIMERS,
        SettingsRepository.KEY_ISLAND_TIMERS_SHOW_SCREEN_RECORDER,
        SettingsRepository.KEY_ISLAND_TIMERS_FILTER_APPS,
        SettingsRepository.KEY_ISLAND_TIMERS_STACK,
        SettingsRepository.KEY_ISLAND_TIMERS_SELECTED_APPS,
        SettingsRepository.KEY_ISLAND_SECONDARY_BUBBLE,
        SettingsRepository.KEY_ISLAND_BUBBLE_PREFIX + "timer",
    )

    private var allEntries: List<ChronometerEntry> = emptyList()

    private var entries: List<ChronometerEntry> = emptyList()
    private val seen = HashSet<String>()
    private data class Frame(
        val entry: ChronometerEntry,
        val more: Int,
        val strings: Context,
        val time: String,
        val urgent: Boolean,
        val seconds: List<Long>,
    )
    private val rendered = mutableMapOf<String, Pair<Frame, IslandItem>>()
    private val openedFor = HashMap<String, String>()
    private var observer: Job? = null
    private var ticker: Job? = null

    override fun refresh() {
        val owner = ctx ?: return
        if (!settings.isIslandShowTimersEnabled()) {
            onStop()
            publish(null)
            return
        }
        if (observer?.isActive == true) {
            entries = visible(allEntries)
            render()
            restartTicker()
            return
        }
        observer = owner.scope.launch {
            ChronometerRepository.entries.collect { all ->
                allEntries = all
                entries = visible(all)
                val fresh = entries.firstOrNull { it.key !in seen && it.running }
                seen.clear()
                entries.mapTo(seen) { it.key }
                render()
                if (fresh != null && !fresh.ringing && settings.getBoolean(SettingsRepository.KEY_ISLAND_TIMERS_PEEK_ON_START, true)) {
                    owner.request(PluginRequest.Peek(itemKey(fresh), settings.getIslandPeekDurationMs()))
                }
                restartTicker()
            }
        }
    }

    override fun onStop() {
        observer?.cancel()
        observer = null
        ticker?.cancel()
        ticker = null
        seen.clear()
        rendered.clear()
        openedFor.clear()
        localized = null
        entries = emptyList()
        allEntries = emptyList()
        status.value = IslandTimerStatus.Idle
    }

    private fun visible(all: List<ChronometerEntry>): List<ChronometerEntry> {
        val stacked = settings.getBoolean(SettingsRepository.KEY_ISLAND_TIMERS_STACK, false)
        val live = all.flatMap { if (stacked) listOf(it.focused(EXPIRED_GRACE_MS)) else it.split() }.filterNot(::isExpired)
        val byRecorder = if (settings.isIslandTimersShowScreenRecorderEnabled()) {
            live
        } else live.filterNot { it.isScreenRecording }
        val visible = if (settings.isIslandTimersFilterAppsEnabled()) {
            val allowed = settings.loadIslandTimersSelectedApps().filter { it.isEnabled }.map { it.packageName }.toSet()
            byRecorder.filter { it.packageName in allowed }
        } else byRecorder
        status.value = when {
            !settings.isIslandShowTimersEnabled() -> IslandTimerStatus.Idle
            live.isEmpty() -> IslandTimerStatus.Waiting
            visible.isEmpty() -> IslandTimerStatus.Filtered
            else -> IslandTimerStatus.Available
        }
        return visible
    }

    override fun onSuppressionChanged(suppressed: Boolean) {
        if (suppressed) ticker?.cancel() else refresh()
    }

    private fun restartTicker() {
        ticker?.cancel()
        if (ctx?.isContentSuppressed?.invoke() != false || entries.none { it.running || it.ringing }) return
        ticker = ctx?.scope?.launch {
            while (isActive) {
                val clocks = ticking()
                if (clocks.isEmpty()) break
                val next = clocks.minOf { msUntilNextTick(it) }
                if (clocks.any { it.ringing || isUrgent(it) }) {
                    delay(next)
                } else {
                    val minuteChange = clocks.minOf { IslandStillness.msToMinuteChange(it.displayMillis(), it.countDown) }
                    IslandStillness.awaitTick(next, minuteChange)
                }
                if (entries.any(::isExpired)) entries = visible(allEntries)
                render()
            }
        }
    }

    private fun separate(): Boolean =
        settings.isIslandSecondaryBubbleEnabled() && settings.isIslandShowInBubble(ITEM_KEY)

    private fun individual(): Boolean = separate() || entries.any { it.fromGroup }

    private fun itemKey(entry: ChronometerEntry): String = if (individual()) "$ITEM_KEY:${entry.key}" else ITEM_KEY

    private fun ticking(): List<ChronometerEntry> =
        if (individual()) entries.filter { it.running || it.ringing } else listOfNotNull(primary()?.takeIf { it.running || it.ringing })

    private fun msUntilNextTick(entry: ChronometerEntry): Long =
        if (entry.ringing) nextCounterTickMs((System.currentTimeMillis() - entry.base).coerceAtLeast(0L), false)
        else entry.timers.asSequence().filter { it.running }
            .minOfOrNull { nextCounterTickMs(it.displayMillis(), it.countDown) }
            ?: nextCounterTickMs(entry.displayMillis(), entry.countDown)

    private fun primary(): ChronometerEntry? {
        val now = System.currentTimeMillis()
        return entries.firstOrNull { it.ringing }
            ?: entries.asSequence().filter { it.running && it.countDown }.minByOrNull { it.displayMillis(now) }
            ?: entries.asSequence().filter { it.running }.maxByOrNull { it.postedAt }
            ?: entries.maxByOrNull { it.postedAt }
    }

    private fun isUrgent(entry: ChronometerEntry): Boolean =
        entry.running && entry.countDown && entry.displayMillis() <= URGENT_MS

    private fun isExpired(entry: ChronometerEntry): Boolean =
        !entry.ringing && entry.running && entry.countDown && System.currentTimeMillis() - entry.base > EXPIRED_GRACE_MS

    private fun render() {
        closeSilenced()
        val main = primary()
        if (ctx == null || main == null || !settings.isIslandShowTimersEnabled()) {
            rendered.clear()
            publish(null)
            return
        }
        if (ctx?.isContentSuppressed?.invoke() != false) return
        val now = System.currentTimeMillis()
        val strings = textContext()
        val items = if (individual()) {
            entries.sortedByDescending { it.postedAt }.map { itemFor(it, 0, strings, now) }
        } else {
            listOf(itemFor(main, entries.size - 1, strings, now))
        }
        if (rendered.size > items.size) rendered.keys.retainAll(items.mapTo(hashSetOf()) { it.key })
        publish(items)
        openRinging()
    }

    private fun openRinging() {
        val ringing = entries.firstOrNull { it.ringing && it.key !in openedFor } ?: return
        val key = itemKey(ringing)
        ctx?.request?.invoke(PluginRequest.Expand(key, sticky = true))
        openedFor[ringing.key] = key
    }

    private fun closeSilenced() {
        val ringing = entries.filter { it.ringing }.map { it.key }.toSet()
        val silenced = openedFor.filterKeys { it !in ringing }
        silenced.forEach { (entryKey, itemKey) ->
            openedFor.remove(entryKey)
            if (ctx?.focusedKey?.invoke() == itemKey) ctx?.request?.invoke(PluginRequest.Collapse(itemKey))
        }
    }

    private var localized: Context? = null

    private fun textContext(): Context {
        val locale = context.islandLocale
        return localized?.takeIf { it.resources.configuration.locales[0] == locale }
            ?: context.islandTextContext().also { localized = it }
    }

    private fun itemFor(entry: ChronometerEntry, more: Int, strings: Context, now: Long): IslandItem {
        val key = itemKey(entry)
        val millis = entry.displayMillis(now)
        val urgent = entry.running && entry.countDown && millis <= URGENT_MS
        val time = when {
            entry.ringing -> "-" + formatTimer(strings, (now - entry.base).coerceAtLeast(0L))
            IslandStillness.isStill && !urgent -> IslandStillness.coarse(strings, millis, entry.countDown)
            else -> formatTimer(strings, millis, entry.countDown)
        }
        // Keep paused siblings and their gesture callbacks stable across unrelated ticks.
        val frame = Frame(entry, more, strings, time, urgent, entry.timers.map { timerSeconds(it.displayMillis(now), it.countDown) })
        rendered[key]?.let { (previous, item) -> if (previous == frame) return item }
        val item = timerIslandItem(key, entry, more, strings, now, urgent, time,
            onAction = { action, isolated ->
                if (!isolated && ctx?.isContentSuppressed?.invoke() == false && settings.isIslandShowTimersEnabled() &&
                    rendered[key]?.first?.entry === entry &&
                    !ChronometerRepository.performAction(context, action)) {
                    Toast.makeText(context, strings.getString(R.string.island_timer_action_failed), Toast.LENGTH_SHORT).show()
                }
            },
            onOpen = {
                if (ctx?.isContentSuppressed?.invoke() == false && rendered[key]?.first?.entry === entry &&
                    !sendPendingIntent(context, entry.contentIntent)) launchPackage(context, entry.packageName)
            },
        )
        rendered[key] = frame to item
        return item
    }

    companion object {
        const val ITEM_KEY = "timer"
        private val status = MutableStateFlow(IslandTimerStatus.Idle)
        internal val observation = status.asStateFlow()
        private const val URGENT_MS = 60_000L
        private const val EXPIRED_GRACE_MS = 10_000L
    }
}

/** Runtime timer renderer with source-independent action callbacks. */
internal fun timerIslandItem(
    key: String,
    entry: ChronometerEntry,
    more: Int,
    strings: Context,
    now: Long,
    urgent: Boolean,
    time: String,
    onAction: (com.sameerasw.essentials.utils.chronometer.ChronometerAction, Boolean) -> Unit,
    onOpen: (() -> Unit)?,
): IslandItem {
    val icon = if (entry.countDown) R.drawable.rounded_timer_24 else R.drawable.rounded_av_timer_24
    val label = TimerLabels.title(entry.isScreenRecording, entry.countDown, entry.title)
        ?.let { strings.getString(it) } ?: entry.title.orEmpty()
    return IslandItem(
        key = key,
        priority = IslandPriority.TIMER,
        priorityOverride = IslandPriority.TIMER_OVERRIDE.takeIf { urgent },
        placement = CompactPlacement.Dynamic,
        compact = listOf(
            CompactCell("$key.icon") {
                TimerGlyph(entry, icon, 18.dp, if (entry.running) islandAccent() else Color.White.copy(alpha = 0.6f))
            },
            CompactCell("$key.time", edgePadded = true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RollingText(time)
                    if (entry.timers.isNotEmpty()) Box(Modifier.size(6.dp).clip(CircleShape).background(islandAccent()))
                }
            },
        ),
        line = LineContent(
            icon = { TimerGlyph(entry, icon, 24.dp, islandAccent()) },
            start = label,
            end = time,
            counter = true,
        ),
        expanded = ExpandedContent { scope ->
            val spec = scope.spec
            val side = spec.expandedPadding + spec.expandedCorner * 0.35f
            Box(propagateMinConstraints = true) {
                Column(Modifier.padding(spec.expandedOutset)) {
                    Spacer(Modifier.height(spec.expandedTopPadding))
                    scope.CameraRow(
                        title = if (entry.timers.isNotEmpty()) null else if (more > 0) "$label  +$more" else label,
                        start = {
                            Box(Modifier.padding(horizontal = 4.dp)) { TimerGlyph(entry, icon, 20.dp, islandAccent()) }
                        },
                        end = {
                            entry.appName?.takeUnless { entry.isScreenRecording }?.let {
                                MarqueeText(it, IslandTextStyles.body, Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                            }
                        },
                    )
                    if (entry.timers.isEmpty()) {
                        RollingText(
                            text = time,
                            style = IslandTextStyles.compact.copy(fontSize = 40.sp, fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = side),
                        )
                    } else {
                        TimerList(strings, entry.timers, now, label.takeIf { entry.isScreenRecording }, Modifier.padding(horizontal = side))
                    }
                    if (entry.actions.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        ConnectedButtonRow(
                            height = 36.dp,
                            modifier = Modifier.padding(horizontal = side),
                            container = Color.White.copy(alpha = 0.2f),
                            items = entry.actions.take(3).map { action ->
                                val title = if (entry.isScreenRecording) {
                                    TimerLabels.recordingAction(action.title)?.let { strings.getString(it) }
                                } else null
                                ConnectedItem({
                                    onAction(action, scope.isolatedPreview)
                                }) { ConnectedTextLabel(title ?: action.title) }
                            },
                        )
                    }
                    Spacer(Modifier.height(spec.expandedBottomPadding))
                }
            }
        },
        onOpen = onOpen,
        priorityGroup = "timer",
        chipLabel = time,
        chipStacked = entry.timers.isNotEmpty(),
        holdsExpanded = entry.ringing,
        liveCards = entry.timers.mapIndexed { index, timer ->
            IslandLiveCard(
                key = "$key#$index",
                icon = { TimerGlyph(entry, icon, 36.dp, islandAccent()) },
                value = formatTimer(strings, timer.displayMillis(now), timer.countDown),
                label = if (entry.isScreenRecording) label else timer.label ?: label,
            )
        },
        bypassLauncherOnly = entry.ringing,
        sourcePackage = entry.packageName,
    )
}

@androidx.compose.runtime.Composable
private fun TimerList(strings: Context, timers: List<ChronometerTimer>, now: Long, recordingLabel: String?, modifier: Modifier) {
    Column(modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState())) {
        timers.forEach { timer ->
            val millis = timer.displayMillis(now)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MarqueeText(
                    recordingLabel ?: timer.label ?: strings.getString(if (timer.countDown) R.string.island_timer_default else R.string.island_stopwatch_default),
                    IslandTextStyles.body,
                    Modifier.weight(1f),
                )
                RollingText(
                    text = formatTimer(strings, millis, timer.countDown),
                    style = IslandTextStyles.compact.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                    modifier = Modifier.alpha(if (timer.running) 1f else 0.6f),
                )
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun TimerGlyph(entry: ChronometerEntry, fallback: Int, size: androidx.compose.ui.unit.Dp, tint: Color) {
    if (entry.glyph != null) IslandBitmap(entry.glyph, size, tint = tint)
    else IslandIcon(fallback, size = size, tint = tint)
}

internal fun formatTimer(strings: Context, millis: Long, countDown: Boolean = false): String {
    val total = timerSeconds(millis, countDown)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format(strings.islandLocale, "%d:%02d:%02d", h, m, s)
    else String.format(strings.islandLocale, "%d:%02d", m, s)
}
