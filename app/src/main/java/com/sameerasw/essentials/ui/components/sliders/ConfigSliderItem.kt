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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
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
import java.math.BigDecimal
import java.math.RoundingMode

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
    valueFormatter: (Float) -> String = { "%.0f".format(it) },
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
) {
    val view = LocalView.current
    val context = LocalContext.current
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

    val decimals = allowDecimals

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
                    val formattedValue = if (showValue) valueFormatter(value) else ""
                    val titleText = if (formattedValue.isNotBlank()) "$label: $formattedValue" else label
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
                        onSubmit = { entered ->
                            showValueEntry = false
                            HapticUtil.performVirtualKeyHaptic(view)
                            onValueChange(entered.coerceIn(valueRange))
                            onValueChangeFinished?.invoke()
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
            IconButton(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    val newValue =
                        (
                            BigDecimal
                                .valueOf(value.toDouble())
                                .subtract(BigDecimal.valueOf(increment.toDouble()))
                                .setScale(2, RoundingMode.HALF_UP)
                        ).toFloat()
                    onValueChange(newValue.coerceIn(valueRange))
                    onValueChangeFinished?.invoke()
                },
                modifier = Modifier.padding(end = 4.dp),
                enabled = enabled,
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_remove_24),
                    contentDescription = stringResource(R.string.content_desc_decrease),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }

            Slider(
                value = value,
                onValueChange = {
                    if (it != value) {
                        HapticUtil.performSliderHaptic(view)
                    }
                    onValueChange(it)
                },
                valueRange = valueRange,
                steps = steps,
                onValueChangeFinished = onValueChangeFinished,
                modifier = Modifier.weight(1f),
                enabled = enabled,
            )

            IconButton(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    val newValue =
                        (
                            BigDecimal
                                .valueOf(value.toDouble())
                                .add(BigDecimal.valueOf(increment.toDouble()))
                                .setScale(2, RoundingMode.HALF_UP)
                        ).toFloat()
                    onValueChange(newValue.coerceIn(valueRange))
                    onValueChangeFinished?.invoke()
                },
                modifier = Modifier.padding(start = 4.dp),
                enabled = enabled,
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_add_24),
                    contentDescription = stringResource(R.string.content_desc_increase),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }

}

@Composable
private fun SliderValueEntry(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    decimals: Boolean,
    onSubmit: (Float) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    var text by remember {
        val start = if (decimals) value.toString() else value.toInt().toString()
        mutableStateOf(TextFieldValue(start, TextRange(0, start.length)))
    }

    fun submit() {
        text.text.trim().replace(',', '.').toFloatOrNull()?.let(onSubmit)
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
                        if (decimals) {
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
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
