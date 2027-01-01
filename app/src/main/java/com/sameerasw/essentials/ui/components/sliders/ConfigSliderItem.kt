/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Module
 * File: ConfigSliderItem.kt
 * Description: UI layout element for ConfigSliderItem.kt.
 */

package com.sameerasw.essentials.ui.components.sliders
import pl.nes0x.taskerislandintegration.design.contextMenuFocus

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenu
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenuItem
import com.sameerasw.essentials.ui.modifiers.CopyLinkMenuItem
import com.sameerasw.essentials.ui.modifiers.rememberCopyLinkAction
import com.sameerasw.essentials.ui.modifiers.rememberLinkableModifier
import com.sameerasw.essentials.ui.modifiers.rowTranslationTargets
import com.sameerasw.essentials.ui.modifiers.TranslationRowMenuItems
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.ui.core.cards.settingSummary
import com.sameerasw.essentials.ui.core.cards.settingDetails
import com.sameerasw.essentials.ui.core.cards.settingsRowHelp
import com.sameerasw.essentials.ui.core.cards.SettingsHelpIcon
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConfigSliderItem(
    title: String? = null,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    increment: Float = 0.1f,
    valueFormatter: ((Float) -> String)? = null,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    iconRes: Int = 0,
    description: String? = null,
    icon: Int? = null,
    subtitle: String? = null,
    showValue: Boolean = true,
    allowDecimals: Boolean = increment < 1f,
    pastelIcon: Boolean = false,
    titleRes: Int? = null,
    descriptionRes: Int? = null,
    helpText: String? = null,
    helpTextRes: Int? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    precision: SliderPrecision? = null,
) {
    val view = LocalView.current
    val finalIconRes = icon ?: iconRes
    val label = title ?: stringResource(requireNotNull(titleRes))
    val descriptionCandidate = settingSummary(subtitle ?: description, descriptionRes, titleRes)
    val help = settingDetails(helpText, helpTextRes, titleRes)
    var showMenu by remember { mutableStateOf(false) }
    var showValueEntry by remember { mutableStateOf(false) }
    val linked = rememberLinkableModifier(modifier, titleRes ?: label)
    val copyLinkAction = rememberCopyLinkAction(linked)
    val translationTargets = rowTranslationTargets(linked, titleRes ?: label, descriptionCandidate?.resourceId ?: descriptionCandidate?.text)
    val descriptionPart = descriptionCandidate?.let {
        it.copy(resourceId = it.resourceId ?: translationTargets.firstOrNull { target -> target.description }?.id)
    }
    val rowHelp = remember(descriptionPart, help) { settingsRowHelp(descriptionPart, help) }
    val finalDescription = rowHelp.summary

    val decimals = precision != null || allowDecimals
    val formatter: (Float) -> String = valueFormatter ?: precision?.let { it::format } ?: { "%.0f".format(it) }
    val formattedValue = if (showValue) formatter(value) else ""
    val directEntry = precision != null && formattedValue.isNotBlank()

    fun step(direction: Int, coarse: Boolean = false) {
        val next = stepSliderValue(value, increment, direction, valueRange, precision, coarse)
        if (next != value) {
            HapticUtil.performVirtualKeyHaptic(view)
            onValueChange(next)
            onValueChangeFinished?.invoke()
        }
    }

    Column(
        modifier =
            linked.contextMenuFocus(showMenu || showValueEntry)
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceBright,
                    shape = RoundedCornerShape(MaterialTheme.shapes.extraSmall.bottomEnd),
                ).combinedClickable(
                    onClick = {},
                    onLongClick = if (enabled || copyLinkAction != null || translationTargets.isNotEmpty()) {
                        {
                            HapticUtil.performVirtualKeyHaptic(view)
                            showMenu = true
                        }
                    } else null,
                ).padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 8.dp),
    ) {
        Box {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (finalIconRes != 0) {
                    com.sameerasw.essentials.ui.core.cards.SettingsIconBadge(
                        iconRes = finalIconRes,
                        colorKey = label,
                        pastel = pastelIcon,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    val titleText = if (!directEntry && formattedValue.isNotBlank()) "$label: $formattedValue" else label
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.bodyMedium,
                        color =
                            if (enabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = 0.38f,
                                )
                            },
                    )
                    if (finalDescription != null) {
                        Text(
                            text = finalDescription,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (directEntry) {
                    val editValue = stringResource(R.string.action_set_value)
                    TextButton(
                        onClick = { showValueEntry = true },
                        enabled = enabled,
                        modifier = Modifier.semantics { contentDescription = "$editValue: $formattedValue" },
                    ) { Text(formattedValue) }
                }
                SettingsHelpIcon(label, rowHelp.message)
                trailingContent?.invoke()
            }

            if (showValueEntry) {
                SegmentedDropdownMenu(
                    expanded = showValueEntry,
                    onDismissRequest = { showValueEntry = false },
                ) {
                    SliderValueEntry(
                        value = value,
                        valueRange = valueRange,
                        decimals = decimals,
                        precision = precision,
                        onSubmit = { entered ->
                            showValueEntry = false
                            HapticUtil.performVirtualKeyHaptic(view)
                            if (enabled) {
                                val next = precision?.normalize(entered, valueRange) ?: entered.coerceIn(valueRange)
                                if (next != value) {
                                    onValueChange(next)
                                    onValueChangeFinished?.invoke()
                                }
                            }
                        },
                    )
                }
            }

            if (showMenu) {
                SegmentedDropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    if (enabled) {
                        SegmentedDropdownMenuItem(
                            labelRes = R.string.action_set_value,
                            onClick = {
                                showMenu = false
                                showValueEntry = true
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_numbers_24),
                                    contentDescription = null,
                                )
                            },
                        )
                    }
                    TranslationRowMenuItems(translationTargets) { showMenu = false }
                    if (copyLinkAction != null) {
                        CopyLinkMenuItem {
                            showMenu = false
                            copyLinkAction()
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SliderStepButton(
                direction = -1,
                enabled = enabled,
                repeat = precision != null,
                modifier = Modifier.padding(end = 4.dp),
                onStep = { coarse -> step(-1, coarse) },
            )

            Slider(
                value = value,
                onValueChange = {
                    val next = precision?.normalize(it, valueRange) ?: it
                    if (next != value) HapticUtil.performSliderHaptic(view)
                    if (precision == null || next != value) onValueChange(next)
                },
                valueRange = valueRange,
                steps = steps,
                onValueChangeFinished = onValueChangeFinished,
                modifier = Modifier.weight(1f),
                enabled = enabled,
            )

            SliderStepButton(
                direction = 1,
                enabled = enabled,
                repeat = precision != null,
                modifier = Modifier.padding(start = 4.dp),
                onStep = { coarse -> step(1, coarse) },
            )
        }
    }

}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SliderStepButton(
    direction: Int,
    enabled: Boolean,
    repeat: Boolean,
    modifier: Modifier,
    onStep: (coarse: Boolean) -> Unit,
) {
    val iconRes = if (direction > 0) R.drawable.rounded_add_24 else R.drawable.rounded_remove_24
    val description = stringResource(
        if (direction > 0) R.string.content_desc_increase else R.string.content_desc_decrease,
    )
    val content: @Composable () -> Unit = {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.38f),
        )
    }

    if (!repeat) {
        IconButton(onClick = { onStep(false) }, modifier = modifier, enabled = enabled, content = content)
        return
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var repeating by remember { mutableStateOf(false) }
    val latestStep by rememberUpdatedState(onStep)
    LaunchedEffect(pressed, repeating, enabled) {
        if (!pressed || !enabled) {
            repeating = false
        } else if (repeating) {
            while (true) {
                delay(120)
                latestStep(true)
            }
        }
    }

    Box(
        modifier = modifier.size(48.dp).clip(CircleShape).combinedClickable(
            interactionSource = interaction,
            indication = androidx.compose.material3.ripple(),
            enabled = enabled,
            role = Role.Button,
            onClick = { onStep(false) },
            onLongClick = {
                onStep(true)
                repeating = true
            },
        ),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun SliderValueEntry(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    decimals: Boolean,
    precision: SliderPrecision?,
    onSubmit: (Float) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    var text by remember {
        val start = precision?.entryText(value) ?: if (decimals) value.toString() else value.toInt().toString()
        mutableStateOf(TextFieldValue(start, TextRange(0, start.length)))
    }

    fun submit() {
        text.text.trim().replace(',', '.').toFloatOrNull()?.takeIf { it.isFinite() }?.let { entered ->
            onSubmit(precision?.fromEntryValue(entered) ?: entered)
        }
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { input ->
                    val allowed = input.text.filter { it.isDigit() || it == '-' || (decimals && (it == '.' || it == ',')) }
                    text = input.copy(text = allowed)
                },
                singleLine = true,
                label = { TranslatableText(R.string.slider_value_label) },
                supportingText = {
                    Text(
                        if (precision != null) {
                            "${precision.format(valueRange.start)} - ${precision.format(valueRange.endInclusive)}"
                        } else if (decimals) {
                            "${valueRange.start} - ${valueRange.endInclusive}"
                        } else {
                            "${valueRange.start.toInt()} - ${valueRange.endInclusive.toInt()}"
                        },
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (decimals) KeyboardType.Decimal else KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .width(170.dp)
                    .focusRequester(focusRequester),
            )
            IconButton(onClick = { submit() }, modifier = Modifier.padding(start = 4.dp)) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_check_24),
                    contentDescription = stringResource(R.string.action_save),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
