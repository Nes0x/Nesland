/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Components
 * File: ClearWhatsNewItem.kt
 * Description: Dismiss all currently registered new and changed feature indicators.
 */

package com.sameerasw.essentials.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import pl.nes0x.nesland.R
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.state.WhatsNewState

@Composable
fun ClearWhatsNewItem(modifier: Modifier = Modifier, pastelIcon: Boolean = false) {
    val context = LocalContext.current
    IconToggleItem(
        pastelIcon = pastelIcon,
        iconRes = R.drawable.rounded_celebration_24,
        title = stringResource(R.string.whats_new_clear_title),
        titleRes = R.string.whats_new_clear_title,
        description = stringResource(if (WhatsNewState.enabled) R.string.whats_new_clear_summary else R.string.whats_new_clear_empty),
        showToggle = false,
        enabled = WhatsNewState.enabled,
        onClick = { WhatsNewState.clearAll(context) },
        modifier = modifier,
    )
}
