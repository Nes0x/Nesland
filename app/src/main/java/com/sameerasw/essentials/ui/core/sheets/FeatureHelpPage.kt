package com.sameerasw.essentials.ui.core.sheets

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import pl.nes0x.nesland.R
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.domain.model.AppPermission
import com.sameerasw.essentials.domain.model.Feature
import com.sameerasw.essentials.domain.registry.FeatureRegistry
import com.sameerasw.essentials.ui.features.display.*

/** Permissions describe the effect of this page, not access to the settings editor itself. */
internal data class HelpPermissions(
    val required: List<String> = emptyList(),
    val optional: List<String> = emptyList(),
) {
    fun distinct(): HelpPermissions {
        fun distinctKeys(keys: List<String>) = keys.mapNotNull { AppPermission.fromKey(it) }.distinctBy { it.name }
        val requiredPermissions = distinctKeys(required)
        val optionalPermissions = distinctKeys(optional).filterNot { it in requiredPermissions }
        // Keep the original root/shizuku choice when a feature declares it dynamically.
        return HelpPermissions(
            requiredPermissions.map { permission -> required.first { AppPermission.fromKey(it) == permission } },
            optionalPermissions.map { permission -> optional.first { AppPermission.fromKey(it) == permission } },
        )
    }

    operator fun plus(other: HelpPermissions) = HelpPermissions(required + other.required, optional + other.optional).distinct()
}

internal data class FeatureHelpPage(
    val title: String,
    @DrawableRes val iconRes: Int,
    @StringRes val descriptionRes: Int,
    val link: DeepLinkTarget,
    val permissions: HelpPermissions = HelpPermissions(),
)

internal object HelpPermissionPolicy {
    private val islandDisplay = HelpPermissions(required = listOf("ACCESSIBILITY"))
    private val notificationSource = HelpPermissions(required = listOf("NOTIFICATION_LISTENER"))
    private val optionalCalendar = listOf("READ_CALENDAR")
    private val optionalDevices = listOf("BLUETOOTH_CONNECT", "BLUETOOTH_SCAN")
    private val optionalBrief = listOf("NOTIFICATION_LISTENER", "LOCATION", "BACKGROUND_LOCATION") + optionalCalendar + optionalDevices

    fun forFeature(feature: Feature): HelpPermissions {
        val listed = HelpPermissions(feature.permissionKeys, feature.optionalPermissionKeys)
        val display = when (feature.id) {
            ISLAND_ELEMENTS_FEATURE_ID -> islandDisplay + HelpPermissions(optional = listOf("NOTIFICATION_LISTENER", "READ_PHONE_STATE", "READ_CONTACTS") + optionalCalendar + optionalDevices)
            ISLAND_PLACEMENT_FEATURE_ID, ISLAND_VISUALS_FEATURE_ID, ISLAND_DURATION_FEATURE_ID,
            ISLAND_HAPTICS_FEATURE_ID, ISLAND_INTERACTIONS_FEATURE_ID, ISLAND_BEHAVIOR_FEATURE_ID -> islandDisplay
            ISLAND_BRIEF_FEATURE_ID -> islandDisplay + HelpPermissions(optional = optionalBrief)
            ISLAND_MEDIA_FEATURE_ID -> islandDisplay + notificationSource
            ISLAND_NOTIFICATIONS_FEATURE_ID -> islandDisplay + notificationSource +
                HelpPermissions(optional = listOf("SENSITIVE_NOTIFICATIONS", "WRITE_SECURE_SETTINGS"))
            else -> HelpPermissions()
        }
        return (listed + display).distinct()
    }

    fun forRulePage(@StringRes title: Int, sourceId: String? = null): HelpPermissions {
        if (sourceId != null) return forSource(sourceId)
        return when (title) {
            R.string.island_sources_title -> forFeature(FeatureRegistry.ALL_FEATURES.first { it.id == ISLAND_ELEMENTS_FEATURE_ID })
            R.string.island_rule_check -> HelpPermissions() // A simulation reads no live source.
            R.string.island_settings_daily_summary -> islandDisplay + HelpPermissions(optional = optionalBrief)
            R.string.island_defaults_visibility_title -> islandDisplay + HelpPermissions(optional = listOf("WRITE_SECURE_SETTINGS"))
            R.string.island_defaults_bubbles_title -> islandDisplay + HelpPermissions(optional = listOf("NOTIFICATION_LISTENER"))
            else -> islandDisplay
        }
    }

    fun forSource(sourceId: String): HelpPermissions {
        fun feature(id: String): HelpPermissions =
            FeatureRegistry.ALL_FEATURES.firstOrNull { it.id == id }?.let(::forFeature) ?: HelpPermissions()

        val source = when (sourceId) {
            "notifications" -> notificationSource + HelpPermissions(optional = listOf("SENSITIVE_NOTIFICATIONS"))
            "navigation", "timer", "media", "live_updates" -> notificationSource
            "calls" -> HelpPermissions(optional = listOf("NOTIFICATION_LISTENER", "READ_PHONE_STATE", "ANSWER_PHONE_CALLS", "READ_CONTACTS"))
            "travel" -> feature("Location reached")
            "caffeinate" -> feature("Caffeinate")
            "conscious_gate" -> feature("Conscious gate")
            "calendar" -> HelpPermissions(required = optionalCalendar)
            "devices" -> HelpPermissions(optional = optionalDevices)
            "brief" -> HelpPermissions(optional = optionalBrief)
            else -> HelpPermissions()
        }
        return islandDisplay + source
    }
}
