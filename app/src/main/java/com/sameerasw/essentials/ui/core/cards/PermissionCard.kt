/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Core UI Components
 * File: PermissionCard.kt
 * Description: Compact permission requirement card with status, actions and expandable help.
 */

package com.sameerasw.essentials.ui.core.cards

import pl.nes0x.nesland.ui.design.NeslandDisclosure
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import pl.nes0x.taskerislandintegration.design.HostActionTarget
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.modifiers.CopyLinkHost
import com.sameerasw.essentials.utils.ColorUtil
import com.sameerasw.essentials.utils.HapticUtil

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PermissionCard(
    iconRes: Int,
    title: Any,
    dependentFeatures: List<Any>,
    actionLabel: Any = R.string.perm_action_grant,
    isGranted: Boolean,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryActionLabel: Any? = null,
    onSecondaryActionClick: (() -> Unit)? = null,
    shizukuActionLabel: Any? = null,
    shizukuActionEnabled: Boolean = false,
    onShizukuActionClick: (() -> Unit)? = null,
    instructions: Any? = null,
    description: Any? = null,
) {
    CopyLinkHost(modifier = modifier, title = title, description = description) {
        PermissionCardContent(
            iconRes = iconRes,
            title = title,
            dependentFeatures = dependentFeatures,
            actionLabel = actionLabel,
            isGranted = isGranted,
            onActionClick = onActionClick,
            secondaryActionLabel = secondaryActionLabel,
            onSecondaryActionClick = onSecondaryActionClick,
            shizukuActionLabel = shizukuActionLabel,
            shizukuActionEnabled = shizukuActionEnabled,
            onShizukuActionClick = onShizukuActionClick,
            instructions = instructions,
            description = description,
        )
    }
}

@Composable
private fun resolveText(value: Any?): String? =
    when (value) {
        is Int -> stringResource(id = value)
        is String -> value
        else -> null
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PermissionCardContent(
    iconRes: Int,
    title: Any,
    dependentFeatures: List<Any>,
    actionLabel: Any,
    isGranted: Boolean,
    onActionClick: () -> Unit,
    secondaryActionLabel: Any?,
    onSecondaryActionClick: (() -> Unit)?,
    shizukuActionLabel: Any?,
    shizukuActionEnabled: Boolean,
    onShizukuActionClick: (() -> Unit)?,
    instructions: Any?,
    description: Any?,
) {
    val view = LocalView.current
    val resolvedTitle = resolveText(title).orEmpty()
    val fullDescription = resolveText(description)
    val explanation = settingsExplanation(fullDescription)
    val resolvedDescription = explanation.summary
    val resolvedActionLabel = resolveText(actionLabel).orEmpty()
    val resolvedSecondaryLabel = resolveText(secondaryActionLabel)
    val resolvedShizukuLabel = resolveText(shizukuActionLabel)
    val resolvedInstructions = resolveText(instructions)
    val featureNames = dependentFeatures.mapNotNull { value -> resolveText(value)?.takeIf(String::isNotBlank)?.let { value to it } }.distinctBy { it.second }
    val hasDetails =
        (!resolvedInstructions.isNullOrBlank() && resolvedInstructions != fullDescription) ||
            explanation.details != null ||
            featureNames.isNotEmpty()
    var detailsExpanded by rememberSaveable { mutableStateOf(false) }

    RoundedCardContainer(
        modifier = Modifier.fillMaxWidth(),
        spacing = 0.dp,
        cornerRadius = 24.dp,
        containerColor = MaterialTheme.colorScheme.surfaceBright,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SettingsIconBadge(
                    iconRes = iconRes,
                    colorKey = resolvedTitle,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = resolvedTitle,
                        modifier = Modifier.permissionTranslationTarget(title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!resolvedDescription.isNullOrBlank()) {
                        Text(
                            text = resolvedDescription,
                            modifier = Modifier.permissionTranslationTarget(description),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (isGranted) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_check_circle_24),
                        contentDescription = stringResource(R.string.perm_action_granted),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PermissionActionButton(
                    label = resolvedActionLabel, labelRes = actionLabel as? Int,
                    onClick = { HapticUtil.performVirtualKeyHaptic(view); onActionClick() },
                    modifier = Modifier.weight(1f), outlined = isGranted && resolvedSecondaryLabel == null,
                )
                if (!isGranted && resolvedSecondaryLabel != null && onSecondaryActionClick != null) {
                    PermissionActionButton(
                        label = resolvedSecondaryLabel, labelRes = secondaryActionLabel as? Int,
                        onClick = { HapticUtil.performVirtualKeyHaptic(view); onSecondaryActionClick() },
                        modifier = Modifier.weight(1f), outlined = true,
                    )
                }
                if (hasDetails) {
                    HostActionTarget(R.string.permission_what_for) { target ->
                        TextButton(
                            modifier = target,
                            onClick = { HapticUtil.performVirtualKeyHaptic(view); detailsExpanded = !detailsExpanded },
                        ) {
                            Icon(painterResource(R.drawable.rounded_help_24), null, Modifier.size(18.dp))
                            Text(stringResource(R.string.permission_what_for),
                                style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }
            if (!isGranted && resolvedShizukuLabel != null && onShizukuActionClick != null) {
                Spacer(Modifier.height(10.dp))
                PermissionActionButton(
                    label = resolvedShizukuLabel, labelRes = shizukuActionLabel as? Int,
                    onClick = { HapticUtil.performVirtualKeyHaptic(view); onShizukuActionClick() },
                    modifier = Modifier.fillMaxWidth(), outlined = true, enabled = shizukuActionEnabled,
                )
            }
            NeslandDisclosure(expanded = detailsExpanded && hasDetails, topGap = 10.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    featureNames.forEach { (source, feature) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().permissionTranslationTarget(source),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = feature,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    explanation.details?.let {
                        Text(it, modifier = Modifier.fillMaxWidth().permissionTranslationTarget(description), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!resolvedInstructions.isNullOrBlank() && resolvedInstructions != fullDescription) {
                        Text(
                            text = resolvedInstructions,
                            modifier = Modifier.fillMaxWidth().permissionTranslationTarget(instructions),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.permissionTranslationTarget(value: Any?): Modifier =
    (value as? Int)?.let { translationEditTarget(it) } ?: this

@Composable
private fun PermissionActionButton(
    label: String, labelRes: Int?, onClick: () -> Unit, modifier: Modifier,
    outlined: Boolean, enabled: Boolean = true,
) {
    HostActionTarget(labelRes, modifier = modifier) { target ->
        if (outlined) OutlinedButton(onClick = onClick, enabled = enabled, modifier = target) {
            Text(label, style = MaterialTheme.typography.labelMedium)
        } else Button(onClick = onClick, enabled = enabled, modifier = target) {
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
