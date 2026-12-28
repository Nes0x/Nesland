package pl.nes0x.nesland.integration.automation.app

import pl.nes0x.nesland.R
import pl.nes0x.nesland.haptics.*
import kotlin.math.roundToInt

private val profileTypes = listOf(
    AppAutomationChoice("default", R.string.island_haptics_type_default),
    AppAutomationChoice("subtle", R.string.island_haptics_type_subtle),
    AppAutomationChoice("tick", R.string.island_haptics_type_tick),
    AppAutomationChoice("click", R.string.island_haptics_type_click),
    AppAutomationChoice("double", R.string.island_haptics_type_double),
    AppAutomationChoice("strong", R.string.island_haptics_type_strong),
    AppAutomationChoice("rumble", R.string.island_haptics_type_rumble),
)
private val targets = mapOf(
    IslandHapticTarget.PILL to R.string.island_haptics_target_pill_title,
    IslandHapticTarget.LINE to R.string.island_haptics_target_line_title,
    IslandHapticTarget.CARD to R.string.island_haptics_target_card_title,
    IslandHapticTarget.BUTTON to R.string.island_haptics_target_button_title,
    IslandHapticTarget.SWITCH to R.string.island_haptics_target_switch_title,
    IslandHapticTarget.NOTIFICATION to R.string.island_haptics_target_notification_title,
    IslandHapticTarget.GESTURE to R.string.island_haptics_target_gesture_title,
    IslandHapticTarget.HOLD to R.string.island_haptics_target_hold_title,
    IslandHapticTarget.THRESHOLD to R.string.island_haptics_target_threshold_title,
    IslandHapticTarget.ISLAND_SURFACE to R.string.island_haptics_target_island_title,
)

internal fun islandVibrationOptions() = buildList {
    val group = R.string.island_haptics_title
    val enabled = IslandHapticCodec.ENABLED
    add(AppAutomationSetting(enabled, R.string.island_haptics_enabled_title, group,
        setOf(enabled), AppAutomationValue.Bool,
        { IslandHapticSettingsStore.get(it).enabled.toString() },
        { context, raw -> IslandHapticSettingsStore.update(context) { it.copy(enabled = raw.toBooleanStrict()) } },
        { context, raw -> raw == "false" || IslandHapticCapabilitiesReader.read(context).let { it.hasVibrator && it.systemHapticsEnabled } }))
    add(AppAutomationSetting(IslandHapticCodec.BASE_TYPE, R.string.app_automation_catalog_pattern, group, setOf(IslandHapticCodec.BASE_TYPE),
        AppAutomationValue.Choice(profileTypes), { IslandHapticSettingsStore.get(it).base.type.wire },
        { context, raw -> IslandHapticSettingsStore.update(context) { it.copy(base = it.base.copy(type = IslandHapticType.fromWire(raw))) } }))
    add(AppAutomationSetting(IslandHapticCodec.BASE_INTENSITY, R.string.app_automation_catalog_intensity, group, setOf(IslandHapticCodec.BASE_INTENSITY),
        AppAutomationValue.FloatRange(0.1f, 1f), { IslandHapticSettingsStore.get(it).base.intensity.toString() },
        { context, raw -> IslandHapticSettingsStore.update(context) { it.copy(base = it.base.copy(intensity = raw.toFloat())) } }))
    targets.forEach { (target, label) ->
        val key = IslandHapticCodec.targetKey(target)
        val choices = listOf(AppAutomationChoice("inherit", R.string.app_automation_catalog_inherit), AppAutomationChoice("off", R.string.app_automation_catalog_off)) + profileTypes
        add(AppAutomationSetting("island_haptics_${target.key}_type", R.string.app_automation_catalog_pattern, label, setOf(key),
            AppAutomationValue.Choice(choices),
            { context -> IslandHapticSettingsStore.get(context).target(target).let { override ->
                when (override.mode) {
                    IslandHapticOverrideMode.DEFAULT -> "inherit"
                    IslandHapticOverrideMode.DISABLED -> "off"
                    IslandHapticOverrideMode.CUSTOM -> override.type.wire
                }
            } },
            { context, raw -> IslandHapticSettingsStore.update(context) { current ->
                val old = current.target(target)
                val next = when (raw) {
                    "inherit" -> IslandHapticOverride.Default
                    "off" -> IslandHapticOverride(IslandHapticOverrideMode.DISABLED)
                    else -> IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.fromWire(raw), old.intensity)
                }
                current.copy(targets = current.targets + (target to next))
            } }))
        // The persisted override format supports whole-percent intensities only.
        add(AppAutomationSetting("island_haptics_${target.key}_intensity", R.string.app_automation_catalog_intensity, label, setOf(key),
            AppAutomationValue.IntRange(10, 100),
            { (IslandHapticSettingsStore.get(it).target(target).intensity * 100f).roundToInt().toString() },
            { context, raw -> IslandHapticSettingsStore.update(context) { current ->
                val old = current.target(target)
                current.copy(targets = current.targets + (target to old.copy(intensity = raw.toInt() / 100f)))
            } },
            { context, _ -> IslandHapticSettingsStore.get(context).target(target).mode == IslandHapticOverrideMode.CUSTOM }))
    }
}
