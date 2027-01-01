package pl.nes0x.nesland.diagnostics

import com.sameerasw.essentials.domain.registry.islandSourceLabels
import com.sameerasw.essentials.island.model.IslandHardwareBlock
import com.sameerasw.essentials.island.plugins.alarm.AlarmReadStatus
import com.sameerasw.essentials.island.plugins.flashlight.IslandFlashlightStatus
import com.sameerasw.essentials.island.plugins.navigation.IslandNavigationStatus
import com.sameerasw.essentials.island.plugins.timer.IslandTimerStatus
import com.sameerasw.essentials.island.ui.IslandBackdropBlurSupport
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import com.sameerasw.essentials.ui.features.display.hardwareBlockReasonRes
import pl.nes0x.nesland.R

internal const val ISLAND_ISSUES_FEATURE_ID = "Island issues"

internal enum class HealthAction { NONE, PERMISSIONS, ACCESSIBILITY_SETTINGS, NOTIFICATION_SETTINGS, ALARM, PRIVILEGED_MODE, SOURCES, PROVIDERS, TIMER, NAVIGATION, NFC, VISUALS, SOUND, COMPATIBILITY, NOTIFICATIONS, CARDS }

internal data class IslandIssue(
    val id: String,
    val severity: MessageSeverity,
    val title: Int,
    val detail: Int,
    val resolution: Int,
    val action: HealthAction = HealthAction.NONE,
    val permissions: List<String> = emptyList(),
    val affectedSources: Set<String> = emptySet(),
)

internal data class IslandHealthFacts(
    val enabled: Boolean,
    val paused: Boolean = false,
    val recoveryProblem: Int? = null,
    val accessibility: Boolean = false,
    val accessibilityConnected: Boolean? = null,
    val notificationAccess: Boolean = false,
    val notificationConnected: Boolean? = null,
    val configured: Set<String> = emptySet(),
    val missingSourcePermissions: Set<String> = emptySet(),
    val blockedHardware: Map<String, IslandHardwareBlock> = emptyMap(),
    val flashlight: IslandFlashlightStatus = IslandFlashlightStatus.Idle,
    val flashlightPrivilegedOffFailed: Boolean = false,
    val timer: IslandTimerStatus = IslandTimerStatus.Idle,
    val navigation: IslandNavigationStatus = IslandNavigationStatus.Idle,
    val blur: IslandBackdropBlurSupport.Status? = null,
    val hapticReason: Int? = null,
    val nfcDisable: Boolean = false,
    val nfcAccess: Boolean = false,
    val nfcDisableFailed: Boolean = false,
    val privilegedAccess: Boolean = false,
    val usageAccess: Boolean = false,
    val headsUpSuppressed: Boolean = false,
    val headsUpState: Int? = null,
    val secureSettings: Boolean = false,
    val learnedRules: Int = 0,
    val alarmRelevant: Boolean = false,
    val alarmStatus: AlarmReadStatus = AlarmReadStatus.NOT_CHECKED,
    val unverifiedProviders: Int = 0,
    val blockedCards: Int = 0,
    val competingAccessibility: Boolean = false,
)

internal data class IslandHealth(val issues: List<IslandIssue>) {
    val errors = issues.count { it.severity == MessageSeverity.Error }
    val warnings = issues.count { it.severity == MessageSeverity.Warning }
}

/** A read-only diagnosis of actual capabilities and configured features, not a list of idle sources. */
internal object IslandHealthEvaluator {
    val notificationSources = setOf("notifications", "live_updates", "google_sports", "timer", "navigation", "media")
    private val sourcePermissions = mapOf(
        "calls" to listOf("READ_PHONE_STATE", "ANSWER_PHONE_CALLS", "READ_CONTACTS"),
        "calendar" to listOf("READ_CALENDAR"),
        "devices" to listOf("BLUETOOTH_CONNECT", "BLUETOOTH_SCAN"),
    )

    fun available(f: IslandHealthFacts, eligible: Set<String>): Set<String> {
        if (!f.enabled || f.paused || !f.accessibility || f.accessibilityConnected == false) return emptySet()
        return eligible.filterTo(mutableSetOf()) { source ->
            source !in f.blockedHardware && source !in f.missingSourcePermissions &&
                (source !in notificationSources || (f.notificationAccess && f.notificationConnected != false)) &&
                (source != "flashlight" || !f.flashlight.unavailable)
        }
    }

    fun evaluate(f: IslandHealthFacts): IslandHealth = IslandHealth(buildList {
        fun issue(id: String, severity: MessageSeverity, title: Int, detail: Int, resolution: Int,
            action: HealthAction = HealthAction.NONE, permissions: List<String> = emptyList(),
            affectedSources: Set<String> = emptySet()) {
            add(IslandIssue(id, severity, title, detail, resolution, action, permissions, affectedSources))
        }
        val error = MessageSeverity.Error
        val warning = MessageSeverity.Warning
        val info = MessageSeverity.Information
        if (!f.enabled) {
            issue("disabled", info, R.string.island_title, R.string.health_island_disabled, R.string.health_enable_island)
            return@buildList
        }
        if (f.paused) {
            if (f.recoveryProblem != null) issue("compatibility_recovery", error, R.string.compatibility_title,
                f.recoveryProblem, R.string.health_resume_island, HealthAction.COMPATIBILITY)
            else issue("paused", info, R.string.compatibility_title, R.string.health_paused, R.string.health_resume_island, HealthAction.COMPATIBILITY)
            return@buildList
        }
        if (!f.accessibility) {
            issue("accessibility", error, R.string.perm_accessibility_title, R.string.island_status_accessibility_missing,
                R.string.health_grant_permissions, HealthAction.PERMISSIONS, listOf("ACCESSIBILITY"))
        } else if (f.accessibilityConnected == false) {
            issue("accessibility_connection", error, R.string.perm_accessibility_title, R.string.health_service_disconnected,
                R.string.health_reconnect_accessibility, HealthAction.ACCESSIBILITY_SETTINGS)
        }

        val needsNotification = f.configured.intersect(notificationSources)
        if (needsNotification.isNotEmpty() || f.learnedRules > 0) {
            if (!f.notificationAccess) {
                issue("notifications", error, R.string.perm_notif_listener_title, R.string.island_status_notification_access_missing,
                    R.string.health_grant_permissions, HealthAction.PERMISSIONS, listOf("NOTIFICATION_LISTENER"), needsNotification)
            } else if (f.notificationConnected == false) {
                issue("notifications_connection", warning, R.string.perm_notif_listener_title, R.string.health_notification_disconnected,
                    R.string.health_reconnect_listener, HealthAction.NOTIFICATION_SETTINGS, affectedSources = needsNotification)
            }
        }
        f.blockedHardware.forEach { (source, block) ->
            val restrictedFlashlight = source == "flashlight" && block == IslandHardwareBlock.FlashlightSafetyRestriction
            issue("hardware:$source", warning, islandSourceLabels.getValue(source).title, hardwareBlockReasonRes(block),
                if (restrictedFlashlight) R.string.health_flashlight_privileged_resolution else R.string.health_hardware_resolution,
                if (restrictedFlashlight) HealthAction.PRIVILEGED_MODE else HealthAction.SOURCES)
        }
        f.missingSourcePermissions.minus(f.blockedHardware.keys).forEach { source ->
            val permissions = sourcePermissions[source] ?: return@forEach
            issue("permission:$source", warning, islandSourceLabels.getValue(source).title, R.string.island_source_permission_required,
                R.string.health_grant_permissions, HealthAction.PERMISSIONS, permissions)
        }
        if ("flashlight" in f.configured && "flashlight" !in f.blockedHardware) {
            when (f.flashlight) {
                IslandFlashlightStatus.CannotObserve -> issue("torch", error, R.string.feat_flashlight_title,
                    R.string.island_flashlight_observation_failed, R.string.health_flashlight_resolution, HealthAction.SOURCES)
                IslandFlashlightStatus.ReadOnlyUnavailable -> if (!f.flashlightPrivilegedOffFailed) issue("torch_read_only", warning, R.string.feat_flashlight_title,
                    R.string.island_flashlight_read_only_unavailable, R.string.health_flashlight_read_only_resolution, HealthAction.SOURCES)
                IslandFlashlightStatus.Unavailable -> issue("torch", warning, R.string.feat_flashlight_title,
                    R.string.island_flashlight_unavailable, R.string.health_flashlight_resolution, HealthAction.SOURCES)
                IslandFlashlightStatus.NoFlash, IslandFlashlightStatus.BlockedByDevice -> issue("torch", warning, R.string.feat_flashlight_title,
                    if (f.flashlight == IslandFlashlightStatus.NoFlash) R.string.island_flashlight_no_flash else R.string.island_flashlight_device_blocked,
                    R.string.health_hardware_resolution, HealthAction.SOURCES)
                else -> Unit
            }
        }
        if ("flashlight" in f.configured && "flashlight" !in f.blockedHardware && f.flashlightPrivilegedOffFailed) {
            issue("torch_privileged_off", warning, R.string.feat_flashlight_title,
                R.string.island_flashlight_privileged_off_failed, R.string.health_flashlight_privileged_off_resolution, HealthAction.SOURCES)
        }
        if (f.notificationAccess && f.notificationConnected != false && "timer" in f.configured && f.timer == IslandTimerStatus.Filtered) issue("timer_filters", info,
            R.string.island_show_timers_title, R.string.island_timers_filtered, R.string.health_review_filters, HealthAction.TIMER)
        if (f.notificationAccess && f.notificationConnected != false && "navigation" in f.configured && f.navigation == IslandNavigationStatus.HiddenInAndroidAuto) issue("navigation_auto", info,
            R.string.island_show_navigation_title, R.string.island_navigation_android_auto_hidden, R.string.health_review_filters, HealthAction.NAVIGATION)

        val blurReason = when (f.blur) {
            IslandBackdropBlurSupport.Status.UnsupportedOs -> R.string.island_backdrop_blur_unavailable_os
            IslandBackdropBlurSupport.Status.WindowBlurDisabled -> R.string.island_backdrop_blur_unavailable_disabled
            IslandBackdropBlurSupport.Status.ApiUnavailable -> R.string.island_backdrop_blur_unavailable_api
            else -> null
        }
        blurReason?.let {
            issue("blur", warning, R.string.island_backdrop_blur_title, it,
                R.string.health_blur_resolution, HealthAction.VISUALS)
        }
        f.hapticReason?.let {
            issue("haptics", warning, R.string.island_haptics_title, it, R.string.health_haptics_resolution,
                if (it == R.string.island_haptics_system_disabled_desc) HealthAction.SOUND else HealthAction.NONE)
        }
        val nfcControl = "nfc" in f.configured && "nfc" !in f.blockedHardware && f.nfcDisable
        if (nfcControl && !f.nfcAccess) issue("nfc_access", warning,
            R.string.island_show_nfc_title, R.string.nfc_access_help, R.string.health_privilege_resolution,
            if (f.privilegedAccess) HealthAction.PRIVILEGED_MODE else HealthAction.PERMISSIONS,
            if (f.privilegedAccess) emptyList() else listOf("SHIZUKU"))
        if (nfcControl && f.nfcAccess && f.nfcDisableFailed) issue("nfc_failure", error,
            R.string.island_show_nfc_title, R.string.nfc_disable_failed, R.string.health_nfc_retry, HealthAction.NFC)
        if ("hotspot" in f.configured && (!f.privilegedAccess || !f.usageAccess)) issue("hotspot_details", warning,
            R.string.island_show_hotspot_title, R.string.health_hotspot_details, R.string.health_grant_permissions,
            HealthAction.PERMISSIONS, buildList { if (!f.privilegedAccess) add("SHIZUKU"); if (!f.usageAccess) add("USAGE_STATS") })
        if (f.headsUpSuppressed && f.headsUpState != 0 && f.headsUpState != null) {
            issue("heads_up", warning, R.string.island_suppress_system_heads_up_title, R.string.health_heads_up_active,
                R.string.health_heads_up_resolution, if (!f.secureSettings && !f.privilegedAccess) HealthAction.PERMISSIONS else HealthAction.NOTIFICATIONS,
                if (!f.secureSettings && !f.privilegedAccess) listOf("WRITE_SECURE_SETTINGS", "SHIZUKU") else emptyList())
        } else if (f.headsUpSuppressed && f.headsUpState == null && !f.secureSettings && !f.privilegedAccess) {
            issue("heads_up_access", warning, R.string.island_suppress_system_heads_up_title, R.string.health_heads_up_access,
                R.string.health_heads_up_resolution, HealthAction.PERMISSIONS, listOf("WRITE_SECURE_SETTINGS", "SHIZUKU"))
        }
        if (f.alarmRelevant) when (f.alarmStatus) {
            AlarmReadStatus.SHIZUKU_REQUIRED -> issue("alarm_access", warning, R.string.island_show_alarm_title,
                R.string.health_alarm_missing_access, R.string.health_privilege_resolution, HealthAction.PRIVILEGED_MODE)
            AlarmReadStatus.PROFILE_UNVERIFIED -> issue("alarm_profile", warning, R.string.island_show_alarm_title,
                R.string.health_alarm_profile, R.string.health_alarm_resolution, HealthAction.ALARM)
            AlarmReadStatus.NO_CLOCK_APP -> issue("alarm_clock", warning, R.string.island_show_alarm_title,
                R.string.health_alarm_no_clock, R.string.health_alarm_resolution, HealthAction.ALARM)
            AlarmReadStatus.READ_FAILED -> issue("alarm_read", warning, R.string.island_show_alarm_title,
                R.string.health_alarm_read_failed, R.string.health_alarm_resolution, HealthAction.ALARM)
            AlarmReadStatus.NO_VERIFIED_ALARM -> issue("alarm_unverified", info, R.string.island_show_alarm_title,
                R.string.health_alarm_no_verified, R.string.health_alarm_resolution, HealthAction.ALARM)
            else -> Unit
        }
        if (f.unverifiedProviders > 0) issue("providers", warning, R.string.health_providers, R.string.health_providers_problem,
            R.string.health_providers_resolution, HealthAction.PROVIDERS)
        if (f.blockedCards > 0 && f.accessibilityConnected == true) issue("cards", warning, R.string.card_diag_title,
            R.string.health_cards_problem, R.string.health_cards_resolution, HealthAction.CARDS)
        if (f.competingAccessibility) issue("competing", warning, R.string.health_conflict_title,
            R.string.health_conflict_detail, R.string.health_conflict_resolution, HealthAction.ACCESSIBILITY_SETTINGS)
    })
}
