/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Utilities
 * File: PermissionUIHelper.kt
 * Description: Builds permission requirement cards and guidance actions for the UI.
 */

package com.sameerasw.essentials.utils

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Context.CLIPBOARD_SERVICE
import android.content.Intent
import android.os.Build
import android.provider.Settings
import pl.nes0x.nesland.R
import com.sameerasw.essentials.domain.model.AppPermission
import com.sameerasw.essentials.domain.registry.PermissionRegistry
import com.sameerasw.essentials.ui.core.sheets.PermissionItem
import com.sameerasw.essentials.viewmodels.MainViewModel
import kotlinx.coroutines.launch

object PermissionUIHelper {
    fun getPermissionItem(
        permission: AppPermission,
        context: Context,
        viewModel: MainViewModel,
        activity: Activity? = null,
    ): PermissionItem? =
        when (permission) {
            AppPermission.ACCESSIBILITY ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_accessibility_desc_common,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isAccessibilityEnabled.value) R.string.label_enabled else R.string.perm_action_enable,
                    action = { PermissionUtils.openAccessibilitySettings(context) },
                    isGranted = viewModel.isAccessibilityEnabled.value,
                )

            AppPermission.WRITE_SECURE_SETTINGS ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_write_secure_desc_common,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isWriteSecureSettingsEnabled.value) R.string.perm_action_granted else R.string.perm_action_copy_adb,
                    action = {
                        val adbCommand = "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"
                        val clipboard = context.getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("adb_command", adbCommand))
                    },
                    secondaryActionLabel = R.string.perm_action_check,
                    secondaryAction = { viewModel.check(context) },
                    isGranted = viewModel.isWriteSecureSettingsEnabled.value,
                    shizukuActionLabel = if (viewModel.isRootEnabled.value) R.string.perm_action_grant_root else R.string.perm_action_grant_shizuku,
                    shizukuActionEnabled =
                        if (viewModel.isRootEnabled.value) {
                            viewModel.isRootAvailable.value
                        } else {
                            ShizukuUtils.hasPermission()
                        },
                    shizukuAction = {
                        if (viewModel.isRootEnabled.value) {
                            if (RootUtils.runCommand("pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS")) {
                                viewModel.check(context)
                            }
                        } else {
                            if (ShizukuUtils.grantWriteSecureSettingsPermission()) {
                                viewModel.check(context)
                            }
                        }
                    },
                    instructions = R.string.perm_write_secure_instructions,
                )

            AppPermission.NOTIFICATION_LISTENER ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_notif_listener_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isNotificationListenerEnabled.value) R.string.perm_action_granted else R.string.perm_action_grant,
                    action = { viewModel.requestNotificationListenerPermission(context) },
                    isGranted = viewModel.isNotificationListenerEnabled.value,
                )

            AppPermission.DRAW_OVERLAYS ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_overlay_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isOverlayPermissionGranted.value) R.string.perm_action_granted else R.string.perm_action_grant,
                    action = { PermissionUtils.openOverlaySettings(context) },
                    isGranted = viewModel.isOverlayPermissionGranted.value,
                )

            AppPermission.WRITE_SETTINGS ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_write_settings_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isWriteSettingsEnabled.value) R.string.perm_action_granted else R.string.perm_action_grant,
                    action = { PermissionUtils.openWriteSettings(context) },
                    isGranted = viewModel.isWriteSettingsEnabled.value,
                )

            AppPermission.NOTIFICATION_POLICY ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_notif_policy_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isNotificationPolicyAccessGranted.value) R.string.perm_action_granted else R.string.perm_action_grant,
                    action = { PermissionUtils.openNotificationPolicySettings(context) },
                    isGranted = viewModel.isNotificationPolicyAccessGranted.value,
                )

            AppPermission.POST_NOTIFICATIONS ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.permission_post_notifications_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isPostNotificationsEnabled.value) R.string.perm_action_granted else R.string.perm_action_grant,
                    action = {
                        if (activity != null) {
                            PermissionUtils.requestPermissionsSafely(
                                activity,
                                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                                103,
                            )
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val intent =
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            context.startActivity(intent)
                        }
                    },
                    isGranted = viewModel.isPostNotificationsEnabled.value,
                )

            AppPermission.READ_PHONE_STATE ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.permission_read_phone_state_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isReadPhoneStateEnabled.value) R.string.perm_action_granted else R.string.perm_action_grant,
                    action = {
                        val target = activity ?: context.findActivity()
                        if (target != null) {
                            val permissions =
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    arrayOf(
                                        android.Manifest.permission.READ_PHONE_STATE,
                                        android.Manifest.permission.ANSWER_PHONE_CALLS,
                                    )
                                } else {
                                    arrayOf(android.Manifest.permission.READ_PHONE_STATE)
                                }
                            PermissionUtils.requestPermissionsSafely(target, permissions, 102)
                        }
                    },
                    isGranted = viewModel.isReadPhoneStateEnabled.value,
                )

            AppPermission.LOCATION ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_location_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isLocationPermissionGranted.value) R.string.perm_action_granted else R.string.perm_action_grant,
                    action = {
                        (activity as? androidx.activity.ComponentActivity)?.let {
                            viewModel.requestLocationPermission(it)
                        }
                    },
                    isGranted = viewModel.isLocationPermissionGranted.value,
                )

            AppPermission.BACKGROUND_LOCATION ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_bg_location_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isBackgroundLocationPermissionGranted.value) R.string.perm_action_granted else R.string.perm_action_grant,
                    action = {
                        (activity as? androidx.activity.ComponentActivity)?.let {
                            viewModel.requestBackgroundLocationPermission(it)
                        }
                    },
                    isGranted = viewModel.isBackgroundLocationPermissionGranted.value,
                )

            AppPermission.SHIZUKU ->
                PermissionItem(
                    iconRes = if (viewModel.isRootEnabled.value) R.drawable.rounded_numbers_24 else permission.iconRes,
                    title = if (viewModel.isRootEnabled.value) R.string.perm_root_title else permission.titleRes,
                    description = if (viewModel.isRootEnabled.value) R.string.perm_root_desc else R.string.perm_shizuku_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel =
                        if (viewModel.isRootEnabled.value) {
                            if (viewModel.isRootPermissionGranted.value) R.string.perm_action_granted else R.string.perm_action_grant
                        } else {
                            if (viewModel.isShizukuPermissionGranted.value) R.string.perm_action_granted else R.string.perm_action_grant
                        },
                    action = {
                        if (viewModel.isRootEnabled.value) {
                            viewModel.check(context)
                        } else {
                            viewModel.requestShizukuPermission()
                        }
                    },
                    isGranted = if (viewModel.isRootEnabled.value) viewModel.isRootPermissionGranted.value else viewModel.isShizukuPermissionGranted.value,
                )

            AppPermission.READ_CALENDAR ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_calendar_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isCalendarPermissionGranted.value) R.string.perm_action_granted else R.string.perm_action_grant,
                    action = {
                        val target = activity ?: context.findActivity()
                        if (target != null) {
                            PermissionUtils.requestPermissionsSafely(
                                target,
                                arrayOf(android.Manifest.permission.READ_CALENDAR),
                                104,
                            )
                        }
                    },
                    isGranted = viewModel.isCalendarPermissionGranted.value,
                )

            AppPermission.USAGE_STATS ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_usage_stats_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isUsageStatsPermissionGranted.value) R.string.perm_action_granted else R.string.perm_action_grant,
                    action = { PermissionUtils.openUsageStatsSettings(context) },
                    isGranted = viewModel.isUsageStatsPermissionGranted.value,
                )

            AppPermission.BLUETOOTH ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_nearby_devices_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isBluetoothPermissionGranted.value) R.string.perm_action_granted else R.string.perm_action_grant,
                    action = {
                        val target = activity ?: context.findActivity()
                        if (target != null) {
                            val permissions =
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    arrayOf(
                                        android.Manifest.permission.BLUETOOTH_CONNECT,
                                        android.Manifest.permission.BLUETOOTH_SCAN,
                                    )
                                } else {
                                    arrayOf(
                                        android.Manifest.permission.BLUETOOTH,
                                        android.Manifest.permission.BLUETOOTH_ADMIN,
                                    )
                                }
                            PermissionUtils.requestPermissionsSafely(target, permissions, 105)
                        }
                    },
                    isGranted = viewModel.isBluetoothPermissionGranted.value,
                )

            AppPermission.REQUEST_INSTALL_PACKAGES -> {
                val isGranted =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.packageManager.canRequestPackageInstalls()
                    } else {
                        true
                    }
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_install_packages_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (isGranted) R.string.perm_action_granted else R.string.perm_action_grant,
                    action = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            val intent =
                                Intent(
                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    android.net.Uri.parse("package:${context.packageName}"),
                                ).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            context.startActivity(intent)
                        }
                    },
                    isGranted = isGranted,
                )
            }

            AppPermission.READ_CONTACTS -> {
                val isGranted =
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.READ_CONTACTS,
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val targetActivity = activity ?: context.findActivity()

                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_contacts_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (isGranted) R.string.perm_action_granted else R.string.perm_action_grant,
                    action = {
                        if (targetActivity != null) {
                            PermissionUtils.requestPermissionsSafely(
                                targetActivity,
                                arrayOf(android.Manifest.permission.READ_CONTACTS),
                                110,
                            )
                        } else {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = android.net.Uri.fromParts("package", context.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    },
                    isGranted = isGranted,
                )
            }

            AppPermission.SENSITIVE_NOTIFICATIONS ->
                PermissionItem(
                    iconRes = permission.iconRes,
                    title = permission.titleRes,
                    description = R.string.perm_sensitive_notifications_desc,
                    dependentFeatures = PermissionRegistry.getFeatures(permission),
                    actionLabel = if (viewModel.isSensitiveNotificationsGranted.value) R.string.perm_action_granted else R.string.perm_action_copy_adb,
                    action = {
                        val adbCommand = "adb shell appops set ${context.packageName} RECEIVE_SENSITIVE_NOTIFICATIONS allow"
                        val clipboard = context.getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("adb_command", adbCommand))
                    },
                    secondaryActionLabel = R.string.perm_action_check,
                    secondaryAction = { viewModel.check(context) },
                    isGranted = viewModel.isSensitiveNotificationsGranted.value,
                    shizukuActionLabel = if (viewModel.isRootEnabled.value) R.string.perm_action_grant_root else R.string.perm_action_grant_shizuku,
                    shizukuActionEnabled =
                        if (viewModel.isRootEnabled.value) {
                            viewModel.isRootAvailable.value
                        } else {
                            ShizukuUtils.hasPermission()
                        },
                    shizukuAction = {
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                            PermissionGrantUtil.grantSensitiveNotifications(context)
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { viewModel.check(context) }
                        }
                    },
                    instructions = R.string.perm_sensitive_notifications_instructions,
                )

            AppPermission.XIAOMI_BACKGROUND_POPUP -> {
                if (!PermissionUtils.isXiaomi) {
                    null
                } else {
                    val granted = PermissionUtils.canStartFromBackgroundOnXiaomi(context)
                    PermissionItem(
                        iconRes = permission.iconRes,
                        title = permission.titleRes,
                        description = R.string.perm_xiaomi_background_popup_desc,
                        dependentFeatures = PermissionRegistry.getFeatures(permission),
                        actionLabel = if (granted) R.string.perm_action_granted else R.string.perm_action_grant,
                        action = { PermissionUtils.openXiaomiPermissionEditor(context) },
                        isGranted = granted,
                    )
                }
            }
        }

    fun getPermissionItem(
        key: String,
        context: Context,
        viewModel: MainViewModel,
        activity: Activity? = null,
    ): PermissionItem? {
        val perm = AppPermission.fromKey(key) ?: return null
        return getPermissionItem(perm, context, viewModel, activity ?: context.findActivity())
    }

    private fun Context.findActivity(): Activity? {
        var ctx: Context? = this
        while (ctx is android.content.ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    @JvmName("getPermissionItemsFromKeys")
    fun getPermissionItems(
        keys: List<String>,
        context: Context,
        viewModel: MainViewModel,
        activity: Activity? = null,
    ): List<PermissionItem> = keys.mapNotNull { getPermissionItem(it, context, viewModel, activity) }.distinctBy { it.title }

    @JvmName("getPermissionItemsFromEnums")
    fun getPermissionItems(
        permissions: List<AppPermission>,
        context: Context,
        viewModel: MainViewModel,
        activity: Activity? = null,
    ): List<PermissionItem> = permissions.mapNotNull { getPermissionItem(it, context, viewModel, activity) }.distinctBy { it.title }

    fun getAllPermissionItems(
        context: Context,
        viewModel: MainViewModel,
        activity: Activity? = null,
    ): List<PermissionItem> {
        val required = PermissionRegistry.requiredPermissions()
        val permissions = AppPermission.entries.filter { it in required }
        return getPermissionItems(permissions, context, viewModel, activity)
    }

    fun searchPermissions(
        context: Context,
        query: String,
        viewModel: MainViewModel,
        activity: Activity? = null,
    ): List<PermissionItem> {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) return emptyList()

        return getAllPermissionItems(context, viewModel, activity).filter { item ->
            val titleStr =
                when (val t = item.title) {
                    is Int -> context.getString(t)
                    is String -> t
                    else -> ""
                }
            val descStr =
                when (val d = item.description) {
                    is Int -> context.getString(d)
                    is String -> d
                    else -> ""
                }
            val dependentFeaturesMatch =
                item.dependentFeatures.any { featureRes ->
                    val featureName =
                        when (featureRes) {
                            is Int -> {
                                try {
                                    context.getString(featureRes)
                                } catch (e: Exception) {
                                    ""
                                }
                            }
                            is String -> featureRes
                            else -> ""
                        }
                    featureName.contains(trimmedQuery, ignoreCase = true)
                }

            titleStr.contains(trimmedQuery, ignoreCase = true) ||
                descStr.contains(trimmedQuery, ignoreCase = true) ||
                dependentFeaturesMatch
        }
    }
}
