package com.sameerasw.essentials.ui.features.display

import android.os.Build
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandAnimationStyle
import com.sameerasw.essentials.island.model.IslandIconColorMode
import com.sameerasw.essentials.island.model.IslandWallpaperTone
import com.sameerasw.essentials.island.ui.IslandBackdropBlurSupport
import com.sameerasw.essentials.island.ui.rememberIslandWallpaperPalette
import com.sameerasw.essentials.island.ui.readableOnDark
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.components.sliders.ConfigSliderItem
import com.sameerasw.essentials.ui.core.cards.ConfigPickerItem
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.pickers.ColorSwatchPicker
import com.sameerasw.essentials.ui.core.pickers.ISLAND_ICON_PASTEL_COLORS
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheet
import com.sameerasw.essentials.ui.core.sheets.PersistentOrderInfoBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandAnimationOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandBorderOutlineOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandGlowOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandPulseShadowOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandShadowOptionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.animationStyleSettingKeys
import com.sameerasw.essentials.ui.features.display.sheets.opensAnimationStyleSheet
import com.sameerasw.essentials.ui.modifiers.LocalHighlightSetting
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.modifiers.linkKey
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.ui.navigation.Destinations
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.viewmodels.MainViewModel
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandChoiceSheet
import pl.nes0x.nesland.ui.design.SelectionStyle
import pl.nes0x.nesland.ui.design.resourceSelectionOption
import kotlin.math.roundToInt

private data class IslandPaletteSettings(
    val mode: IslandIconColorMode,
    val materialYou: Boolean,
    val tone: IslandWallpaperTone,
    val customColor: String,
    val themedText: Boolean,
    val themedAppIcons: Boolean,
)

private fun SettingsRepository.paletteSettings() = IslandPaletteSettings(
    IslandIconColorMode.fromWire(getIslandIconColorSelection()),
    getBoolean(SettingsRepository.KEY_ISLAND_ICON_MATERIAL_YOU, true),
    getIslandWallpaperTone(),
    getString(SettingsRepository.KEY_ISLAND_ICON_COLOR_CUSTOM, null) ?: "#FFFFFF",
    getBoolean(SettingsRepository.KEY_ISLAND_THEMED_TEXT, false),
    getBoolean(SettingsRepository.KEY_ISLAND_THEMED_APP_ICONS, false),
)

private val paletteKeys = setOf(
    SettingsRepository.KEY_ISLAND_ICON_COLOR_MODE, SettingsRepository.KEY_ISLAND_ICON_MATERIAL_YOU,
    SettingsRepository.KEY_ISLAND_WALLPAPER_TONE, SettingsRepository.KEY_ISLAND_ICON_COLOR_CUSTOM,
    SettingsRepository.KEY_ISLAND_THEMED_TEXT, SettingsRepository.KEY_ISLAND_THEMED_APP_ICONS,
)

/** Keep preview controls alive while browsing any visual category. */
@Composable
fun IslandVisualsSettingsUI(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    highlightSetting: String? = null,
) {
    val target = IslandVisualCategory.forSetting(highlightSetting)
    var selected by rememberSaveable(highlightSetting) { mutableStateOf(target?.name) }
    var sheetHighlight by rememberSaveable(highlightSetting) { mutableStateOf(highlightSetting) }

    IslandSettingsPage(modifier = modifier) {
        ExpandedDarkThemeNotice()
        IslandPreviewControls()

        RoundedCardContainer {
            IslandVisualCategory.entries.forEach { category ->
                val rowModifier = category.settings.fold(Modifier.linkKey(category.key)
                    .whatsNewSetting(category.key, ISLAND_VISUALS_FEATURE_ID)) { row, setting ->
                    row.whatsNewSetting(setting.targetSettingHighlightKey, ISLAND_VISUALS_FEATURE_ID)
                }
                IconToggleItem(
                    iconRes = category.iconRes,
                    title = stringResource(category.titleRes),
                    titleRes = category.titleRes,
                    description = stringResource(category.descriptionRes),
                    descriptionRes = category.descriptionRes,
                    showToggle = false,
                    onClick = {
                        sheetHighlight = null
                        selected = category.name
                    },
                    trailingContent = { Icon(painterResource(R.drawable.rounded_chevron_right_24), null) },
                    modifier = rowModifier,
                )
            }
        }
    }

    val category = IslandVisualCategory.entries.firstOrNull { it.name == selected }
    if (category != null) {
        IslandVisualCategorySheet(category, viewModel, sheetHighlight) {
            selected = null
            sheetHighlight = null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IslandVisualCategorySheet(
    category: IslandVisualCategory,
    viewModel: MainViewModel,
    highlightSetting: String?,
    onDismissRequest: () -> Unit,
) {
    CompositionLocalProvider(LocalHighlightSetting provides highlightSetting) {
        EssentialsBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TranslatableText(
                    stringResId = category.titleRes,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 8.dp),
                )
                when (category) {
                    IslandVisualCategory.Layout -> VisualLayoutSettings(viewModel, highlightSetting)
                    IslandVisualCategory.Colors -> VisualColorSettings(highlightSetting)
                    IslandVisualCategory.Background -> VisualBackgroundSettings(viewModel, highlightSetting)
                    IslandVisualCategory.Effects -> VisualEffectsSettings(viewModel, highlightSetting)
                    IslandVisualCategory.Motion -> VisualMotionSettings(viewModel, highlightSetting)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VisualLayoutSettings(
    viewModel: MainViewModel,
    highlightSetting: String?,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var showPersistentOrderInfo by rememberSaveable { mutableStateOf(false) }
    if (showPersistentOrderInfo) {
        PersistentOrderInfoBottomSheet(onDismissRequest = { showPersistentOrderInfo = false })
    }
    RoundedCardContainer(
        spacing = 2.dp,
        cornerRadius = 24.dp,
    ) {
        val chipSettings = remember { SettingsRepository.islandEditor(context) }
        var chips by remember { mutableStateOf(chipSettings.getBoolean(SettingsRepository.KEY_ISLAND_CHIPS, false)) }
        IconToggleItem(
            iconRes = R.drawable.rounded_palette_24,
            title = stringResource(R.string.island_chips_title),
            titleRes = R.string.island_chips_title,
            isChecked = chips,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                chips = checked
                chipSettings.putBoolean(SettingsRepository.KEY_ISLAND_CHIPS, checked)
            },
            modifier = Modifier.highlight("island_chips", highlightSetting),
        )
    }

    IslandSettingsSection(R.string.island_section_compact_layout) {
        val balanceForced = viewModel.isIslandSecondaryBubble.value && viewModel.isIslandSecondaryBubbleSplit.value
        val balance = balanceForced || viewModel.isIslandBalanceCompact.value
        val balanceForcedMessage = stringResource(R.string.island_balance_split_unavailable)

        IslandCompactLayoutPreviewCard(
            balance = balance,
            persistentOrder = viewModel.isIslandPersistentOrder.value,
        )

        IconToggleItem(
            iconRes = R.drawable.rounded_format_align_center_24,
            title = stringResource(R.string.island_balance_compact_title),
            titleRes = R.string.island_balance_compact_title,
            isChecked = balance,
            enabled = !balanceForced,
            infoText = balanceForcedMessage.takeIf { balanceForced },
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandBalanceCompact(checked)
            },
            modifier = Modifier.whatsNewSetting("island_balance_compact", ISLAND_VISUALS_FEATURE_ID).highlight("island_balance_compact", highlightSetting),
        )

        IconToggleItem(
            iconRes = R.drawable.rounded_hdr_strong_24,
            title = stringResource(R.string.island_persistent_order_title),
            titleRes = R.string.island_persistent_order_title,
            isChecked = viewModel.isIslandPersistentOrder.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandPersistentOrder(checked)
            },
            onInfoClick = { showPersistentOrderInfo = true },
            modifier = Modifier.highlight("island_persistent_order", highlightSetting),
        )
    }

    RoundedCardContainer {
        ConfigSliderItem(
            titleRes = R.string.island_font_scale_title,
            value = viewModel.islandFontScale.floatValue,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandFontScale(it)
            },
            valueRange = 0.8f..1.3f,
            increment = 0.05f,
            iconRes = R.drawable.rounded_format_size_24,
            valueFormatter = { "${(it * 100).toInt()}%" },
            modifier = Modifier.highlight("island_font_scale", highlightSetting),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VisualColorSettings(
    highlightSetting: String?,
) {
    val context = LocalContext.current
    val view = LocalView.current
    RoundedCardContainer {
        val iconSettings = remember { SettingsRepository.islandEditor(context) }
        val initialPalette = remember(iconSettings) { iconSettings.paletteSettings() }
        val palette by remember(iconSettings) {
            iconSettings.observeKeyChanges()
                .filter { it == null || it in paletteKeys }
                .map { iconSettings.paletteSettings() }
        }.collectAsState(initialPalette)
        val (colorMode, materialYou, wallpaperTone, customColor, themedText, themedAppIcons) = palette
        var paletteOpen by rememberSaveable { mutableStateOf(false) }
        ConfigPickerItem(
            title = stringResource(R.string.island_section_icon_color),
            titleRes = R.string.island_section_icon_color,
            selectedValue = stringResource(colorMode.titleRes),
            iconRes = R.drawable.rounded_palette_24,
            modifier = Modifier.whatsNewSetting("island_icon_color_mode", ISLAND_VISUALS_FEATURE_ID)
                .highlight("island_icon_color_mode", highlightSetting, aliases = setOf("island_icon_material_you_title")),
            onOpenPicker = { paletteOpen = true },
        ) {}
        if (paletteOpen) NeslandChoiceSheet(
            title = stringResource(R.string.island_section_icon_color),
            titleRes = R.string.island_section_icon_color,
            options = IslandIconColorMode.entries.map { mode ->
                resourceSelectionOption(mode, mode.titleRes, mode.descriptionRes)
            },
            selected = setOf(colorMode),
            style = SelectionStyle.SINGLE,
            onDismissRequest = { paletteOpen = false },
            onChoose = { mode ->
                iconSettings.setIslandIconColorSelection(mode.wire)
                paletteOpen = false
            },
        )
        if (colorMode == IslandIconColorMode.Dynamic || highlightSetting == "island_icon_material_you_title") {
            IconToggleItem(
                iconRes = R.drawable.rounded_palette_24,
                title = stringResource(R.string.island_icon_colors_wallpaper_fallback),
                titleRes = R.string.island_icon_colors_wallpaper_fallback,
                isChecked = materialYou,
                enabled = colorMode == IslandIconColorMode.Dynamic,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    iconSettings.putBoolean(SettingsRepository.KEY_ISLAND_ICON_MATERIAL_YOU, checked)
                },
                modifier = Modifier.highlight("island_icon_material_you_title", highlightSetting),
            )
        }
        var tonePickerOpen by rememberSaveable { mutableStateOf(false) }
        val wallpaperActive = colorMode == IslandIconColorMode.Wallpaper ||
            (colorMode == IslandIconColorMode.Dynamic && materialYou)
        if (wallpaperActive || highlightSetting == SettingsRepository.KEY_ISLAND_WALLPAPER_TONE) {
            ConfigPickerItem(
                title = stringResource(R.string.island_wallpaper_tone_title),
                titleRes = R.string.island_wallpaper_tone_title,
                selectedValue = stringResource(wallpaperTone.titleRes),
                iconRes = R.drawable.rounded_palette_24,
                modifier = Modifier.whatsNewSetting(SettingsRepository.KEY_ISLAND_WALLPAPER_TONE, ISLAND_VISUALS_FEATURE_ID)
                    .highlight(SettingsRepository.KEY_ISLAND_WALLPAPER_TONE, highlightSetting),
                onOpenPicker = { tonePickerOpen = true },
            ) {}
            if (tonePickerOpen) {
                val roleColors = rememberIslandWallpaperPalette()
                NeslandChoiceSheet(
                    title = stringResource(R.string.island_wallpaper_tone_title),
                    titleRes = R.string.island_wallpaper_tone_title,
                    options = IslandWallpaperTone.entries.map { role -> resourceSelectionOption(role, role.titleRes) },
                    selected = setOf(wallpaperTone),
                    style = SelectionStyle.SINGLE,
                    onDismissRequest = { tonePickerOpen = false },
                    onChoose = { role ->
                        iconSettings.setIslandWallpaperTone(role.wire)
                        tonePickerOpen = false
                    },
                    header = { TranslatableText(R.string.island_wallpaper_tone_desc) },
                    leadingContent = { role ->
                        Box(Modifier.size(24.dp).background(readableOnDark(roleColors.color(role)), CircleShape))
                    },
                )
            }
        }
        AnimatedVisibility(
            visible = colorMode == IslandIconColorMode.Custom,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            ColorSwatchPicker(
                selectedColorHex = customColor,
                onColorSelected = {
                    iconSettings.putString(SettingsRepository.KEY_ISLAND_ICON_COLOR_CUSTOM, it)
                },
                colors = ISLAND_ICON_PASTEL_COLORS,
            )
        }

        IconToggleItem(
            iconRes = R.drawable.rounded_palette_24,
            title = stringResource(R.string.island_themed_text_title),
            titleRes = R.string.island_themed_text_title,
            isChecked = themedText,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                iconSettings.putBoolean(SettingsRepository.KEY_ISLAND_THEMED_TEXT, checked)
            },
            modifier = Modifier.highlight("island_themed_text_title", highlightSetting),
        )

        IconToggleItem(
            iconRes = R.drawable.rounded_apps_24,
            title = stringResource(R.string.island_themed_app_icons_title),
            titleRes = R.string.island_themed_app_icons_title,
            description = stringResource(R.string.island_icon_colors_themed_apps_desc),
            descriptionRes = R.string.island_icon_colors_themed_apps_desc,
            isChecked = themedAppIcons,
            unavailableReason = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) stringResource(R.string.island_icon_colors_themed_apps_desc) else null,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                iconSettings.putBoolean(SettingsRepository.KEY_ISLAND_THEMED_APP_ICONS, checked)
            },
            modifier = Modifier.highlight("island_themed_app_icons_title", highlightSetting),
        )

    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VisualBackgroundSettings(
    viewModel: MainViewModel,
    highlightSetting: String?,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var windowBlurEnabled by remember { mutableStateOf(IslandBackdropBlurSupport.windowBlurEnabled(context)) }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        DisposableEffect(context) {
            val wm = context.getSystemService(WindowManager::class.java)
            val listener = java.util.function.Consumer<Boolean> { windowBlurEnabled = it }
            wm.addCrossWindowBlurEnabledListener(ContextCompat.getMainExecutor(context), listener)
            onDispose { wm.removeCrossWindowBlurEnabledListener(listener) }
        }
    }
    val backdropBlurStatus = IslandBackdropBlurSupport.status(context, windowBlurEnabled)
    val backdropBlurAvailable = backdropBlurStatus == IslandBackdropBlurSupport.Status.Available
    Column {
        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_opacity_24,
                title = stringResource(R.string.island_transparency_title),
                titleRes = R.string.island_transparency_title,
                isChecked = viewModel.isIslandTransparency.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandTransparency(checked)
                },
                modifier = Modifier.highlight("island_transparency", highlightSetting),
            )

            AnimatedVisibility(
                visible = viewModel.isIslandTransparency.value || highlightSetting == "island_transparency_intensity",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                ConfigSliderItem(
                    titleRes = R.string.island_transparency_intensity_title,
                    enabled = viewModel.isIslandTransparency.value,
                    value = viewModel.islandTransparencyIntensity.floatValue,
                    onValueChange = {
                        HapticUtil.performUIHaptic(view)
                        viewModel.setIslandTransparencyIntensity(it)
                    },
                    valueRange = 0.25f..5f,
                    increment = 0.05f,
                    iconRes = R.drawable.rounded_opacity_24,
                    valueFormatter = { "%d%%".format((it * 100).roundToInt()) },
                    allowDecimals = true,
                    modifier = Modifier.highlight("island_transparency_intensity", highlightSetting),
                )
            }
        }
        AnimatedVisibility(
            visible = viewModel.isIslandTransparency.value || highlightSetting?.startsWith("island_backdrop_blur") == true,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Box(Modifier.padding(top = 16.dp)) {
                RoundedCardContainer(
                    spacing = 2.dp,
                    cornerRadius = 24.dp,
                ) {
                    IconToggleItem(
                        iconRes = R.drawable.rounded_blur_on_24,
                        title = stringResource(R.string.island_backdrop_blur_title),
                        titleRes = R.string.island_backdrop_blur_title,
                        isChecked = viewModel.isIslandBackdropBlur.value,
                        enabled = viewModel.isIslandTransparency.value,
                        onCheckedChange = { checked ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.setIslandBackdropBlur(checked)
                        },
                        onInfoClick = { Destinations.openFeature(context, pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID) },
                        infoWarning = !backdropBlurAvailable,
                        modifier = Modifier.highlight("island_backdrop_blur", highlightSetting),
                    )

                    AnimatedVisibility(
                        visible = viewModel.isIslandBackdropBlur.value || highlightSetting == "island_backdrop_blur_radius",
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        ConfigSliderItem(
                            titleRes = R.string.island_backdrop_blur_radius_title,
                            enabled = viewModel.isIslandTransparency.value && viewModel.isIslandBackdropBlur.value,
                            value = viewModel.islandBackdropBlurRadius.floatValue,
                            onValueChange = {
                                HapticUtil.performUIHaptic(view)
                                viewModel.setIslandBackdropBlurRadius(it)
                            },
                            valueRange = 5f..120f,
                            increment = 5f,
                            iconRes = R.drawable.rounded_blur_on_24,
                            valueFormatter = { "%d dp".format(it.roundToInt()) },
                            modifier = Modifier.highlight("island_backdrop_blur_radius", highlightSetting),
                        )
                    }
                }
            }
        }
    }

    val blurTarget = highlightSetting?.startsWith("island_progressive_blur") == true
    if (viewModel.isIslandTransparency.value || blurTarget || highlightSetting?.startsWith("island_neural_expressive") == true) {
        RoundedCardContainer {
            if (viewModel.isIslandTransparency.value || blurTarget) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_blur_linear_24,
                    title = stringResource(R.string.island_progressive_blur_title),
                    titleRes = R.string.island_progressive_blur_title,
                    description = stringResource(R.string.island_progressive_blur_light_summary),
                    descriptionRes = R.string.island_progressive_blur_light_summary,
                    helpText = stringResource(R.string.island_progressive_blur_light_desc),
                    helpTextRes = R.string.island_progressive_blur_light_desc,
                    isChecked = viewModel.isIslandProgressiveBlur.value,
                    enabled = viewModel.isIslandTransparency.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandProgressiveBlur(checked)
                    },
                    modifier = Modifier.highlight("island_progressive_blur", highlightSetting),
                )
            }

            if ((viewModel.isIslandTransparency.value && viewModel.isIslandProgressiveBlur.value) ||
                (blurTarget && highlightSetting != "island_progressive_blur")
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_blur_on_24,
                    title = stringResource(R.string.island_progressive_blur_exact_title),
                    titleRes = R.string.island_progressive_blur_exact_title,
                    description = stringResource(R.string.island_progressive_blur_exact_desc),
                    descriptionRes = R.string.island_progressive_blur_exact_desc,
                    isChecked = viewModel.isIslandExactProgressiveBlur.value,
                    enabled = viewModel.isIslandTransparency.value && viewModel.isIslandProgressiveBlur.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandExactProgressiveBlur(checked)
                    },
                    modifier = Modifier.highlight("island_progressive_blur_exact", highlightSetting),
                )
            }

            val featherEnabled = viewModel.isIslandTransparency.value && viewModel.isIslandProgressiveBlur.value &&
                !viewModel.isIslandExactProgressiveBlur.value
            if (featherEnabled || highlightSetting == "island_progressive_blur_strength" ||
                highlightSetting == "island_progressive_blur_reach"
            ) {
                ConfigSliderItem(
                    titleRes = R.string.island_progressive_blur_strength_title,
                    enabled = featherEnabled,
                    value = viewModel.islandProgressiveBlurStrength.floatValue,
                    onValueChange = { viewModel.setIslandProgressiveBlurStrength(it) },
                    valueRange = 0f..1f,
                    increment = 0.05f,
                    valueFormatter = { "%d%%".format((it * 100).roundToInt()) },
                    modifier = Modifier.highlight("island_progressive_blur_strength", highlightSetting),
                )
                ConfigSliderItem(
                    titleRes = R.string.island_progressive_blur_reach_title,
                    enabled = featherEnabled,
                    value = viewModel.islandProgressiveBlurReach.floatValue,
                    onValueChange = { viewModel.setIslandProgressiveBlurReach(it) },
                    valueRange = 6f..32f,
                    increment = 2f,
                    valueFormatter = { "%d dp".format(it.roundToInt()) },
                    modifier = Modifier.highlight("island_progressive_blur_reach", highlightSetting),
                )
                if (featherEnabled) ProgressiveFeatherPreview(
                    strength = viewModel.islandProgressiveBlurStrength.floatValue,
                    reachDp = viewModel.islandProgressiveBlurReach.floatValue,
                    transparencyIntensity = viewModel.islandTransparencyIntensity.floatValue,
                )
            }

            if (viewModel.isIslandTransparency.value || highlightSetting?.startsWith("island_neural_expressive") == true) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_deblur_24,
                    title = stringResource(R.string.island_neural_expressive_title),
                    titleRes = R.string.island_neural_expressive_title,
                    isChecked = viewModel.isIslandNeuralExpressive.value,
                    enabled = viewModel.isIslandTransparency.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNeuralExpressive(checked)
                    },
                    modifier = Modifier.highlight("island_neural_expressive", highlightSetting),
                )
            }

            AnimatedVisibility(
                visible = (viewModel.isIslandTransparency.value && viewModel.isIslandNeuralExpressive.value) ||
                    highlightSetting == "island_neural_expressive_always",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_grain_24,
                    title = stringResource(R.string.island_neural_expressive_always_title),
                    titleRes = R.string.island_neural_expressive_always_title,
                    isChecked = viewModel.isIslandNeuralExpressiveAlways.value,
                    enabled = viewModel.isIslandTransparency.value && viewModel.isIslandNeuralExpressive.value,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.setIslandNeuralExpressiveAlways(checked)
                    },
                    modifier = Modifier.highlight("island_neural_expressive_always", highlightSetting),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VisualEffectsSettings(
    viewModel: MainViewModel,
    highlightSetting: String?,
) {
    val view = LocalView.current
    var showBorderOutlineSheet by rememberSaveable(highlightSetting) { mutableStateOf(highlightSetting?.startsWith("island_border_outline_options_") == true) }
    var showGlowSheet by rememberSaveable(highlightSetting) { mutableStateOf(highlightSetting?.startsWith("island_glow_options_") == true) }
    var showShadowSheet by rememberSaveable(highlightSetting) { mutableStateOf(highlightSetting?.startsWith("island_shadow_options_") == true) }
    var showPulseShadowSheet by rememberSaveable(highlightSetting) { mutableStateOf(highlightSetting?.startsWith("island_pulse_shadow_options_") == true) }
    RoundedCardContainer {
        IconToggleItem(
            iconRes = R.drawable.rounded_blur_on_24,
            title = stringResource(R.string.island_show_glow_title),
            titleRes = R.string.island_show_glow_title,
            isChecked = viewModel.isIslandShowGlow.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandShowGlow(checked)
            },
            onSettingsClick = { showGlowSheet = true },
            modifier = Modifier.highlight("island_show_glow", highlightSetting),
        )
        IconToggleItem(
            iconRes = R.drawable.rounded_square_24,
            title = stringResource(R.string.island_border_outline_title),
            titleRes = R.string.island_border_outline_title,
            isChecked = viewModel.isIslandBorderOutline.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandBorderOutline(checked)
            },
            onSettingsClick = { showBorderOutlineSheet = true },
            modifier = Modifier.highlight("island_border_outline_enabled", highlightSetting),
        )
        IconToggleItem(
            iconRes = R.drawable.rounded_tonality_24,
            title = stringResource(R.string.island_shadow_title),
            titleRes = R.string.island_shadow_title,
            isChecked = viewModel.isIslandShadow.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandShadow(checked)
            },
            onSettingsClick = { showShadowSheet = true },
            modifier = Modifier.highlight("island_shadow", highlightSetting),
        )

        IconToggleItem(
            iconRes = R.drawable.rounded_filter_tilt_shift_24,
            title = stringResource(R.string.island_other_pulse_title),
            titleRes = R.string.island_other_pulse_title,
            description = stringResource(R.string.island_other_pulse_summary),
            descriptionRes = R.string.island_other_pulse_summary,
            helpText = stringResource(R.string.island_other_pulse_description),
            helpTextRes = R.string.island_other_pulse_description,
            isChecked = viewModel.isIslandPulseShadow.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandPulseShadow(checked)
            },
            onSettingsClick = { showPulseShadowSheet = true },
            modifier = Modifier.highlight("island_pulse_shadow_on_notification", highlightSetting),
        )
    }
    if (showShadowSheet) {
        IslandShadowOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showShadowSheet = false },
        )
    }

    if (showPulseShadowSheet) {
        IslandPulseShadowOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showPulseShadowSheet = false },
        )
    }

    if (showGlowSheet) {
        IslandGlowOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showGlowSheet = false },
        )
    }

    if (showBorderOutlineSheet) {
        IslandBorderOutlineOptionsBottomSheet(
            viewModel = viewModel,
            onDismissRequest = { showBorderOutlineSheet = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VisualMotionSettings(
    viewModel: MainViewModel,
    highlightSetting: String?,
) {
    val context = LocalContext.current
    val view = LocalView.current
    RoundedCardContainer {
        val animationStyle = viewModel.islandAnimation.style
        val family = if (animationStyle.isSmoothVariant) IslandAnimationStyle.Smooth else animationStyle
        var animationOptions by rememberSaveable(highlightSetting) {
            mutableStateOf(opensAnimationStyleSheet(highlightSetting))
        }
        IconToggleItem(
            iconRes = R.drawable.rounded_motion_play_24,
            title = stringResource(R.string.island_animation_styles_title),
            titleRes = R.string.island_animation_styles_title,
            description = stringResource(family.titleRes),
            descriptionRes = family.titleRes,
            showToggle = false,
            onClick = { animationOptions = true },
            trailingContent = { Icon(painterResource(R.drawable.rounded_chevron_right_24), null) },
            modifier = animationStyleSettingKeys.fold(Modifier.highlight("island_animation_styles", highlightSetting)) { row, key ->
                row.whatsNewSetting(key, ISLAND_VISUALS_FEATURE_ID)
            },
        )
        if (animationOptions) {
            IslandAnimationOptionsBottomSheet(
                viewModel = viewModel,
                highlightSetting = highlightSetting,
                onDismissRequest = { animationOptions = false },
            )
        }
        ConfigSliderItem(
            titleRes = R.string.island_animation_speed_title,
            value = viewModel.islandAnimation.speed,
            onValueChange = {
                HapticUtil.performUIHaptic(view)
                viewModel.setIslandAnimationSpeed(it)
            },
            valueRange = 0.5f..1.5f,
            increment = 0.1f,
            iconRes = R.drawable.rounded_format_size_24,
            valueFormatter = { "${(it * 100).toInt()}%" },
            modifier = Modifier.highlight("island_animation_speed", highlightSetting),
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TranslatableText(
            stringResId = R.string.island_section_experimental,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
        RoundedCardContainer(
            spacing = 2.dp,
            cornerRadius = 24.dp,
        ) {
            val stillSettings = remember { SettingsRepository.islandEditor(context) }
            var preferStill by remember { mutableStateOf(stillSettings.isIslandPreferStillEnabled()) }
            IconToggleItem(
                iconRes = R.drawable.rounded_motion_photos_paused_24,
                title = stringResource(R.string.island_prefer_still_title),
                titleRes = R.string.island_prefer_still_title,
                description = stringResource(R.string.island_prefer_still_summary),
                descriptionRes = R.string.island_prefer_still_summary,
                helpText = stringResource(R.string.island_prefer_still_info),
                helpTextRes = R.string.island_prefer_still_info,
                isChecked = preferStill,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    preferStill = checked
                    stillSettings.setIslandPreferStillEnabled(checked)
                },
                modifier = Modifier.highlight("island_prefer_still", highlightSetting),
            )
            if (preferStill || highlightSetting == "island_still_hide_media_icon_title") {
                var hideMediaIcon by remember { mutableStateOf(stillSettings.isIslandStillHideMediaIconEnabled()) }
                IconToggleItem(
                    iconRes = R.drawable.rounded_music_note_24,
                    modifier = Modifier.whatsNewSetting("island_still_hide_media_icon").highlight("island_still_hide_media_icon_title", highlightSetting),
                    title = stringResource(R.string.island_still_hide_media_icon_title),
                    titleRes = R.string.island_still_hide_media_icon_title,
                    isChecked = hideMediaIcon,
                    enabled = preferStill,
                    onCheckedChange = { checked ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        hideMediaIcon = checked
                        stillSettings.setIslandStillHideMediaIconEnabled(checked)
                    },
                )
            }
        }
    }
}
