/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Module
 * File: SegmentedMenu.kt
 * Description: UI layout element for SegmentedMenu.kt.
 */

package com.sameerasw.essentials.ui.components.menus

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.translation.translatedStringResource
import pl.nes0x.taskerislandintegration.design.HostActionTarget

@Composable
fun SegmentedDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    containerColor: Color = Color.Transparent,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        containerColor = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        CompositionLocalProvider(LocalDropdownMenuContextDismiss provides onDismissRequest) {
            RoundedCardContainer(
                cornerRadius = 24.dp,
                spacing = 2.dp,
                content = content,
            )
        }
    }
}

@Composable
fun SegmentedDropdownMenuItem(
    text: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    itemContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    colors: MenuItemColors =
        MenuDefaults.itemColors(
            textColor = MaterialTheme.colorScheme.onSurface,
            leadingIconColor = MaterialTheme.colorScheme.onSurface,
            trailingIconColor = MaterialTheme.colorScheme.onSurface,
            disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            disabledLeadingIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            disabledTrailingIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        ),
    @StringRes labelRes: Int? = null,
    formatArgs: List<Any> = emptyList(),
) {
    val view = androidx.compose.ui.platform.LocalView.current
    val dismiss = LocalDropdownMenuDismiss.current
    val dismissContext = LocalDropdownMenuContextDismiss.current ?: dismiss
    HostActionTarget(
        labelRes,
        modifier = modifier.clip(MaterialTheme.shapes.extraSmall).background(itemContainerColor),
        onContextAction = { dismissContext?.invoke() },
    ) { target ->
        DropdownMenuItem(
            text = { if (labelRes != null) Text(translatedStringResource(labelRes, *formatArgs.toTypedArray())) else text?.invoke() },
            onClick = {
                com.sameerasw.essentials.utils.HapticUtil.performUIHaptic(view)
                onClick()
                dismiss?.invoke()
            },
            modifier = target,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            enabled = enabled,
            colors = colors,
        )
    }
}

// The surrounding menu must close on translation, without changing ordinary tap ownership.
private val LocalDropdownMenuContextDismiss = staticCompositionLocalOf<(() -> Unit)?> { null }
val LocalDropdownMenuDismiss = staticCompositionLocalOf<(() -> Unit)?> { null }
