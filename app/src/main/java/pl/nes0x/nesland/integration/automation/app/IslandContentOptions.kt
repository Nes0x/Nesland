package pl.nes0x.nesland.integration.automation.app

import com.sameerasw.essentials.domain.model.FinalWindow
import com.sameerasw.essentials.domain.model.ScoreField
import com.sameerasw.essentials.domain.model.SportsOptions
import com.sameerasw.essentials.domain.model.SportsTap
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.utils.PermissionUtils
import com.sameerasw.essentials.utils.ClockAppPreference
import com.sameerasw.essentials.utils.ClockLauncher
import pl.nes0x.nesland.R

internal fun islandContentOptions(): List<AppAutomationSetting> = buildList {
    add(AppAutomationSetting(
        ClockAppPreference.KEY, R.string.island_clock_app_title, R.string.island_tab_section_elements,
        setOf(ClockAppPreference.KEY),
        AppAutomationValue.Text(ClockAppPreference.MAX_LENGTH, ClockAppPreference::isValid),
        { SettingsRepository(it).getIslandClockApp() },
        { context, raw -> SettingsRepository(context).setIslandClockApp(raw) },
        available = ClockLauncher::isAvailable,
    ))
    with(AutomationGroup(R.string.island_tab_section_elements)) {
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_CALLS, R.string.island_show_calls_title, SettingsRepository::isIslandShowCallsEnabled, SettingsRepository::setIslandShowCallsEnabled, canEnable = PermissionUtils::hasCallPermissions))
        add(toggle(SettingsRepository.KEY_ISLAND_NOTIF_KEEP_PROGRESS, R.string.island_progress_notifications_title, SettingsRepository::isIslandNotifKeepProgressEnabled, SettingsRepository::setIslandNotifKeepProgressEnabled, canEnable = PermissionUtils::hasNotificationListenerPermission))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_NOTIFICATIONS, R.string.island_notification_source_title, SettingsRepository::isIslandShowNotificationsEnabled, SettingsRepository::setIslandShowNotificationsEnabled, canEnable = PermissionUtils::hasNotificationListenerPermission))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_TIME_BATTERY, R.string.island_show_time_title, SettingsRepository::isIslandShowTimeBatteryEnabled, SettingsRepository::setIslandShowTimeBatteryEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_BATTERY, R.string.island_show_battery_title, SettingsRepository::isIslandShowBatteryEnabled, SettingsRepository::setIslandShowBatteryEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_FLASHLIGHT, R.string.feat_flashlight_title, SettingsRepository::isIslandShowFlashlightEnabled, SettingsRepository::setIslandShowFlashlightEnabled, canEnable = AppAutomationGuards::flashlight))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_TIMERS, R.string.island_show_timers_title, SettingsRepository::isIslandShowTimersEnabled, SettingsRepository::setIslandShowTimersEnabled, canEnable = PermissionUtils::hasNotificationListenerPermission))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_MEDIA, R.string.duo_show_media_title, SettingsRepository::isIslandShowMediaEnabled, SettingsRepository::setIslandShowMediaEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_CONSCIOUS_GATE, R.string.feat_conscious_gate_title, SettingsRepository::isIslandShowConsciousGateEnabled, SettingsRepository::setIslandShowConsciousGateEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_CAFFEINATE, R.string.feat_caffeinate_title, SettingsRepository::isIslandShowCaffeinateEnabled, SettingsRepository::setIslandShowCaffeinateEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_TRAVEL, R.string.feat_location_reached_title, SettingsRepository::isIslandShowTravelEnabled, SettingsRepository::setIslandShowTravelEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_CALENDAR, R.string.status_glance_show_calendar_title, SettingsRepository::isIslandShowCalendarEnabled, SettingsRepository::setIslandShowCalendarEnabled, canEnable = PermissionUtils::hasReadCalendarPermission))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_SOUND_MODE, R.string.island_show_sound_mode_title, SettingsRepository::isIslandShowSoundModeEnabled, SettingsRepository::setIslandShowSoundModeEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_NETWORK, R.string.island_show_network_title, SettingsRepository::isIslandShowNetworkEnabled, SettingsRepository::setIslandShowNetworkEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_ALARM, R.string.island_show_alarm_title, SettingsRepository::isIslandShowAlarmEnabled, SettingsRepository::setIslandShowAlarmEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_NAVIGATION, R.string.island_show_navigation_title, SettingsRepository::isIslandShowNavigationEnabled, SettingsRepository::setIslandShowNavigationEnabled, canEnable = PermissionUtils::hasNotificationListenerPermission))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_NFC, R.string.island_show_nfc_title, SettingsRepository::isIslandShowNfcEnabled, SettingsRepository::setIslandShowNfcEnabled, canEnable = AppAutomationGuards::nfc))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_OTHER_PROFILE, R.string.island_show_other_profile_title, SettingsRepository::isIslandShowOtherProfileEnabled, SettingsRepository::setIslandShowOtherProfileEnabled))
        ScoreField.entries.forEach { field ->
            add(toggle(field.key, field.label, { field in it.sportsOptions().fields },
                { repo, enabled -> repo.setSportsField(field, enabled) },
                dependencies = ScoreField.entries.map { it.key }.toSet(),
                canDisable = { SettingsRepository(it).sportsOptions().fields != setOf(field) }))
        }
        add(toggle(SportsOptions.FINISHED, R.string.sports_finished,
            { it.sportsOptions().showFinished }, SettingsRepository::setSportsFinished))
        add(choice(SportsTap.KEY, R.string.sports_tap, { it.sportsOptions().tap.wire },
            { repo, raw -> repo.setSportsTap(SportsTap.entries.first { it.wire == raw }) },
            SportsTap.entries.map { AppAutomationChoice(it.wire, it.label) }))
        add(choice(FinalWindow.KEY, R.string.sports_duration, { it.sportsOptions().window.wire },
            { repo, raw -> repo.setSportsWindow(FinalWindow.entries.first { it.wire == raw }) },
            FinalWindow.entries.map { AppAutomationChoice(it.wire, it.label) }))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_GOOGLE_SPORTS, R.string.island_show_google_sports_title, SettingsRepository::isIslandShowGoogleSportsEnabled, SettingsRepository::setIslandShowGoogleSportsEnabled, canEnable = PermissionUtils::hasNotificationListenerPermission))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_HOTSPOT, R.string.island_show_hotspot_title, SettingsRepository::isIslandShowHotspotEnabled, SettingsRepository::setIslandShowHotspotEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_DEVICE_STATE, R.string.island_show_device_state_title, SettingsRepository::isIslandShowDeviceStateEnabled, SettingsRepository::setIslandShowDeviceStateEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_STARLINK, R.string.island_show_starlink_title, SettingsRepository::isIslandShowStarlinkEnabled, SettingsRepository::setIslandShowStarlinkEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_SHOW_DEVICES, R.string.island_show_devices_title, SettingsRepository::isIslandShowDevicesEnabled, SettingsRepository::setIslandShowDevicesEnabled, canEnable = AppAutomationGuards::devices))
    }
    with(AutomationGroup(R.string.island_section_notifications)) {
        add(toggle(SettingsRepository.KEY_ISLAND_NOTIF_HUB, R.string.island_notif_hub_title, SettingsRepository::isIslandNotifHubEnabled, SettingsRepository::setIslandNotifHubEnabled, dependencies = setOf(SettingsRepository.KEY_ISLAND_SHOW_NOTIFICATIONS), canEnable = AppAutomationGuards::notificationFeature))
        add(toggle(SettingsRepository.KEY_ISLAND_NOTIF_HUB_PANEL, R.string.island_notif_hub_panel, SettingsRepository::isIslandNotifHubPanelEnabled, SettingsRepository::setIslandNotifHubPanelEnabled, dependencies = setOf(SettingsRepository.KEY_ISLAND_SHOW_NOTIFICATIONS), canEnable = AppAutomationGuards::notificationFeature))
        add(toggle(SettingsRepository.KEY_ISLAND_NOTIF_SKIP_SILENT, R.string.island_notif_skip_silent_title, SettingsRepository::isIslandNotifSkipSilentEnabled, SettingsRepository::setIslandNotifSkipSilentEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_NOTIF_FOLLOW_DND, R.string.island_notif_follow_dnd_title, SettingsRepository::isIslandNotifFollowDndEnabled, SettingsRepository::setIslandNotifFollowDndEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_NOTIF_SHOW_TIME, R.string.island_notif_show_time_title, SettingsRepository::isIslandNotifShowTimeEnabled, SettingsRepository::setIslandNotifShowTimeEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_LINE_STAGE_ENABLED, R.string.island_line_peek_title, SettingsRepository::isIslandLineStageEnabled, SettingsRepository::setIslandLineStageEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_INLINE_PEEK, R.string.island_inline_peek_title, SettingsRepository::isIslandInlinePeekEnabled, SettingsRepository::setIslandInlinePeekEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_NOTIF_CONVERSATIONS, R.string.island_notif_conversations_title, SettingsRepository::isIslandNotifConversationsEnabled, SettingsRepository::setIslandNotifConversationsEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_NOTIF_QUEUE, R.string.island_notif_queue_title, SettingsRepository::isIslandNotifQueueEnabled, SettingsRepository::setIslandNotifQueueEnabled, dependencies = setOf(SettingsRepository.KEY_ISLAND_SHOW_NOTIFICATIONS, SettingsRepository.KEY_ISLAND_NOTIF_HUB), canEnable = AppAutomationGuards::notificationFeature, canDisable = AppAutomationGuards::hubDisabled))
        add(toggle(SettingsRepository.KEY_ISLAND_OTP_ENABLED, R.string.island_otp_enabled_title, SettingsRepository::isIslandOtpEnabled, SettingsRepository::setIslandOtpEnabled, dependencies = setOf(SettingsRepository.KEY_ISLAND_SHOW_NOTIFICATIONS), canEnable = AppAutomationGuards::notificationFeature))
        add(long(SettingsRepository.KEY_ISLAND_OTP_TIMEOUT_MS, R.string.island_otp_timeout_title, SettingsRepository::getIslandOtpTimeoutMs, SettingsRepository::setIslandOtpTimeoutMs))
        add(choice(SettingsRepository.KEY_ISLAND_NOTIF_GROUP_BADGE_STYLE, R.string.island_notif_group_badge_style, SettingsRepository::getIslandNotifGroupBadgeStyle, SettingsRepository::setIslandNotifGroupBadgeStyle, listOf(
            AppAutomationChoice(SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_OFF, R.string.island_notif_group_badge_off),
            AppAutomationChoice(SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_CONTRAST, R.string.island_notif_group_badge_contrast),
            AppAutomationChoice(SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_ACCENT, R.string.island_notif_group_badge_accent),
        )))
        add(choice(SettingsRepository.KEY_ISLAND_NOTIF_GROUP_BADGE_POSITION, R.string.island_notif_group_badge_position, SettingsRepository::getIslandNotifGroupBadgePosition, SettingsRepository::setIslandNotifGroupBadgePosition, listOf(
            AppAutomationChoice(SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_TOP, R.string.island_notif_group_badge_top),
            AppAutomationChoice(SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_BOTTOM, R.string.island_notif_group_badge_bottom),
        )))
        add(integer(SettingsRepository.KEY_ISLAND_NOTIF_PREVIEW_LINES, R.string.island_notif_preview_lines_title, SettingsRepository::getIslandNotifPreviewLines, SettingsRepository::setIslandNotifPreviewLines))
        add(choice(SettingsRepository.KEY_ISLAND_NOTIF_PEEK_STYLE, R.string.island_notif_condensed_info_title, SettingsRepository::getIslandNotifPeekStyle, SettingsRepository::setIslandNotifPeekStyle, listOf(
            AppAutomationChoice("full", R.string.island_notif_peek_style_full),
            AppAutomationChoice("compact", R.string.island_notif_peek_style_compact),
            AppAutomationChoice("expanded", R.string.island_notif_peek_style_expanded),
        )))
        add(toggle(SettingsRepository.KEY_ISLAND_OTP_TAP_TO_COPY, R.string.island_otp_tap_to_copy_title, SettingsRepository::isIslandOtpTapToCopyEnabled,
            { repo, value -> repo.putBoolean(SettingsRepository.KEY_ISLAND_OTP_TAP_TO_COPY, value) }))
        add(toggle(SettingsRepository.KEY_ISLAND_OTP_DISMISS_AFTER_COPY, R.string.island_otp_dismiss_after_copy_title, SettingsRepository::isIslandOtpDismissAfterCopyEnabled,
            { repo, value -> repo.putBoolean(SettingsRepository.KEY_ISLAND_OTP_DISMISS_AFTER_COPY, value) }))
    }
    with(AutomationGroup(R.string.duo_show_media_title)) {
        add(toggle(SettingsRepository.KEY_ISLAND_MEDIA_PEEK_SONG_CHANGE, R.string.island_media_peek_song_change_title, SettingsRepository::isIslandMediaPeekSongChangeEnabled, SettingsRepository::setIslandMediaPeekSongChangeEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_MEDIA_KEEP_WHEN_PAUSED, R.string.island_media_keep_when_paused_title, SettingsRepository::isIslandMediaKeepWhenPausedEnabled, SettingsRepository::setIslandMediaKeepWhenPausedEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_MEDIA_USE_ART_COLOR, R.string.island_media_use_art_color_title, SettingsRepository::isIslandMediaUseArtColorEnabled, SettingsRepository::setIslandMediaUseArtColorEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_MEDIA_KEEP_EXPANDED, R.string.island_media_keep_expanded_title, SettingsRepository::isIslandMediaKeepExpandedEnabled, SettingsRepository::setIslandMediaKeepExpandedEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_MEDIA_SHOW_PREVIOUS, R.string.island_media_show_previous_title, SettingsRepository::isIslandMediaShowPreviousEnabled, SettingsRepository::setIslandMediaShowPreviousEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_MEDIA_SHOW_LIKE, R.string.island_media_show_like_title, SettingsRepository::isIslandMediaShowLikeEnabled, SettingsRepository::setIslandMediaShowLikeEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_MEDIA_BUBBLE, R.string.island_media_bubble_title, SettingsRepository::isIslandMediaBubbleEnabled, SettingsRepository::setIslandMediaBubbleEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_MEDIA_BUBBLE_WIDE, R.string.island_media_bubble_wide_title, SettingsRepository::isIslandMediaBubbleWideEnabled, SettingsRepository::setIslandMediaBubbleWideEnabled, dependencies = setOf(SettingsRepository.KEY_ISLAND_LIVE_UPDATES_EXPANDED)))
        add(toggle(SettingsRepository.KEY_ISLAND_MEDIA_BUBBLE_FILL_ART, R.string.island_media_bubble_fill_art_title, SettingsRepository::isIslandMediaBubbleFillArtEnabled, SettingsRepository::setIslandMediaBubbleFillArtEnabled))
    }
    with(AutomationGroup(R.string.island_brief_title)) {
        add(toggle(SettingsRepository.KEY_ISLAND_BRIEF_ENABLED, R.string.island_brief_title, SettingsRepository::isIslandBriefEnabled, SettingsRepository::setIslandBriefEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_BRIEF_SHOW_ALARM, R.string.island_brief_show_alarm_title, SettingsRepository::isIslandBriefShowAlarmEnabled, SettingsRepository::setIslandBriefShowAlarmEnabled))
        add(toggle(SettingsRepository.KEY_ISLAND_BRIEF_APP_SEARCH, R.string.island_brief_app_search_title, SettingsRepository::isIslandBriefAppSearchEnabled, SettingsRepository::setIslandBriefAppSearchEnabled))
        add(integer(SettingsRepository.KEY_ISLAND_BRIEF_EVENT_COUNT, R.string.island_brief_event_count_title, SettingsRepository::getIslandBriefEventCount, SettingsRepository::setIslandBriefEventCount))
        add(choice(SettingsRepository.KEY_ISLAND_BRIEF_CAROUSEL_PREFERS, R.string.island_brief_show_below_title, SettingsRepository::getIslandBriefCarouselPrefers, SettingsRepository::setIslandBriefCarouselPrefers, listOf(
            AppAutomationChoice("last", R.string.island_brief_show_below_last),
            AppAutomationChoice("notifications", R.string.island_section_notifications),
            AppAutomationChoice("hidden", R.string.island_brief_show_below_hidden),
        )))
    }
    with(AutomationGroup(R.string.island_progress_notifications_title)) {
        add(integer(SettingsRepository.KEY_ISLAND_LIVE_UPDATES_COUNT, R.string.island_live_updates_count_title, SettingsRepository::getIslandLiveUpdatesCount, SettingsRepository::setIslandLiveUpdatesCount))
    }
    add(AppAutomationSetting(SettingsRepository.KEY_ISLAND_NOTIF_QUICK_GROUP_PREVIEW_COUNT, R.string.panel_quick_group_preview_count,
        R.string.panel_quick, setOf(SettingsRepository.KEY_ISLAND_NOTIF_QUICK_GROUP_PREVIEW_COUNT),
        AppAutomationValue.IntRange(0, 5),
        { SettingsRepository(it).getIslandNotifQuickGroupPreviewCount().toString() },
        { context, raw -> SettingsRepository(context).setIslandNotifQuickGroupPreviewCount(raw.toInt()) }))
}
