package pl.nes0x.nesland.ui.playground

import android.content.Context
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import com.sameerasw.essentials.island.model.*
import com.sameerasw.essentials.island.plugins.call.CallExpanded
import com.sameerasw.essentials.island.plugins.call.CallButtonSpec
import com.sameerasw.essentials.island.plugins.call.CallButtonStyle
import com.sameerasw.essentials.island.plugins.progress.ProgressExpanded
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.island.ui.components.RollingText
import com.sameerasw.essentials.island.ui.components.islandAccent
import pl.nes0x.nesland.R
import androidx.compose.ui.unit.dp

internal val playgroundBaseSamples = setOf("time", "battery", "media", "notifications", "navigation", "network", "brief")

internal fun playgroundExtraItems(context: Context, selected: Set<String>, settings: SettingsRepository): List<IslandItem> =
    selected.filterNot { it in playgroundBaseSamples }.mapNotNull { source ->
        val label = islandSourceLabels[source] ?: return@mapNotNull null
        val title = context.getString(label.title)
        val value = when (source) {
            "calls" -> context.getString(R.string.playground_call_sample)
            "timer" -> "02:35"
            "alarm" -> "07:30"
            "live_updates" -> "67%"
            "google_sports" -> "2 : 1"
            "calendar" -> "14:00"
            "devices" -> "82%"
            "hotspot" -> "2"
            "starlink" -> "85 Mb/s"
            "travel" -> "2,4 km"
            "caffeinate" -> "10:00"
            "conscious_gate" -> "00:05"
            else -> context.getString(R.string.playground_sample_active)
        }
        val priority = IslandPriorityEntries.all.firstOrNull { it.id == source }?.defaultPriority
            ?: if (source == "calls") IslandPriority.CALL else IslandPriority.DEFAULT
        val renderExpanded = when (source) {
            "live_updates" -> ExpandedContent { scope ->
                ProgressExpanded(null, title = title, text = context.getString(R.string.playground_progress_sample),
                    progress = .67f, indeterminate = false, accent = scope.accent, actions = emptyList(),
                    onAction = {}, onOpen = {}, scope = scope)
            }
            "calls" -> ExpandedContent { scope ->
                CallExpanded(context.getString(R.string.playground_call_sample), null, null, true,
                    title, listOf(
                        CallButtonSpec("sample_answer", R.drawable.rounded_call_24,
                            context.getString(R.string.playground_sample_answer), CallButtonStyle.Answer,
                            onClick = { scope.collapse(); null }),
                        CallButtonSpec("sample_end", R.drawable.rounded_close_24,
                            context.getString(R.string.playground_sample_end), CallButtonStyle.End,
                            onClick = { scope.collapse(); null }),
                    ), scope)
            }
            else -> null
        }
        val textCell = source in setOf("timer", "alarm", "live_updates", "google_sports", "calendar", "devices", "starlink", "travel", "caffeinate", "conscious_gate")
        IslandItem(
            key = "playground:$source", priority = priority, placement = CompactPlacement.Dynamic,
            priorityGroup = islandSourceGroup(source), accent = null,
            compact = buildList {
                add(CompactCell("playground:$source:icon") { IslandIcon(label.icon, size = 18.dp, tint = islandAccent()) })
                if (textCell) add(CompactCell("playground:$source:value", edgePadded = true) { RollingText(value) })
            },
            line = LineContent(icon = { IslandIcon(label.icon, size = 20.dp) }, start = title, end = value),
            expanded = renderExpanded,
            chip = settings.getIslandChipOverride(source) ?: (source in IslandChips.items),
            chipLabel = value.takeIf { textCell },
            chipProgress = .67f.takeIf { source == "live_updates" },
            inlinePeek = true,
        )
    }
