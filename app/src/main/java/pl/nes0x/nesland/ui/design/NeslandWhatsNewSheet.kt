package pl.nes0x.nesland.ui.design

import com.sameerasw.essentials.translation.TranslatableText

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.domain.registry.WhatsNewSummary
import com.sameerasw.essentials.domain.registry.WhatsNewSummaryKind
import pl.nes0x.nesland.BuildConfig
import pl.nes0x.nesland.R
import pl.nes0x.taskerislandintegration.design.HostActionTarget

/** The update summary and Settings shortcut intentionally share one native bottom sheet. */
@Composable
internal fun NeslandWhatsNewSheet(summary: WhatsNewSummary, onDismiss: () -> Unit) {
    val welcome = summary.kind == WhatsNewSummaryKind.WELCOME
    val titleRes = if (welcome) R.string.welcome_summary_title else R.string.whats_new_summary_title
    val confirmRes = if (welcome) R.string.welcome_summary_done else R.string.whats_new_summary_done
    NeslandSelectionSheetFrame(
        title = stringResource(titleRes),
        titleRes = titleRes,
        onDismissRequest = onDismiss,
        fullHeight = summary.notes.size > 5,
        footer = {
            NeslandSelectionConfirmFooter(
                confirmLabel = stringResource(confirmRes),
                confirmLabelRes = confirmRes,
                onConfirm = onDismiss,
            )
        },
    ) {
        item(key = "summary_intro") {
            if (welcome) {
                TranslatableText(
                    stringResId = R.string.welcome_summary_intro,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            } else {
                TranslatableText(stringResId = R.string.whats_new_summary_version, formatArgs = listOf(BuildConfig.VERSION_NAME), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 16.dp))
            }
        }
        items(summary.notes, key = { it.title }) { note ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                HostActionTarget(note.title, descriptionRes = note.description, modifier = Modifier.fillMaxWidth()) { target ->
                    Row(
                        target.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Icon(
                            painterResource(note.icon), contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            TranslatableText(stringResId = note.title, style = MaterialTheme.typography.titleMedium)
                            TranslatableText(stringResId = note.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}