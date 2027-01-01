/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Core UI Components
 * File: FeatureCard.kt
 * Description: Reusable high-level feature card composable with consistent leading icons
 * and status indicators.
 */

package com.sameerasw.essentials.ui.core.cards

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.sameerasw.essentials.ui.theme.OneUiSquircle
import com.sameerasw.essentials.ui.theme.UiDesign
import com.sameerasw.essentials.ui.theme.LocalUiDesign
import com.sameerasw.essentials.ui.theme.cardListItemColors
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.sameerasw.essentials.ui.core.controls.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import pl.nes0x.taskerislandintegration.design.contextMenuFocus
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import pl.nes0x.nesland.R
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenu
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenuItem
import com.sameerasw.essentials.ui.modifiers.CopyLinkMenuItem
import com.sameerasw.essentials.ui.modifiers.rowTranslationTargets
import com.sameerasw.essentials.ui.modifiers.TranslationRowMenuItems
import com.sameerasw.essentials.ui.modifiers.rememberCopyLinkAction
import com.sameerasw.essentials.ui.modifiers.rememberLinkableModifier
import com.sameerasw.essentials.ui.modifiers.whatsNewFeature
import com.sameerasw.essentials.utils.ColorUtil
import com.sameerasw.essentials.utils.HapticUtil

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FeatureCard(
    title: Any, // Can be Int (Resource ID) or String
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    hasMoreSettings: Boolean = true,
    isToggleEnabled: Boolean = true,
    showToggle: Boolean = true,
    onDisabledToggleClick: (() -> Unit)? = null,
    description: Any? = null,
    descriptionOverride: String? = null,
    isBeta: Boolean = false,
    isUnsupported: Boolean = false,
    isLegacy: Boolean = false,
    isPinned: Boolean = false,
    onPinToggle: (() -> Unit)? = null,
    onHelpClick: (() -> Unit)? = null,
    onCopyLink: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    additionalMenuItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    customTrailingContent: (@Composable () -> Unit)? = null,
    iconPainter: androidx.compose.ui.graphics.painter.Painter? = null,
    hasBadge: Boolean = false,
    containerColor: androidx.compose.ui.graphics.Color? = null,
    isSelected: Boolean = false,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
    hasIconBackground: Boolean = false,
    iconTint: androidx.compose.ui.graphics.Color? = null,
    oneUiAppIcon: Boolean = false,
    whatsNewId: String? = null,
    colorKey: Any? = null,
    unavailableReason: String? = null,
    onUnavailableOpenSettings: (() -> Unit)? = null,
) {
    val useAppIcon = hasIconBackground && oneUiAppIcon && LocalUiDesign.current == UiDesign.ONE_UI
    val selectedContainer by androidx.compose.animation.animateColorAsState(
        targetValue =
            if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                containerColor ?: MaterialTheme.colorScheme.surfaceBright
            },
        label = "feature_card_selected",
    )
    val blocked = unavailableReason ?: if (isUnsupported) stringResource(R.string.feature_device_unsupported_desc) else null
    val canToggle = isToggleEnabled && blocked == null
    val contentAlpha = if (blocked != null) UnavailableFeatureContentAlpha else 1f
    val view = LocalView.current
    var showMenu by remember { mutableStateOf(false) }
    val linked = rememberLinkableModifier(modifier, title, featureCard = true)
    val taggedCopyLink = rememberCopyLinkAction(linked)
    val copyLinkAction = onCopyLink ?: taggedCopyLink
    val translationTargets = rowTranslationTargets(linked, title, descriptionOverride ?: description)

    val resolvedTitle =
        when (title) {
            is Int -> stringResource(id = title)
            is String -> title
            else -> ""
        }
    val resolvedDescription =
        when (val desc = descriptionOverride ?: description) {
            is Int -> stringResource(id = desc)
            is String -> desc
            else -> null
        }
    val descriptionPart = resolvedDescription?.let { MessageParagraph(it, (descriptionOverride ?: description) as? Int ?: translationTargets.firstOrNull { target -> target.description }?.id) }
    val rowHelp = remember(descriptionPart) { settingsRowHelp(descriptionPart) }
    val blockedFeedback = rememberUnavailableFeatureFeedback(
        blocked, onUnavailableOpenSettings, resolvedTitle, listOfNotNull(descriptionPart),
    )
    // Use the stable resource ID (or explicit colorKey) so icon colors stay consistent across locales.
    val resolvedColorKey = colorKey ?: if (title is Int) title else resolvedTitle
    val appIconBrush =
        if (useAppIcon) remember(resolvedColorKey) {
            val base = ColorUtil.getAppIconColorFor(resolvedColorKey)
            Brush.linearGradient(
                colors = listOf(lerp(base, Color.White, 0.22f), base),
                start = Offset.Zero,
                end = Offset.Infinite,
            )
        } else null

    androidx.compose.material3.ListItem(
        onClick = {
            HapticUtil.performVirtualKeyHaptic(view)
            if (blockedFeedback != null) {
                blockedFeedback()
            } else if (!canToggle && !hasMoreSettings && onDisabledToggleClick != null) {
                onDisabledToggleClick()
            } else {
                onClick()
            }
        },
        onLongClick = {
            HapticUtil.performVirtualKeyHaptic(view)
            if (onLongClick != null && translationTargets.isEmpty()) {
                onLongClick()
            } else {
                showMenu = true
            }
        },
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            linked
                .contextMenuFocus(showMenu)
                .then(if (whatsNewId != null) Modifier.whatsNewFeature(whatsNewId) else Modifier),
        leadingContent =
            if (iconPainter != null || iconRes != null) {
                {
                    Box(Modifier.alpha(contentAlpha)) {
                        // App artwork keeps its original colors. Feature symbols use the shared
                        // leading slot and opt into pastel backing only on main section cards.
                        if (iconPainter != null) {
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                Image(
                                    painter = iconPainter,
                                    contentDescription = null,
                                    modifier = Modifier.size(iconSize),
                                )
                            }
                        } else {
                            val resource = iconRes?.takeIf { it != 0 } ?: R.drawable.rounded_settings_24
                            if (appIconBrush != null) {
                                Box(
                                    Modifier.size(40.dp).background(appIconBrush, OneUiSquircle),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(painterResource(resource), null, Modifier.size(iconSize), tint = Color.White)
                                }
                            } else {
                                SettingsIconBadge(
                                    iconRes = resource,
                                    colorKey = resolvedColorKey,
                                    iconSize = iconSize,
                                    pastel = hasIconBackground,
                                    tint = iconTint,
                                )
                            }
                        }

                        if (hasBadge) {
                            androidx.compose.material3.Badge(
                                modifier =
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-4).dp)
                                        .size(18.dp),
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ) {
                                val composition by com.airbnb.lottie.compose.rememberLottieComposition(
                                    com.airbnb.lottie.compose.LottieCompositionSpec
                                        .RawRes(R.raw.update_motion),
                                )
                                val progress by com.airbnb.lottie.compose.animateLottieCompositionAsState(
                                    composition = composition,
                                    iterations = com.airbnb.lottie.compose.LottieConstants.IterateForever,
                                )
                                val onErrorColor = MaterialTheme.colorScheme.onError
                                val dynamicProperties =
                                    com.airbnb.lottie.compose.rememberLottieDynamicProperties(
                                        com.airbnb.lottie.compose.rememberLottieDynamicProperty(
                                            property = com.airbnb.lottie.LottieProperty.COLOR_FILTER,
                                            value =
                                                android.graphics.PorterDuffColorFilter(
                                                    onErrorColor.toArgb(),
                                                    android.graphics.PorterDuff.Mode.SRC_ATOP,
                                                ),
                                            keyPath = arrayOf("**"),
                                        ),
                                    )

                                com.airbnb.lottie.compose.LottieAnimation(
                                    composition = composition,
                                    progress = { progress },
                                    dynamicProperties = dynamicProperties,
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .padding(1.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                null
            },
        supportingContent =
            if (rowHelp.summary != null) {
                {
                    Text(
                        text = rowHelp.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                    )
                }
            } else {
                null
            },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                if (blocked != null) {
                    MessageIcon(blocked, severity = MessageSeverity.Warning, onClick = blockedFeedback)
                } else if (onHelpClick != null) {
                    // The existing feature-level help is no longer hidden behind long-press.
                    MessageIcon(message = null, subject = resolvedTitle, onClick = onHelpClick)
                } else {
                    SettingsHelpIcon(resolvedTitle, rowHelp.message)
                }
                if (showToggle && hasMoreSettings) {
                    VerticalDivider(
                        modifier =
                            Modifier
                                .height(32.dp)
                                .width(1.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                }

                if (showToggle) {
                    Box {
                        Switch(
                            checked = if (canToggle) isEnabled else false,
                            onCheckedChange = { checked ->
                                if (canToggle) {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    onToggle(checked)
                                }
                            },
                            enabled = canToggle,
                        )

                        if (blocked == null && !canToggle && onDisabledToggleClick != null) {
                            Box(
                                modifier =
                                    Modifier
                                        .matchParentSize()
                                        .zIndex(1f)
                                        .clickable(
                                            interactionSource =
                                                remember {
                                                    androidx.compose.foundation.interaction
                                                        .MutableInteractionSource()
                                                },
                                            indication = null,
                                        ) {
                                            HapticUtil.performVirtualKeyHaptic(view)
                                            onDisabledToggleClick()
                                        },
                            )
                        }
                    }
                }

                if (blocked == null && customTrailingContent != null) {
                    customTrailingContent()
                }
            }
        },
        colors =
            cardListItemColors(selectedContainer),
        contentPadding =
            androidx.compose.foundation.layout.PaddingValues(
                horizontal = 16.dp,
                vertical = 16.dp,
            ),
        content = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = resolvedTitle,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (blocked == null && isBeta) {
                    FeatureTagIcon(
                        iconRes = R.drawable.rounded_science_24,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        contentDescription = stringResource(R.string.label_beta),
                    )
                }
                if (blocked == null && isLegacy) {
                    FeatureTagIcon(
                        iconRes = R.drawable.rounded_archive_24,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        contentDescription = stringResource(R.string.label_legacy),
                    )
                }
            }

            SegmentedDropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
            ) {
                null

                if (onPinToggle != null) {
                    SegmentedDropdownMenuItem(
                        labelRes = if (isPinned) R.string.action_unpin else R.string.action_pin,
                        onClick = {
                            showMenu = false
                            onPinToggle()
                        },
                        leadingIcon = {
                            Icon(
                                painter =
                                    painterResource(
                                        id = if (isPinned) R.drawable.rounded_bookmark_remove_24 else R.drawable.rounded_bookmark_24,
                                    ),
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

                if (onHelpClick != null) {
                    SegmentedDropdownMenuItem(
                        labelRes = R.string.action_what_is_this,
                        onClick = {
                            showMenu = false
                            onHelpClick()
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(id = R.drawable.rounded_help_24),
                                contentDescription = null,
                            )
                        },
                    )
                }

                if (additionalMenuItems != null) {
                    additionalMenuItems { showMenu = false }
                }
            }
        },
    )

}
