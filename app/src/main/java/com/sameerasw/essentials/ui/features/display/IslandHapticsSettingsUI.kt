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
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.ui.components.sliders.ConfigSliderItem
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.pickers.SegmentedPicker
import com.sameerasw.essentials.ui.modifiers.CopyLinkHost
import com.sameerasw.essentials.ui.modifiers.highlight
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
import pl.nes0x.nesland.ui.design.NeslandSettingsCategoryPanels
import pl.nes0x.nesland.ui.design.NeslandSettingsCategoryGate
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

    // Keep the master on the index and the preference observer in the host page. Child panels
    // are removed immediately on hardware/system unavailability or master disable.
    // The existing session gate also rejects callbacks from retired Playground drafts.
    CopyLinkHost(modifier = modifier) {
        IslandSettingsPage {
            NeslandSettingsCategoryGate(
                categories = IslandHapticsCategory.entries,
                featureId = ISLAND_HAPTICS_FEATURE_ID,
                highlightSetting = highlightSetting,
                canConfigure = settings.enabled && playbackReady,
                blockedReason = unavailableReason?.let { stringResource(it) },
                master = {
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
                            modifier = Modifier.highlight(IslandHapticsCategory.MASTER_SETTING, highlightSetting),
                        )
                    }
                },
            ) {
                NeslandSettingsCategoryPanels(
                    categories = IslandHapticsCategory.entries,
                    featureId = ISLAND_HAPTICS_FEATURE_ID,
                    highlightSetting = highlightSetting,
                ) { category, targetHighlight ->
                    if (category == IslandHapticsCategory.Default) {
                        RoundedCardContainer {
                            HapticDefaultCard(
                                profile = settings.base,
                                highlightSetting = targetHighlight,
                                onChange = { transform -> update { it.copy(base = transform(it.base)) } },
                                onTest = {
                                    if (session == pl.nes0x.nesland.playground.IslandPlayground.sessionId) {
                                        pl.nes0x.nesland.haptics.IslandHapticsTestSupport.testProfile(
                                            context, settings.base.type, settings.base.intensity,
                                        )
                                    }
                                },
                            )
                        }
                    } else {
                        RoundedCardContainer(spacing = 2.dp) {
                            category.targets.forEach { target ->
                                HapticTargetCard(
                                    target = target,
                                    settings = settings,
                                    base = settings.base,
                                    highlightSetting = targetHighlight,
                                    onChange = { override ->
                                        update { current ->
                                            current.copy(targets = current.targets + (target to override))
                                        }
                                    },
                                    onTest = { override ->
                                        if (session == pl.nes0x.nesland.playground.IslandPlayground.sessionId) {
                                            pl.nes0x.nesland.haptics.IslandHapticsTestSupport.testTarget(context, target, override)
                                        }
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

@Composable
private fun HapticDefaultCard(
    profile: IslandHapticProfile,
    highlightSetting: String?,
    onChange: ((IslandHapticProfile) -> IslandHapticProfile) -> Unit,
    onTest: () -> Unit,
) {
    CopyLinkHost(
        modifier = Modifier.fillMaxWidth().highlight(IslandHapticsCategory.Default.key, highlightSetting),
        title = R.string.island_haptics_section_default,
        description = R.string.island_haptics_default_desc,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceBright).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TranslatableText(
                stringResId = R.string.island_haptics_default_desc,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HapticTypeChips(
                selected = profile.type,
                allowDefault = true,
                onSelect = { type -> onChange { it.copy(type = type) } },
            )
            ConfigSliderItem(
                titleRes = R.string.island_haptics_intensity,
                value = profile.intensity,
                onValueChange = { value -> onChange { it.copy(intensity = value) } },
                valueRange = 0.1f..1f,
                steps = 8,
                increment = 0.1f,
                valueFormatter = { "${(it * 100).roundToInt()}%" },
                iconRes = R.drawable.rounded_mobile_vibrate_24,
                modifier = Modifier.fillMaxWidth(),
            )
            TestButton(onClick = onTest)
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
    CopyLinkHost(
        modifier = Modifier.fillMaxWidth().highlight(targetHighlightKey(target), highlightSetting),
        title = targetTitle(target),
        description = targetDescription(target),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceBright)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    painter = painterResource(targetIcon(target)),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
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
