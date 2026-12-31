package pl.nes0x.nesland.playground

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import com.sameerasw.essentials.island.model.*
import com.sameerasw.essentials.island.model.islandSourceGroup
import com.sameerasw.essentials.island.plugins.media.MediaActions
import com.sameerasw.essentials.island.plugins.media.MediaExpanded
import com.sameerasw.essentials.island.plugins.media.MediaPlayerStyle
import com.sameerasw.essentials.island.plugins.progress.ProgressExpanded
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.island.ui.components.BatteryGlyph
import com.sameerasw.essentials.island.ui.components.BatteryRing
import com.sameerasw.essentials.island.ui.components.RollingText
import com.sameerasw.essentials.island.ui.components.islandAccent
import com.sameerasw.essentials.island.ui.IslandTextStyles
import pl.nes0x.nesland.R

/** Synthetic data rendered by the ordinary live Island. No notification or device action is sent. */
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

    /** Only item-related values matter here; layout and motion changes use the shared renderer. */
    data class Snapshot(
        val enabled: Set<String>,
        val chips: Map<String, Boolean>,
        val bubbles: Set<String>,
        val batteryIcon: Boolean,
        val batteryPercent: Boolean,
        val mediaStyle: String,
    )
    fun snapshot(settings: SettingsRepository): Snapshot {
        val enabled = sourceFlags.filterValues { it(settings) }.keys
        return Snapshot(
            enabled,
            enabled.associateWith { id -> settings.getIslandChipOverride(id)
                ?: (id in IslandChips.items) },
            enabled.map(::islandSourceGroup).filter(settings::isIslandShowInBubble).toSet(),
            settings.getIslandBatteryStyle() == SettingsRepository.ISLAND_BATTERY_STYLE_ICON,
            settings.isIslandBatteryPercentageEnabled(),
            settings.getIslandMediaPlayerStyle(),
        )
    }

    fun create(context: Context, snapshot: Snapshot): List<IslandItem> =
        snapshot.enabled.mapNotNull { source ->
            val label = islandSourceLabels[source] ?: return@mapNotNull null
            val title = context.getString(label.title)
            val value = when (source) {
                "time" -> "12:45"
                "battery" -> "72%"
                "timer" -> "02:35"
                "alarm" -> "07:30"
                "media" -> context.getString(R.string.tutorial_sample_track)
                "notifications" -> context.getString(R.string.island_preview_sample_text)
                "calls" -> context.getString(R.string.playground_demo_caller)
                "live_updates" -> "67%"
                "google_sports" -> "2 : 1"
                "calendar" -> "14:00"
                "devices" -> "82%"
                "hotspot" -> "2"
                "starlink" -> "85 Mb/s"
                "travel" -> "2.4 km"
                "caffeinate" -> "10:00"
                "conscious_gate" -> "00:05"
                "navigation" -> "300 m"
                else -> context.getString(R.string.playground_demo_active)
            }
            val key = "playground:$source"
            val group = islandSourceGroup(source)
            val priority = IslandPriorityEntries.all.firstOrNull { it.id == source }?.defaultPriority
                ?: if (source == "calls") IslandPriority.CALL else IslandPriority.DEFAULT
            val pin = source == "time" || source == "battery"
            val icon: @Composable () -> Unit = {
                if (source == "battery") {
                    if (snapshot.batteryIcon) BatteryGlyph(72, islandAccent(), showLevel = snapshot.batteryPercent)
                    else BatteryRing(72, islandAccent(), showLevel = snapshot.batteryPercent)
                } else IslandIcon(label.icon, size = 18.dp, tint = islandAccent())
            }
            val textCell = source in setOf("time", "timer", "alarm", "live_updates", "google_sports", "navigation", "calendar", "devices")
            val compact = if (source == "time") listOf(CompactCell("$key:time", edgePadded = true) { RollingText(value) })
                else buildList {
                    add(CompactCell("$key:icon") { icon() })
                    if (textCell) add(CompactCell("$key:value", edgePadded = true) { RollingText(value) })
                }
            IslandItem(
                key = key, priority = priority,
                placement = if (pin) CompactPlacement.Pinned else CompactPlacement.Dynamic,
                priorityGroup = group,
                compact = compact,
                line = LineContent(icon = icon, start = title, end = value),
                expanded = ExpandedContent { scope ->
                    when (source) {
                        "media" -> {
                            var playing by remember { mutableStateOf(false) }
                            MediaExpanded(value, context.getString(R.string.preset_sample_artist), null, scope.accent,
                                playing, false, MediaActions({ playing = !playing }, {}, {}, null, progress = { .35f }),
                                scope, canSkipBack = true, canSkipForward = true,
                                style = MediaPlayerStyle.from(snapshot.mediaStyle))
                        }
                        "live_updates" -> ProgressExpanded(null, title = title, text = value, progress = .67f,
                            indeterminate = false, accent = scope.accent, actions = emptyList(),
                            onAction = {}, onOpen = {}, scope = scope)
                        else -> Column(Modifier.fillMaxWidth().padding(scope.spec.expandedOutset)
                            .padding(horizontal = scope.spec.expandedPadding)
                            .padding(top = scope.spec.expandedTopPadding + scope.spec.compactHeight, bottom = scope.spec.expandedBottomPadding),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(title, style = IslandTextStyles.title, color = Color.White)
                            Text(value, style = IslandTextStyles.body, color = Color.White)
                        }
                    }
                },
                dismissible = true,
                chip = snapshot.chips[source] == true,
                chipLabel = value.takeIf { textCell },
                chipProgress = .67f.takeIf { source == "live_updates" },
                inlinePeek = true,
            )
        }
}
