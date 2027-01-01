/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Core UI Components
 * File: IconToggleItem.kt
 * Description: Standard settings item composable with leading icon, title, supporting text,
 * and trailing switch control.
 */

package com.sameerasw.essentials.ui.core.cards
import pl.nes0x.taskerislandintegration.design.contextMenuFocus

import com.sameerasw.essentials.ui.theme.cardListItemColors
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import com.sameerasw.essentials.utils.ColorUtil
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import com.sameerasw.essentials.ui.core.controls.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import pl.nes0x.nesland.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenu
import com.sameerasw.essentials.ui.modifiers.CopyLinkMenuItem
import com.sameerasw.essentials.ui.modifiers.rowTranslationTargets
import com.sameerasw.essentials.ui.modifiers.TranslationRowMenuItems
import com.sameerasw.essentials.ui.modifiers.rememberCopyLinkAction
import com.sameerasw.essentials.ui.modifiers.rememberLinkableModifier
import com.sameerasw.essentials.utils.HapticUtil

val LocalIconToggleStatus = androidx.compose.runtime.compositionLocalOf<(@Composable () -> Unit)?> { null }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IconToggleItem(
    iconRes: Int = 0,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    isChecked: Boolean = false,
    onCheckedChange: (Boolean) -> Unit = {},
    enabled: Boolean = true,
    onDisabledClick: (() -> Unit)? = null,
    showToggle: Boolean = true,
    onClick: (() -> Unit)? = null,
    subtitle: String? = null,
    icon: Int? = null,
    checked: Boolean? = null,
    onCheckedChangeWithPosition: ((Boolean, Offset) -> Unit)? = null,
    onSettingsClick: (() -> Unit)? = null,
    settingsIconRes: Int = R.drawable.rounded_settings_24,
    trailingContent: (@Composable () -> Unit)? = null,
    infoText: String? = null,
    onInfoClick: (() -> Unit)? = null,
    infoWarning: Boolean = false,
    infoSeverity: MessageSeverity? = null,
    dragHandle: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    statusMessage: FeatureMessage? = null,
    helpText: String? = null,
    pastelIcon: Boolean = false,
    unavailableReason: String? = null,
    onUnavailableOpenSettings: (() -> Unit)? = null,
    titleRes: Int? = null,
    descriptionRes: Int? = null,
    infoTextRes: Int? = null,
    helpTextRes: Int? = null,
) {
    val view = LocalView.current
    val finalIconRes = icon ?: iconRes
    val available = enabled && unavailableReason == null
    val contentAlpha = if (unavailableReason != null) UnavailableFeatureContentAlpha else 1f
    val finalIsChecked = unavailableReason == null && (checked ?: isChecked)
    val finalInfoSeverity = infoSeverity ?: if (infoWarning) MessageSeverity.Warning else MessageSeverity.Information
    val linked = rememberLinkableModifier(modifier, titleRes ?: title)
    val copyLinkAction = rememberCopyLinkAction(linked)
    val descriptionCandidate = settingSummary(subtitle ?: description, descriptionRes, titleRes)
    val translationTargets = rowTranslationTargets(linked, titleRes ?: title, descriptionCandidate?.resourceId ?: descriptionCandidate?.text)
    val descriptionPart = descriptionCandidate?.let {
        it.copy(resourceId = it.resourceId ?: translationTargets.firstOrNull { target -> target.description }?.id)
    }
    val help = settingDetails(helpText, helpTextRes, titleRes)
    val information = settingDetails(infoText, infoTextRes)
    val blockedFeedback = rememberUnavailableFeatureFeedback(
        unavailableReason, onUnavailableOpenSettings, title, listOfNotNull(descriptionPart, help),
    )
    val rowHelp = remember(descriptionPart, information, statusMessage, help, finalInfoSeverity, onInfoClick) {
        settingsRowHelp(
            description = descriptionPart,
            details = help,
            // A specialized information action must remain separately reachable.
            information = information.takeIf { onInfoClick == null },
            informationSeverity = finalInfoSeverity,
            status = statusMessage,
        )
    }
    val finalDescription = rowHelp.summary
    val hasMessage = unavailableReason != null || onInfoClick != null || rowHelp.message != null
    val renderMessage: @Composable () -> Unit = {
        if (unavailableReason != null) {
            MessageIcon(unavailableReason, severity = MessageSeverity.Warning, onClick = blockedFeedback)
        } else {
            if (onInfoClick != null) {
                MessageIcon(message = information?.text, severity = finalInfoSeverity, onClick = onInfoClick, subject = title)
            }
            SettingsHelpIcon(title, rowHelp.message)
        }
    }

    // A source being switched off does not make its configuration unavailable.
    // The enabled/unavailable contract and the presence of a real settings callback are authoritative.
    val hasSettings = available && onSettingsClick != null
    val renderSettings: @Composable (Boolean) -> Unit = { withDivider ->
        if (hasSettings) {
            IconButton(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    onSettingsClick?.invoke()
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    painter = painterResource(id = settingsIconRes),
                    contentDescription = stringResource(R.string.content_desc_feature_settings, title),
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (withDivider) {
                VerticalDivider(
                    modifier = Modifier.height(28.dp).width(1.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }

    var showMenu by remember { mutableStateOf(false) }

    // ListItem's internal clickable consumes the down/up touch events even when `enabled` is
    // false (it only skips invoking onClick), so a click modifier chained onto the same node
    // never sees an unconsumed event to react to. A sibling Box drawn on top intercepts the
    // tap before it reaches the disabled ListItem underneath.
    val disabledClickInteractionSource = remember { MutableInteractionSource() }

    val onClickAction = {
        if (blockedFeedback != null) {
            blockedFeedback()
        } else if (available) {
            HapticUtil.performVirtualKeyHaptic(view)
            if (onClick != null) {
                onClick()
            } else {
                onCheckedChange(!finalIsChecked)
            }
        } else if (onDisabledClick != null) {
            HapticUtil.performVirtualKeyHaptic(view)
            onDisabledClick()
        }
    }

    val rowEnabled = available || blockedFeedback != null || translationTargets.isNotEmpty() || (hasMessage && (onDisabledClick != null || copyLinkAction != null))
    val onLongClickAction: (() -> Unit)? =
        if (copyLinkAction != null || translationTargets.isNotEmpty()) {
            {
                HapticUtil.performVirtualKeyHaptic(view)
                showMenu = true
            }
        } else {
            null
        }

    val renderMenu: @Composable () -> Unit = {
        SegmentedDropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
        ) {
            TranslationRowMenuItems(translationTargets) { showMenu = false }
            if (copyLinkAction != null) {
                CopyLinkMenuItem {
                    showMenu = false
                    copyLinkAction()
                }
            }
        }
    }

    Box(modifier = linked.contextMenuFocus(showMenu).fillMaxWidth()) {
        if (showToggle) {
            if (onClick != null) {
                ListItem(
                    onClick = {
                        if (blockedFeedback != null) {
                            blockedFeedback()
                        } else if (available) {
                            HapticUtil.performVirtualKeyHaptic(view)
                            onClick()
                        } else if (onDisabledClick != null) {
                            HapticUtil.performVirtualKeyHaptic(view)
                            onDisabledClick()
                        }
                    },
                    onLongClick = onLongClickAction,
                    enabled = rowEnabled,
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    leadingContent =
                        if (leadingIcon != null) {
                            { Box(Modifier.alpha(contentAlpha)) { leadingIcon() } }
                        } else if (finalIconRes != 0) {
                            {
                                SettingsIconBadge(iconRes = finalIconRes, colorKey = title, pastel = pastelIcon, modifier = Modifier.alpha(contentAlpha))
                            }
                        } else {
                            null
                        },
                    supportingContent =
                        if (finalDescription != null) {
                            {
                                Text(
                                    text = finalDescription,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                                )
                            }
                        } else {
                            null
                        },
                    trailingContent = {
                        AnimatedContent(
                            targetState = dragHandle != null,
                            transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(140)) },
                            label = "trailingSwap",
                        ) { dragging ->
                        if (dragging) {
                            dragHandle?.invoke()
                        } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (trailingContent == null && !hasMessage) 16.dp else 8.dp),
                        ) {
                            renderMessage()
                            if (unavailableReason == null) trailingContent?.invoke()
                            renderSettings(false)
                            VerticalDivider(
                                modifier =
                                    Modifier
                                        .height(32.dp)
                                        .width(1.dp),
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            Switch(
                                checked = finalIsChecked,
                                onCheckedChange = { c ->
                                    if (available) {
                                        HapticUtil.performVirtualKeyHaptic(view)
                                        onCheckedChange(c)
                                    }
                                },
                                enabled = available,
                            )
                        }
                        }
                    }
                    },
                    colors =
                        cardListItemColors(),
                    content = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                        )
                    },
                )
            } else {
                var switchCenterOffset by remember { mutableStateOf(Offset.Zero) }

                ListItem(
                    checked = finalIsChecked,
                    onCheckedChange = { c ->
                        if (blockedFeedback != null) {
                            blockedFeedback()
                        } else if (dragHandle != null) {
                        } else if (available) {
                            HapticUtil.performVirtualKeyHaptic(view)
                            onCheckedChange(c)
                            onCheckedChangeWithPosition?.invoke(c, switchCenterOffset)
                        } else if (onDisabledClick != null) {
                            HapticUtil.performVirtualKeyHaptic(view)
                            onDisabledClick()
                        }
                    },
                    onLongClick = onLongClickAction,
                    enabled = rowEnabled,
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    leadingContent =
                        if (leadingIcon != null) {
                            { Box(Modifier.alpha(contentAlpha)) { leadingIcon() } }
                        } else if (finalIconRes != 0) {
                            {
                                SettingsIconBadge(iconRes = finalIconRes, colorKey = title, pastel = pastelIcon, modifier = Modifier.alpha(contentAlpha))
                            }
                        } else {
                            null
                        },
                    supportingContent =
                        if (finalDescription != null) {
                            {
                                Text(
                                    text = finalDescription,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                                )
                            }
                        } else {
                            null
                        },
                    trailingContent = {
                        AnimatedContent(
                            targetState = dragHandle != null,
                            transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(140)) },
                            label = "trailingSwap",
                        ) { dragging ->
                        if (dragging) {
                            dragHandle?.invoke()
                        } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            renderMessage()
                            if (unavailableReason == null && statusMessage == null) LocalIconToggleStatus.current?.invoke()
                            renderSettings(true)
                            Switch(
                                checked = finalIsChecked,
                                onCheckedChange = null,
                                enabled = available,
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    val size = coords.size
                                    switchCenterOffset = Offset(
                                        x = pos.x + (size.width / 2f),
                                        y = pos.y + (size.height / 2f)
                                    )
                                },
                            )
                        }
                        }
                    }
                    },
                    colors =
                        cardListItemColors(),
                    content = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                        )
                    },
                )
            }
        } else {
            ListItem(
                onClick = onClickAction,
                onLongClick = onLongClickAction,
                enabled = rowEnabled,
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                leadingContent =
                    if (leadingIcon != null) {
                            { Box(Modifier.alpha(contentAlpha)) { leadingIcon() } }
                        } else if (finalIconRes != 0) {
                        {
                            SettingsIconBadge(iconRes = finalIconRes, colorKey = title, pastel = pastelIcon, modifier = Modifier.alpha(contentAlpha))
                        }
                    } else {
                        null
                    },
                supportingContent =
                    if (finalDescription != null) {
                        {
                            Text(
                                text = finalDescription,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                            )
                        }
                    } else {
                        null
                    },
                trailingContent = if (hasMessage || hasSettings) {
                    {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            renderMessage()
                            if (unavailableReason == null) trailingContent?.invoke()
                            renderSettings(false)
                        }
                    }
                } else {
                    trailingContent
                },
                colors =
                    cardListItemColors(),
                content = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                    )
                },
            )
        }

        if (!available && !hasMessage && (onDisabledClick != null || onLongClickAction != null)) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .combinedClickable(
                            interactionSource = disabledClickInteractionSource,
                            indication = ripple(),
                            onLongClick = onLongClickAction,
                            onClick = {
                                if (onDisabledClick != null) {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    onDisabledClick()
                                }
                            },
                        ),
            )
        }
        renderMenu()
    }

}

/** Consistent 40 dp leading slot; pastel backing is an explicit opt-in for main section cards only. */
@Composable
fun SettingsIconBadge(
    iconRes: Int,
    colorKey: Any,
    modifier: Modifier = Modifier,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
    pastel: Boolean = false,
    tint: Color? = null,
) {
    val iconTint = tint ?: if (pastel) ColorUtil.iconTintColor(colorKey) else MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier.size(40.dp).then(
            if (pastel) Modifier.background(ColorUtil.iconContainerColor(colorKey), CircleShape) else Modifier,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            tint = iconTint,
        )
    }
}
