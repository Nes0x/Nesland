/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Navigation
 * File: Destinations.kt
 * Description: Single place that maps features, settings and deep links to app routes.
 */

package com.sameerasw.essentials.ui.navigation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import pl.nes0x.nesland.R
import com.sameerasw.essentials.domain.DIYTabs
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.domain.deeplink.DeepLinks
import com.sameerasw.essentials.domain.model.Feature
import com.sameerasw.essentials.domain.registry.AppSettingsRegistry
import com.sameerasw.essentials.domain.registry.FeatureRegistry
import com.sameerasw.essentials.utils.BiometricSecurityHelper
import pl.nes0x.nesland.ui.shell.NeslandTab
import pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID
import pl.nes0x.nesland.ui.shell.BUILDER_DIAGNOSTICS_LINK
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandHardwareSupport
import com.sameerasw.essentials.ui.features.display.hardwareBlockReasonRes
import com.sameerasw.essentials.ui.features.display.sourceOptionsForHighlight
import com.sameerasw.essentials.ui.features.display.ISLAND_HAPTICS_FEATURE_ID
import pl.nes0x.nesland.haptics.IslandHapticCapabilitiesReader
import pl.nes0x.nesland.haptics.islandHapticUnavailableReason

object Destinations {
    fun feature(featureId: String): Feature? = FeatureRegistry.ALL_FEATURES.find { it.id == featureId }

    /** Device capability is independent of permission recovery and saved preferences. */
    fun unavailableFeatureReason(context: Context, featureId: String, highlightKey: String? = null): String? {
        if (feature(featureId)?.isDeviceSupported(context) == false) {
            return context.getString(R.string.feature_device_unsupported_desc)
        }
        if (featureId == ISLAND_HAPTICS_FEATURE_ID) {
            return islandHapticUnavailableReason(IslandHapticCapabilitiesReader.read(context))?.let { context.getString(it) }
        }
        if (highlightKey == SettingsRepository.KEY_MEDIA_CHIP_ENABLED &&
            feature("Media chip")?.isDeviceSupported(context) == false
        ) {
            return context.getString(R.string.feature_device_unsupported_desc)
        }
        val source = when (highlightKey) {
            SettingsRepository.KEY_ISLAND_SHOW_FLASHLIGHT, com.sameerasw.essentials.domain.model.FlashlightTap.KEY -> "flashlight"
            SettingsRepository.KEY_ISLAND_SHOW_NFC, com.sameerasw.essentials.domain.model.NfcTap.KEY -> "nfc"
            SettingsRepository.KEY_ISLAND_SHOW_DEVICES -> "devices"
            else -> sourceOptionsForHighlight(highlightKey)?.takeIf { it == "devices" }
        }
        return source?.let { IslandHardwareSupport.detect(context).block(it) }
            ?.let { context.getString(hardwareBlockReasonRes(it)) }
    }

    fun featureRoute(
        featureId: String,
        highlightKey: String? = null,
    ): AppRoute {
        if (featureId == AppSettingsRegistry.FEATURE_KEY) {
            if (highlightKey in setOf(AppSettingsRegistry.BUG_REPORT, AppSettingsRegistry.CRASH_REPORTS)) {
                return featureRoute(ISLAND_ISSUES_FEATURE_ID, highlightKey)
            }
            return AppRoute.HomeTab(DIYTabs.SETTINGS, highlightSetting = AppSettingsRegistry.canonicalBackupKey(highlightKey))
        }
        val feature = feature(featureId)
        // Maps power saving has its own screen in Tools, despite having no settings gear.
        val isInlineChild = feature != null && !feature.hasMoreSettings && feature.parentFeatureId != null &&
            featureId != "Maps power saving mode"
        val targetId =
            when {
                feature?.searchTargetFeatureId != null -> feature.searchTargetFeatureId
                isInlineChild -> feature!!.parentFeatureId!!
                else -> featureId
            }
        val highlight = if (isInlineChild) featureId else highlightKey
        return AppRoute.FeatureSettings(targetId, highlight)
    }

    fun route(target: DeepLinkTarget): AppRoute =
        when (target) {
            is DeepLinkTarget.Feature -> featureRoute(target.featureId, target.settingKey)
            is DeepLinkTarget.Tab -> AppRoute.HomeTab(target.tab)
            is DeepLinkTarget.Settings -> featureRoute(AppSettingsRegistry.FEATURE_KEY, target.key)
            is DeepLinkTarget.Shell -> if (target.tab == NeslandTab.BUILDER && target.settingKey == BUILDER_DIAGNOSTICS_LINK)
                featureRoute(ISLAND_ISSUES_FEATURE_ID)
            else AppRoute.HomeTab(DIYTabs.ESSENTIALS, highlightSetting = target.settingKey, shellTab = target.tab)
        }

    fun linkTarget(route: AppRoute): DeepLinkTarget? =
        when (route) {
            is AppRoute.FeatureSettings -> DeepLinkTarget.Feature(
                route.featureId, islandSettingsCategoryPage(route.featureId, route.highlightSetting)?.key,
            )
            is AppRoute.TabPage -> DeepLinkTarget.Tab(route.tab)
            is AppRoute.HomeTab -> route.shellTab?.let { DeepLinkTarget.Shell(it, route.highlightSetting) } ?: DeepLinkTarget.Tab(route.tab)
            AppRoute.BuilderDiagnostics -> DeepLinkTarget.Feature(ISLAND_ISSUES_FEATURE_ID)
            AppRoute.Home, is AppRoute.IslandRulePage -> null
        }

    fun openFeature(
        context: Context,
        featureId: String,
        highlightKey: String? = null,
    ) {
        unavailableFeatureReason(context, featureId, highlightKey)?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            return
        }
        val route = featureRoute(featureId, highlightKey)
        val activity = context as? FragmentActivity
        val guard = authGuard(featureId, route)
        if (activity != null && guard != null) {
            BiometricSecurityHelper.runWithAuth(activity, guard, { context.startActivity(AppRoutes.toIntent(context, route)) })
        } else {
            context.startActivity(AppRoutes.toIntent(context, route))
        }
    }

    fun openDeepLink(
        activity: FragmentActivity,
        target: DeepLinkTarget,
        navigate: (AppRoute) -> Unit,
    ) {
        (target as? DeepLinkTarget.Feature)?.let { feature ->
            unavailableFeatureReason(activity, feature.featureId, feature.settingKey)?.let {
                Toast.makeText(activity, it, Toast.LENGTH_LONG).show()
                return
            }
        }
        val route = route(target)
        val guard = (target as? DeepLinkTarget.Feature)?.let { authGuard(it.featureId, route) }
        if (guard != null) {
            BiometricSecurityHelper.runWithAuth(activity, guard, { navigate(route) })
        } else {
            navigate(route)
        }
    }

    fun copyLink(
        context: Context,
        featureId: String,
        highlightKey: String? = null,
    ) = copyToClipboard(context, DeepLinks.build(featureId, highlightKey))

    fun copyLink(
        context: Context,
        target: DeepLinkTarget,
    ) = copyToClipboard(context, DeepLinks.build(target))

    private fun copyToClipboard(
        context: Context,
        link: String,
    ) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("nesland_link", link))
        // Android 13+ shows its own clipboard confirmation
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, R.string.bubble_web_link_copied, Toast.LENGTH_SHORT).show()
        }
    }

    private fun authGuard(
        featureId: String,
        route: AppRoute,
    ): Feature? {
        val source = feature(featureId)
        val destination = (route as? AppRoute.FeatureSettings)?.let { feature(it.featureId) }
        return listOfNotNull(source, destination).firstOrNull { it.requiresAuth } ?: source
    }
}
