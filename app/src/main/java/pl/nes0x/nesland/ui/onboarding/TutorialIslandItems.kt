package pl.nes0x.nesland.ui.onboarding

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.model.ActiveNotificationAlert
import com.sameerasw.essentials.island.model.*
import com.sameerasw.essentials.island.plugins.brief.BriefPreviewData
import com.sameerasw.essentials.island.plugins.brief.PreviewBriefExpanded
import com.sameerasw.essentials.island.plugins.media.MediaSnapshot
import com.sameerasw.essentials.island.plugins.media.MediaPlayerStyle
import com.sameerasw.essentials.island.ui.components.IslandBitmap
import com.sameerasw.essentials.island.ui.components.EqualizerBars
import com.sameerasw.essentials.domain.model.NavigationNotificationData
import com.sameerasw.essentials.island.plugins.navigation.Maneuver
import com.sameerasw.essentials.island.plugins.navigation.NavigationExpanded
import com.sameerasw.essentials.island.plugins.navigation.NavigationPlugin
import com.sameerasw.essentials.island.plugins.signal.SignalStatus
import com.sameerasw.essentials.island.plugins.soundmode.SoundStatus
import com.sameerasw.essentials.utils.UpcomingCalendarEvent
import com.sameerasw.essentials.island.plugins.media.MediaActions
import com.sameerasw.essentials.island.plugins.media.MediaExpanded
import com.sameerasw.essentials.island.plugins.media.MediaPlugin
import com.sameerasw.essentials.island.plugins.notifications.NotificationExpanded
import com.sameerasw.essentials.island.plugins.notifications.NotificationsPlugin
import com.sameerasw.essentials.island.plugins.network.NetworkPlugin
import com.sameerasw.essentials.island.plugins.timebattery.BatteryStatus
import com.sameerasw.essentials.island.ui.components.BatteryGlyph
import com.sameerasw.essentials.island.ui.components.BatteryRing
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.island.ui.components.RollingText
import com.sameerasw.essentials.island.ui.components.islandAccent
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.rememberTemperatureFormatter
import pl.nes0x.nesland.integration.host.CardItemMapper
import pl.nes0x.nesland.integration.host.IslandEntryActionHandler
import pl.nes0x.nesland.ui.playground.playgroundExtraItems

internal const val TUTORIAL_OVERVIEW_KEY = "brief"

/** Sample content uses runtime cells and expanded templates, never a service or provider. */
@Composable
internal fun tutorialIslandItems(
    example: TutorialIslandExample,
    settings: SettingsRepository,
    revision: Int,
    onExpand: (String) -> Unit = {},
): List<IslandItem> {
    val context = LocalContext.current
    val media = remember(example::class, context) {
        if (example is TutorialIslandExample.Elements || example is TutorialIslandExample.Preset) TutorialMediaSample(context)
        else null
    }
    val track = media?.title
    val creatorTemperature = if (example is TutorialIslandExample.Creator)
        rememberTemperatureFormatter().format(example.temperature.toDouble(), decimalPlaces = 0) else null
    return remember(example, settings, revision, context, onExpand, track, creatorTemperature) {
        when (example) {
            is TutorialIslandExample.Elements -> tutorialElementItems(
                example, settings, requireNotNull(media), onExpand = onExpand,
            )
            is TutorialIslandExample.Preset -> buildList {
                val navigation = if (example.navigation) tutorialNavigation(
                    context.getString(R.string.preset_sample_navigation),
                    context.getString(R.string.preset_sample_distance),
                ) else null
                val events = if (example.calendar) listOf(UpcomingCalendarEvent(
                    title = context.getString(R.string.preset_sample_calendar),
                    startTimeMillis = tutorialSampleNow() + 2 * 60 * 60 * 1000L,
                    endTimeMillis = tutorialSampleNow() + 3 * 60 * 60 * 1000L,
                    location = null,
                )) else emptyList()
                addAll(tutorialElementItems(example.elements, settings, requireNotNull(media), batteryOnlyLow = if (example.playground) settings.isIslandBatteryOnlyLowEnabled() else false,
                    onExpand = onExpand, events = events, liveItems = listOfNotNull(navigation),
                    preset = example))
                navigation?.let(::add)
                if (example.notifications) add(tutorialNotification(
                    context.getString(R.string.tutorial_sample_notification_title),
                    context.getString(R.string.tutorial_sample_notification_text),
                    context.getString(R.string.tutorial_sample_notification_second),
                    if (example.playground) settings.isIslandNotifSkipSilentEnabled() else true, settings,
                ))
                if (example.playground) addAll(playgroundExtraItems(context, example.extraSamples, settings))
                if (example.network) add(IslandItem(
                    key = NetworkPlugin.VPN_KEY,
                    priority = IslandPriority.NETWORK,
                    inlinePeek = true,
                    placement = CompactPlacement.Dynamic,
                    priorityGroup = "network",
                    compact = listOf(CompactCell("network.vpn.icon") {
                        IslandIcon(R.drawable.rounded_vpn_key_24, size = 18.dp, tint = islandAccent())
                    }),
                ))
            }.let { items ->
                if (!example.playground) items else items.map { item ->
                    val id = when (item.priorityGroup) { "progress" -> "live_updates"; else -> item.priorityGroup }
                    val override = id?.let(settings::getIslandChipOverride)
                    if (override == null) item else item.withChip(override)
                }
            }
            is TutorialIslandExample.Notifications -> {
                if (!example.enabled) emptyList()
                else listOf(tutorialNotification(
                    context.getString(R.string.tutorial_sample_notification_title),
                    context.getString(R.string.tutorial_sample_notification_text),
                    context.getString(R.string.tutorial_sample_notification_second),
                    example.skipSilent,
                    settings,
                ))
            }
            is TutorialIslandExample.Creator -> listOfNotNull(
                CardItemMapper.item(
                    tutorialCreatorFields(
                        example,
                        requireNotNull(creatorTemperature),
                        context.getString(R.string.tutorial_sample_temperature_title),
                    ),
                    IslandEntryActionHandler { _, _, _, _, _, _ -> },
                    allowOpen = false,
                ),
            )
        }
    }
}

private fun tutorialElementItems(
    example: TutorialIslandExample.Elements,
    settings: SettingsRepository,
    media: TutorialMediaSample,
    batteryOnlyLow: Boolean = settings.isIslandBatteryOnlyLowEnabled(),
    onExpand: (String) -> Unit = {},
    events: List<UpcomingCalendarEvent> = emptyList(),
    liveItems: List<IslandItem> = emptyList(),
    preset: TutorialIslandExample.Preset? = null,
): List<IslandItem> = buildList {
    val iconStyle = settings.getIslandBatteryStyle() == SettingsRepository.ISLAND_BATTERY_STYLE_ICON
    val showLevel = settings.isIslandBatteryPercentageEnabled() && !settings.isIslandBatteryPercentageConditional()
    if (example.time) add(IslandItem(
        key = "time", priority = IslandPriority.TIME, placement = CompactPlacement.Pinned,
        compact = listOf(CompactCell("time", edgePadded = true) { RollingText(stringResource(R.string.tutorial_sample_time)) }),
        priorityGroup = "time", chip = settings.getBoolean(SettingsRepository.KEY_ISLAND_TIME_CHIP, false),
    ))
    if (example.battery && !batteryOnlyLow) add(IslandItem(
        key = "battery", priority = IslandPriority.BATTERY, placement = CompactPlacement.Pinned,
        priorityGroup = "battery",
        compact = listOf(CompactCell("battery") {
            if (iconStyle) BatteryGlyph(72, islandAccent(), showLevel = showLevel)
            else BatteryRing(72, islandAccent(), showLevel = showLevel)
        }),
    ))
    if (example.media) add(tutorialMedia(media, settings))
    if (example.overview) add(tutorialOverview(example, settings, media, events, liveItems, onExpand, preset))
}

/** This demo draft uses the normal native item fields and never persists them. */
internal fun tutorialCreatorFields(
    example: TutorialIslandExample.Creator,
    displayValue: String,
    title: String,
): Map<String, String> = mapOf(
    "key" to "tutorial_temperature",
    "text" to displayValue,
    "line_visible" to example.showLine.toString(),
    "line_start" to title,
    "line_end" to displayValue,
    "expanded" to "true",
    "exp_title" to title,
    "exp_body" to displayValue,
)

private fun tutorialSampleNow(): Long = java.util.Calendar.getInstance().apply {
    set(java.util.Calendar.HOUR_OF_DAY, 12)
    set(java.util.Calendar.MINUTE, 0)
    set(java.util.Calendar.SECOND, 0)
    set(java.util.Calendar.MILLISECOND, 0)
}.timeInMillis

private fun tutorialOverview(
    example: TutorialIslandExample.Elements,
    settings: SettingsRepository,
    media: TutorialMediaSample,
    events: List<UpcomingCalendarEvent>,
    liveItems: List<IslandItem>,
    onExpand: (String) -> Unit,
    preset: TutorialIslandExample.Preset?,
) = IslandItem(
    key = TUTORIAL_OVERVIEW_KEY,
    priority = IslandPriority.DEFAULT,
    placement = CompactPlacement.Dynamic,
    compact = emptyList(),
    compactVisible = false,
    expandedParticles = true,
    expanded = ExpandedContent { scope ->
        PreviewBriefExpanded(
            scope,
            BriefPreviewData(
                settings = settings,
                now = tutorialSampleNow(),
                battery = BatteryStatus(72, false, false, false).takeIf { example.battery },
                media = media.snapshot().takeIf { example.media },
                events = events,
                liveItems = liveItems,
                alarmTime = (tutorialSampleNow() + 19 * 60 * 60 * 1000L).takeIf { preset?.alarm == true },
                signal = SignalStatus(3, 3, "Wi-Fi").takeIf { preset?.signal == true },
                sound = SoundStatus(R.drawable.rounded_volume_up_24, null, R.drawable.rounded_volume_up_24)
                    .takeIf { preset?.sound == true },
            ),
            onExpand,
        )
    },
)

private class TutorialMediaSample(context: Context) {
    private val titles = listOf(context.getString(R.string.tutorial_sample_track), context.getString(R.string.preset_sample_track_next))
    private var index by mutableIntStateOf(0)
    private var playing by mutableStateOf(false)
    private val artwork = BitmapFactory.decodeResource(context.resources, R.drawable.ic_nesland_logo,
        BitmapFactory.Options().apply { inSampleSize = 4 })
    val title get() = titles[index]
    val artist = context.getString(R.string.preset_sample_artist)

    fun snapshot() = MediaSnapshot(title, artist, artwork, null, playing, false,
        MediaActions({ playing = !playing }, { index = (index + 1) % titles.size },
            { index = (index + titles.size - 1) % titles.size }, null, progress = { .35f }))
}

private fun tutorialNavigation(instruction: String, distance: String): IslandItem {
    val data = NavigationNotificationData("tutorial_navigation", "tutorial", instruction, distance, null,
        null, null, null, 0)
    return IslandItem(
        key = NavigationPlugin.ITEM_KEY,
        priority = IslandPriority.NAVIGATION,
        placement = CompactPlacement.Dynamic,
        priorityGroup = "navigation",
        chipLabel = distance,
        compact = listOf(CompactCell("navigation.distance", edgePadded = true) { RollingText(distance) },
            CompactCell("navigation.maneuver") { Maneuver(data, 18) }),
        line = LineContent(icon = { Maneuver(data, 20) }, start = instruction, end = distance),
        expanded = ExpandedContent { scope ->
            NavigationExpanded(data, scope.accent, onOpen = {}, onExit = null, scope = scope)
        },
    )
}

private fun tutorialMedia(media: TutorialMediaSample, settings: SettingsRepository) = IslandItem(
    key = MediaPlugin.ITEM_KEY,
    priority = IslandPriority.MEDIA,
    placement = CompactPlacement.Dynamic,
    priorityGroup = "media",
    compact = listOf(
        CompactCell("media.art") { IslandBitmap(media.snapshot().artwork, 22.dp, circle = true, fallbackRes = R.drawable.rounded_music_note_24) },
        CompactCell("media.eq") { EqualizerBars(media.snapshot().playing, islandAccent()) },
    ),
    line = LineContent(
        icon = { IslandBitmap(media.snapshot().artwork, 24.dp, circle = true, fallbackRes = R.drawable.rounded_music_note_24) },
        start = media.artist, end = media.title,
        endSlot = { EqualizerBars(media.snapshot().playing, islandAccent()) },
    ),
    expanded = ExpandedContent { scope ->
        val snapshot = media.snapshot()
        MediaExpanded(snapshot.title, snapshot.artist, snapshot.artwork, scope.accent,
            snapshot.playing, snapshot.liked, snapshot.actions, scope,
            canSkipBack = true, canSkipForward = true,
            style = MediaPlayerStyle.from(settings.getIslandMediaPlayerStyle()))
    },
)

private fun tutorialNotification(title: String, message: String, reminder: String, skipSilent: Boolean, settings: SettingsRepository): IslandItem {
    val samples = listOf(
        ActiveNotificationAlert("tutorial_message", "tutorial", title, message, null, null, appName = title),
        ActiveNotificationAlert("tutorial_reminder", "tutorial", reminder, reminder, null, null, appName = reminder, isSilent = true),
    ).filterNot { skipSilent && it.isSilent }
    val alert = samples.first()
    return IslandItem(
        key = NotificationsPlugin.ITEM_KEY,
        priority = IslandPriority.NOTIFICATION,
        placement = CompactPlacement.Dynamic,
        priorityGroup = "notifications",
        compact = listOf(CompactCell("notifications") {
            IslandIcon(R.drawable.rounded_notifications_unread_24, size = 22.dp)
        }),
        line = LineContent(icon = { IslandIcon(R.drawable.rounded_notifications_unread_24, size = 18.dp) }, start = alert.title, end = alert.text),
        expanded = ExpandedContent { scope ->
            var selected by remember(samples) { mutableIntStateOf(0) }
            val shown = samples[selected]
            NotificationExpanded(
                shown, shown.title, shown.text, conversation = false,
                showGlow = settings.isIslandShowGlowEnabled(), showTime = settings.isIslandNotifShowTimeEnabled(),
                onAction = {}, onReply = { _, _ -> }, scope = scope,
                groupSize = samples.size,
                onBrowseGroup = { selected = (selected + 1) % samples.size },
            )
        },
    )
}
