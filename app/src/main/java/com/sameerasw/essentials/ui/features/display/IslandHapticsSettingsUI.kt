package com.sameerasw.essentials.ui.features.display

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.ui.components.sliders.ConfigSliderItem
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.pickers.SegmentedPicker
import com.sameerasw.essentials.ui.modifiers.CopyLinkHost
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.core.cards.SettingsIconBadge
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.R
import pl.nes0x.nesland.haptics.islandHapticUnavailableReason
import pl.nes0x.nesland.haptics.islandHapticRecoveryAction
import pl.nes0x.nesland.haptics.rememberIslandHapticCapabilities
import pl.nes0x.nesland.haptics.IslandHapticOverride
import pl.nes0x.nesland.haptics.IslandHapticOverrideMode
import pl.nes0x.nesland.haptics.IslandHapticProfile
import pl.nes0x.nesland.haptics.IslandHapticSettings
import pl.nes0x.nesland.haptics.IslandHapticSettingsStore
import pl.nes0x.nesland.haptics.IslandHapticTarget
import pl.nes0x.nesland.haptics.IslandHapticType
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IslandHapticsSettingsUI(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    highlightSetting: String? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val session = remember { pl.nes0x.nesland.playground.IslandPlayground.sessionId }
    var settings by remember { mutableStateOf(IslandHapticSettingsStore.get(context, session != null)) }
    androidx.compose.runtime.DisposableEffect(context) {
        val repo = com.sameerasw.essentials.data.repository.SettingsRepository.islandEditor(context)
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        val reload = Runnable {
            IslandHapticSettingsStore.invalidate()
            settings = IslandHapticSettingsStore.get(context, pl.nes0x.nesland.playground.IslandPlayground.active.value)
        }
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key.startsWith("island_haptics_")) {
                handler.removeCallbacks(reload)
                handler.post(reload)
            }
        }
        repo.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            repo.unregisterOnSharedPreferenceChangeListener(listener)
            handler.removeCallbacks(reload)
        }
    }
    val capabilities = rememberIslandHapticCapabilities()
    val unavailableReason = islandHapticUnavailableReason(capabilities)
    val playbackReady = unavailableReason == null

    fun update(transform: (IslandHapticSettings) -> IslandHapticSettings) {
        if (session != pl.nes0x.nesland.playground.IslandPlayground.sessionId) return
        settings = IslandHapticSettingsStore.update(context, session != null, transform)
    }

    // The host feature page already owns the vertical scroll. A second scroll container
    // crashes with an infinite height constraint, so this page only lays out its content.
    CopyLinkHost(modifier = modifier) {
        IslandSettingsPage {
            IslandSettingsSection(R.string.island_haptics_section_global) {
                RoundedCardContainer {
                    IconToggleItem(
                        iconRes = R.drawable.rounded_mobile_vibrate_24,
                        title = stringResource(R.string.island_haptics_enabled_title),
                        titleRes = R.string.island_haptics_enabled_title,
                        description = stringResource(R.string.island_haptics_enabled_desc),
                        descriptionRes = R.string.island_haptics_enabled_desc,
                        isChecked = playbackReady && settings.enabled,
                        unavailableReason = unavailableReason?.let { stringResource(it) },
                        onUnavailableOpenSettings = islandHapticRecoveryAction(context, capabilities),
                        onCheckedChange = { enabled ->
                            update { it.copy(enabled = enabled) }
                        },
                        modifier = Modifier.highlight("island_haptics_enabled", highlightSetting),
                    )
                }
            }

            AnimatedVisibility(visible = settings.enabled && playbackReady) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    IslandSettingsSection(R.string.island_haptics_section_default) {
                        RoundedCardContainer {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .highlight("island_haptics_base", highlightSetting)
                                    .background(MaterialTheme.colorScheme.surfaceBright)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                TranslatableText(stringResId = R.string.island_haptics_default_desc,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                HapticTypeChips(
                                    selected = settings.base.type,
                                    allowDefault = true,
                                    onSelect = { type -> update { it.copy(base = it.base.copy(type = type)) } },
                                )
                                ConfigSliderItem(
                                    titleRes = R.string.island_haptics_intensity,
                                    value = settings.base.intensity,
                                    onValueChange = { value ->
                                        update { it.copy(base = it.base.copy(intensity = value)) }
                                    },
                                    valueRange = 0.1f..1f,
                                    steps = 8,
                                    increment = 0.1f,
                                    valueFormatter = { "${(it * 100).roundToInt()}%" },
                                    iconRes = R.drawable.rounded_mobile_vibrate_24,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                TestButton {
                                    pl.nes0x.nesland.haptics.IslandHapticsTestSupport.testProfile(
                                        context,
                                        settings.base.type,
                                        settings.base.intensity,
                                    )
                                }
                            }
                        }
                    }

                    IslandSettingsSection(R.string.island_haptics_section_elements) {
                        RoundedCardContainer(spacing = 2.dp) {
                            listOf(
                                IslandHapticTarget.PILL,
                                IslandHapticTarget.LINE,
                                IslandHapticTarget.CARD,
                                IslandHapticTarget.NOTIFICATION,
                                IslandHapticTarget.BUTTON,
                                IslandHapticTarget.SWITCH,
                            ).forEach { target ->
                                HapticTargetCard(
                                    target = target,
                                    settings = settings,
                                    base = settings.base,
                                    highlightSetting = highlightSetting,
                                    onChange = { override ->
                                        update { current ->
                                            current.copy(targets = current.targets + (target to override))
                                        }
                                    },
                                    onTest = { override ->
                                        pl.nes0x.nesland.haptics.IslandHapticsTestSupport.testTarget(context, target, override)
                                    },
                                )
                            }
                        }
                    }

                    IslandSettingsSection(R.string.island_haptics_section_gestures) {
                        RoundedCardContainer(spacing = 2.dp) {
                            listOf(
                                IslandHapticTarget.GESTURE,
                                IslandHapticTarget.HOLD,
                                IslandHapticTarget.THRESHOLD,
                                IslandHapticTarget.ISLAND_SURFACE,
                            ).forEach { target ->
                                HapticTargetCard(
                                    target = target,
                                    settings = settings,
                                    base = settings.base,
                                    highlightSetting = highlightSetting,
                                    onChange = { override ->
                                        update { current ->
                                            current.copy(targets = current.targets + (target to override))
                                        }
                                    },
                                    onTest = { override ->
                                        pl.nes0x.nesland.haptics.IslandHapticsTestSupport.testTarget(context, target, override)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HapticTargetCard(
    target: IslandHapticTarget,
    settings: IslandHapticSettings,
    base: IslandHapticProfile,
    highlightSetting: String?,
    onChange: (IslandHapticOverride) -> Unit,
    onTest: (IslandHapticOverride?) -> Unit,
) {
    val override = settings.target(target)
    val modeLabels = mapOf(
        IslandHapticOverrideMode.DEFAULT to stringResource(R.string.island_haptics_mode_default),
        IslandHapticOverrideMode.DISABLED to stringResource(R.string.island_haptics_mode_off),
        IslandHapticOverrideMode.CUSTOM to stringResource(R.string.island_haptics_mode_custom),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .highlight("island_haptics_target_${target.key}", highlightSetting)
            .background(MaterialTheme.colorScheme.surfaceBright)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsIconBadge(iconRes = targetIcon(target), colorKey = target)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TranslatableText(stringResId = targetTitle(target), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                TranslatableText(stringResId = targetDescription(target), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        SegmentedPicker(
            items = listOf(
                IslandHapticOverrideMode.DEFAULT,
                IslandHapticOverrideMode.DISABLED,
                IslandHapticOverrideMode.CUSTOM,
            ),
            selectedItem = override.mode,
            onItemSelected = { mode ->
                val next = when (mode) {
                    IslandHapticOverrideMode.DEFAULT -> IslandHapticOverride.Default
                    IslandHapticOverrideMode.DISABLED -> IslandHapticOverride(IslandHapticOverrideMode.DISABLED)
                    IslandHapticOverrideMode.CUSTOM -> IslandHapticOverride(
                        IslandHapticOverrideMode.CUSTOM,
                        if (override.type != IslandHapticType.DEFAULT) override.type else base.type,
                        if (override.mode == IslandHapticOverrideMode.CUSTOM) override.intensity else base.intensity,
                    )
                }
                onChange(next)
            },
            labelProvider = { mode -> modeLabels.getValue(mode) },
            modifier = Modifier.fillMaxWidth(),
        )
        AnimatedVisibility(visible = override.mode == IslandHapticOverrideMode.CUSTOM) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HapticTypeChips(
                    selected = override.type,
                    allowDefault = true,
                    onSelect = { type -> onChange(override.copy(type = type)) },
                )
                ConfigSliderItem(
                    titleRes = R.string.island_haptics_intensity,
                    value = override.intensity,
                    onValueChange = { value ->
                        onChange(override.copy(mode = IslandHapticOverrideMode.CUSTOM, intensity = value))
                    },
                    valueRange = 0.1f..1f,
                    steps = 8,
                    increment = 0.1f,
                    valueFormatter = { "${(it * 100).roundToInt()}%" },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        when (override.mode) {
            IslandHapticOverrideMode.DEFAULT -> TranslatableText(stringResId = R.string.island_haptics_inherits,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IslandHapticOverrideMode.DISABLED -> TranslatableText(stringResId = R.string.island_haptics_disabled_hint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IslandHapticOverrideMode.CUSTOM -> Unit
        }
        if (override.mode != IslandHapticOverrideMode.DISABLED) {
            TestButton {
                onTest(if (override.mode == IslandHapticOverrideMode.CUSTOM) override else null)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HapticTypeChips(
    selected: IslandHapticType,
    allowDefault: Boolean,
    onSelect: (IslandHapticType) -> Unit,
) {
    val types = if (allowDefault) listOf(IslandHapticType.DEFAULT) + IslandHapticType.selectable else IslandHapticType.selectable
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        types.forEach { type ->
            FilterChip(
                selected = selected == type,
                onClick = { onSelect(type) },
                label = { Text(hapticTypeLabel(type)) },
            )
        }
    }
}

@Composable
private fun TestButton(onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(modifier = Modifier.translationEditTarget(R.string.island_haptics_test), onClick = onClick) {
            Icon(
                painter = painterResource(R.drawable.rounded_play_arrow_24),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
            Text(stringResource(R.string.island_haptics_test))
        }
    }
}

@Composable
private fun hapticTypeLabel(type: IslandHapticType): String = when (type) {
    IslandHapticType.DEFAULT -> stringResource(R.string.island_haptics_type_default)
    IslandHapticType.SUBTLE -> stringResource(R.string.island_haptics_type_subtle)
    IslandHapticType.TICK -> stringResource(R.string.island_haptics_type_tick)
    IslandHapticType.CLICK -> stringResource(R.string.island_haptics_type_click)
    IslandHapticType.DOUBLE -> stringResource(R.string.island_haptics_type_double)
    IslandHapticType.STRONG -> stringResource(R.string.island_haptics_type_strong)
    IslandHapticType.RUMBLE -> stringResource(R.string.island_haptics_type_rumble)
}

private fun targetIcon(target: IslandHapticTarget): Int = when (target) {
    IslandHapticTarget.PILL -> R.drawable.rounded_pill_24
    IslandHapticTarget.LINE -> R.drawable.rounded_line_weight_24
    IslandHapticTarget.CARD -> R.drawable.rounded_widgets_24
    IslandHapticTarget.BUTTON -> R.drawable.rounded_smart_button_24
    IslandHapticTarget.SWITCH -> R.drawable.rounded_toggle_on_24
    IslandHapticTarget.NOTIFICATION -> R.drawable.rounded_notifications_unread_24
    IslandHapticTarget.GESTURE -> R.drawable.rounded_swipe_right_alt_24
    IslandHapticTarget.HOLD -> R.drawable.rounded_touch_app_24
    IslandHapticTarget.THRESHOLD -> R.drawable.rounded_drag_handle_24
    IslandHapticTarget.ISLAND_SURFACE -> R.drawable.rounded_upcoming_24
}

private fun targetTitle(target: IslandHapticTarget): Int = when (target) {
    IslandHapticTarget.PILL -> R.string.island_haptics_target_pill_title
    IslandHapticTarget.LINE -> R.string.island_haptics_target_line_title
    IslandHapticTarget.CARD -> R.string.island_haptics_target_card_title
    IslandHapticTarget.BUTTON -> R.string.island_haptics_target_button_title
    IslandHapticTarget.SWITCH -> R.string.island_haptics_target_switch_title
    IslandHapticTarget.NOTIFICATION -> R.string.island_haptics_target_notification_title
    IslandHapticTarget.GESTURE -> R.string.island_haptics_target_gesture_title
    IslandHapticTarget.HOLD -> R.string.island_haptics_target_hold_title
    IslandHapticTarget.THRESHOLD -> R.string.island_haptics_target_threshold_title
    IslandHapticTarget.ISLAND_SURFACE -> R.string.island_haptics_target_island_title
}

private fun targetDescription(target: IslandHapticTarget): Int = when (target) {
    IslandHapticTarget.PILL -> R.string.island_haptics_target_pill_desc
    IslandHapticTarget.LINE -> R.string.island_haptics_target_line_desc
    IslandHapticTarget.CARD -> R.string.island_haptics_target_card_desc
    IslandHapticTarget.BUTTON -> R.string.island_haptics_target_button_desc
    IslandHapticTarget.SWITCH -> R.string.island_haptics_target_switch_desc
    IslandHapticTarget.NOTIFICATION -> R.string.island_haptics_target_notification_desc
    IslandHapticTarget.GESTURE -> R.string.island_haptics_target_gesture_desc
    IslandHapticTarget.HOLD -> R.string.island_haptics_target_hold_desc
    IslandHapticTarget.THRESHOLD -> R.string.island_haptics_target_threshold_desc
    IslandHapticTarget.ISLAND_SURFACE -> R.string.island_haptics_target_island_desc
}
