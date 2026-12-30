package pl.nes0x.nesland.integration.automation.app

import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import pl.nes0x.nesland.R
import com.sameerasw.essentials.island.model.islandSourceGroup
import com.sameerasw.essentials.island.model.supportsIslandSourceBubble
import com.sameerasw.essentials.island.model.IslandChips

// An explicit allowlist keeps future UI sources out of existing automation profiles.
private val sources = listOf(
    "time", "battery", "device_state", "live_updates", "notifications", "flashlight", "navigation",
    "timer", "media", "nesland_cards", "conscious_gate", "caffeinate", "travel", "calendar",
    "nfc", "other_profile", "google_sports",
    "sound_mode", "network", "hotspot", "devices", "starlink", "alarm", "calls",
)

internal fun islandSourceOptions() = buildList {
    sources.forEach { id ->
        val source = islandSourceGroup(id)
        with(AutomationGroup(islandSourceLabels.getValue(id).title)) {
            add(choice(SettingsRepository.KEY_ISLAND_LAUNCHER_MODE_PREFIX + id, R.string.island_launcher_mode_title,
                { it.getIslandLauncherMode(id) }, { repo, value -> repo.setIslandLauncherMode(id, value) },
                listOf(AppAutomationChoice("default", R.string.app_automation_catalog_inherit), AppAutomationChoice("hide", R.string.island_launcher_mode_hide), AppAutomationChoice("only", R.string.island_launcher_mode_only))))
            add(choice(SettingsRepository.KEY_ISLAND_ROTATION_MODE_PREFIX + id, R.string.island_rotation_mode_title,
                { it.getIslandRotationMode(id) }, { repo, value -> repo.setIslandRotationMode(id, value) },
                listOf(AppAutomationChoice("default", R.string.app_automation_catalog_inherit), AppAutomationChoice("portrait", R.string.island_rotation_mode_portrait), AppAutomationChoice("landscape", R.string.island_rotation_mode_landscape))))
            add(toggle(SettingsRepository.KEY_ISLAND_BRIEF_ONLY_PREFIX + id, R.string.island_brief_only_title,
                { it.isIslandBriefOnly(id) }, { repo, value -> repo.setIslandBriefOnly(id, value) }))
            if (source != "media" && supportsIslandSourceBubble(id)) {
                add(toggle(SettingsRepository.KEY_ISLAND_BUBBLE_PREFIX + source, R.string.island_show_in_bubble_title,
                    { it.isIslandShowInBubble(source) }, { repo, value -> repo.setIslandShowInBubble(source, value) }))
            }
            if (id !in setOf("time", "starlink")) {
                add(toggle(SettingsRepository.KEY_ISLAND_CHIP_PREFIX + id, R.string.island_time_chip_title,
                    { it.getIslandChipOverride(id) ?: (source in IslandChips.items) }, { repo, value -> repo.setIslandChip(id, value) }))
            }
        }
    }
}
