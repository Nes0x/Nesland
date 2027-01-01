package com.sameerasw.essentials.ui.core.cards

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import pl.nes0x.nesland.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import pl.nes0x.taskerislandintegration.translation.translationEditTarget

/** A section-level explanation, only for information that applies to the whole group. */
@Composable
fun SettingsSectionDescription(
    description: String,
    modifier: Modifier = Modifier,
    details: String? = null,
    descriptionRes: Int? = null,
    detailsRes: Int? = null,
) {
    val descriptionPart = MessageParagraph(description, descriptionRes)
    val detailPart = settingDetails(details, detailsRes)
    val rowHelp = remember(descriptionPart, detailPart) { settingsRowHelp(descriptionPart, detailPart) }
    if (rowHelp.summary == null && rowHelp.message == null) return
    val summaryRes = if (rowHelp.summary == null) R.string.settings_more_information else descriptionRes
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = rowHelp.summary ?: stringResource(R.string.settings_more_information),
            modifier = Modifier.weight(1f).then(summaryRes?.let { Modifier.translationEditTarget(it) } ?: Modifier),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SettingsHelpIcon(null, rowHelp.message)
    }
}
