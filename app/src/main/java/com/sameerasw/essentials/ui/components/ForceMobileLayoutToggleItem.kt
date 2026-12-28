/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Components
 * File: ForceMobileLayoutToggleItem.kt
 * Description: Toggle to keep the mobile layout on wide screens unless in landscape.
 */

package com.sameerasw.essentials.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import pl.nes0x.nesland.R
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.state.ForceMobileLayoutState

@Composable
fun ForceMobileLayoutToggleItem(modifier: Modifier = Modifier, pastelIcon: Boolean = false) {
    val context = LocalContext.current
    IconToggleItem(
        pastelIcon = pastelIcon,
        iconRes = R.drawable.rounded_desktop_access_disabled_24,
        title = stringResource(R.string.setting_force_mobile_layout_title),
        titleRes = R.string.setting_force_mobile_layout_title,
        isChecked = ForceMobileLayoutState.enabled,
        onCheckedChange = { ForceMobileLayoutState.setEnabled(context, it) },
        modifier = modifier,
    )
}
