package com.sameerasw.essentials.ui.features.display

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.components.sliders.ConfigSliderItem
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.pickers.SegmentedPicker
import com.sameerasw.essentials.ui.modifiers.CopyLinkHost
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.modifiers.linkKey
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandSettingsCategoryPanels
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Preserve device configuration and automatic alignment at page scope, not each sheet opening. */
@Composable
fun IslandPlacementSettingsUI(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    highlightSetting: String? = null,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    LaunchedEffect(configuration.screenWidthDp, configuration.screenHeightDp, configuration.orientation) {
        viewModel.refreshIslandCameraPlacement()
    }
    LaunchedEffect(Unit) {
        if (viewModel.isIslandAutoDetect.value) viewModel.autoAlignIslandWithCamera(context)
    }
    val maxIslandWidth = remember(configuration.screenWidthDp, configuration.screenHeightDp) {
        (ceil(maxOf(configuration.screenWidthDp, configuration.screenHeightDp) / 10f) * 10f)
            .coerceAtLeast(500f)
    }

    IslandSettingsPage(modifier = modifier) {
        IslandPreviewControls()
        NeslandSettingsCategoryPanels(
            categories = IslandPlacementCategory.entries,
            featureId = ISLAND_PLACEMENT_FEATURE_ID,
            highlightSetting = highlightSetting,
        ) { category, target ->
            when (category) {
                IslandPlacementCategory.Position -> PlacementPositionSettings(viewModel, target)
                IslandPlacementCategory.Size -> PlacementSizeSettings(viewModel, maxIslandWidth, target)
                IslandPlacementCategory.Expanded -> PlacementExpandedSettings(viewModel, maxIslandWidth, target)
                IslandPlacementCategory.Shape -> PlacementShapeSettings(viewModel, target)
                IslandPlacementCategory.Edges -> PlacementEdgeSettings(viewModel, target)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlacementPositionSettings(
    viewModel: MainViewModel,
    highlightSetting: String?,
) {
    val context = LocalContext.current
    val view = LocalView.current
    RoundedCardContainer {
        if (viewModel.isFoldableCameraDevice.value) {
            TranslatableText(
                stringResId = R.string.foldable_camera_profile_hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_center_focus_strong_24,
                title = stringResource(R.string.foldable_orientation_profiles_title),
                titleRes = R.string.foldable_orientation_profiles_title,
                isChecked = viewModel.isIslandOrientationProfiles.value,
                onCheckedChange = { viewModel.setIslandOrientationProfiles(it) },
                modifier = Modifier.highlight("foldable_orientation_profiles_title_2", highlightSetting),
            )

        }

        CopyLinkHost(modifier = Modifier.fillMaxWidth().highlight("island_camera_position", highlightSetting, aliases = setOf("island_camera_position_right_picker")).background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall).padding(top = 12.dp)) {
            Column() {
                TranslatableText(
                    stringResId = R.string.island_camera_position_title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                val positions = listOf(
                    SettingsRepository.ISLAND_CAMERA_POSITION_LEFT,
                    SettingsRepository.ISLAND_CAMERA_POSITION_CENTER,
                    SettingsRepository.ISLAND_CAMERA_POSITION_RIGHT,
                )
                val positionLabels = mapOf(
                    SettingsRepository.ISLAND_CAMERA_POSITION_LEFT to stringResource(R.string.island_camera_position_left),
                    SettingsRepository.ISLAND_CAMERA_POSITION_CENTER to stringResource(R.string.island_camera_position_center),
                    SettingsRepository.ISLAND_CAMERA_POSITION_RIGHT to stringResource(R.string.island_camera_position_right),
                )
                SegmentedPicker(
                    items = positions,
                    selectedItem = viewModel.islandCameraPosition.value,
                    onItemSelected = { viewModel.setIslandCameraPosition(it) },
                    labelProvider = { positionLabels[it].orEmpty() },
                    title = R.string.island_camera_position_title,
                    modifier = Modifier.fillMaxWidth().linkKey("island_camera_position_right_picker"),
                )
            }
        }

        CopyLinkHost(modifier = Modifier.fillMaxWidth().height(56.dp).highlight("island_use_auto_detect", highlightSetting)) {
            Button(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.autoAlignIslandWithCamera(context)
                    Toast.makeText(context, R.string.island_auto_align_toast, Toast.LENGTH_SHORT).show()
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.rounded_center_focus_strong_24),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                TranslatableText(stringResId = R.string.island_auto_align_camera)
            }
        }
        ConfigSliderItem(
            titleRes = R.string.island_camera_offset_x_title,
            value = viewModel.islandCameraOffsetX.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandCameraOffsetX(it)
            },
            valueRange = 0f..100f,
            increment = 1f,
            iconRes = R.drawable.rounded_border_left_24,
            valueFormatter = { "%.1f%%".format(it) },
            allowDecimals = true,
            modifier = Modifier.highlight("island_camera_offset_x_title", highlightSetting),
        )
        ConfigSliderItem(
            titleRes = R.string.island_camera_offset_y_title,
            value = viewModel.islandCameraOffsetY.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandCameraOffsetY(it)
            },
            valueRange = 0f..20f,
            increment = 0.5f,
            iconRes = R.drawable.rounded_border_top_24,
            valueFormatter = { "%.1f%%".format(it) },
            allowDecimals = true,
            modifier = Modifier.highlight("island_camera_offset_y_title", highlightSetting),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlacementSizeSettings(
    viewModel: MainViewModel,
    maxIslandWidth: Float,
    highlightSetting: String?,
) {
    val view = LocalView.current
    RoundedCardContainer {
        ConfigSliderItem(
            titleRes = R.string.island_max_width_title,
            value = viewModel.islandMaxWidth.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandMaxWidth(it)
            },
            valueRange = 150f..maxIslandWidth,
            increment = 10f,
            iconRes = R.drawable.rounded_arrows_outward_24,
            valueFormatter = { "%.1f dp".format(it) },
            allowDecimals = true,
            modifier = Modifier.highlight("island_max_width", highlightSetting),
        )

        AnimatedVisibility(
            visible = viewModel.isIslandLineStageEnabled.value || highlightSetting == "island_peek_width",
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            val widthLimit = viewModel.islandMaxWidth.floatValue.coerceAtLeast(150f)
            val peekWidth = viewModel.islandPeekWidth.floatValue
            val autoLabel = stringResource(R.string.label_auto)
            ConfigSliderItem(
                titleRes = R.string.island_peek_width_title,
                enabled = viewModel.isIslandLineStageEnabled.value,
                value = if (peekWidth > 0f) peekWidth.coerceIn(150f, widthLimit) else widthLimit,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandPeekWidth(if (it >= widthLimit) 0f else it)
                },
                valueRange = 150f..widthLimit,
                increment = 10f,
                iconRes = R.drawable.rounded_arrows_outward_24,
                valueFormatter = {
                    if (peekWidth <= 0f || it >= widthLimit) autoLabel else "%.1f dp".format(it)
                },
                allowDecimals = true,
                modifier = Modifier.highlight("island_peek_width", highlightSetting),
            )
        }
        ConfigSliderItem(
            titleRes = R.string.island_camera_size_title,
            value = viewModel.islandCameraSize.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandCameraSize(it)
            },
            valueRange = 0.05f..2.0f,
            increment = 0.05f,
            iconRes = R.drawable.rounded_arrows_outward_24,
            valueFormatter = { "%.2fx".format(it) },
            allowDecimals = true,
            modifier = Modifier.highlight("island_camera_size", highlightSetting),
        )

        IconToggleItem(
            iconRes = R.drawable.rounded_arrows_outward_24,
            title = stringResource(R.string.island_camera_gap_toggle_title),
            titleRes = R.string.island_camera_gap_toggle_title,
            isChecked = viewModel.isIslandCameraGapEnabled.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandCameraGapEnabled(checked)
            },
            modifier = Modifier.highlight("island_camera_gap_enabled", highlightSetting),
        )

        AnimatedVisibility(
            visible = viewModel.isIslandCameraGapEnabled.value || highlightSetting == "island_cutout_gap",
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            ConfigSliderItem(
                titleRes = R.string.island_cutout_gap_title,
                enabled = viewModel.isIslandCameraGapEnabled.value,
                value = viewModel.islandCutoutGap.floatValue,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandCutoutGap(it)
                },
                valueRange = 0f..16f,
                increment = 1f,
                iconRes = R.drawable.rounded_arrows_outward_24,
                valueFormatter = { "%.1f dp".format(it) },
                allowDecimals = true,
                modifier = Modifier.highlight("island_cutout_gap", highlightSetting),
            )
        }
        ConfigSliderItem(
            titleRes = R.string.island_padding_around_title,
            value = viewModel.islandPaddingAround.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandPaddingAround(it)
            },
            valueRange = 0f..16f,
            increment = 1f,
            iconRes = R.drawable.rounded_arrows_outward_24,
            valueFormatter = { "%.1f dp".format(it) },
            allowDecimals = true,
            modifier = Modifier.highlight("island_padding_around", highlightSetting),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlacementExpandedSettings(
    viewModel: MainViewModel,
    maxIslandWidth: Float,
    highlightSetting: String?,
) {
    val view = LocalView.current
    RoundedCardContainer {
        ConfigSliderItem(
            titleRes = R.string.island_expanded_scale_title,
            descriptionRes = R.string.island_expanded_scale_desc,
            value = viewModel.islandExpandedScale.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandExpandedScale(it)
            },
            valueRange = 1f..1.3f,
            increment = 0.02f,
            iconRes = R.drawable.rounded_magnify_fullscreen_24,
            valueFormatter = { "${(it * 100).toInt()}%" },
            modifier = Modifier.highlight("island_expanded_scale", highlightSetting),
        )

        ConfigSliderItem(
            titleRes = R.string.island_carousel_scale_title,
            descriptionRes = R.string.island_carousel_scale_desc,
            value = viewModel.islandCarouselScale.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandCarouselScale(it)
            },
            valueRange = 0.6f..1.6f,
            increment = 0.05f,
            iconRes = R.drawable.rounded_magnify_fullscreen_24,
            valueFormatter = { "${(it * 100).roundToInt()}%" },
            modifier = Modifier.highlight("island_carousel_scale", highlightSetting),
        )

        ConfigSliderItem(
            titleRes = R.string.island_expanded_width_title,
            value = viewModel.islandExpandedWidth.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandExpandedWidth(it)
            },
            valueRange = 200f..maxIslandWidth,
            increment = 10f,
            iconRes = R.drawable.rounded_arrows_outward_24,
            valueFormatter = { "%.1f dp".format(it) },
            allowDecimals = true,
            modifier = Modifier.highlight("island_expanded_width", highlightSetting),
        )

        ConfigSliderItem(
            titleRes = R.string.island_expanded_offset_y_title,
            value = viewModel.islandExpandedOffsetY.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandExpandedOffsetY(it)
            },
            valueRange = 0f..120f,
            increment = 2f,
            iconRes = R.drawable.rounded_south_24,
            valueFormatter = { "${it.toInt()} dp" },
            modifier = Modifier.highlight("island_expanded_offset_y", highlightSetting),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlacementShapeSettings(
    viewModel: MainViewModel,
    highlightSetting: String?,
) {
    val view = LocalView.current
    RoundedCardContainer {
        ConfigSliderItem(
            titleRes = R.string.island_expanded_roundness_title,
            value = viewModel.islandExpandedRoundness.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandExpandedRoundness(it)
            },
            valueRange = 0f..80f,
            increment = 2f,
            iconRes = R.drawable.rounded_rounded_corner_24,
            valueFormatter = { "${it.toInt()} dp" },
            modifier = Modifier.highlight("island_expanded_roundness", highlightSetting),
        )

        ConfigSliderItem(
            titleRes = R.string.island_expanded_padding_title,
            value = viewModel.islandExpandedPadding.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandExpandedPadding(it)
            },
            valueRange = 8f..48f,
            increment = 2f,
            iconRes = R.drawable.rounded_screenshot_region_24,
            valueFormatter = { "${it.toInt()} dp" },
            modifier = Modifier.highlight("island_expanded_padding", highlightSetting),
        )

        ConfigSliderItem(
            titleRes = R.string.island_expanded_top_padding_title,
            value = viewModel.islandExpandedTopPadding.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandExpandedTopPadding(it)
            },
            valueRange = 0f..40f,
            increment = 2f,
            iconRes = R.drawable.rounded_vertical_align_top_24,
            valueFormatter = { "${it.toInt()} dp" },
            modifier = Modifier.highlight("island_expanded_top_padding", highlightSetting),
        )

        ConfigSliderItem(
            titleRes = R.string.island_expanded_bottom_padding_title,
            value = viewModel.islandExpandedBottomPadding.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandExpandedBottomPadding(it)
            },
            valueRange = 0f..40f,
            increment = 2f,
            iconRes = R.drawable.rounded_vertical_align_bottom_24,
            valueFormatter = { "${it.toInt()} dp" },
            modifier = Modifier.highlight("island_expanded_bottom_padding", highlightSetting),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlacementEdgeSettings(
    viewModel: MainViewModel,
    highlightSetting: String?,
) {
    val view = LocalView.current
    RoundedCardContainer {
        AnimatedVisibility(
            visible = viewModel.isIslandKeepOnLandscape.value || highlightSetting == "island_landscape_top_spacing",
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            ConfigSliderItem(
                titleRes = R.string.island_landscape_top_spacing_title,
                enabled = viewModel.isIslandKeepOnLandscape.value,
                value = viewModel.islandLandscapeTopSpacing.floatValue,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandLandscapeTopSpacing(it)
                },
                valueRange = 0f..60f,
                increment = 0.5f,
                iconRes = R.drawable.rounded_vertical_align_top_24,
                valueFormatter = { "%.1f dp".format(it) },
                modifier = Modifier.highlight("island_landscape_top_spacing", highlightSetting),
            )
        }
        AnimatedVisibility(
            visible = (viewModel.isIslandKeepOnLandscape.value && !viewModel.isIslandAlwaysBond.value) || highlightSetting == "island_bond_edge",
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_vertical_align_top_24,
                title = stringResource(R.string.island_bond_edge_title),
                titleRes = R.string.island_bond_edge_title,
                isChecked = viewModel.isIslandBondEdge.value,
                enabled = viewModel.isIslandKeepOnLandscape.value && !viewModel.isIslandAlwaysBond.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandBondEdge(checked)
                },
                modifier = Modifier.highlight("island_bond_edge", highlightSetting),
            )
        }

        IconToggleItem(
            iconRes = R.drawable.rounded_vertical_align_top_24,
            title = stringResource(R.string.island_always_bond_title),
            titleRes = R.string.island_always_bond_title,
            isChecked = viewModel.isIslandAlwaysBond.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandAlwaysBond(checked)
            },
            modifier = Modifier.highlight("island_always_bond", highlightSetting),
        )

        val canScale = viewModel.isIslandAlwaysBond.value || viewModel.isIslandBondEdge.value
        if (canScale || highlightSetting == "island_bond_scale") {
            ConfigSliderItem(
                titleRes = R.string.island_bond_scale_title,
                enabled = canScale,
                value = viewModel.islandBondScale.floatValue,
                onValueChange = {
                    HapticUtil.performUIHaptic(view)
                    viewModel.setIslandBondScale(it)
                },
                valueRange = 0.1f..3f,
                increment = 0.05f,
                iconRes = R.drawable.rounded_arrows_outward_24,
                valueFormatter = { "%.2fx".format(it) },
                allowDecimals = true,
                modifier = Modifier.highlight("island_bond_scale", highlightSetting),
            )
        }

        AnimatedVisibility(
            visible = viewModel.isIslandAlwaysBond.value || highlightSetting == "island_bond_keep_gap",
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_arrows_outward_24,
                title = stringResource(R.string.island_bond_keep_gap_title),
                titleRes = R.string.island_bond_keep_gap_title,
                isChecked = viewModel.isIslandBondKeepGap.value,
                enabled = viewModel.isIslandAlwaysBond.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandBondKeepGap(checked)
                },
                modifier = Modifier.highlight("island_bond_keep_gap", highlightSetting),
            )
        }
    }
}
