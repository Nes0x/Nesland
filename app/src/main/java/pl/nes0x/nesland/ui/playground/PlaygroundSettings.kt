package pl.nes0x.nesland.ui.playground

import android.content.Context
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandAnimationPhase
import com.sameerasw.essentials.island.model.settingKey
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import com.sameerasw.essentials.island.model.islandSourceGroup
import com.sameerasw.essentials.island.model.supportsIslandSourceBubble
import com.sameerasw.essentials.island.plugins.media.MediaPlayerStyle
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.automation.app.*

internal const val ISLAND_PLAYGROUND_FEATURE_ID = "Island playground"

/**
 * The same typed settings, normalizers and repository accessors used by Nesland.
 * This is a presentation-only allowlist, not the automation API or a generic preference editor.
 */
internal object PlaygroundSettings {
    private val sharedKeys = with(SettingsRepository) {
        setOf(
            KEY_ISLAND_CAMERA_GAP_ENABLED, KEY_ISLAND_BOND_EDGE, KEY_ISLAND_ALWAYS_BOND, KEY_ISLAND_BOND_KEEP_GAP,
            KEY_ISLAND_CAMERA_OFFSET_X, KEY_ISLAND_CAMERA_OFFSET_Y, KEY_ISLAND_CAMERA_SIZE, KEY_ISLAND_CAMERA_POSITION,
            KEY_ISLAND_MAX_WIDTH, KEY_ISLAND_PEEK_WIDTH, KEY_ISLAND_CUTOUT_GAP, KEY_ISLAND_PADDING_AROUND,
            KEY_ISLAND_EXPANDED_SCALE, KEY_ISLAND_CAROUSEL_SCALE, KEY_ISLAND_EXPANDED_WIDTH, KEY_ISLAND_EXPANDED_OFFSET_Y,
            KEY_ISLAND_EXPANDED_ROUNDNESS, KEY_ISLAND_EXPANDED_PADDING, KEY_ISLAND_EXPANDED_TOP_PADDING,
            KEY_ISLAND_EXPANDED_BOTTOM_PADDING, KEY_ISLAND_BOND_SCALE,
            KEY_ISLAND_ICON_COLOR_MODE, KEY_ISLAND_BALANCE_COMPACT, KEY_ISLAND_SHOW_GLOW,
            KEY_ISLAND_TRANSPARENCY, KEY_ISLAND_BORDER_OUTLINE_ENABLED, KEY_ISLAND_SHADOW,
            KEY_ISLAND_PULSE_SHADOW_ON_NOTIFICATION, KEY_ISLAND_PROGRESSIVE_BLUR, KEY_ISLAND_PROGRESSIVE_BLUR_EXACT,
            KEY_ISLAND_NEURAL_EXPRESSIVE, KEY_ISLAND_NEURAL_EXPRESSIVE_ALWAYS, KEY_ISLAND_FONT_SCALE,
            KEY_ISLAND_TRANSPARENCY_INTENSITY, KEY_ISLAND_ANIMATION_STYLE, KEY_ISLAND_ANIMATION_SPEED,
            KEY_ISLAND_PROGRESSIVE_BLUR_STRENGTH, KEY_ISLAND_PROGRESSIVE_BLUR_REACH,
            KEY_ISLAND_EXPANDED_TIMEOUT_MS, KEY_ISLAND_MAX_ITEMS, KEY_ISLAND_SECONDARY_BUBBLE,
            KEY_ISLAND_SECONDARY_BUBBLE_SPLIT, KEY_ISLAND_NOTIF_HUB_ICONS, KEY_ISLAND_SECONDARY_BUBBLE_SIDE,
            KEY_ISLAND_TAP_TO_OPEN_EXPANDED, KEY_ISLAND_GESTURE_HINTS, KEY_ISLAND_DISMISSIBLE,
            KEY_ISLAND_DISMISS_DIRECTION, KEY_ISLAND_LINE_STAGE_ENABLED, KEY_ISLAND_INLINE_PEEK,
            KEY_ISLAND_NOTIF_SKIP_SILENT, KEY_ISLAND_NOTIF_SHOW_TIME,
        ) + IslandAnimationPhase.entries.map { it.settingKey } +
            islandSourceLabels.keys.filterNot { it == "brief" }.flatMap { source ->
                listOfNotNull(
                    (KEY_ISLAND_CHIP_PREFIX + source).takeIf { source !in setOf("time", "starlink") },
                    (KEY_ISLAND_BUBBLE_PREFIX + islandSourceGroup(source)).takeIf { source != "media" && supportsIslandSourceBubble(source) },
                )
            }
    }

    // Some ordinary presentation controls are not exposed to automation. Extend the same
    // typed group helpers here without adding any new automation actions.
    private val additional by lazy {
        buildList {
            with(AutomationGroup(R.string.island_section_placement)) {
                add(toggle(SettingsRepository.KEY_ISLAND_USE_AUTO_DETECT, R.string.island_auto_align_camera,
                    SettingsRepository::isIslandAutoDetectEnabled, SettingsRepository::setIslandAutoDetectEnabled))
            }
            with(AutomationGroup(R.string.island_section_visuals)) {
                add(toggle(SettingsRepository.KEY_ISLAND_CHIPS, R.string.island_chips_title,
                    { it.getBoolean(SettingsRepository.KEY_ISLAND_CHIPS, false) },
                    { repo, value -> repo.putBoolean(SettingsRepository.KEY_ISLAND_CHIPS, value) }))
                add(toggle(SettingsRepository.KEY_ISLAND_THEMED_TEXT, R.string.island_themed_text_title,
                    { it.getBoolean(SettingsRepository.KEY_ISLAND_THEMED_TEXT, false) },
                    { repo, value -> repo.putBoolean(SettingsRepository.KEY_ISLAND_THEMED_TEXT, value) }))
                add(float(SettingsRepository.KEY_ISLAND_GLOW_INTENSITY, R.string.island_glow_intensity_title, SettingsRepository::getIslandGlowIntensity, SettingsRepository::setIslandGlowIntensity))
                add(float(SettingsRepository.KEY_ISLAND_GLOW_SIZE, R.string.island_glow_size_title, SettingsRepository::getIslandGlowSize, SettingsRepository::setIslandGlowSize))
                add(toggle(SettingsRepository.KEY_ISLAND_GLOW_RIM, R.string.island_glow_rim_title, SettingsRepository::isIslandGlowRimEnabled, SettingsRepository::setIslandGlowRimEnabled))
                add(float(SettingsRepository.KEY_ISLAND_BORDER_OUTLINE_THICKNESS, R.string.island_border_outline_thickness_title,
                    SettingsRepository::getIslandBorderOutlineThickness, SettingsRepository::setIslandBorderOutlineThickness))
                add(toggle(SettingsRepository.KEY_ISLAND_BORDER_OUTLINE_DYNAMIC, R.string.island_border_outline_dynamic_title,
                    SettingsRepository::isIslandBorderOutlineDynamicEnabled, SettingsRepository::setIslandBorderOutlineDynamicEnabled))
                add(toggle(SettingsRepository.KEY_ISLAND_BORDER_OUTLINE_HIDE_EXPANDED, R.string.island_border_outline_hide_expanded_title,
                    SettingsRepository::isIslandBorderOutlineHiddenWhenExpanded, SettingsRepository::setIslandBorderOutlineHiddenWhenExpanded))
                add(float(SettingsRepository.KEY_ISLAND_SHADOW_BLUR, R.string.island_shadow_blur_title, SettingsRepository::getIslandShadowBlur, SettingsRepository::setIslandShadowBlur))
                add(float(SettingsRepository.KEY_ISLAND_SHADOW_SPREAD, R.string.island_shadow_spread_title, SettingsRepository::getIslandShadowSpread, SettingsRepository::setIslandShadowSpread))
                add(float(SettingsRepository.KEY_ISLAND_SHADOW_OFFSET_Y, R.string.island_shadow_offset_y_title, SettingsRepository::getIslandShadowOffsetY, SettingsRepository::setIslandShadowOffsetY))
                add(float(SettingsRepository.KEY_ISLAND_SHADOW_OPACITY, R.string.island_shadow_opacity_title, SettingsRepository::getIslandShadowOpacity, SettingsRepository::setIslandShadowOpacity))
                add(toggle(SettingsRepository.KEY_ISLAND_SHADOW_DYNAMIC, R.string.island_shadow_dynamic_title, SettingsRepository::isIslandShadowDynamicEnabled, SettingsRepository::setIslandShadowDynamicEnabled))
            }
            with(AutomationGroup(R.string.island_show_battery_title)) {
                add(choice(SettingsRepository.KEY_ISLAND_BATTERY_STYLE, R.string.island_battery_style_title,
                    SettingsRepository::getIslandBatteryStyle, SettingsRepository::setIslandBatteryStyle, listOf(
                        AppAutomationChoice(SettingsRepository.ISLAND_BATTERY_STYLE_RING, R.string.island_battery_style_ring),
                        AppAutomationChoice(SettingsRepository.ISLAND_BATTERY_STYLE_ICON, R.string.island_battery_style_icon),
                    )))
                add(toggle(SettingsRepository.KEY_ISLAND_BATTERY_PERCENTAGE, R.string.island_battery_percentage_title,
                    SettingsRepository::isIslandBatteryPercentageEnabled, SettingsRepository::setIslandBatteryPercentageEnabled))
            }
            with(AutomationGroup(R.string.duo_show_media_title)) {
                add(choice(SettingsRepository.KEY_ISLAND_MEDIA_PLAYER_STYLE, R.string.island_media_player_style_title,
                    SettingsRepository::getIslandMediaPlayerStyle, SettingsRepository::setIslandMediaPlayerStyle,
                    MediaPlayerStyle.entries.map { AppAutomationChoice(it.key, when (it) {
                        MediaPlayerStyle.Default -> R.string.playground_player_default
                        MediaPlayerStyle.ArtControls -> R.string.playground_player_art
                        MediaPlayerStyle.Tall -> R.string.playground_player_tall
                        MediaPlayerStyle.Square -> R.string.playground_player_square
                    }) }))
            }
        }
    }

    val entries: List<AppAutomationSetting> by lazy {
        (AppAutomationCatalog.entries.filter { it.id in sharedKeys && it.previewAccess != null } + additional)
            .distinctBy { it.id }
    }

    // A settings change may write a related value (icon mode or Smooth variant).
    val transferableKeys: Set<String> by lazy {
        entries.flatMap { it.preferenceKeys }.toSet() + setOf(
            SettingsRepository.KEY_ISLAND_ANIMATION_SMOOTH_VARIANT,
            SettingsRepository.KEY_ISLAND_ICON_MATERIAL_YOU,
            SettingsRepository.KEY_ISLAND_ICON_COLOR_FALLBACK,
            SettingsRepository.KEY_ISLAND_ICON_COLOR_CUSTOM,
        )
    }

    // Read-only inputs give the preview the current visual baseline. They are never applied.
    val snapshotKeys: Set<String> by lazy {
        transferableKeys + setOf(
            SettingsRepository.KEY_ISLAND_USE_AUTO_DETECT,
            SettingsRepository.KEY_ISLAND_ICON_COLOR_CUSTOM,
            SettingsRepository.KEY_ISLAND_GLOW_COLOR,
            SettingsRepository.KEY_ISLAND_GLOW_DYNAMIC,
            SettingsRepository.KEY_ISLAND_BORDER_OUTLINE_COLOR,
            SettingsRepository.KEY_ISLAND_ORIENTATION_PROFILES,
            SettingsRepository.KEY_ISLAND_BATTERY_PERCENTAGE_CONDITIONAL,
            SettingsRepository.KEY_ISLAND_TIME_CHIP,
        )
    }

    fun newSession(context: Context) = SettingsRepository.preview(context, snapshotKeys)

    fun read(entry: AppAutomationSetting, repository: SettingsRepository): String =
        requireNotNull(entry.previewAccess).read(repository)

    fun write(entry: AppAutomationSetting, repository: SettingsRepository, value: String) {
        require(entry in entries)
        requireNotNull(entry.previewAccess).write(repository, entry.normalize(value))
    }
}
