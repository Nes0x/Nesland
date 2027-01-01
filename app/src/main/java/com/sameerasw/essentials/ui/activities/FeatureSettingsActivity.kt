/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Application Activities
 * File: FeatureSettingsActivity.kt
 * Description: Hosts the settings screen for each feature.
 */

package com.sameerasw.essentials

import android.content.Context

import android.app.Activity
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerasw.essentials.domain.configshare.ConfigShareRegistry
import com.sameerasw.essentials.domain.configshare.ParsedConfig
import com.sameerasw.essentials.domain.registry.FeatureRegistry
import com.sameerasw.essentials.liveupdates.LiveUpdatesNotifier
import com.sameerasw.essentials.ui.core.cards.FeatureCard
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.sheets.ConfigImportSheet
import com.sameerasw.essentials.ui.core.sheets.FeatureHelpBottomSheet
import com.sameerasw.essentials.ui.core.sheets.InstructionsBottomSheet
import com.sameerasw.essentials.ui.core.sheets.PermissionsBottomSheet
import com.sameerasw.essentials.ui.core.sheets.onConfigApplied
import com.sameerasw.essentials.ui.features.consciousgate.CONSCIOUS_GATE_FEATURE_ID
import com.sameerasw.essentials.ui.features.consciousgate.ConsciousGateSettingsUI
import com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_INTERACTIONS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_HAPTICS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_MEDIA_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_NOTIFICATIONS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_PLACEMENT_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_SUB_PAGE_IDS
import com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.IslandBriefSettingsUI
import com.sameerasw.essentials.ui.features.display.IslandInteractionsSettingsUI
import com.sameerasw.essentials.ui.features.display.IslandHapticsSettingsUI
import com.sameerasw.essentials.ui.features.display.IslandMediaSettingsUI
import com.sameerasw.essentials.ui.features.display.IslandNotificationSettingsUI
import com.sameerasw.essentials.ui.features.display.IslandPlacementSettingsUI
import com.sameerasw.essentials.ui.features.display.IslandSettingsUI
import com.sameerasw.essentials.ui.features.display.IslandVisualsSettingsUI
import com.sameerasw.essentials.ui.features.liveupdates.LiveUpdatesSettingsUI
import com.sameerasw.essentials.ui.features.mediachip.MediaChipSettingsUI
import com.sameerasw.essentials.ui.features.system.ButtonRemapSettingsUI
import com.sameerasw.essentials.ui.features.system.CaffeinateSettingsUI
import com.sameerasw.essentials.ui.features.system.LocationReachedSettingsUI
import com.sameerasw.essentials.ui.features.system.MapsPowerSavingSettingsUI
import com.sameerasw.essentials.ui.features.system.StatusBarIconSettingsUI
import com.sameerasw.essentials.ui.modifiers.LocalHighlightSetting
import com.sameerasw.essentials.ui.modifiers.LocalWhatsNewScope
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.navigation.AppRoute
import com.sameerasw.essentials.ui.navigation.AppRoutes
import com.sameerasw.essentials.ui.navigation.BottomBarSpec
import com.sameerasw.essentials.ui.navigation.Destinations
import com.sameerasw.essentials.ui.navigation.LocalSelectedFeatureIds
import com.sameerasw.essentials.ui.navigation.ProvideBottomBar
import com.sameerasw.essentials.ui.navigation.findFragmentActivity
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import com.sameerasw.essentials.utils.BiometricSecurityHelper
import com.sameerasw.essentials.utils.PermissionUIHelper
import com.sameerasw.essentials.utils.ShellUtils
import com.sameerasw.essentials.viewmodels.CaffeinateViewModel
import com.sameerasw.essentials.viewmodels.MainViewModel
import com.sameerasw.essentials.viewmodels.StatusBarIconViewModel
import pl.nes0x.nesland.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FeatureSettingsScreen(
    route: AppRoute.FeatureSettings,
    onBack: () -> Unit,
    importConfig: ParsedConfig? = null,
    onImportClosed: () -> Unit = {},
) {
    CompositionLocalProvider(
        LocalWhatsNewScope provides route.featureId,
        LocalHighlightSetting provides route.highlightSetting,
    ) {
        FeatureSettingsContent(route, onBack, importConfig, onImportClosed)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FeatureSettingsContent(
    route: AppRoute.FeatureSettings,
    onBack: () -> Unit,
    importConfig: ParsedConfig?,
    onImportClosed: () -> Unit,
) {
    val featureId = route.featureId
    val hidden: Set<String> = emptySet()
    if (featureId in hidden) {
        LaunchedEffect(featureId) { onBack() }
        return
    }
    val featureObj = remember(featureId) { FeatureRegistry.ALL_FEATURES.find { it.id == featureId } }
    val highlightSetting = route.highlightSetting
    val context = LocalContext.current
    val unavailableReason = Destinations.unavailableFeatureReason(context, featureId, highlightSetting)
    if (unavailableReason != null) {
        LaunchedEffect(featureId, unavailableReason) {
            android.widget.Toast.makeText(context, unavailableReason, android.widget.Toast.LENGTH_LONG).show()
            onBack()
        }
        return
    }
    val activity = context.findFragmentActivity()
    val viewModel: MainViewModel = viewModel()
    val statusBarViewModel: StatusBarIconViewModel = viewModel()
    val caffeinateViewModel: CaffeinateViewModel = viewModel()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.check(context)
                    if (featureId == "Statusbar icons") {
                        statusBarViewModel.check(context)
                    }
                    if (featureId == "Caffeinate") {
                        caffeinateViewModel.check(context)
                    }
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    remember(context) { viewModel.check(context) }

    val isPitchBlackThemeEnabled by viewModel.isPitchBlackThemeEnabled
    val pinnedFeatureKeys by viewModel.pinnedFeatureKeys

    EssentialsTheme(pitchBlackTheme = isPitchBlackThemeEnabled) {
        CompositionLocalProvider(
            com.sameerasw.essentials.ui.state.LocalMenuStateManager provides
                remember { com.sameerasw.essentials.ui.state.MenuStateManager() },
        ) {
            LocalView.current

            val prefs = context.getSharedPreferences("essentials_prefs", Context.MODE_PRIVATE)

            var showPermissionSheet by remember { mutableStateOf(false) }
            var childFeatureForPermissions by remember { mutableStateOf<String?>(null) }
            var showHelpSheet by remember { mutableStateOf(false) }
            var showInstructionsSheet by remember { mutableStateOf(false) }
            var selectedHelpFeature by remember {
                mutableStateOf<com.sameerasw.essentials.domain.model.Feature?>(null)
            }

            val isAccessibilityEnabled by viewModel.isAccessibilityEnabled
            val isWriteSecureSettingsEnabled by viewModel.isWriteSecureSettingsEnabled
            val isNotificationListenerEnabled by viewModel.isNotificationListenerEnabled
            val isPostNotificationsEnabled by viewModel.isPostNotificationsEnabled

            fun hasMissingPermissionsFor(id: String): Boolean =
                when (id) {
                    "Statusbar icons" -> !isWriteSecureSettingsEnabled
                    "Button remap" -> !isAccessibilityEnabled
                    CONSCIOUS_GATE_FEATURE_ID ->
                        !isAccessibilityEnabled ||
                            (if (viewModel.isUseUsageAccess.value) !viewModel.isUsageStatsPermissionGranted.value else false)
                    "Maps power saving mode" ->
                        !isNotificationListenerEnabled || !ShellUtils.hasPermission(context)
                    "Caffeinate" -> !isPostNotificationsEnabled
                    LiveUpdatesNotifier.FEATURE_ID ->
                        !isNotificationListenerEnabled || !isPostNotificationsEnabled
                    "Location reached" ->
                        !viewModel.isLocationPermissionGranted.value ||
                            !viewModel.isBackgroundLocationPermissionGranted.value
                    "Island" -> !isAccessibilityEnabled
                    else -> false
                }

            LaunchedEffect(
                featureId,
                isAccessibilityEnabled,
                isWriteSecureSettingsEnabled,
                isNotificationListenerEnabled,
                isPostNotificationsEnabled,
            ) {
                if (hasMissingPermissionsFor(featureId)) {
                    showPermissionSheet = true
                }
            }

            if (showPermissionSheet) {
                val featureIdForPermissions = childFeatureForPermissions ?: featureId
                val featureObjForPermissions =
                    FeatureRegistry.ALL_FEATURES.find { it.id == featureIdForPermissions }

                val permissionItems =
                    if (featureObjForPermissions != null) {
                        PermissionUIHelper.getPermissionItems(
                            featureObjForPermissions.permissionKeys,
                            context,
                            viewModel,
                            activity,
                        )
                    } else {
                        emptyList()
                    }

                if (permissionItems.isNotEmpty()) {
                    PermissionsBottomSheet(
                        onDismissRequest = {
                            showPermissionSheet = false
                            childFeatureForPermissions = null
                        },
                        featureTitle =
                            if (featureObjForPermissions != null && childFeatureForPermissions == null) {
                                stringResource(featureObjForPermissions.title)
                            } else {
                                featureIdForPermissions
                            },
                        permissions = permissionItems,
                    )
                }
            }

            if (showHelpSheet && selectedHelpFeature != null) {
                FeatureHelpBottomSheet(
                    onDismissRequest = {
                        showHelpSheet = false
                        selectedHelpFeature = null
                    },
                    feature = selectedHelpFeature!!,
                )
            }

            val importDescriptor = importConfig?.let { ConfigShareRegistry.descriptorFor(it.featureId) }
            if (importConfig != null && importDescriptor != null) {
                key(importConfig) {
                    ConfigImportSheet(
                        descriptor = importDescriptor,
                        config = importConfig,
                        onDismissRequest = onImportClosed,
                        onApplied = { onConfigApplied(context, featureId, viewModel, statusBarViewModel) },
                    )
                }
            }

            if (showInstructionsSheet) {
                InstructionsBottomSheet(
                    onDismissRequest = { showInstructionsSheet = false },
                )
            }

            var showWhatIsThis by remember { mutableStateOf(false) }
            val categoryPage = com.sameerasw.essentials.ui.navigation.islandSettingsCategoryPage(featureId, highlightSetting)
            val pageTitleRes = categoryPage?.titleRes ?: featureObj?.title
            val pageTitle = pageTitleRes?.let { stringResource(it) } ?: featureId
            val hasMenu = featureObj != null && featureObj.aboutDescription != null
            val statusBarHeight =
                WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val scrollState = rememberScrollState()

            val isIslandPage = featureId == "Island" || featureId in ISLAND_SUB_PAGE_IDS
            val isFullScreenPage = featureId == "Location reached"
            val hasScroll = !isFullScreenPage

            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .then(
                                    if (hasScroll) {
                                        Modifier
                                            .verticalScroll(scrollState)
                                    } else {
                                        Modifier
                                    },
                                ),
                    ) {
                        if (hasScroll) {
                            Spacer(modifier = Modifier.height(statusBarHeight))
                        }

                        val children =
                            FeatureRegistry
                                .getFilteredFeatures(
                                    context,
                                    false,
                                    true,
                                ).filter { it.parentFeatureId == featureId }

                        if (children.isNotEmpty() && featureId != "Island") {
                            val childMap = children.associateBy { it.id }
                            val definedSections =
                                when (featureId) {
                                    "Display" ->
                                        listOf(
                                            listOf(
                                                "Statusbar icons",
                                                "Island",
                                                "Maps power saving mode",
                                                "Caffeinate",
                                            ),
                                        )

                                    "Notifications" ->
                                        listOf(
                                            listOf(
                                                LiveUpdatesNotifier.FEATURE_ID,
                                                "Media chip",
                                            ),
                                        )

                                    "Input" ->
                                        listOf(
                                            listOf(
                                                "Button remap",
                                                CONSCIOUS_GATE_FEATURE_ID,
                                            ),
                                        )

                                    else -> null
                                }

                            val sectionChildLists =
                                if (definedSections != null) {
                                    val assignedIds = definedSections.flatten().toSet()
                                    val unassigned = children.filter { it.id !in assignedIds }
                                    definedSections
                                        .map { ids -> ids.mapNotNull { childMap[it] } }
                                        .filter { it.isNotEmpty() } +
                                        if (unassigned.isNotEmpty()) listOf(unassigned) else emptyList()
                                } else {
                                    listOf(children)
                                }

                            sectionChildLists.forEach { sectionChildren ->
                                RoundedCardContainer(
                                    modifier =
                                        Modifier
                                            .padding(horizontal = 16.dp)
                                            .padding(top = 16.dp),
                                ) {
                                    sectionChildren.forEach { child ->
                                        val permissionAwareToggle: (Boolean) -> Unit = { enabled ->
                                            if (hasMissingPermissionsFor(child.id)) {
                                                childFeatureForPermissions = child.id
                                                showPermissionSheet = true
                                            } else {
                                                BiometricSecurityHelper.runWithAuth(
                                                    activity = activity,
                                                    feature = child,
                                                    isToggle = true,
                                                    action = {
                                                        child.onToggle(viewModel, context, enabled)
                                                    },
                                                )
                                            }
                                        }

                                        FeatureCard(
                                            modifier = Modifier.highlight(highlightSetting == child.id),
                                            whatsNewId = child.id,
                                            title = child.title,
                                            isSelected = child.id in LocalSelectedFeatureIds.current,
                                            description = child.description,
                                            iconRes = child.iconRes,
                                            isEnabled = child.isEnabled(viewModel),
                                            isToggleEnabled = child.isToggleEnabled(viewModel, context),
                                            showToggle = child.showToggle,
                                            onDisabledToggleClick = { permissionAwareToggle(true) },
                                            hasMoreSettings = child.hasMoreSettings,
                                            isBeta = child.isBeta,
                                            isLegacy = child.isLegacy,
                                            isUnsupported = !child.isDeviceSupported(context),
                                            onToggle = permissionAwareToggle,
                                            onClick = {
                                                if (child.hasMoreSettings) {
                                                    BiometricSecurityHelper.runWithAuth(
                                                        activity = activity,
                                                        feature = child,
                                                        action = { child.onClick(context, viewModel) },
                                                    )
                                                }
                                            },
                                            isPinned = pinnedFeatureKeys.contains(child.id),
                                            onPinToggle = { viewModel.togglePinFeature(child.id) },
                                            onCopyLink = { Destinations.copyLink(context, child.id) },
                                            onHelpClick =
                                                if (child.aboutDescription != null) {
                                                    {
                                                        selectedHelpFeature = child
                                                        showHelpSheet = true
                                                    }
                                                } else {
                                                    null
                                                },
                                        )
                                    }
                                }
                            }
                        } else {
                            when (featureId) {
                                "Statusbar icons" -> {
                                    StatusBarIconSettingsUI(
                                        viewModel = statusBarViewModel,
                                        mainViewModel = viewModel,
                                        modifier = Modifier.padding(top = 16.dp),
                                        highlightSetting = highlightSetting,
                                    )
                                }

                                LiveUpdatesNotifier.FEATURE_ID -> {
                                    LiveUpdatesSettingsUI(
                                        viewModel = viewModel,
                                        modifier = Modifier.padding(top = 16.dp),
                                        highlightSetting = highlightSetting,
                                    )
                                }

                                "Media chip" -> {
                                    MediaChipSettingsUI(
                                        viewModel = viewModel,
                                        highlightSetting = highlightSetting,
                                    )
                                }

                                "Caffeinate" -> {
                                    CaffeinateSettingsUI(
                                        viewModel = caffeinateViewModel,
                                        modifier = Modifier.padding(top = 16.dp),
                                        highlightSetting = highlightSetting,
                                    )
                                }

                                "Button remap" -> {
                                    ButtonRemapSettingsUI(
                                        viewModel = viewModel,
                                        modifier = Modifier.padding(top = 16.dp),
                                        highlightSetting = highlightSetting,
                                    )
                                }

                                CONSCIOUS_GATE_FEATURE_ID -> {
                                    ConsciousGateSettingsUI(
                                        viewModel = viewModel,
                                        highlightKey = highlightSetting,
                                    )
                                }

                                "Location reached" -> {
                                    LocationReachedSettingsUI(
                                        mainViewModel = viewModel,
                                        modifier = Modifier.fillMaxSize(),
                                        highlightSetting = highlightSetting,
                                    )
                                }

                                "Maps power saving mode" -> {
                                    MapsPowerSavingSettingsUI(
                                        viewModel = viewModel,
                                        modifier = Modifier.padding(top = 16.dp),
                                        highlightSetting = highlightSetting,
                                    )
                                }

                                pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID -> {
                                    pl.nes0x.nesland.diagnostics.IslandHealthPage(viewModel)
                                }

                                "Island", ISLAND_ELEMENTS_FEATURE_ID -> {
                                    IslandSettingsUI(viewModel = viewModel, highlightSetting = highlightSetting)
                                }

                                ISLAND_PLACEMENT_FEATURE_ID -> {
                                    IslandPlacementSettingsUI(
                                        viewModel = viewModel,
                                        highlightSetting = highlightSetting,
                                    )
                                }

                                ISLAND_VISUALS_FEATURE_ID -> {
                                    IslandVisualsSettingsUI(
                                        viewModel = viewModel,
                                        highlightSetting = highlightSetting,
                                    )
                                }

                                ISLAND_INTERACTIONS_FEATURE_ID -> {
                                    IslandInteractionsSettingsUI(
                                        viewModel = viewModel,
                                        highlightSetting = highlightSetting,
                                    )
                                }

                                ISLAND_HAPTICS_FEATURE_ID -> {
                                    IslandHapticsSettingsUI(
                                        viewModel = viewModel,
                                        highlightSetting = highlightSetting,
                                    )
                                }

                                ISLAND_NOTIFICATIONS_FEATURE_ID -> {
                                    IslandNotificationSettingsUI(
                                        viewModel = viewModel,
                                        highlightSetting = highlightSetting,
                                    )
                                }

                                ISLAND_MEDIA_FEATURE_ID -> {
                                    IslandMediaSettingsUI(
                                        viewModel = viewModel,
                                        highlightSetting = highlightSetting,
                                    )
                                }

                                ISLAND_BRIEF_FEATURE_ID -> {
                                    IslandBriefSettingsUI(
                                        viewModel = viewModel,
                                        highlightSetting = highlightSetting,
                                    )
                                }
                            }
                        }

                        if (hasScroll) {
                            Spacer(modifier = Modifier.height(150.dp))
                        }
                    }

                    ProvideBottomBar(
                        route = route,
                        spec =
                            BottomBarSpec(
                                title = pageTitle,
                                titleRes = pageTitleRes,
                                onCopyLink = categoryPage?.let { category ->
                                    { Destinations.copyLink(context, featureId, category.key) }
                                },
                                isBeta = featureObj?.isBeta ?: false,
                                onBack = onBack,
                                fabIconRes = if (isIslandPage) R.drawable.rounded_play_arrow_24 else null,
                                fabAction =
                                    if (isIslandPage) {
                                        { viewModel.triggerIslandPreview(context) }
                                    } else {
                                        null
                                    },
                                fabContentDescriptionRes = if (isIslandPage) R.string.action_preview else null,
                                onHelpClick =
                                    if (isIslandPage) {
                                        null
                                    } else {
                                        {
                                            if (hasMenu) {
                                                selectedHelpFeature = featureObj
                                                showHelpSheet = true
                                            } else {
                                                showInstructionsSheet = true
                                            }
                                        }
                                    },
                            ),
                    )
                }
            }
        }
    }
}

class FeatureSettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppRoutes.redirectToMain(this)
    }
}
