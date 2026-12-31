package pl.nes0x.nesland.integration.automation.app

import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandIconColorMode
import com.sameerasw.essentials.island.model.IslandWallpaperTone
import com.sameerasw.essentials.island.model.IslandAnimationStyle
import com.sameerasw.essentials.island.model.IslandAnimationPhase
import com.sameerasw.essentials.island.model.INHERIT_ANIMATION_STYLE
import com.sameerasw.essentials.island.model.settingKey
import com.sameerasw.essentials.island.model.titleRes
import com.sameerasw.essentials.utils.PermissionUtils
import pl.nes0x.nesland.R

internal fun islandLayoutOptions(): List<AppAutomationSetting> = buildList {
    with(AutomationGroup(R.string.island_title)) {
        add(toggle(SettingsRepository.KEY_ISLAND_ENABLED, R.string.island_enable_title, SettingsRepository::isIslandEnabled, SettingsRepository::setIslandEnabled, canEnable = AppAutomationGuards::island))
    }
    with(AutomationGroup(R.string.island_section_placement)) {
        add(toggle(SettingsRepository.KEY_ISLAND_ORIENTATION_PROFILES, R.string.foldable_orientation_profiles_title, SettingsRepository::isIslandOrientationProfilesEnabled, SettingsRepository::setIslandOrientationProfilesEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_CAMERA_GAP_ENABLED, R.string.island_camera_gap_toggle_title, SettingsRepository::isIslandCameraGapEnabled, SettingsRepository::setIslandCameraGapEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_BOND_EDGE, R.string.island_bond_edge_title, SettingsRepository::isIslandBondEdgeEnabled, SettingsRepository::setIslandBondEdgeEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_ALWAYS_BOND, R.string.island_always_bond_title, SettingsRepository::isIslandAlwaysBondEnabled, SettingsRepository::setIslandAlwaysBondEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_BOND_KEEP_GAP, R.string.island_bond_keep_gap_title, SettingsRepository::isIslandBondKeepGapEnabled, SettingsRepository::setIslandBondKeepGapEnabled))
        add(float(SettingsRepository.KEY_ISLAND_CAMERA_OFFSET_X, R.string.island_camera_offset_x_title, SettingsRepository::getIslandCameraOffsetX, SettingsRepository::setIslandCameraOffsetX))
        add(float(SettingsRepository.KEY_ISLAND_CAMERA_OFFSET_Y, R.string.island_camera_offset_y_title, SettingsRepository::getIslandCameraOffsetY, SettingsRepository::setIslandCameraOffsetY))
        add(float(SettingsRepository.KEY_ISLAND_MAX_WIDTH, R.string.island_max_width_title, SettingsRepository::getIslandMaxWidth, SettingsRepository::setIslandMaxWidth))
        add(float(SettingsRepository.KEY_ISLAND_PEEK_WIDTH, R.string.island_peek_width_title, SettingsRepository::getIslandPeekWidth, SettingsRepository::setIslandPeekWidth))
        add(float(SettingsRepository.KEY_ISLAND_CAMERA_SIZE, R.string.island_camera_size_title, SettingsRepository::getIslandCameraSize, SettingsRepository::setIslandCameraSize))
        add(float(SettingsRepository.KEY_ISLAND_CUTOUT_GAP, R.string.island_cutout_gap_title, SettingsRepository::getIslandCutoutGap, SettingsRepository::setIslandCutoutGap))
        add(float(SettingsRepository.KEY_ISLAND_PADDING_AROUND, R.string.island_padding_around_title, SettingsRepository::getIslandPaddingAround, SettingsRepository::setIslandPaddingAround))
        add(float(SettingsRepository.KEY_ISLAND_EXPANDED_SCALE, R.string.island_expanded_scale_title, SettingsRepository::getIslandExpandedScale, SettingsRepository::setIslandExpandedScale))
        add(float(SettingsRepository.KEY_ISLAND_CAROUSEL_SCALE, R.string.island_carousel_scale_title, SettingsRepository::getIslandCarouselScale, SettingsRepository::setIslandCarouselScale))
        add(float(SettingsRepository.KEY_ISLAND_EXPANDED_WIDTH, R.string.island_expanded_width_title, SettingsRepository::getIslandExpandedWidth, SettingsRepository::setIslandExpandedWidth))
        add(float(SettingsRepository.KEY_ISLAND_EXPANDED_OFFSET_Y, R.string.island_expanded_offset_y_title, SettingsRepository::getIslandExpandedOffsetY, SettingsRepository::setIslandExpandedOffsetY))
        add(float(SettingsRepository.KEY_ISLAND_EXPANDED_ROUNDNESS, R.string.island_expanded_roundness_title, SettingsRepository::getIslandExpandedRoundness, SettingsRepository::setIslandExpandedRoundness))
        add(float(SettingsRepository.KEY_ISLAND_EXPANDED_PADDING, R.string.island_expanded_padding_title, SettingsRepository::getIslandExpandedPadding, SettingsRepository::setIslandExpandedPadding))
        add(float(SettingsRepository.KEY_ISLAND_EXPANDED_TOP_PADDING, R.string.island_expanded_top_padding_title, SettingsRepository::getIslandExpandedTopPadding, SettingsRepository::setIslandExpandedTopPadding))
        add(float(SettingsRepository.KEY_ISLAND_EXPANDED_BOTTOM_PADDING, R.string.island_expanded_bottom_padding_title, SettingsRepository::getIslandExpandedBottomPadding, SettingsRepository::setIslandExpandedBottomPadding))
        add(float(SettingsRepository.KEY_ISLAND_LANDSCAPE_TOP_SPACING, R.string.island_landscape_top_spacing_title, SettingsRepository::getIslandLandscapeTopSpacing, SettingsRepository::setIslandLandscapeTopSpacing))
        add(float(SettingsRepository.KEY_ISLAND_BOND_SCALE, R.string.island_bond_scale_title, SettingsRepository::getIslandBondScale, SettingsRepository::setIslandBondScale))
        add(choice(SettingsRepository.KEY_ISLAND_CAMERA_POSITION, R.string.island_camera_position_title, SettingsRepository::getIslandCameraPosition, SettingsRepository::setIslandCameraPosition, listOf(
            AppAutomationChoice("left", R.string.island_camera_position_left),
            AppAutomationChoice("center", R.string.island_camera_position_center),
            AppAutomationChoice("right", R.string.island_camera_position_right),
        )))
    }
    with(AutomationGroup(R.string.island_section_visuals)) {
        add(choice(SettingsRepository.KEY_ISLAND_ICON_COLOR_MODE, R.string.island_section_icon_color,
            SettingsRepository::getIslandIconColorSelection, SettingsRepository::setIslandIconColorSelection,
            IslandIconColorMode.entries.map { AppAutomationChoice(it.wire, it.titleRes) },
            dependencies = setOf(SettingsRepository.KEY_ISLAND_ICON_MATERIAL_YOU)))
        add(choice(SettingsRepository.KEY_ISLAND_WALLPAPER_TONE, R.string.island_wallpaper_tone_title,
            { it.getIslandWallpaperTone().wire }, SettingsRepository::setIslandWallpaperTone,
            IslandWallpaperTone.entries.map { AppAutomationChoice(it.wire, it.titleRes) }))
        add(toggle(SettingsRepository.KEY_ISLAND_THEMED_APP_ICONS, R.string.island_themed_app_icons_title,
            { it.getBoolean(SettingsRepository.KEY_ISLAND_THEMED_APP_ICONS, false) },
            { repo, value -> repo.putBoolean(SettingsRepository.KEY_ISLAND_THEMED_APP_ICONS, value) },
            canEnable = { android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU }))
        add(toggle(SettingsRepository.KEY_ISLAND_BALANCE_COMPACT, R.string.island_balance_compact_title, SettingsRepository::isIslandBalanceCompactEnabled, SettingsRepository::setIslandBalanceCompactEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_PERSISTENT_ORDER, R.string.island_persistent_order_title, SettingsRepository::isIslandPersistentOrderEnabled, SettingsRepository::setIslandPersistentOrderEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_GLOW, R.string.island_show_glow_title, SettingsRepository::isIslandShowGlowEnabled, SettingsRepository::setIslandShowGlowEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_TRANSPARENCY, R.string.island_transparency_title, SettingsRepository::isIslandTransparencyEnabled, SettingsRepository::setIslandTransparencyEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_BORDER_OUTLINE_ENABLED, R.string.island_border_outline_title, SettingsRepository::isIslandBorderOutlineEnabled, SettingsRepository::setIslandBorderOutlineEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHADOW, R.string.island_shadow_title, SettingsRepository::isIslandShadowEnabled, SettingsRepository::setIslandShadowEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_PULSE_SHADOW_ON_NOTIFICATION, R.string.island_other_pulse_title, SettingsRepository::isIslandPulseShadowEnabled, SettingsRepository::setIslandPulseShadowEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_PROGRESSIVE_BLUR, R.string.island_progressive_blur_title, SettingsRepository::isIslandProgressiveBlurEnabled, SettingsRepository::setIslandProgressiveBlurEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_PROGRESSIVE_BLUR_EXACT, R.string.island_progressive_blur_exact_title, SettingsRepository::isIslandExactProgressiveBlurEnabled, SettingsRepository::setIslandExactProgressiveBlurEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_NEURAL_EXPRESSIVE, R.string.island_neural_expressive_title, SettingsRepository::isIslandNeuralExpressiveEnabled, SettingsRepository::setIslandNeuralExpressiveEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_NEURAL_EXPRESSIVE_ALWAYS, R.string.island_neural_expressive_always_title, SettingsRepository::isIslandNeuralExpressiveAlwaysEnabled, SettingsRepository::setIslandNeuralExpressiveAlwaysEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_PREFER_STILL, R.string.island_prefer_still_title, SettingsRepository::isIslandPreferStillEnabled, SettingsRepository::setIslandPreferStillEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_STILL_HIDE_MEDIA_ICON, R.string.island_still_hide_media_icon_title, SettingsRepository::isIslandStillHideMediaIconEnabled, SettingsRepository::setIslandStillHideMediaIconEnabled))
        add(float(SettingsRepository.KEY_ISLAND_FONT_SCALE, R.string.island_font_scale_title, SettingsRepository::getIslandFontScale, SettingsRepository::setIslandFontScale))
        add(float(SettingsRepository.KEY_ISLAND_TRANSPARENCY_INTENSITY, R.string.island_transparency_intensity_title, SettingsRepository::getIslandTransparencyIntensity, SettingsRepository::setIslandTransparencyIntensity))
        add(choice(SettingsRepository.KEY_ISLAND_ANIMATION_STYLE, R.string.island_animation_style_title, SettingsRepository::getIslandAnimationStyle, SettingsRepository::setIslandAnimationStyle, IslandAnimationStyle.entries.map { AppAutomationChoice(it.key, it.titleRes) }))
        IslandAnimationPhase.entries.forEach { phase ->
            add(choice(phase.settingKey, phase.titleRes,
                { it.getIslandAnimationPhaseStyle(phase) }, { repository, value -> repository.setIslandAnimationPhaseStyle(phase, value) },
                listOf(AppAutomationChoice(INHERIT_ANIMATION_STYLE, R.string.island_animation_inherit)) +
                    IslandAnimationStyle.entries.map { AppAutomationChoice(it.key, it.titleRes) }))
        }
        add(float(SettingsRepository.KEY_ISLAND_ANIMATION_SPEED, R.string.island_animation_speed_title, SettingsRepository::getIslandAnimationSpeed, SettingsRepository::setIslandAnimationSpeed))
        add(float(SettingsRepository.KEY_ISLAND_PROGRESSIVE_BLUR_STRENGTH, R.string.island_progressive_blur_strength_title, SettingsRepository::getIslandProgressiveBlurStrength, SettingsRepository::setIslandProgressiveBlurStrength))
        add(float(SettingsRepository.KEY_ISLAND_PROGRESSIVE_BLUR_REACH, R.string.island_progressive_blur_reach_title, SettingsRepository::getIslandProgressiveBlurReach, SettingsRepository::setIslandProgressiveBlurReach))
    }
    with(AutomationGroup(R.string.island_section_duration)) {
        add(toggle(SettingsRepository.KEY_ISLAND_TIMEOUT_AFTER_MARQUEE, R.string.island_timeout_after_marquee_title, SettingsRepository::isIslandTimeoutAfterMarqueeEnabled, SettingsRepository::setIslandTimeoutAfterMarqueeEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_CATCH_UP_ENABLED, R.string.island_catch_up_title, SettingsRepository::isIslandCatchUpEnabled, SettingsRepository::setIslandCatchUpEnabled, dependencies = setOf(SettingsRepository.KEY_ISLAND_SHOW_NOTIFICATIONS, SettingsRepository.KEY_ISLAND_NOTIF_HUB), canEnable = AppAutomationGuards::notificationFeature, canDisable = AppAutomationGuards::hubDisabled))
        add(long(SettingsRepository.KEY_ISLAND_TIMEOUT_MS, R.string.island_timeout_title, SettingsRepository::getIslandTimeoutMs, SettingsRepository::setIslandTimeoutMs))
        add(long(SettingsRepository.KEY_ISLAND_EXPANDED_TIMEOUT_MS, R.string.island_expanded_timeout_title, SettingsRepository::getIslandExpandedTimeoutMs, SettingsRepository::setIslandExpandedTimeoutMs))
        add(long(SettingsRepository.KEY_ISLAND_CATCH_UP_TIMEOUT_MS, R.string.island_catch_up_timeout_title, SettingsRepository::getIslandCatchUpStoredMs, SettingsRepository::setIslandCatchUpTimeoutMs))
        add(toggle(SettingsRepository.KEY_ISLAND_NOTIF_TOUCH_PAUSE, R.string.island_touch_pause,
            { it.getBoolean(SettingsRepository.KEY_ISLAND_NOTIF_TOUCH_PAUSE, com.sameerasw.essentials.data.repository.ForkNotificationSettings.DEFAULT_TOUCH_PAUSE) },
            { repo, value -> repo.putBoolean(SettingsRepository.KEY_ISLAND_NOTIF_TOUCH_PAUSE, value) }))
    }
    with(AutomationGroup(R.string.island_tab_section_behavior)) {
        add(toggle(SettingsRepository.KEY_ISLAND_HIDE_ON_SHADE, R.string.island_hide_on_shade_title, SettingsRepository::isIslandHideOnShadeEnabled, SettingsRepository::setIslandHideOnShadeEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_KEEP_ON_LANDSCAPE, R.string.island_keep_on_landscape_title, SettingsRepository::isIslandKeepOnLandscapeEnabled, SettingsRepository::setIslandKeepOnLandscapeEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_HIDE_IN_OWNER_APP, R.string.island_hide_in_owner_app_title, SettingsRepository::isIslandHideInOwnerAppEnabled, SettingsRepository::setIslandHideInOwnerAppEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_HIDE_MEDIA_IN_OWNER_APP, R.string.island_hide_media_in_owner_app_title, SettingsRepository::isIslandHideMediaInOwnerAppEnabled, SettingsRepository::setIslandHideMediaInOwnerAppEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_DISABLE_INTERACTIONS_IN_FULLSCREEN, R.string.disable_interactions_in_full_screen_title, SettingsRepository::isIslandDisableInteractionsInFullscreenEnabled, SettingsRepository::setIslandDisableInteractionsInFullscreenEnabled))
        add(integer(SettingsRepository.KEY_ISLAND_MAX_ITEMS, R.string.island_max_items_title, SettingsRepository::getIslandMaxItems, SettingsRepository::setIslandMaxItems))
        add(choice(SettingsRepository.KEY_ISLAND_SHOW_WHEN, R.string.island_show_when_title, SettingsRepository::getIslandShowWhen, SettingsRepository::setIslandShowWhen, listOf(
            AppAutomationChoice("unlocked", R.string.island_show_when_unlocked),
            AppAutomationChoice("screen_on", R.string.island_show_when_screen_on),
            AppAutomationChoice("always", R.string.island_show_when_always),
        )))
        add(toggle(SettingsRepository.KEY_ISLAND_KEEP_IN_FULLSCREEN, R.string.island_hide_in_fullscreen_title,
            { !it.isIslandKeepInFullscreenEnabled() }, { repo, hide -> repo.setIslandKeepInFullscreenEnabled(!hide) }, id = "island_hide_in_fullscreen"))
    }
    with(AutomationGroup(R.string.island_bubbles_layout_section)) {
        add(toggle(SettingsRepository.KEY_ISLAND_SECONDARY_BUBBLE, R.string.island_secondary_bubble_title, SettingsRepository::isIslandSecondaryBubbleEnabled, SettingsRepository::setIslandSecondaryBubbleEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SECONDARY_BUBBLE_SPLIT, R.string.island_secondary_bubble_split_title, SettingsRepository::isIslandSecondaryBubbleSplitEnabled, SettingsRepository::setIslandSecondaryBubbleSplitEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_ATTACHMENTS, R.string.island_attachments_title, SettingsRepository::isIslandAttachmentsEnabled, SettingsRepository::setIslandAttachmentsEnabled))
        add(integer(SettingsRepository.KEY_ISLAND_NOTIF_HUB_ICONS, R.string.island_secondary_bubbles_count_title, SettingsRepository::getIslandNotifHubIcons, SettingsRepository::setIslandNotifHubIcons))
        add(choice(SettingsRepository.KEY_ISLAND_SECONDARY_BUBBLE_SIDE, R.string.island_secondary_bubble_side_title, SettingsRepository::getIslandSecondaryBubbleSide, SettingsRepository::setIslandSecondaryBubbleSide, listOf(
            AppAutomationChoice("left", R.string.island_camera_position_left),
            AppAutomationChoice("right", R.string.island_camera_position_right),
        )))
        add(choice(SettingsRepository.KEY_ISLAND_LIVE_ORDER, R.string.island_live_order_title, SettingsRepository::getIslandLiveOrder, SettingsRepository::setIslandLiveOrder, listOf(
            AppAutomationChoice("recent", R.string.island_live_order_recent),
            AppAutomationChoice("priority", R.string.island_live_order_priority),
        )))
    }
    with(AutomationGroup(R.string.island_section_interactions)) {
        add(toggle(SettingsRepository.KEY_ISLAND_TAP_TO_OPEN_EXPANDED, R.string.island_tap_to_open_expanded_title, SettingsRepository::isIslandTapToOpenExpandedEnabled, SettingsRepository::setIslandTapToOpenExpandedEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_DISMISS_ON_OUTSIDE, R.string.island_dismiss_on_outside_title, SettingsRepository::isIslandDismissOnOutsideEnabled, SettingsRepository::setIslandDismissOnOutsideEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_GESTURE_HINTS, R.string.island_gesture_hints_title, SettingsRepository::isIslandGestureHintsEnabled, SettingsRepository::setIslandGestureHintsEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_LIKE_WHILE_PLAYING, R.string.island_like_while_playing_title, SettingsRepository::isIslandLikeWhilePlayingEnabled, SettingsRepository::setIslandLikeWhilePlayingEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SLIDE_TRACK, R.string.duo_action_horizontal_slide_track, SettingsRepository::isIslandSlideTrackEnabled, SettingsRepository::setIslandSlideTrackEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SLIDE_INVERT_DIRECTION, R.string.duo_slide_mirror_direction_title, SettingsRepository::isIslandSlideInvertDirectionEnabled, SettingsRepository::setIslandSlideInvertDirection))
        add(toggle(SettingsRepository.KEY_ISLAND_DISMISSIBLE, R.string.island_dismissible_title, SettingsRepository::isIslandDismissibleEnabled, SettingsRepository::setIslandDismissibleEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SWIPE_SWITCH_BUBBLES, R.string.island_swipe_switch_bubbles_title, SettingsRepository::isIslandSwipeSwitchBubblesEnabled, SettingsRepository::setIslandSwipeSwitchBubblesEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_ALWAYS_GESTURES, R.string.island_always_gestures_title, SettingsRepository::isIslandAlwaysGesturesEnabled, SettingsRepository::setIslandAlwaysGesturesEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_ALWAYS_GESTURES_PORTRAIT_ONLY, R.string.island_always_gestures_portrait_only_title, SettingsRepository::isIslandAlwaysGesturesPortraitOnlyEnabled, SettingsRepository::setIslandAlwaysGesturesPortraitOnlyEnabled))
        add(choice(SettingsRepository.KEY_ISLAND_DISMISS_DIRECTION, R.string.island_dismiss_direction_title, SettingsRepository::getIslandDismissDirection, SettingsRepository::setIslandDismissDirection, listOf(
            AppAutomationChoice("horizontal", R.string.island_dismiss_direction_horizontal),
            AppAutomationChoice("down", R.string.island_dismiss_direction_down),
        )))
        add(choice(SettingsRepository.KEY_ISLAND_SLIDE_MODE, R.string.duo_action_horizontal_slide_title, SettingsRepository::getIslandSlideMode, SettingsRepository::setIslandSlideMode, listOf(
            AppAutomationChoice("none", R.string.duo_action_horizontal_slide_none),
            AppAutomationChoice("volume", R.string.duo_action_horizontal_slide_volume),
            AppAutomationChoice("brightness", R.string.duo_action_horizontal_slide_brightness),
            AppAutomationChoice("sound_mode", R.string.duo_action_horizontal_slide_sound_mode),
        )))
    }
}
