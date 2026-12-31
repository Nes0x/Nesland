package pl.nes0x.nesland.playground

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.data.repository.SettingsRepository.Companion as Keys
import com.sameerasw.essentials.domain.model.ActiveNotificationAlert
import com.sameerasw.essentials.domain.model.GoogleMatch
import com.sameerasw.essentials.domain.model.FlashlightTap
import com.sameerasw.essentials.domain.model.NfcTap
import com.sameerasw.essentials.domain.model.NavigationNotificationData
import com.sameerasw.essentials.domain.model.NotificationActionItem
import com.sameerasw.essentials.domain.model.ScoreField
import com.sameerasw.essentials.island.IslandTimeFormat
import com.sameerasw.essentials.island.islandLocale
import com.sameerasw.essentials.island.model.*
import com.sameerasw.essentials.island.model.islandSourceGroup
import com.sameerasw.essentials.island.plugins.alarm.AlarmExpanded
import com.sameerasw.essentials.island.plugins.brief.BriefPreviewData
import com.sameerasw.essentials.island.plugins.brief.PreviewBriefExpanded
import com.sameerasw.essentials.island.plugins.caffeinate.CaffeinateExpanded
import com.sameerasw.essentials.island.plugins.calendar.CalendarExpanded
import com.sameerasw.essentials.island.plugins.calendar.CalendarGlyph
import com.sameerasw.essentials.island.plugins.call.CallButtonSpec
import com.sameerasw.essentials.island.plugins.call.CallButtonStyle
import com.sameerasw.essentials.island.plugins.call.CallPresentation
import com.sameerasw.essentials.island.plugins.call.callIslandItem
import com.sameerasw.essentials.island.plugins.call.formatCallElapsed
import com.sameerasw.essentials.island.plugins.devices.DeviceBattery
import com.sameerasw.essentials.island.plugins.devicestate.LockIcon
import com.sameerasw.essentials.island.plugins.flashlight.TorchBeam
import com.sameerasw.essentials.island.plugins.hotspot.HotspotIcon
import com.sameerasw.essentials.island.plugins.media.MediaActions
import com.sameerasw.essentials.island.plugins.media.MediaExpanded
import com.sameerasw.essentials.island.plugins.media.MediaPlayerStyle
import com.sameerasw.essentials.island.plugins.media.MediaSnapshot
import com.sameerasw.essentials.island.plugins.navigation.Maneuver
import com.sameerasw.essentials.island.plugins.navigation.NavigationExpanded
import com.sameerasw.essentials.island.plugins.notifications.NotificationExpanded
import com.sameerasw.essentials.island.plugins.progress.ProgressExpanded
import com.sameerasw.essentials.island.plugins.progress.ProgressRing
import com.sameerasw.essentials.island.plugins.signal.SignalStatus
import com.sameerasw.essentials.island.plugins.soundmode.SoundStatus
import com.sameerasw.essentials.island.plugins.sports.ScoreIcon
import com.sameerasw.essentials.island.plugins.sports.ScorePanel
import com.sameerasw.essentials.island.plugins.starlink.*
import com.sameerasw.essentials.island.plugins.timebattery.BatteryStatus
import com.sameerasw.essentials.island.plugins.timebattery.batteryStateColor
import com.sameerasw.essentials.island.plugins.timebattery.batteryIdleColor
import com.sameerasw.essentials.island.plugins.timer.formatTimer
import com.sameerasw.essentials.island.plugins.timer.timerIslandItem
import com.sameerasw.essentials.island.plugins.travel.TravelExpanded
import com.sameerasw.essentials.island.plugins.travel.TravelPresentation
import com.sameerasw.essentials.island.ui.IslandTextStyles
import com.sameerasw.essentials.island.ui.components.*
import com.sameerasw.essentials.utils.CalendarEventUtil
import com.sameerasw.essentials.utils.UpcomingCalendarEvent
import com.sameerasw.essentials.utils.chronometer.ChronometerAction
import com.sameerasw.essentials.utils.chronometer.ChronometerEntry
import pl.nes0x.nesland.R

/** Source fixtures use ordinary native item templates, with a session-local action boundary. */
internal object PlaygroundItems {
    private val sourceFlags: Map<String, (SettingsRepository) -> Boolean> = mapOf(
        "time" to SettingsRepository::isIslandShowTimeBatteryEnabled,
        "battery" to SettingsRepository::isIslandShowBatteryEnabled,
        "media" to SettingsRepository::isIslandShowMediaEnabled,
        "notifications" to SettingsRepository::isIslandShowNotificationsEnabled,
        "live_updates" to SettingsRepository::isIslandNotifKeepProgressEnabled,
        "timer" to SettingsRepository::isIslandShowTimersEnabled,
        "calls" to SettingsRepository::isIslandShowCallsEnabled,
        "flashlight" to SettingsRepository::isIslandShowFlashlightEnabled,
        "conscious_gate" to SettingsRepository::isIslandShowConsciousGateEnabled,
        "caffeinate" to SettingsRepository::isIslandShowCaffeinateEnabled,
        "travel" to SettingsRepository::isIslandShowTravelEnabled,
        "calendar" to SettingsRepository::isIslandShowCalendarEnabled,
        "sound_mode" to SettingsRepository::isIslandShowSoundModeEnabled,
        "network" to SettingsRepository::isIslandShowNetworkEnabled,
        "alarm" to SettingsRepository::isIslandShowAlarmEnabled,
        "navigation" to SettingsRepository::isIslandShowNavigationEnabled,
        "nfc" to SettingsRepository::isIslandShowNfcEnabled,
        "other_profile" to SettingsRepository::isIslandShowOtherProfileEnabled,
        "google_sports" to SettingsRepository::isIslandShowGoogleSportsEnabled,
        "hotspot" to SettingsRepository::isIslandShowHotspotEnabled,
        "devices" to SettingsRepository::isIslandShowDevicesEnabled,
        "starlink" to SettingsRepository::isIslandShowStarlinkEnabled,
        "device_state" to SettingsRepository::isIslandShowDeviceStateEnabled,
        "brief" to SettingsRepository::isIslandBriefEnabled,
    )

    /** Canonical runtime keys are safe while the controller is in its isolated session. */
    fun itemKey(source: String): String = when (source) {
        "calls" -> "call"
        "live_updates" -> "progress"
        "network" -> "network.wifi"
        "devices" -> "devices.battery"
        else -> source
    }

    private val booleanOptions = setOf(
        Keys.KEY_ISLAND_TIME_DAY_SUFFIX, Keys.KEY_ISLAND_TIME_CHIP,
        Keys.KEY_ISLAND_CALL_RING_SHAKE, Keys.KEY_ISLAND_ALARM_HIDE_TIME,
        Keys.KEY_ISLAND_CALENDAR_COMPACT_TIME, Keys.KEY_ISLAND_CALENDAR_ICON_ONLY,
        Keys.KEY_ISLAND_STARLINK_COMPACT, Keys.KEY_ISLAND_STARLINK_SPEEDS,
        Keys.KEY_ISLAND_STARLINK_HIDE_UNIT, Keys.KEY_ISLAND_STARLINK_HIDE_ARROW,
        Keys.KEY_ISLAND_STARLINK_CHIP, Keys.KEY_ISLAND_STARLINK_STATUS_COLOR,
        Keys.KEY_ISLAND_TIME_LEADING_ZERO,
        Keys.KEY_ISLAND_TIMERS_STACK, Keys.KEY_ISLAND_SOUND_MODE_VIBRATE_SHAKE,
    )
    private val stringOptions = setOf(Keys.KEY_ISLAND_STARLINK_SPEED_MODE, Keys.KEY_ISLAND_STARLINK_SPEED_UNIT, Keys.KEY_ISLAND_TIME_FORMAT, Keys.KEY_ISLAND_TIME_PERIOD, FlashlightTap.KEY, NfcTap.KEY)

    data class Snapshot(
        val enabled: Set<String>,
        val chips: Map<String, Boolean>,
        val bubbles: Set<String>,
        val options: List<Any?>,
    )

    fun snapshot(settings: SettingsRepository): Snapshot {
        val enabled = sourceFlags.filterValues { it(settings) }.keys
        return Snapshot(
            enabled,
            enabled.associateWith { id -> settings.getIslandChipOverride(id)
                ?: (islandSourceGroup(id) in IslandChips.items) },
            enabled.map(::islandSourceGroup).filter(settings::isIslandShowInBubble).toSet(),
            booleanOptions.map { settings.getBoolean(it, it == Keys.KEY_ISLAND_STARLINK_COMPACT) } +
                stringOptions.map { settings.getString(it, null) } +
                listOf(
                    settings.getIslandBatteryStyle(), settings.getIslandDevicesBatteryStyle(),
                    settings.isIslandSecondaryBubbleEnabled(), settings.getDuoBatteryLowLevel(),
                    settings.isIslandBatteryPercentageEnabled(), settings.isIslandBatteryPercentageConditional(),
                    settings.isIslandBatteryStatusIconEnabled(), settings.isIslandBatteryOnlyLowEnabled(),
                    settings.isIslandBatteryIconConditional(), settings.getIslandBatteryIdleColor(),
                    settings.isIslandBatteryIdleColorEnabled(), settings.getIslandMediaPlayerStyle(),
                    settings.isIslandMediaKeepWhenPausedEnabled(), settings.isIslandMediaUseArtColorEnabled(),
                    settings.isIslandMediaShowLikeEnabled(), settings.isIslandShowGlowEnabled(),
                    settings.isIslandNotifShowTimeEnabled(), settings.isIslandCaffeinateShowTimeEnabled(),
                    settings.isIslandAlarmShowRemainingEnabled(), settings.isIslandSoundModeKeepIconEnabled(),
                    settings.isIslandNetworkActivityEnabled(), settings.isIslandNetworkVpnEnabled(),
                    settings.sportsOptions(), settings.getIslandBriefSectionOrder(),
                    settings.getIslandBriefHiddenSections(), settings.getIslandBriefHiddenParts(),
                    settings.isIslandBriefShowAlarmEnabled(), settings.getIslandBriefEventCount(),
                ),
        )
    }

    /** Explicitly owned by one active Playground; stale callbacks cannot affect a later session. */
    class Session(
        private val context: Context,
        private val settings: SettingsRepository,
        private val onChange: () -> Unit,
        private val onExpand: (String) -> Unit = {},
        private val clock: () -> Long = System::currentTimeMillis,
    ) {
        private var closed = false
        private val hidden = mutableSetOf<String>()
        private val started = clock()
        private var callStarted: Long? = null
        private var timerEnd = started + TIMER_DURATION
        private var frozenTimer: Long? = null
        private var timerRunning = true
        private var mediaIndex = 0
        private var playing = true
        private var liked = false
        private var mediaProgress = .35f
        private var travelPaused = false
        private var torch = 70
        private var sampleRevision = 0
        private val avatar by lazy { sampleImage(AndroidColor.rgb(69, 105, 137), AndroidColor.rgb(199, 222, 243), "AK") }
        private val downloadIcon by lazy { sampleGlyph(R.drawable.rounded_downloading_24) }
        private val downloadGlyph by lazy { downloadIcon?.asImageBitmap() }
        private val artwork by lazy { listOf(sampleImage(0xff143d47.toInt(), 0xfff1ad69.toInt(), "A"), sampleImage(0xff53476c.toInt(), 0xffc7b9f1.toInt(), "B")) }
        private var cachedSnapshot: Snapshot? = null
        private val cached = mutableMapOf<String, Pair<Long, IslandItem?>>()
        private var renderedRevision = -1
        private var cachedBrief: Pair<List<IslandItem>, IslandItem>? = null

        fun close() { closed = true; cached.clear(); cachedBrief = null }
        fun restart(source: String) {
            if (closed) return
            hidden.remove(source)
            if (source == "calls") callStarted = null
            if (source == "timer") {
                timerEnd = clock() + TIMER_DURATION
                frozenTimer = null
                timerRunning = true
            }
            if (source == "flashlight") torch = 70
            sampleRevision++
        }
        fun needsTick(snapshot: Snapshot): Boolean =
            !closed && (("timer" in snapshot.enabled && "timer" !in hidden && timerRunning && clock() < timerEnd) ||
                ("calls" in snapshot.enabled && "calls" !in hidden && callStarted != null))

        private fun change(block: () -> Unit) {
            if (closed) return
            block()
            sampleRevision++
            onChange()
        }
        private fun end(source: String) = change { hidden.add(source) }
        internal fun answerCall() = change { callStarted = clock() }
        internal fun endCall() = end("calls")

        fun items(snapshot: Snapshot): List<IslandItem> {
            if (closed) return emptyList()
            if (cachedSnapshot != snapshot || renderedRevision != sampleRevision) {
                cached.clear()
                cachedBrief = null
                cachedSnapshot = snapshot
                renderedRevision = sampleRevision
            }
            val now = clock()
            val active = snapshot.enabled - hidden
            val result = active.filter { it != "brief" }.mapNotNull { source ->
                // Keep static templates and callbacks stable while a synthetic clock is ticking.
                val stamp = when (source) {
                    "timer" -> if (timerRunning) ((timerEnd - now).coerceAtLeast(0L) + 999L) / 1000 else -1L
                    "calls" -> callStarted?.let { (now - it) / 1000 } ?: -1L
                    else -> 0L
                }
                val existing = cached[source]
                if (existing != null && existing.first == stamp) existing.second
                else sample(source, snapshot, now)?.let { item ->
                    val choice = if (source == "time" || source == "starlink") item.chip else snapshot.chips[source] == true
                    item.withChip(choice)
                }.also { cached[source] = stamp to it }
            }
            if ("brief" !in active) return result
            val brief = cachedBrief?.takeIf { it.first == result }?.second
                ?: overview(result, snapshot).also { cachedBrief = result to it }
            return result + brief
        }

        private fun text(id: Int) = context.getString(id)

        private fun sample(source: String, snapshot: Snapshot, now: Long): IslandItem? = when (source) {
            "calls" -> call(now)
            "timer" -> timer(now)
            "media" -> media(snapshot)
            "notifications" -> notification(snapshot)
            "live_updates" -> progress(snapshot)
            "navigation" -> navigation()
            "calendar" -> calendar()
            "alarm" -> alarm()
            "flashlight" -> flashlight()
            "caffeinate" -> caffeinate()
            "travel" -> travel()
            "conscious_gate" -> consciousGate()
            "google_sports" -> sports()
            "starlink" -> starlink()
            "battery" -> battery()
            "time" -> time()
            "device_state" -> IslandItem("device_state", IslandPriority.DEVICE_STATE, CompactPlacement.Dynamic,
                listOf(CompactCell("device_state.lock") { LockIcon(true) }),
                line = LineContent(icon = { LockIcon(true) }, start = text(R.string.island_show_device_state_title),
                    end = text(R.string.island_device_state_locked)), priorityGroup = source)
            "sound_mode" -> indicator(source, IslandPriority.SOUND_MODE, R.drawable.rounded_mobile_vibrate_24,
                text(R.string.island_show_sound_mode_title), text(R.string.island_sound_mode_vibrate),
                settings.isIslandSoundModeKeepIconEnabled(), shake = IslandShake.Once.takeIf {
                    settings.getBoolean(Keys.KEY_ISLAND_SOUND_MODE_VIBRATE_SHAKE, false)
                })
            "network" -> if (settings.isIslandNetworkActivityEnabled())
                indicator("network.wifi", IslandPriority.NETWORK, R.drawable.rounded_android_wifi_3_bar_24,
                    text(R.string.island_network_connected_to), "Home Wi-Fi", false, group = source)
            else if (settings.isIslandNetworkVpnEnabled())
                indicator("network.vpn", IslandPriority.NETWORK, R.drawable.rounded_vpn_key_24,
                    text(R.string.island_network_connected_to), text(R.string.icon_vpn), true, group = source)
            else null
            "nfc" -> indicator(source, IslandPriority.NFC, R.drawable.rounded_nfc_24, text(R.string.island_nfc_active), "", true,
                interactions = if (settings.nfcTap() == NfcTap.DISABLE) localTap("nfc") else InteractionOverrides.Default)
            "other_profile" -> indicator(source, IslandPriority.OTHER_PROFILE, R.drawable.rounded_work_24,
                text(R.string.playground_sample_work_profile), "", true)
            "hotspot" -> IslandItem(source, IslandPriority.HOTSPOT, CompactPlacement.Dynamic,
                listOf(CompactCell("hotspot.icon") { HotspotIcon(2) }),
                line = LineContent(icon = { IslandIcon(R.drawable.rounded_wifi_tethering_24, tint = islandAccent()) },
                    start = text(R.string.island_show_hotspot_title),
                    end = context.resources.getQuantityString(R.plurals.island_hotspot_clients, 2, 2) + " · 128 MB"),
                inlinePeek = true, priorityGroup = source)
            "devices" -> device()
            else -> null
        }

        private fun call(now: Long): IslandItem {
            val ringing = callStarted == null
            val status = callStarted?.let { formatCallElapsed(now - it, context.islandLocale) } ?: text(R.string.island_call_incoming)
            val end = CallButtonSpec("end", R.drawable.rounded_call_end_24,
                text(if (ringing) R.string.island_call_decline else R.string.island_call_end), CallButtonStyle.End) {
                endCall()
                null
            }
            val buttons = if (ringing) listOf(end,
                CallButtonSpec("answer", R.drawable.rounded_call_24, text(R.string.island_call_answer), CallButtonStyle.Answer) {
                    answerCall()
                    null
                })
            else listOf(end)
            return callIslandItem(CallPresentation(text(R.string.playground_demo_caller), "+48 ••• ••• 123",
                avatar, avatar, false, ringing, status, buttons,
                settings.getBoolean(Keys.KEY_ISLAND_CALL_RING_SHAKE, false)))
        }

        private fun timer(now: Long): IslandItem {
            val remaining = frozenTimer ?: (timerEnd - now).coerceAtLeast(0)
            val running = timerRunning && remaining > 0
            val controls = listOf(
                ChronometerAction(text(if (running) R.string.playground_sample_pause else R.string.playground_sample_resume), null) {
                    change {
                        if (running) { frozenTimer = remaining; timerRunning = false }
                        else { timerEnd = clock() + remaining; frozenTimer = null; timerRunning = true }
                    }
                    true
                },
                ChronometerAction(text(R.string.action_reset), null) {
                    change { timerEnd = clock() + TIMER_DURATION; frozenTimer = null; timerRunning = true }
                    true
                },
                ChronometerAction(text(R.string.action_stop), null) { end("timer"); true },
            )
            val entry = ChronometerEntry("sample_timer", "playground.timer", text(R.string.playground_sample_clock),
                null, null, null, true, timerEnd, running, remaining, controls, null, started)
            return timerIslandItem("timer", entry, 0, context, now, remaining <= 60_000L,
                formatTimer(context, remaining, true), onAction = { action, isolated ->
                    if (isolated && !closed) action.click?.invoke()
                }, onOpen = null)
        }

        private fun mediaData(): MediaSnapshot {
            val title = text(if (mediaIndex == 0) R.string.playground_sample_track else R.string.playground_sample_track_next)
            return MediaSnapshot(title, "Aurora Lane", artwork[mediaIndex],
                Color(0xfff1ad69).takeIf { settings.isIslandMediaUseArtColorEnabled() }, playing, liked,
                MediaActions(
                    playPause = { change { playing = !playing } },
                    next = { change { mediaIndex = 1 - mediaIndex; mediaProgress = 0f } },
                    previous = { change { mediaIndex = 1 - mediaIndex; mediaProgress = 0f } },
                    like = ({ change { liked = !liked } }).takeIf { settings.isIslandMediaShowLikeEnabled() },
                    progress = { mediaProgress },
                    canSeek = { true },
                    seekTo = { if (!closed) mediaProgress = it.coerceIn(0f, 1f) },
                ))
        }

        private fun media(snapshot: Snapshot): IslandItem? {
            val data = mediaData()
            if (!data.playing && !settings.isIslandMediaKeepWhenPausedEnabled()) return null
            val inBubble = "media" in snapshot.bubbles && settings.isIslandSecondaryBubbleEnabled()
            return IslandItem("media", IslandPriority.MEDIA, CompactPlacement.Dynamic,
                compact = listOf(
                    CompactCell("media.art") { IslandBitmap(data.artwork, 22.dp, circle = true, fallbackRes = R.drawable.rounded_music_note_24) },
                    CompactCell("media.eq") { EqualizerBars(data.playing, islandAccent()) },
                ),
                line = LineContent(icon = { IslandBitmap(data.artwork, 24.dp, circle = true) },
                    start = data.artist, end = data.title, endSlot = { EqualizerBars(data.playing, islandAccent()) }),
                expanded = ExpandedContent { scope ->
                    MediaExpanded(data.title, data.artist, data.artwork, scope.accent, data.playing, data.liked, data.actions,
                        scope, canSkipBack = true, canSkipForward = true, style = MediaPlayerStyle.from(settings.getIslandMediaPlayerStyle()))
                },
                accent = data.accent, compactVisible = !inBubble, priorityGroup = "media",
                sideBubble = if (inBubble) SideBubble(SideBubblePriority.MEDIA, onOpen = { if (!closed) onExpand("media") },
                    content = { size -> IslandBitmap(data.artwork, size, circle = true) }) else null)
        }

        private fun notification(snapshot: Snapshot): IslandItem {
            val message = text(R.string.playground_sample_message)
            val sender = text(R.string.playground_demo_caller)
            val alert = ActiveNotificationAlert("playground_message", "playground.messages", sender, message,
                avatar, null, timestamp = started, senderName = sender, appName = text(R.string.playground_sample_messages),
                chatIcon = avatar, actions = listOf(NotificationActionItem(text(R.string.playground_sample_mark_read))))
            val inBubble = "notifications" in snapshot.bubbles && settings.isIslandSecondaryBubbleEnabled()
            val icon = StackIcon("playground_message", current = true, onSelect = { if (!closed) onExpand("notifications") }) { size ->
                IslandBitmap(avatar, size, circle = true)
            }
            return IslandItem("notifications", IslandPriority.NOTIFICATION, CompactPlacement.Dynamic,
                listOf(CompactCell("notifications") { IslandBitmap(avatar, 22.dp, circle = true) }),
                line = LineContent(icon = { IslandBitmap(avatar, 24.dp, circle = true) }, start = sender, end = message),
                expanded = ExpandedContent { scope ->
                    NotificationExpanded(alert, sender, message, conversation = false,
                        showGlow = settings.isIslandShowGlowEnabled(), showTime = settings.isIslandNotifShowTimeEnabled(),
                        onAction = { end("notifications") }, onReply = { _, _ -> }, scope = scope)
                }, dismissible = true, onDismiss = { end("notifications") }, priorityGroup = "notifications",
                compactVisible = !inBubble, stack = listOf(icon),
                sideBubble = if (inBubble) SideBubble(SideBubblePriority.NOTIFICATION, onOpen = { if (!closed) onExpand("notifications") }, icons = listOf(icon)) else null)
        }

        private fun progress(snapshot: Snapshot): IslandItem {
            val title = text(R.string.playground_sample_download)
            val description = "Nesland-update.zip · 24 / 36 MB"
            val inBubble = "progress" in snapshot.bubbles && settings.isIslandSecondaryBubbleEnabled()
            return IslandItem("progress", IslandPriority.PROGRESS, CompactPlacement.Dynamic,
                listOf(CompactCell("progress.ring") { ProgressRing(.67f, false, downloadGlyph, islandAccent(), tinted = true) }),
                expanded = ExpandedContent { scope -> ProgressExpanded(downloadIcon, iconIsGlyph = true, title = title, text = description,
                    progress = .67f, indeterminate = false, accent = scope.accent,
                    actions = listOf(NotificationActionItem(text(R.string.action_stop))), onAction = { end("live_updates") },
                    onOpen = {}, scope = scope) },
                expandedParticles = true, compactVisible = !inBubble, chipLabel = "67%", chipProgress = .67f,
                sideBubble = if (inBubble) SideBubble(SideBubblePriority.PROGRESS,
                    onOpen = { if (!closed) onExpand("progress") },
                    content = { size -> ProgressRing(.67f, false, downloadGlyph, islandAccent(), size, tinted = true) }) else null,
                priorityGroup = "progress")
        }

        private fun navigation(): IslandItem {
            val data = NavigationNotificationData("sample_navigation", "playground.maps",
                text(R.string.playground_sample_navigation), "300 m", text(R.string.playground_sample_eta),
                null, null, null, started)
            return IslandItem("navigation", IslandPriority.NAVIGATION, CompactPlacement.Dynamic,
                listOf(CompactCell("navigation.distance", edgePadded = true) { RollingText("300 m") },
                    CompactCell("navigation.maneuver") { Maneuver(data, 18) }),
                line = LineContent(icon = { Maneuver(data, 20) }, start = data.instruction.orEmpty(), end = "300 m"),
                expanded = ExpandedContent { scope -> NavigationExpanded(data, scope.accent, {}, { end("navigation") }, scope) },
                chipLabel = "300 m", priorityGroup = "navigation")
        }

        private val event by lazy { UpcomingCalendarEvent(text(R.string.playground_sample_calendar), started + 30 * 60_000,
            text(R.string.playground_sample_location), endTimeMillis = started + 90 * 60_000,
            calendarName = text(R.string.playground_sample_calendar_name), description = text(R.string.playground_sample_calendar_details)) }

        private fun calendar(): IslandItem {
            val relative = CalendarEventUtil.formatRelativeTime(context, event.startTimeMillis, started)
            val short = if (settings.getBoolean(Keys.KEY_ISLAND_CALENDAR_COMPACT_TIME, false))
                IslandTimeFormat.format(context, settings, event.startTimeMillis, period = false)
            else CalendarEventUtil.formatRelativeTimeCompact(context, event.startTimeMillis, started)
            val iconOnly = settings.getBoolean(Keys.KEY_ISLAND_CALENDAR_ICON_ONLY, false)
            return IslandItem("calendar", IslandPriority.CALENDAR, CompactPlacement.Dynamic,
                buildList {
                    add(CompactCell("calendar.icon") { CalendarGlyph(null, 18.dp, islandAccent()) })
                    if (!iconOnly) add(CompactCell("calendar.time", edgePadded = true) { RollingText(short) })
                }, line = LineContent(icon = { CalendarGlyph(null, 20.dp, islandAccent()) }, start = event.title, end = relative),
                expanded = ExpandedContent { scope -> CalendarExpanded(event, relative, short, settings.isIslandShowGlowEnabled(),
                    onView = scope::collapse, scope = scope, hidden = false, onToggleHidden = { end("calendar") }) },
                chipLabel = short.takeUnless { iconOnly }, priorityGroup = "calendar")
        }

        private val alarmTime by lazy { started + 45 * 60_000 }
        private fun alarm(): IslandItem {
            val title = text(R.string.island_show_alarm_title)
            val full = IslandTimeFormat.format(context, settings, alarmTime)
            val remaining = CalendarEventUtil.formatRelativeTime(context, alarmTime, started)
            val short = if (settings.isIslandAlarmShowRemainingEnabled())
                CalendarEventUtil.formatRelativeTimeCompact(context, alarmTime, started)
            else full.takeUnless { settings.getBoolean(Keys.KEY_ISLAND_ALARM_HIDE_TIME, false) }
            val icon: @Composable () -> Unit = { IslandIcon(R.drawable.rounded_alarm_24, tint = islandAccent()) }
            return IslandItem("alarm", IslandPriority.ALARM, CompactPlacement.Dynamic,
                buildList {
                    add(CompactCell("alarm.icon") { icon() })
                    if (short != null) add(CompactCell("alarm.time") { Text(short, style = IslandTextStyles.compact) })
                }, line = LineContent(icon, title, listOfNotNull(full.takeUnless { settings.getBoolean(Keys.KEY_ISLAND_ALARM_HIDE_TIME, false) },
                    remaining.takeIf { settings.isIslandAlarmShowRemainingEnabled() }).joinToString(" · ")),
                expanded = ExpandedContent { scope -> AlarmExpanded(title, full, remaining, scope, {}) },
                chipLabel = short, priorityGroup = "alarm")
        }

        private fun flashlight(): IslandItem {
            val percent = "$torch%"
            return IslandItem("flashlight", IslandPriority.FLASHLIGHT, CompactPlacement.Dynamic,
                listOf(CompactCell("flash.icon") { IslandIcon(R.drawable.rounded_flashlight_on_24, size = 18.dp, tint = islandAccent()) },
                    CompactCell("flash.level") { RollingText(percent) }),
                line = LineContent(icon = { IslandIcon(R.drawable.rounded_flashlight_on_24, tint = islandAccent()) }, start = "", end = percent),
                expanded = ExpandedContent { scope ->
                    Column(Modifier.padding(scope.spec.expandedOutset).padding(top = scope.spec.expandedTopPadding, bottom = scope.spec.expandedBottomPadding)) {
                        scope.CameraRow(start = {}, end = { RollingText(percent) })
                        TorchBeam(torch / 100f, true, islandAccent(), onChange = { level ->
                            if (!closed && (level * 100).toInt() != torch) change { torch = (level * 100).toInt() }
                        }, onLampTap = { end("flashlight"); scope.collapse() }, onInteraction = scope::keepAlive, modifier = Modifier.padding(horizontal = 20.dp))
                    }
                }, chipLabel = percent, chipProgress = torch / 100f, dismissible = true,
                onDismiss = { end("flashlight") }, priorityGroup = "flashlight",
                interactions = if (settings.flashlightTap() in setOf(FlashlightTap.TURN_OFF, FlashlightTap.PRIVILEGED_TURN_OFF))
                    localTap("flashlight") else InteractionOverrides.Default)
        }

        private fun caffeinate(): IslandItem {
            val value = "09:37"
            val title = text(R.string.feat_caffeinate_title)
            val showTime = settings.isIslandCaffeinateShowTimeEnabled()
            return IslandItem("caffeinate", IslandPriority.CAFFEINATE, CompactPlacement.Dynamic,
                listOfNotNull(CompactCell("caffeinate.icon") { IslandIcon(R.drawable.rounded_coffee_24, tint = islandAccent()) },
                    CompactCell("caffeinate.time", edgePadded = true) { RollingText(value) }.takeIf { showTime }),
                line = LineContent(icon = { IslandIcon(R.drawable.rounded_coffee_24, tint = islandAccent()) }, start = title, end = value),
                expanded = ExpandedContent { scope -> CaffeinateExpanded(title, value,
                    context.getString(R.string.caffeinate_remaining, value), .64f, false, scope,
                    onCycle = {}, onStop = { end("caffeinate") }, onOpen = {}) },
                chipLabel = value.takeIf { showTime }, chipProgress = .64f, priorityGroup = "caffeinate")
        }

        private fun travel(): IslandItem {
            val trip = TravelPresentation(text(R.string.playground_sample_travel), .58f, text(R.string.playground_sample_travel_time),
                "2.4 km", R.drawable.round_navigation_24, travelPaused)
            return IslandItem("travel", IslandPriority.TRAVEL, CompactPlacement.Dynamic,
                listOf(CompactCell("travel.icon") { IslandIcon(trip.iconRes, size = 18.dp, tint = islandAccent()) },
                    CompactCell("travel.distance", edgePadded = true) { RollingText(trip.distance) }),
                line = LineContent(icon = { IslandIcon(trip.iconRes, tint = islandAccent()) }, start = trip.name, end = trip.distance),
                expanded = ExpandedContent { scope -> TravelExpanded(trip,
                    onTogglePause = { change { travelPaused = !travelPaused } }, onStop = { end("travel") }, onOpen = {}, scope = scope) },
                chipLabel = trip.distance, chipProgress = trip.progress, priorityGroup = "travel")
        }

        private fun consciousGate(): IslandItem {
            val label = text(R.string.conscious_gate_island_wasting_time)
            val timer = "00:05"
            return IslandItem("conscious_gate", IslandPriority.CONSCIOUS_GATE, CompactPlacement.Dynamic,
                listOf(CompactCell("gate.icon") { IslandBitmap(avatar, 20.dp, circle = true) },
                    CompactCell("gate.timer", edgePadded = true) { RollingText(timer) }),
                line = LineContent(icon = { IslandBitmap(avatar, 24.dp, circle = true) }, start = label, end = timer),
                expanded = ExpandedContent { scope ->
                    Column(Modifier.padding(scope.spec.expandedOutset).padding(top = scope.spec.expandedTopPadding, bottom = scope.spec.expandedBottomPadding)) {
                        scope.CameraRow(title = label, start = { IslandBitmap(avatar, scope.spec.cellSize, circle = true) })
                        RollingText(timer, style = IslandTextStyles.compact.copy(fontSize = 40.sp, fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = scope.spec.expandedPadding + scope.spec.expandedCorner * .35f))
                    }
                }, priorityGroup = "conscious_gate")
        }

        private fun sports(): IslandItem {
            val match = GoogleMatch("playground_match", "2 : 1", "Arsenal · Chelsea", "67′", null, postTime = started)
            val fields = settings.sportsOptions().fields
            val score = match.score.takeIf { ScoreField.SCORE in fields }
            val teams = match.teams.takeIf { ScoreField.TEAMS in fields }
            val status = match.status.takeIf { ScoreField.STATUS in fields }
            val label = score ?: teams ?: status.orEmpty()
            return IslandItem("google_sports", IslandPriority.GOOGLE_SPORTS, CompactPlacement.Dynamic,
                listOf(CompactCell("google_sports.score", edgePadded = true) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        ScoreIcon()
                        if (score != null) RollingText(score)
                        else Text(label, Modifier.widthIn(max = 96.dp), style = IslandTextStyles.compact, maxLines = 1)
                    }
                }), line = LineContent(icon = { ScoreIcon() }, start = teams ?: status ?: label,
                    end = if (teams != null || status != null) score.orEmpty() else ""),
                expanded = ExpandedContent { scope -> ScorePanel(scope, listOf(match), fields, {}) },
                chipLabel = label, priorityGroup = "google_sports")
        }

        private fun starlink(): IslandItem {
            val status = StarlinkStatus(StarlinkState.Connected, 85_000_000f, 12_000_000f, 28f, uptimeS = 17_400L, obstructionFraction = .01f)
            val compact = settings.getBoolean(Keys.KEY_ISLAND_STARLINK_COMPACT, true)
            val fixed = settings.getString(Keys.KEY_ISLAND_STARLINK_SPEED_UNIT, null) == StarlinkSpeedFormat.UNIT_MBPS
            val mode = settings.getString(Keys.KEY_ISLAND_STARLINK_SPEED_MODE, null)
            val speed = if (compact && settings.getBoolean(Keys.KEY_ISLAND_STARLINK_SPEEDS, false))
                StarlinkSpeedFormat.forMode(mode, status.downlinkBps, status.uplinkBps, fixed) else null
            return IslandItem("starlink", IslandPriority.STARLINK, CompactPlacement.Dynamic,
                listOfNotNull(CompactCell("starlink.icon") { IslandIcon(R.drawable.ic_starlink_24, size = 20.dp, tint = islandAccent()) },
                    speed?.let { s -> CompactCell("starlink.speed") { SpeedCell(s, fixed && settings.getBoolean(Keys.KEY_ISLAND_STARLINK_HIDE_UNIT, false),
                        settings.getBoolean(Keys.KEY_ISLAND_STARLINK_HIDE_ARROW, false)) } }),
                line = LineContent(icon = { IslandIcon(R.drawable.ic_starlink_24, tint = islandAccent()) },
                    start = text(R.string.island_show_starlink_title), end = "↓ 85 Mbps · 28 ms"),
                expanded = ExpandedContent { scope -> StarlinkExpanded(status, scope, settings.getBoolean(Keys.KEY_ISLAND_STARLINK_STATUS_COLOR, false)) },
                compactVisible = compact, chip = compact && settings.getBoolean(Keys.KEY_ISLAND_STARLINK_CHIP, false),
                priorityGroup = "starlink")
        }

        private fun time(): IslandItem = IslandItem("time", IslandPriority.TIME, CompactPlacement.Pinned,
            listOf(CompactCell("time", edgePadded = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RollingText(IslandTimeFormat.format(context, settings, started, period = false))
                    if (settings.getBoolean(Keys.KEY_ISLAND_TIME_DAY_SUFFIX, false)) Text(java.util.Calendar.getInstance().apply { timeInMillis = started }.get(java.util.Calendar.DAY_OF_MONTH).toString(), style = IslandTextStyles.compact.copy(fontSize = 8.sp), modifier = Modifier.padding(start = 2.dp))
                }
            }), priorityGroup = "time", chip = settings.getBoolean(Keys.KEY_ISLAND_TIME_CHIP, false))

        private fun battery(): IslandItem {
            val level = if (settings.isIslandBatteryOnlyLowEnabled()) settings.getDuoBatteryLowLevel().coerceIn(1, 25) else 72
            val state = BatteryStatus(level, true, false, false)
            val color = batteryStateColor(settings, state) ?: batteryIdleColor(settings)
            val showLevel = settings.isIslandBatteryPercentageEnabled() &&
                (!settings.isIslandBatteryPercentageConditional() || batteryStateColor(settings, state) != null)
            val iconStyle = settings.getIslandBatteryStyle() == Keys.ISLAND_BATTERY_STYLE_ICON
            val icon: @Composable () -> Unit = {
                if (iconStyle) BatteryGlyph(level, color ?: islandAccent(), showLevel = showLevel, charging = settings.isIslandBatteryStatusIconEnabled())
                else BatteryRing(level, color ?: islandAccent(), showLevel = showLevel, charging = settings.isIslandBatteryStatusIconEnabled())
            }
            return IslandItem("battery", IslandPriority.BATTERY, CompactPlacement.Pinned,
                listOf(CompactCell("battery") { icon() }), line = LineContent(icon, "$level%", text(R.string.playground_sample_charging)),
                outlineAccent = color, inlinePeek = true, priorityGroup = "battery")
        }

        private fun device(): IslandItem {
            val iconStyle = settings.getIslandDevicesBatteryStyle() == Keys.ISLAND_BATTERY_STYLE_ICON
            val color = batteryIdleColor(settings)
            val showLevel = settings.isIslandBatteryPercentageEnabled() && !settings.isIslandBatteryPercentageConditional()
            return IslandItem("devices.battery", IslandPriority.DEVICES, CompactPlacement.Dynamic,
                listOf(CompactCell("devices.battery.level") { DeviceBattery(82, iconStyle, showLevel, color) },
                    CompactCell("devices.battery.icon") { IslandIcon(R.drawable.rounded_headphones_24, size = 18.dp, tint = islandAccent()) }),
                line = LineContent(icon = { IslandIcon(R.drawable.rounded_headphones_24, tint = islandAccent()) },
                    start = "Studio Buds", end = "82%"), outlineAccent = color, inlinePeek = true,
                chipLabel = "82%".takeIf { showLevel }, chipProgress = .82f, priorityGroup = "devices")
        }

        private fun overview(items: List<IslandItem>, snapshot: Snapshot) =
            IslandItem("brief", IslandPriority.DEFAULT, CompactPlacement.Dynamic, emptyList(), compactVisible = false,
                expandedParticles = true, priorityGroup = "brief",
                expanded = ExpandedContent { scope ->
                    PreviewBriefExpanded(scope, BriefPreviewData(
                        settings, started, BatteryStatus(72, false, false, false).takeIf { "battery" in snapshot.enabled },
                        mediaData().takeIf { "media" in snapshot.enabled && "media" !in hidden },
                        events = listOf(event).filter { "calendar" in snapshot.enabled && "calendar" !in hidden },
                        liveItems = items.filter { it.expanded != null && it.key !in setOf("media", "notifications", "call") },
                        alarmTime = alarmTime.takeIf { "alarm" in snapshot.enabled },
                        signal = SignalStatus(3, 3, "Wi-Fi").takeIf { "network" in snapshot.enabled },
                        sound = SoundStatus(R.drawable.rounded_mobile_vibrate_24, null, R.drawable.rounded_mobile_vibrate_24)
                            .takeIf { "sound_mode" in snapshot.enabled },
                    )) { key -> if (!closed) onExpand(key) }
                })

        private fun indicator(key: String, priority: Int, drawable: Int, title: String, value: String, visible: Boolean,
                              group: String = key, shake: IslandShake? = null, interactions: InteractionOverrides = InteractionOverrides.Default) =
            IslandItem(key, priority, CompactPlacement.Dynamic,
                listOf(CompactCell("$key.icon") { IslandIcon(drawable, size = 18.dp, tint = islandAccent()) }),
                line = LineContent(icon = { IslandIcon(drawable, tint = islandAccent()) }, start = title, end = value,
                    condensed = value.isEmpty()), compactVisible = visible, inlinePeek = true, priorityGroup = group, shake = shake, interactions = interactions)

        private fun localTap(source: String): InteractionOverrides {
            val tap = {
                if (closed) false else {
                    end(source)
                    true
                }
            }
            return InteractionOverrides(onTap = tap, onLineTap = tap, directTapOnly = true)
        }

        private fun sampleGlyph(drawable: Int): Bitmap? =
            ContextCompat.getDrawable(context, drawable)?.mutate()?.let { icon ->
                Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).also { bitmap ->
                    icon.setTint(AndroidColor.WHITE)
                    icon.setBounds(4, 4, 60, 60)
                    icon.draw(Canvas(bitmap))
                }
            }

        private fun sampleImage(background: Int, foreground: Int, initials: String): Bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).also { bitmap ->
            Canvas(bitmap).apply {
                drawColor(background)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = foreground
                    textSize = 32f
                    textAlign = Paint.Align.CENTER
                }
                drawText(initials, 48f, 48f - (paint.ascent() + paint.descent()) / 2f, paint)
            }
        }
    }

    private const val TIMER_DURATION = 155_000L
}
