package com.sameerasw.essentials.ui.features.display

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.pickers.SegmentedPicker
import com.sameerasw.essentials.ui.modifiers.CopyLinkHost
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.modifiers.linkKey
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandSettingsCategoryPanels

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun IslandVisibilityDefaults(viewModel: MainViewModel, highlightSetting: String?) {
    val context = LocalContext.current
    val view = LocalView.current
    val previewSettings = remember { SettingsRepository.islandEditor(context) }
    var showWhen by remember(previewSettings) { mutableStateOf(previewSettings.getIslandShowWhen()) }

    NeslandSettingsCategoryPanels(
        categories = IslandVisibilityCategory.entries,
        featureId = ISLAND_BEHAVIOR_FEATURE_ID,
        highlightSetting = highlightSetting,
    ) { category, sheetHighlight ->
        RoundedCardContainer {
            when (category) {
                IslandVisibilityCategory.Screen -> {
                    CopyLinkHost(modifier = Modifier.fillMaxWidth().highlight("island_show_when", sheetHighlight, aliases = setOf("island_hide_when_screen_off", "island_show_when_always_picker")).background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall).padding(top = 12.dp)) {
                        Column() {
                            TranslatableText(
                                stringResId = R.string.island_show_when_title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            val showWhenOptions = listOf(
                                SettingsRepository.ISLAND_SHOW_WHEN_UNLOCKED,
                                SettingsRepository.ISLAND_SHOW_WHEN_SCREEN_ON,
                                SettingsRepository.ISLAND_SHOW_WHEN_ALWAYS,
                            )
                            val showWhenLabels = mapOf(
                                SettingsRepository.ISLAND_SHOW_WHEN_UNLOCKED to stringResource(R.string.island_show_when_unlocked),
                                SettingsRepository.ISLAND_SHOW_WHEN_SCREEN_ON to stringResource(R.string.island_show_when_screen_on),
                                SettingsRepository.ISLAND_SHOW_WHEN_ALWAYS to stringResource(R.string.island_show_when_always),
                            )
                            SegmentedPicker(
                                items = showWhenOptions,
                                selectedItem = showWhen,
                                onItemSelected = {
                                    showWhen = it
                                    previewSettings.setIslandShowWhen(it)
                                },
                                labelProvider = { showWhenLabels[it].orEmpty() },
                                title = R.string.island_show_when_title,
                                modifier = Modifier.fillMaxWidth().linkKey("island_show_when_always_picker"),
                            )
                        }
                    }

                    IconToggleItem(
                        iconRes = R.drawable.rounded_pinch_24,
                        title = stringResource(R.string.island_hide_on_shade_title),
                        titleRes = R.string.island_hide_on_shade_title,
                        isChecked = viewModel.isIslandHideOnShade.value,
                        onCheckedChange = { checked ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.setIslandHideOnShade(checked)
                        },
                        modifier = Modifier.highlight("island_hide_on_shade", sheetHighlight),
                    )
                }
                IslandVisibilityCategory.Modes -> {
                    val foldable = viewModel.isFoldableCameraDevice.value
                    IconToggleItem(
                        iconRes = R.drawable.rounded_mobile_rotate_24,
                        title = stringResource(R.string.island_keep_on_landscape_title),
                        titleRes = R.string.island_keep_on_landscape_title,
                        description = if (foldable) stringResource(R.string.foldable_camera_profile_hint)
                            else stringResource(R.string.island_settings_landscape_desc),
                        isChecked = viewModel.isIslandKeepOnLandscape.value,
                        onCheckedChange = { checked ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.setIslandKeepOnLandscape(checked)
                        },
                        modifier = Modifier.highlight("island_keep_on_landscape", sheetHighlight),
                    )
                    if (foldable) {
                        IconToggleItem(
                            iconRes = R.drawable.rounded_visibility_off_24,
                            title = stringResource(R.string.foldable_hide_current_orientation_title),
                            titleRes = R.string.foldable_hide_current_orientation_title,
                            isChecked = viewModel.isIslandHiddenInCurrentOrientation.value,
                            onCheckedChange = { viewModel.setIslandHiddenInCurrentOrientation(it) },
                            modifier = Modifier.highlight("foldable_hide_current_orientation_title_2", sheetHighlight),
                        )
                    }

                    IconToggleItem(
                        iconRes = R.drawable.rounded_fullscreen_portrait_24,
                        title = stringResource(R.string.island_hide_in_fullscreen_title),
                        titleRes = R.string.island_hide_in_fullscreen_title,
                        isChecked = !viewModel.isIslandKeepInFullscreen.value,
                        onCheckedChange = { checked ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.setIslandKeepInFullscreen(!checked)
                        },
                        modifier = Modifier.highlight("island_keep_in_fullscreen", sheetHighlight),
                    )
                }
                IslandVisibilityCategory.Elements -> {
                    CopyLinkHost(modifier = Modifier.fillMaxWidth().highlight("island_max_items", sheetHighlight, aliases = setOf("island_max_items_title_picker")).background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall).padding(top = 12.dp)) {
                        Column() {
                            TranslatableText(
                                stringResId = R.string.island_max_items_title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            SegmentedPicker(
                                items = listOf(1, 2, 3, 4, 5, 6),
                                selectedItem = viewModel.islandMaxItems.value,
                                onItemSelected = {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    viewModel.setIslandMaxItems(it)
                                },
                                labelProvider = { it.toString() },
                                title = R.string.island_max_items_title,
                                modifier = Modifier.fillMaxWidth().linkKey("island_max_items_title_picker"),
                            )
                        }
                    }

                    IconToggleItem(
                        iconRes = R.drawable.rounded_visibility_off_24,
                        title = stringResource(R.string.island_hide_in_owner_app_title),
                        titleRes = R.string.island_hide_in_owner_app_title,
                        description = stringResource(R.string.island_owner_all_desc),
                        descriptionRes = R.string.island_owner_all_desc,
                        isChecked = viewModel.isIslandHideInOwnerApp.value,
                        onCheckedChange = { checked ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.setIslandHideInOwnerApp(checked)
                        },
                        modifier = Modifier.whatsNewSetting("island_hide_in_owner_app", ISLAND_BEHAVIOR_FEATURE_ID).highlight("island_hide_in_owner_app", sheetHighlight),
                    )

                    if (!viewModel.isIslandHideInOwnerApp.value || sheetHighlight == "island_hide_media_in_owner_app") {
                        IconToggleItem(
                            iconRes = R.drawable.rounded_music_note_24,
                            title = stringResource(R.string.island_hide_media_in_owner_app_title),
                            titleRes = R.string.island_hide_media_in_owner_app_title,
                            description = stringResource(R.string.island_settings_media_owner_desc),
                            descriptionRes = R.string.island_settings_media_owner_desc,
                            infoText = if (viewModel.isIslandHideInOwnerApp.value) stringResource(R.string.island_settings_owner_inherited) else null,
                            infoWarning = viewModel.isIslandHideInOwnerApp.value,
                            isChecked = viewModel.isIslandHideInOwnerApp.value || viewModel.isIslandHideMediaInOwnerApp.value,
                            enabled = !viewModel.isIslandHideInOwnerApp.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandHideMediaInOwnerApp(checked)
                            },
                            modifier = Modifier.highlight("island_hide_media_in_owner_app", sheetHighlight),
                        )
                    }

                    if (!viewModel.isIslandHideInOwnerApp.value || sheetHighlight == "island_navigation_hide_in_app") {
                        IconToggleItem(
                            iconRes = R.drawable.round_navigation_24,
                            title = stringResource(R.string.island_navigation_hide_in_app_title),
                            titleRes = R.string.island_navigation_hide_in_app_title,
                            description = stringResource(R.string.island_settings_navigation_owner_desc),
                            descriptionRes = R.string.island_settings_navigation_owner_desc,
                            infoText = if (viewModel.isIslandHideInOwnerApp.value) stringResource(R.string.island_settings_owner_inherited) else null,
                            infoWarning = viewModel.isIslandHideInOwnerApp.value,
                            isChecked = viewModel.isIslandHideInOwnerApp.value || viewModel.isIslandNavigationHideInApp.value,
                            enabled = !viewModel.isIslandHideInOwnerApp.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandNavigationHideInApp(checked)
                            },
                            modifier = Modifier.highlight("island_navigation_hide_in_app", sheetHighlight),
                        )
                    }
                }
            }
        }
    }

    // Status bar settings already have their own destination.
    RoundedCardContainer {
        IslandSettingsShortcut(
            iconRes = R.drawable.rounded_signal_cellular_alt_24,
            titleRes = R.string.status_bar_settings_title,
            descriptionRes = R.string.feat_statusbar_icons_desc,
            featureId = "Statusbar icons",
            modifier = Modifier.highlight("feat_statusbar_icons_title", highlightSetting),
        )
    }
}
