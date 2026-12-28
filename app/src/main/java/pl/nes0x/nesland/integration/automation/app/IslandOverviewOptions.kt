package pl.nes0x.nesland.integration.automation.app

import com.sameerasw.essentials.data.repository.SettingsRepository
import pl.nes0x.nesland.R

import com.sameerasw.essentials.island.plugins.brief.BriefPart
import com.sameerasw.essentials.island.plugins.brief.BriefContentVisibility

private val parts = mapOf(
    BriefPart.CLOCK to R.string.island_brief_header_clock,
    BriefPart.DATE to R.string.island_brief_header_date,
    BriefPart.HEADER_BATTERY to R.string.island_brief_header_battery,
    BriefPart.SIGNAL to R.string.island_brief_header_signal,
    BriefPart.SOUND to R.string.island_brief_header_sound,
    BriefPart.NOTIFICATIONS to R.string.island_section_notifications,
    BriefPart.HIDDEN_ITEMS to R.string.island_brief_show_below_hidden,
    BriefPart.LIVE_TIMER to R.string.island_show_timers_title,
    BriefPart.LIVE_PROGRESS to R.string.island_progress_notifications_title,
    BriefPart.LIVE_NAVIGATION to R.string.island_show_navigation_title,
    BriefPart.LIVE_TRAVEL to R.string.feat_location_reached_title,
    BriefPart.LIVE_CALL to R.string.island_show_calls_title,
    BriefPart.LIVE_CAFFEINATE to R.string.feat_caffeinate_title,
    BriefPart.LIVE_FLASHLIGHT to R.string.feat_flashlight_title,
    BriefPart.LIVE_HOTSPOT to R.string.island_show_hotspot_title,
)

internal fun islandOverviewOptions() = buildList {
    with(AutomationGroup(R.string.island_brief_title)) {
        parts.forEach { (part, label) ->
            add(toggle(SettingsRepository.KEY_ISLAND_BRIEF_HIDDEN_PARTS, label,
                { part.id !in it.getIslandBriefHiddenParts() },
                { repo, shown ->
                    repo.setIslandBriefHiddenParts(BriefContentVisibility(repo.getIslandBriefHiddenParts()).with(part, shown).hidden)
                }, id = "island_brief_part_${part.id}"))
        }
    }
}
