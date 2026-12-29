package com.sameerasw.essentials.ui.features.display.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.island.model.INHERIT_ANIMATION_STYLE
import com.sameerasw.essentials.island.model.IslandAnimationPhase
import com.sameerasw.essentials.island.model.IslandAnimationStyle
import com.sameerasw.essentials.island.model.settingKey
import com.sameerasw.essentials.island.model.titleRes
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheet
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandChoiceSheet
import pl.nes0x.nesland.ui.design.SelectionSection
import pl.nes0x.nesland.ui.design.SelectionStyle
import pl.nes0x.nesland.ui.design.resourceSelectionOption

/** Deep links to a style open the sheet; ordinary entry and speed links stay on the page. */
internal val animationStyleSettingKeys = setOf("island_animation_style", "island_animation_smooth_variant") +
    IslandAnimationPhase.entries.map { it.settingKey }

internal fun opensAnimationStyleSheet(settingKey: String?): Boolean = settingKey in animationStyleSettingKeys

/** Only presentation changes: all existing preference keys and automation values stay the same. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IslandAnimationOptionsBottomSheet(
    viewModel: MainViewModel,
    highlightSetting: String?,
    onDismissRequest: () -> Unit,
) {
    val view = LocalView.current
    EssentialsBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TranslatableText(
                stringResId = R.string.island_animation_styles_title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            RoundedCardContainer {
                var styleSheet by rememberSaveable { mutableStateOf(false) }
                var variantSheet by rememberSaveable { mutableStateOf(false) }
                val animationStyle = viewModel.islandAnimationStyle.value
                val family = if (animationStyle.isSmoothVariant) IslandAnimationStyle.Smooth else animationStyle
                val variantTitleRes = if (animationStyle == IslandAnimationStyle.Smooth) R.string.island_animation_classic else animationStyle.titleRes
                LaunchedEffect(family) { if (family != IslandAnimationStyle.Smooth) variantSheet = false }
                IconToggleItem(
                    iconRes = R.drawable.rounded_motion_play_24,
                    title = stringResource(R.string.island_animation_default_title),
                    titleRes = R.string.island_animation_default_title,
                    description = stringResource(family.titleRes),
                    descriptionRes = family.titleRes,
                    helpText = stringResource(R.string.island_animation_style_help),
                    helpTextRes = R.string.island_animation_style_help,
                    showToggle = false,
                    onClick = { styleSheet = true },
                    trailingContent = { Icon(painterResource(R.drawable.rounded_chevron_right_24), null) },
                    modifier = Modifier.highlight("island_animation_style", highlightSetting),
                )
                if (styleSheet) NeslandChoiceSheet(
                    title = stringResource(R.string.island_animation_default_title),
                    titleRes = R.string.island_animation_default_title,
                    options = IslandAnimationStyle.entries.filter { !it.isSmoothVariant || it == IslandAnimationStyle.Smooth }.map { style ->
                        resourceSelectionOption(style, style.titleRes,
                            if (style == IslandAnimationStyle.Smooth) R.string.island_animation_family_smooth_desc else style.descriptionRes,
                            iconRes = style.iconRes)
                    },
                    selected = setOf(family),
                    style = SelectionStyle.SINGLE,
                    onDismissRequest = { styleSheet = false },
                    onChoose = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        viewModel.selectIslandAnimationFamily(it)
                        styleSheet = false
                    },
                )
                val smoothActive = family == IslandAnimationStyle.Smooth
                if (smoothActive || highlightSetting == "island_animation_smooth_variant") {
                    IconToggleItem(
                        iconRes = animationStyle.iconRes,
                        title = stringResource(R.string.island_animation_variant_title),
                        titleRes = R.string.island_animation_variant_title,
                        description = stringResource(if (smoothActive) variantTitleRes else R.string.island_animation_variant_select_smooth),
                        descriptionRes = if (smoothActive) variantTitleRes else R.string.island_animation_variant_select_smooth,
                        enabled = smoothActive,
                        helpText = stringResource(R.string.island_animation_variant_help),
                        helpTextRes = R.string.island_animation_variant_help,
                        showToggle = false,
                        onClick = { variantSheet = true },
                        trailingContent = { Icon(painterResource(R.drawable.rounded_chevron_right_24), null) },
                        modifier = Modifier.highlight("island_animation_smooth_variant", highlightSetting),
                    )
                    if (variantSheet) NeslandChoiceSheet(
                        title = stringResource(R.string.island_animation_variant_title),
                        titleRes = R.string.island_animation_variant_title,
                        options = IslandAnimationStyle.smoothVariants.map { style ->
                            resourceSelectionOption(style,
                                if (style == IslandAnimationStyle.Smooth) R.string.island_animation_classic else style.titleRes,
                                style.descriptionRes, iconRes = style.iconRes)
                        },
                        selected = setOf(animationStyle),
                        style = SelectionStyle.SINGLE,
                        onDismissRequest = { variantSheet = false },
                        onChoose = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.setIslandAnimationStyle(it)
                            variantSheet = false
                        },
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            TranslatableText(
                stringResId = R.string.island_animation_per_phase_title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TranslatableText(
                stringResId = R.string.island_animation_phase_help,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            RoundedCardContainer {
                IslandAnimationPhase.entries.forEach { phase ->
                    val selected = viewModel.islandAnimationPhaseStyles.value[phase]
                    var open by rememberSaveable(phase.name) { mutableStateOf(false) }
                    val descriptionRes = when (selected) {
                        null -> R.string.island_animation_inherit
                        IslandAnimationStyle.Smooth -> R.string.island_animation_classic
                        else -> selected.titleRes
                    }
                    IconToggleItem(
                        iconRes = R.drawable.rounded_motion_play_24,
                        title = stringResource(phase.titleRes),
                        titleRes = phase.titleRes,
                        description = stringResource(descriptionRes),
                        descriptionRes = descriptionRes,
                        showToggle = false,
                        onClick = { open = true },
                        trailingContent = { Icon(painterResource(R.drawable.rounded_chevron_right_24), null) },
                        modifier = Modifier.highlight(phase.settingKey, highlightSetting),
                    )
                    if (open) NeslandChoiceSheet(
                        title = stringResource(phase.titleRes),
                        titleRes = phase.titleRes,
                        options = listOf(resourceSelectionOption(INHERIT_ANIMATION_STYLE, R.string.island_animation_inherit)) +
                            IslandAnimationStyle.entries.map { style ->
                                resourceSelectionOption(style.key,
                                    if (style == IslandAnimationStyle.Smooth) R.string.island_animation_classic else style.titleRes,
                                    style.descriptionRes, iconRes = style.iconRes,
                                    section = SelectionSection(if (style.isSmoothVariant) R.string.island_animation_smooth else R.string.island_animation_other_families),
                                )
                            },
                        selected = setOf(selected?.key ?: INHERIT_ANIMATION_STYLE),
                        style = SelectionStyle.SINGLE,
                        onDismissRequest = { open = false },
                        onChoose = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            viewModel.setIslandAnimationPhaseStyle(phase, it)
                            open = false
                        },
                    )
                }
            }
        }
    }
}
