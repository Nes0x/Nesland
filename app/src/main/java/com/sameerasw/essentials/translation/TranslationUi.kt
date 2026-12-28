package com.sameerasw.essentials.translation

import androidx.compose.runtime.Composable
import com.sameerasw.essentials.ui.core.controls.Switch
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheet
import pl.nes0x.nesland.ui.design.NeslandDialogPrimaryButton
import pl.nes0x.taskerislandintegration.translation.TranslationSettingsSheet as KitTranslationSettings
import pl.nes0x.taskerislandintegration.translation.TranslationStyle

internal val neslandTranslationStyle = TranslationStyle(
    sheet = { close, content -> EssentialsBottomSheet(onDismissRequest = close) { content() } },
    toggle = { value, change -> Switch(checked = value, onCheckedChange = change) },
    primary = { enabled, destructive, click, label ->
        NeslandDialogPrimaryButton(enabled = enabled, destructive = destructive, onClick = click) { label() }
    },
)

@Composable
fun TranslationSettingsSheet(onDismiss: () -> Unit) =
    KitTranslationSettings("nesland", "Nes0x/Nesland", onDismiss)
