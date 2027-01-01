/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Core Components
 * File: ConfigPickerItem.kt
 * Description: Reusable core UI component for ConfigPickerItem.kt.
 */

package com.sameerasw.essentials.ui.core.cards
import pl.nes0x.taskerislandintegration.design.contextMenuFocus

import pl.nes0x.nesland.R
import androidx.compose.foundation.layout.Row
import com.sameerasw.essentials.ui.theme.cardListItemColors
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import com.sameerasw.essentials.ui.components.menus.LocalDropdownMenuDismiss
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenu
import com.sameerasw.essentials.ui.modifiers.CopyLinkMenuItem
import com.sameerasw.essentials.ui.modifiers.rowTranslationTargets
import com.sameerasw.essentials.ui.modifiers.TranslationRowMenuItems
import com.sameerasw.essentials.ui.modifiers.rememberCopyLinkAction
import com.sameerasw.essentials.ui.modifiers.rememberLinkableModifier
import com.sameerasw.essentials.utils.HapticUtil

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConfigPickerItem(
    title: String,
    selectedValue: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    iconRes: Int? = null,
    isEnabled: Boolean = true,
    onDisabledClick: (() -> Unit)? = null,
    options: List<Any> = emptyList(),
    infoText: String? = null,
    statusMessage: FeatureMessage? = null,
    pastelIcon: Boolean = false,
    onOpenPicker: (() -> Unit)? = null,
    titleRes: Int? = null,
    descriptionRes: Int? = null,
    helpText: String? = null,
    helpTextRes: Int? = null,
    infoTextRes: Int? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val view = LocalView.current
    val descriptionCandidate = settingSummary(description, descriptionRes, titleRes)
    val help = settingDetails(helpText, helpTextRes, titleRes)
    val information = settingDetails(infoText, infoTextRes)
    var isMenuExpanded by remember { mutableStateOf(false) }
    var isLongPressMenu by remember { mutableStateOf(false) }
    val linked = rememberLinkableModifier(modifier, titleRes ?: title)
    val copyLinkAction = rememberCopyLinkAction(linked)
    val translationTargets = rowTranslationTargets(linked, titleRes ?: title, descriptionCandidate?.resourceId ?: descriptionCandidate?.text)
    val descriptionPart = descriptionCandidate?.let {
        it.copy(resourceId = it.resourceId ?: translationTargets.firstOrNull { target -> target.description }?.id)
    }
    val rowHelp = remember(descriptionPart, information, statusMessage, help) {
        settingsRowHelp(descriptionPart, help, information, status = statusMessage)
    }
    val supportingText = rowHelp.summary

    val openSelection = {
        HapticUtil.performVirtualKeyHaptic(view)
        isLongPressMenu = false
        if (onOpenPicker != null) onOpenPicker() else isMenuExpanded = true
    }

    val onLongClickAction: (() -> Unit)? =
        if (copyLinkAction != null || translationTargets.isNotEmpty()) {
            {
                HapticUtil.performVirtualKeyHaptic(view)
                isLongPressMenu = true
                isMenuExpanded = true
            }
        } else {
            null
        }

    ListItem(
        onClick = {
            if (isEnabled) {
                openSelection()
            } else if (onDisabledClick != null) {
                HapticUtil.performVirtualKeyHaptic(view)
                onDisabledClick()
            }
        },
        onLongClick = onLongClickAction,
        enabled = isEnabled || copyLinkAction != null || translationTargets.isNotEmpty() || rowHelp.message != null || onDisabledClick != null,
        modifier = linked.contextMenuFocus(isMenuExpanded && isLongPressMenu).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent =
            if (iconRes != null && iconRes != 0) {
                {
                    SettingsIconBadge(iconRes = iconRes, colorKey = title, pastel = pastelIcon)
                }
            } else {
                null
            },
        contentPadding =
            PaddingValues(
                horizontal = 16.dp,
                vertical = 16.dp,
            ),
        supportingContent =
            if (supportingText != null) {
                {
                    Text(
                        text = supportingText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                null
            },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
            SettingsHelpIcon(title, rowHelp.message)
            Box {
                Surface(
                    onClick = {
                        if (isEnabled) {
                            openSelection()
                        }
                    },
                    enabled = isEnabled,
                    modifier = Modifier.widthIn(max = 184.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        text = selectedValue,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }

                SegmentedDropdownMenu(
                    expanded = isMenuExpanded,
                    onDismissRequest = {
                        isMenuExpanded = false
                        isLongPressMenu = false
                    },
                ) {
                    if (isLongPressMenu) TranslationRowMenuItems(translationTargets) { isMenuExpanded = false }
                    if (isLongPressMenu && copyLinkAction != null) {
                        CopyLinkMenuItem {
                            isMenuExpanded = false
                            copyLinkAction()
                        }
                    }

                    CompositionLocalProvider(
                        LocalDropdownMenuDismiss provides { isMenuExpanded = false },
                    ) {
                        if (onOpenPicker == null) content()
                    }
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
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
    )

}
