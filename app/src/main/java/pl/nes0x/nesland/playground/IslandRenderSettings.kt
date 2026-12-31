package pl.nes0x.nesland.playground

import com.sameerasw.essentials.data.repository.SettingsRepository

/** The normal coordinator's layout inputs also define the safe test rendering surface. */
internal object IslandRenderSettings {
    val configKeys = setOf(
        SettingsRepository.KEY_ISLAND_NOTIF_THEMED_BUBBLE,
        SettingsRepository.KEY_ISLAND_SECONDARY_BUBBLE_SIDE,
        SettingsRepository.KEY_ISLAND_SECONDARY_BUBBLE_SPLIT,
        SettingsRepository.KEY_ISLAND_LIVE_ORDER,
        SettingsRepository.KEY_ISLAND_SWIPE_SWITCH_BUBBLES,
        SettingsRepository.KEY_ISLAND_MEDIA_BUBBLE_WIDE,
        SettingsRepository.KEY_ISLAND_LIVE_UPDATES_EXPANDED,
        SettingsRepository.KEY_ISLAND_SECONDARY_BUBBLE,
        SettingsRepository.KEY_ISLAND_USE_AUTO_DETECT,
        SettingsRepository.KEY_ISLAND_CAMERA_OFFSET_X,
        SettingsRepository.KEY_ISLAND_CAMERA_OFFSET_Y,
        SettingsRepository.KEY_ISLAND_CAMERA_SIZE,
        SettingsRepository.KEY_ISLAND_MAX_WIDTH,
        SettingsRepository.KEY_ISLAND_PEEK_WIDTH,
        SettingsRepository.KEY_ISLAND_INLINE_PEEK,
        SettingsRepository.KEY_ISLAND_CUTOUT_GAP,
        SettingsRepository.KEY_ISLAND_CAMERA_GAP_ENABLED,
        SettingsRepository.KEY_ISLAND_PADDING_AROUND,
        SettingsRepository.KEY_ISLAND_EXPANDED_WIDTH,
        SettingsRepository.KEY_ISLAND_ICON_COLOR_MODE,
        SettingsRepository.KEY_ISLAND_ICON_COLOR_CUSTOM,
        SettingsRepository.KEY_ISLAND_ICON_MATERIAL_YOU,
        SettingsRepository.KEY_ISLAND_WALLPAPER_TONE,
        SettingsRepository.KEY_ISLAND_THEMED_TEXT,
        SettingsRepository.KEY_ISLAND_CHIPS,
        SettingsRepository.KEY_ISLAND_BORDER_OUTLINE_ENABLED,
        SettingsRepository.KEY_ISLAND_BORDER_OUTLINE_COLOR,
        SettingsRepository.KEY_ISLAND_BORDER_OUTLINE_DYNAMIC,
        SettingsRepository.KEY_ISLAND_BORDER_OUTLINE_THICKNESS,
        SettingsRepository.KEY_ISLAND_BORDER_OUTLINE_HIDE_EXPANDED,
        SettingsRepository.KEY_ISLAND_SHADOW,
        SettingsRepository.KEY_ISLAND_SHADOW_BLUR,
        SettingsRepository.KEY_ISLAND_SHADOW_SPREAD,
        SettingsRepository.KEY_ISLAND_SHADOW_OFFSET_Y,
        SettingsRepository.KEY_ISLAND_SHADOW_OPACITY,
        SettingsRepository.KEY_ISLAND_SHADOW_DYNAMIC,
        SettingsRepository.KEY_ISLAND_SHADOW_INVERT_DARK,
        SettingsRepository.KEY_ISLAND_SHADOW_WHEN,
        SettingsRepository.KEY_ISLAND_PULSE_SHADOW_ON_NOTIFICATION,
        SettingsRepository.KEY_ISLAND_PULSE_SHADOW_BLUR,
        SettingsRepository.KEY_ISLAND_PULSE_SHADOW_SPREAD_DP,
        SettingsRepository.KEY_ISLAND_PULSE_SHADOW_OFFSET_Y,
        SettingsRepository.KEY_ISLAND_PULSE_SHADOW_OPACITY,
        SettingsRepository.KEY_ISLAND_PULSE_SHADOW_DURATION_MS,
        SettingsRepository.KEY_ISLAND_EXPANDED_ROUNDNESS,
        SettingsRepository.KEY_ISLAND_EXPANDED_PADDING,
        SettingsRepository.KEY_ISLAND_EXPANDED_TOP_PADDING,
        SettingsRepository.KEY_ISLAND_EXPANDED_OFFSET_Y,
        SettingsRepository.KEY_ISLAND_EXPANDED_BOTTOM_PADDING,
        SettingsRepository.KEY_ISLAND_EXPANDED_TIMEOUT_MS,
        SettingsRepository.KEY_ISLAND_LINE_STAGE_ENABLED,
        SettingsRepository.KEY_ISLAND_EXPANDED_SCALE,
        SettingsRepository.KEY_ISLAND_CAROUSEL_SCALE,
        SettingsRepository.KEY_ISLAND_FONT_SCALE,
        SettingsRepository.KEY_ISLAND_CAMERA_POSITION,
        SettingsRepository.KEY_ISLAND_ORIENTATION_PROFILES,
        SettingsRepository.KEY_ISLAND_HIDE_PORTRAIT,
        SettingsRepository.KEY_ISLAND_HIDE_LANDSCAPE,
        SettingsRepository.KEY_ISLAND_LANDSCAPE_TOP_SPACING,
        SettingsRepository.KEY_ISLAND_BOND_EDGE,
        SettingsRepository.KEY_ISLAND_BOND_SCALE,
        SettingsRepository.KEY_ISLAND_ALWAYS_BOND,
        SettingsRepository.KEY_ISLAND_BOND_KEEP_GAP,
        SettingsRepository.KEY_ISLAND_BALANCE_COMPACT,
        SettingsRepository.KEY_ISLAND_PERSISTENT_ORDER,
        SettingsRepository.KEY_ISLAND_DISMISS_DIRECTION,
        SettingsRepository.KEY_ISLAND_GESTURE_HINTS,
        SettingsRepository.KEY_ISLAND_NEURAL_EXPRESSIVE,
        SettingsRepository.KEY_ISLAND_NEURAL_EXPRESSIVE_ALWAYS,
        SettingsRepository.KEY_ISLAND_TRANSPARENCY,
        SettingsRepository.KEY_ISLAND_TRANSPARENCY_INTENSITY,
        SettingsRepository.KEY_ISLAND_BACKDROP_BLUR,
        SettingsRepository.KEY_ISLAND_BACKDROP_BLUR_RADIUS,
        SettingsRepository.KEY_ISLAND_PROGRESSIVE_BLUR,
        SettingsRepository.KEY_ISLAND_PROGRESSIVE_BLUR_EXACT,
        SettingsRepository.KEY_ISLAND_PROGRESSIVE_BLUR_STRENGTH,
        SettingsRepository.KEY_ISLAND_PROGRESSIVE_BLUR_REACH,
        SettingsRepository.KEY_REDUCED_VISUAL_COST,
        SettingsRepository.KEY_ISLAND_SHOW_GLOW,
        SettingsRepository.KEY_ISLAND_GLOW_INTENSITY,
        SettingsRepository.KEY_ISLAND_GLOW_SIZE,
        SettingsRepository.KEY_ISLAND_GLOW_RIM,
        SettingsRepository.KEY_ISLAND_GLOW_DYNAMIC,
        SettingsRepository.KEY_ISLAND_GLOW_COLOR,
        SettingsRepository.KEY_ISLAND_SECONDARY_BUBBLE,
        SettingsRepository.KEY_ISLAND_NOTIF_HUB_ICONS,
        SettingsRepository.KEY_ISLAND_SECONDARY_BUBBLE_SIDE,
        SettingsRepository.KEY_ISLAND_SECONDARY_BUBBLE_SPLIT,
        SettingsRepository.KEY_ISLAND_LIVE_ORDER,
        SettingsRepository.KEY_ISLAND_SWIPE_SWITCH_BUBBLES,
        SettingsRepository.KEY_ISLAND_MEDIA_BUBBLE_WIDE,
        SettingsRepository.KEY_ISLAND_LIVE_UPDATES_EXPANDED,
        SettingsRepository.KEY_ISLAND_MAX_ITEMS,
        SettingsRepository.KEY_ISLAND_STATUSBAR_AWARE_WIDTH,
        SettingsRepository.KEY_ISLAND_STATUSBAR_IGNORE_NOTIFICATIONS,
    )

    private val notSimulated = setOf(
        SettingsRepository.KEY_ISLAND_HIDE_PORTRAIT,
        SettingsRepository.KEY_ISLAND_HIDE_LANDSCAPE,
    )

    fun accepts(key: String): Boolean {
        val base = key.substringBefore('@')
        return (base in configKeys && base !in notSimulated) ||
            base in SettingsRepository.ISLAND_MOTION_KEYS ||
            base == SettingsRepository.KEY_ISLAND_ANIMATION_SMOOTH_VARIANT ||
            base == SettingsRepository.KEY_ISLAND_PREVIEW_STAGE ||
            base == SettingsRepository.KEY_ISLAND_PREVIEW_RING ||
            base == SettingsRepository.KEY_ISLAND_DISMISSIBLE ||
            base == SettingsRepository.KEY_ISLAND_DISMISS_ON_OUTSIDE ||
            base == SettingsRepository.KEY_ISLAND_TAP_TO_OPEN_EXPANDED ||
            base == SettingsRepository.KEY_ISLAND_PEEK_DURATION_MS
    }
}
