package pl.nes0x.nesland.integration.automation.app

import com.sameerasw.essentials.data.repository.SettingsRepository
import pl.nes0x.nesland.R
import com.sameerasw.essentials.utils.TemperatureUnit

import com.sameerasw.essentials.ui.state.MarqueeSpeed

internal fun appInterfaceOptions() = buildList {
    with(AutomationGroup(R.string.cat_interface)) {
        add(choice(TemperatureUnit.KEY, R.string.temperature_unit_title,
            { it.getTemperatureUnit().wire }, { repo, raw -> repo.setTemperatureUnit(TemperatureUnit.fromWire(raw)) },
            TemperatureUnit.entries.map { AppAutomationChoice(it.wire, it.titleRes) }))
        add(toggle(SettingsRepository.KEY_SHOW_TOOLS, R.string.setting_show_tools_title, SettingsRepository::isShowToolsEnabled, SettingsRepository::setShowToolsEnabled, id = "show_tools"))
        add(toggle(SettingsRepository.KEY_SWIPE_TABS, R.string.setting_app_navigation_swipe_title, SettingsRepository::isAppNavigationSwipeEnabled, SettingsRepository::setAppNavigationSwipeEnabled))
        add(toggle(SettingsRepository.KEY_BUILDER_STEP_SWIPE, R.string.setting_builder_step_swipe_title, SettingsRepository::isBuilderStepSwipeEnabled, SettingsRepository::setBuilderStepSwipeEnabled))
        add(toggle(SettingsRepository.KEY_REDUCED_VISUAL_COST, R.string.label_reduced_visual_cost, SettingsRepository::isReducedVisualCostEnabled, SettingsRepository::setReducedVisualCostEnabled))
        add(toggle(SettingsRepository.KEY_USE_SYSTEM_FONT, R.string.setting_use_system_font_title,
            { it.getBoolean(SettingsRepository.KEY_USE_SYSTEM_FONT) }, { repo, value -> repo.putBoolean(SettingsRepository.KEY_USE_SYSTEM_FONT, value) }))
        add(toggle(SettingsRepository.KEY_PITCH_BLACK_THEME_ENABLED, R.string.setting_pitch_black_theme_title,
            { it.getBoolean(SettingsRepository.KEY_PITCH_BLACK_THEME_ENABLED) }, { repo, value -> repo.putBoolean(SettingsRepository.KEY_PITCH_BLACK_THEME_ENABLED, value) }))
        add(AppAutomationSetting(SettingsRepository.KEY_MARQUEE_SPEED, R.string.label_marquee_speed, R.string.cat_interface,
            setOf(SettingsRepository.KEY_MARQUEE_SPEED), AppAutomationValue.FloatRange(MarqueeSpeed.RANGE.start, MarqueeSpeed.RANGE.endInclusive),
            { SettingsRepository(it).getFloat(SettingsRepository.KEY_MARQUEE_SPEED, 1f).coerceIn(MarqueeSpeed.RANGE).toString() },
            { context, raw -> SettingsRepository(context).putFloat(SettingsRepository.KEY_MARQUEE_SPEED, raw.toFloat()) }))
    }
}
