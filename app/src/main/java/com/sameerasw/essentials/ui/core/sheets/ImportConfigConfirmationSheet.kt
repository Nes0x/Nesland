/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 * Modified for Nesland.
 */

package com.sameerasw.essentials.ui.core.sheets

import pl.nes0x.nesland.ui.design.resourceSelectionOption

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandChoiceSheet
import pl.nes0x.nesland.ui.design.NeslandSelectionConfirmFooter
import pl.nes0x.nesland.ui.design.SelectionOption
import pl.nes0x.nesland.ui.design.SelectionStyle

/** Full legacy backup restore is explicitly confirmed; selective files never use this path. */
@Composable
fun ImportConfigConfirmationSheet(
    onDismissRequest: () -> Unit,
    onConfirmOverride: () -> Unit,
    onConfirmMerge: () -> Unit,
    busy: Boolean = false,
) {
    var replace by remember { mutableStateOf<Boolean?>(null) }
    NeslandChoiceSheet(
        title = stringResource(R.string.backup_load_title),
        titleRes = R.string.backup_load_title,
        options = listOf(
            resourceSelectionOption(false, R.string.action_merge, R.string.backup_restore_merge_desc, iconRes = R.drawable.rounded_add_24, enabled = !busy),
            resourceSelectionOption(true, R.string.action_override, R.string.backup_restore_replace_desc, iconRes = R.drawable.rounded_refresh_24, enabled = !busy),
        ),
        selected = setOfNotNull(replace),
        style = SelectionStyle.SINGLE,
        onDismissRequest = { if (!busy) onDismissRequest() },
        onChoose = { replace = it },
        canDismiss = !busy,
        header = { TranslatableText(stringResId = R.string.backup_full_detected) },
        footer = {
            Column {
                if (replace == false) TranslatableText(stringResId = R.string.import_config_merge_warning, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
                if (replace == true) TranslatableText(stringResId = R.string.backup_restore_replace_warning, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp))
                NeslandSelectionConfirmFooter(
                    confirmLabel = stringResource(if (replace == true) R.string.action_override else R.string.backup_apply_title),
                    enabled = replace != null && !busy,
                    destructive = replace == true,
                    onConfirm = { if (replace == true) onConfirmOverride() else onConfirmMerge() },
                    onCancel = onDismissRequest,
                    cancelEnabled = !busy,
                )
            }
        },
    )
}
