package com.sameerasw.essentials.ui.core.cards

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
    val explanation = remember(description, details) { settingsExplanation(description, details) }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = explanation.summary.orEmpty(),
            modifier = Modifier.weight(1f).then(descriptionRes?.let { Modifier.translationEditTarget(it) } ?: Modifier),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        explanation.details?.let { MessageIcon(message = it, messageRes = detailsRes ?: descriptionRes) }
    }
}
