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
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.data.repository.SettingsRepository.Companion as Keys
import com.sameerasw.essentials.domain.model.ActiveNotificationAlert
import com.sameerasw.essentials.domain.model.GoogleMatch
import com.sameerasw.essentials.domain.model.FlashlightTap
import com.sameerasw.essentials.domain.model.NfcTap
import com.sameerasw.essentials.domain.model.NavigationNotificationData
import com.sameerasw.essentials.domain.model.NotificationActionItem
import com.sameerasw.essentials.island.IslandTimeFormat
import com.sameerasw.essentials.island.islandLocale
import com.sameerasw.essentials.island.model.*
import com.sameerasw.essentials.island.model.islandSourceGroup
import com.sameerasw.essentials.island.plugins.alarm.ResolvedClockAlarm
import com.sameerasw.essentials.island.plugins.alarm.alarmIslandItem
import com.sameerasw.essentials.island.plugins.alarm.alarmPresentation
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
import com.sameerasw.essentials.island.plugins.consciousgate.consciousGateItem
import com.sameerasw.essentials.island.plugins.flashlight.flashlightIslandItem
import com.sameerasw.essentials.island.plugins.indicators.SystemIndicatorSpec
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
import com.sameerasw.essentials.island.plugins.network.wifiIslandItem
import com.sameerasw.essentials.island.plugins.network.vpnIslandItem
import com.sameerasw.essentials.island.plugins.signal.SignalStatus
import com.sameerasw.essentials.island.plugins.signal.signalIslandItem
import com.sameerasw.essentials.ui.core.pickers.NetworkType
import com.sameerasw.essentials.island.plugins.soundmode.SoundStatus
import com.sameerasw.essentials.island.plugins.sports.sportsIslandItem
import com.sameerasw.essentials.island.plugins.starlink.*
import com.sameerasw.essentials.island.model.BatteryDisplayMode
import com.sameerasw.essentials.island.model.BatteryAlert
import com.sameerasw.essentials.island.plugins.timebattery.BatteryStatus
import com.sameerasw.essentials.island.plugins.timebattery.batteryStateColor
import com.sameerasw.essentials.island.plugins.timebattery.batteryIdleColor
import com.sameerasw.essentials.island.plugins.timer.formatTimer
import com.sameerasw.essentials.island.plugins.timer.nextCounterTickMs
import com.sameerasw.essentials.utils.chronometer.timerSeconds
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
        val signal: SignalStatus?,
        val options: List<Any?>,
    )

    private fun sampleSignal(settings: SettingsRepository): SignalStatus? {
        val bars = if (settings.isIslandSignalLowOnlyEnabled()) 1 else 3
        if (settings.isIslandSignalWifiEnabled()) return SignalStatus(bars, 0, null)
        if (!settings.isIslandShowSignalEnabled()) return null
        val label = when (settings.getIslandSignalNetworkTypes().firstOrNull()) {
            NetworkType.NETWORK_5G -> "5G"
            NetworkType.NETWORK_4G -> "4G"
            NetworkType.NETWORK_3G -> "3G"
            NetworkType.NETWORK_OTHER -> "E"
            null -> return null
        }
        return SignalStatus(null, bars, label.takeIf { settings.isIslandSignalShowModeEnabled() })
    }

    fun snapshot(settings: SettingsRepository): Snapshot {
        val enabled = sourceFlags.filterValues { it(settings) }.keys
        return Snapshot(
            enabled,
            enabled.associateWith { id -> settings.getIslandChipOverride(id)
                ?: (islandSourceGroup(id) in IslandChips.items) },
            enabled.map(::islandSourceGroup).filter(settings::isIslandShowInBubble).toSet(),
            if ("network" in enabled) sampleSignal(settings) else null,
            booleanOptions.map { settings.getBoolean(it, it == Keys.KEY_ISLAND_STARLINK_COMPACT) } +
                stringOptions.map { settings.getString(it, null) } +
                listOf(
                    settings.getIslandBatteryStyle(), settings.getIslandDevicesBatteryStyle(),
                    settings.isIslandSecondaryBubbleEnabled(), settings.getDuoBatteryLowLevel(),
                    settings.isIslandBatteryPercentageEnabled(), settings.isIslandBatteryPercentageConditional(),
                    settings.isIslandBatteryStatusIconEnabled(), settings.getIslandBatteryDisplayMode(),
                    settings.getIslandBatteryDisplayMode(devices = true), settings.getIslandBatteryAlertMode(),
                    settings.getIslandBatteryVisibilityLevel(), settings.getIslandBatteryVisibilityLevel(devices = true),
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
        val settings: SettingsRepository,
        private val onChange: () -> Unit,
        private val onExpand: (String) -> Unit = {},
        private val allowedInBrief: (IslandItem) -> Boolean = { true },
        private val clock: () -> Long = System::currentTimeMillis,
    ) {
        private val token = IslandPlayground.sessionId
        private var disposed = false
        private val closed get() = disposed || token == null || token != IslandPlayground.sessionId
        private val hidden = mutableSetOf<String>()
        private val started = clock()
        private var callStarted: Long? = null
        private var gateEnd = started + 5_000L
        private var timerEnd = started + TIMER_DURATION
        private var frozenTimer: Long? = null
        private var timerRunning = true
        private var mediaIndex = 0
        private var playing = true
        private var liked = false
        private var mediaProgress = .35f
        private var travelPaused = false
        private var torch = 70
        private val avatar by lazy { sampleImage(AndroidColor.rgb(69, 105, 137), AndroidColor.rgb(199, 222, 243), "AK") }
        private val downloadIcon by lazy { sampleGlyph(R.drawable.rounded_downloading_24) }
        private val downloadGlyph by lazy { downloadIcon?.asImageBitmap() }
        private val artwork by lazy { listOf(sampleImage(0xff143d47.toInt(), 0xfff1ad69.toInt(), "A"), sampleImage(0xff53476c.toInt(), 0xffc7b9f1.toInt(), "B")) }
        private var cachedSnapshot: Snapshot? = null
        private var networkItems = emptyList<IslandItem>()
        private val cached = mutableMapOf<String, Pair<Long, IslandItem?>>()
        private var cachedBrief: Pair<List<IslandItem>, IslandItem>? = null

        fun close() {
            disposed = true
            networkItems = emptyList()
            cached.clear()
            cachedBrief = null
        }

        fun restart(source: String) {
            if (closed) return
            hidden.remove(source)
            if (source == "calls") callStarted = null
            if (source == "conscious_gate") gateEnd = clock() + 5_000L
            if (source == "timer") {
                timerEnd = clock() + TIMER_DURATION
                frozenTimer = null
                timerRunning = true
            }
            if (source == "flashlight") torch = 70
            if (source == "media") playing = true
            cached.remove(source)
        }

        fun nextTickDelay(snapshot: Snapshot): Long? {
            if (closed) return null
            val now = clock()
            val timer = if ("timer" in snapshot.enabled && "timer" !in hidden && timerRunning && now < timerEnd)
                nextCounterTickMs(timerEnd - now, countDown = true) else null
            val call = if ("calls" in snapshot.enabled && "calls" !in hidden)
                callStarted?.let { nextCounterTickMs(now - it, countDown = false) } else null
            val gate = if ("conscious_gate" in snapshot.enabled && "conscious_gate" !in hidden && now < gateEnd)
                nextCounterTickMs(gateEnd - now, countDown = true) else null
            return listOfNotNull(timer, call, gate).minOrNull()
        }

        internal fun toggleTimer() = change("timer") {
            val now = clock()
            if (timerRunning && now < timerEnd) {
                frozenTimer = timerEnd - now
                timerRunning = false
            } else {
                timerEnd = now + (frozenTimer ?: TIMER_DURATION)
                frozenTimer = null
                timerRunning = true
            }
        }

        private fun change(source: String, block: () -> Unit) {
            if (closed) return
            block()
            cached.remove(source)
            onChange()
        }
        private fun end(source: String) = change(source) { hidden.add(source) }
        internal fun answerCall() = change("calls") { callStarted = clock() }
        internal fun endCall() = end("calls")

        fun items(snapshot: Snapshot): List<IslandItem> {
            if (closed) return emptyList()
            if (cachedSnapshot != snapshot) {
                cached.clear()
                cachedBrief = null
                cachedSnapshot = snapshot
                networkItems = if ("network" !in snapshot.enabled) emptyList() else buildList {
                    if (settings.isIslandNetworkActivityEnabled()) add(wifiIslandItem(context, true, "Home Wi-Fi"))
                    if (settings.isIslandNetworkVpnEnabled()) add(vpnIslandItem(context, null))
                    snapshot.signal?.let { add(signalIslandItem(it)) }
                }.map { if (snapshot.chips["network"] == true) it.withChip(true) else it }
            }
            val now = clock()
            val active = snapshot.enabled - hidden
            val result = active.mapNotNullTo(ArrayList<IslandItem>(active.size)) { source ->
                if (source == "brief" || source == "network") return@mapNotNullTo null
                // Keep static templates and callbacks stable while a synthetic clock is ticking.
                val stamp = when (source) {
                    "timer" -> if (timerRunning) timerSeconds(timerEnd - now, countDown = true) else -1L
                    "conscious_gate" -> timerSeconds(gateEnd - now, countDown = true)
                    "calls" -> callStarted?.let { (now - it) / 1000 } ?: -1L
                    else -> 0L
                }
                val existing = cached[source]
                if (existing != null && existing.first == stamp) existing.second
                else sample(source, snapshot, now)?.let { item ->
                    val choice = if (source == "time" || source == "starlink") item.chip else snapshot.chips[source] == true
                    if (item.chip == choice) item else item.withChip(choice)
                }.also { cached[source] = stamp to it }
            }
            if (networkItems.isNotEmpty()) result.addAll(networkItems)
            if ("brief" !in active) return result
            val brief = cachedBrief?.takeIf { it.first == result }?.second
                ?: overview(result, snapshot.signal).also { cachedBrief = result to it }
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
            "conscious_gate" -> if (now < gateEnd) consciousGateItem(
                avatar, text(R.string.conscious_gate_island_wasting_time), timerSeconds(gateEnd - now, countDown = true),
            ) else null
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
            "nfc" -> SystemIndicatorSpec.NFC.item(context,
                if (settings.nfcTap() == NfcTap.DISABLE) localTap("nfc") else InteractionOverrides.Default)
            "other_profile" -> SystemIndicatorSpec.OTHER_PROFILE.item(context)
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
                    toggleTimer()
                    true
                },
                ChronometerAction(text(R.string.action_reset), null) {
                    change("timer") { timerEnd = clock() + TIMER_DURATION; frozenTimer = null; timerRunning = true }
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
                    playPause = { change("media") { playing = !playing } },
                    next = { change("media") { mediaIndex = 1 - mediaIndex; mediaProgress = 0f } },
                    previous = { change("media") { mediaIndex = 1 - mediaIndex; mediaProgress = 0f } },
                    like = ({ change("media") { liked = !liked } }).takeIf { settings.isIslandMediaShowLikeEnabled() },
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
        private fun alarm() = alarmIslandItem(
            alarmPresentation(context, settings, ResolvedClockAlarm(alarmTime, null), started),
        )

        private fun flashlight(): IslandItem {
            val interactions = when (settings.flashlightTap()) {
                FlashlightTap.TURN_OFF, FlashlightTap.PRIVILEGED_TURN_OFF -> localTap("flashlight")
                else -> InteractionOverrides.Default
            }
            return flashlightIslandItem(torch, true, interactions, onLevel = { level ->
                val next = (level * 100).toInt()
                if (torch != next) change("flashlight") { torch = next }
            }, turnOff = { end("flashlight") })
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
                    onTogglePause = { change("travel") { travelPaused = !travelPaused } }, onStop = { end("travel") }, onOpen = {}, scope = scope) },
                chipLabel = trip.distance, chipProgress = trip.progress, priorityGroup = "travel")
        }

        private fun sports(): IslandItem? {
            val match = GoogleMatch("playground_match", "2-1", "Arsenal · Chelsea", "67′", null, postTime = started)
            val options = settings.sportsOptions()
            if (!options.visible(match, started)) return null
            return sportsIslandItem(listOf(match), options)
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

        private fun battery(): IslandItem? {
            val mode = settings.getIslandBatteryDisplayMode()
            val alerts = settings.getIslandBatteryAlertMode()
            val alert = if (mode == BatteryDisplayMode.AlertsOnly) {
                BatteryAlert.entries.firstOrNull(alerts::includes) ?: return null
            } else null
            val low = mode == BatteryDisplayMode.Low || alert == BatteryAlert.Low || alert == BatteryAlert.Critical
            val charging = mode == BatteryDisplayMode.Charging || mode == BatteryDisplayMode.ChargingOrLow ||
                mode == BatteryDisplayMode.Always || alert == BatteryAlert.Charging
            val saving = mode == BatteryDisplayMode.PowerSaving || alert == BatteryAlert.Saver
            val level = if (low) settings.getIslandBatteryVisibilityLevel().coerceIn(1, 25) else 72
            val state = BatteryStatus(level, charging, false, saving)
            val stateColor = batteryStateColor(settings, state)
            val color = stateColor ?: batteryIdleColor(settings)
            val showLevel = settings.isIslandBatteryPercentageEnabled() &&
                (!settings.isIslandBatteryPercentageConditional() || stateColor != null)
            val iconStyle = settings.getIslandBatteryStyle() == Keys.ISLAND_BATTERY_STYLE_ICON
            val statusIcon = settings.isIslandBatteryStatusIconEnabled()
            val icon: @Composable () -> Unit = {
                if (iconStyle) BatteryGlyph(level, color ?: islandAccent(), showLevel = showLevel,
                    charging = charging && statusIcon, powerSave = saving && statusIcon)
                else BatteryRing(level, color ?: islandAccent(), showLevel = showLevel,
                    charging = charging && statusIcon, powerSave = saving && statusIcon)
            }
            val label = when {
                charging -> R.string.island_battery_charging
                low -> R.string.island_battery_state_low
                saving -> R.string.island_battery_state_saver
                else -> null
            }
            return IslandItem("battery", IslandPriority.BATTERY, CompactPlacement.Pinned,
                listOf(CompactCell("battery") { icon() }),
                line = label?.let { LineContent(icon, "$level%", text(it)) },
                outlineAccent = color, inlinePeek = true, priorityGroup = "battery")
        }

        private fun device(): IslandItem {
            val mode = settings.getIslandBatteryDisplayMode(devices = true)
            val level = if (mode == BatteryDisplayMode.Low) settings.getIslandBatteryVisibilityLevel(devices = true).coerceIn(1, 25) else 82
            val iconStyle = settings.getIslandDevicesBatteryStyle() == Keys.ISLAND_BATTERY_STYLE_ICON
            val color = batteryIdleColor(settings)
            val showLevel = settings.isIslandBatteryPercentageEnabled() && !settings.isIslandBatteryPercentageConditional()
            val alertsOnly = mode == BatteryDisplayMode.AlertsOnly
            return IslandItem("devices.battery", IslandPriority.DEVICES, CompactPlacement.Dynamic,
                listOf(CompactCell("devices.battery.level") { DeviceBattery(level, iconStyle, showLevel, color) },
                    CompactCell("devices.battery.icon") { IslandIcon(R.drawable.rounded_headphones_24, size = 18.dp, tint = islandAccent()) }),
                line = LineContent(icon = { IslandIcon(R.drawable.rounded_headphones_24, tint = islandAccent()) },
                    start = "Studio Buds", end = if (alertsOnly) text(R.string.island_devices_connected) else "$level%"),
                compactVisible = !alertsOnly, outlineAccent = color, inlinePeek = true,
                chipLabel = "$level%".takeIf { showLevel }, chipProgress = level / 100f, priorityGroup = "devices")
        }

        private fun overview(items: List<IslandItem>, signal: SignalStatus?) =
            IslandItem("brief", IslandPriority.DEFAULT, CompactPlacement.Dynamic, emptyList(), compactVisible = false,
                expandedParticles = true, priorityGroup = "brief",
                expanded = ExpandedContent { scope ->
                    val visible = items.filter(allowedInBrief)
                    val sources = visible.mapTo(hashSetOf()) { it.priorityGroup ?: it.key }
                    PreviewBriefExpanded(scope, BriefPreviewData(
                        settings, started, BatteryStatus(72, false, false, false).takeIf { "battery" in sources },
                        if ("media" in sources && "media" !in hidden) mediaData() else null,
                        events = listOf(event).filter { "calendar" in sources && "calendar" !in hidden },
                        liveItems = visible.filter { it.expanded != null && it.key !in setOf("media", "notifications", "call") },
                        alarmTime = alarmTime.takeIf { "alarm" in sources },
                        signal = when {
                            "signal" in sources -> signal
                            "network" in sources -> SignalStatus(3, 0, null)
                            else -> null
                        },
                        sound = SoundStatus(R.drawable.rounded_mobile_vibrate_24, null, R.drawable.rounded_mobile_vibrate_24)
                            .takeIf { "sound_mode" in sources },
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
