package pl.nes0x.nesland.integration.builder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.ui.R as KitR
import pl.nes0x.taskerislandintegration.builder.templateGroups
import pl.nes0x.nesland.ui.design.NeslandSelectionRow
import pl.nes0x.nesland.ui.design.NeslandSelectionIcon
import pl.nes0x.nesland.ui.design.NeslandSelectionSheetFrame
import pl.nes0x.nesland.ui.design.SelectionStyle

/** Native presentation reuses the Kit catalog and document loading without altering companion UI. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NativeTemplatePicker(
    mode: String,
    onDismiss: () -> Unit,
    onLoad: (String) -> Unit,
    profileContent: (@Composable () -> Unit)? = null,
) {
    var selected by rememberSaveable { mutableIntStateOf(if (mode == CardKind.BRIEF.wire) 1 else 0) }
    val sections = templateGroups.map { it.title } + if (profileContent != null) listOf(KitR.string.template_profiles) else emptyList()
    NeslandSelectionSheetFrame(
        title = stringResource(KitR.string.inline_templates_319428a4),
        titleRes = KitR.string.inline_templates_319428a4,
        onDismissRequest = onDismiss,
        fullHeight = true,
    ) {
        item(key = "template_sections") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                sections.forEachIndexed { index, title ->
                    FilterChip(selected = selected == index, onClick = { selected = index }, label = { TranslatableText(stringResId = title) })
                }
            }
        }
        if (profileContent != null && selected == templateGroups.size) {
            item(key = "template_profiles") { profileContent() }
        } else {
            item(key = "template_intro") {
                TranslatableText(stringResId = KitR.string.template_intro, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 16.dp))
            }
            items(templateGroups[selected.coerceIn(templateGroups.indices)].templates, key = { it.json }) { template ->
                val json = stringResource(template.json)
                NeslandSelectionRow(
                    title = stringResource(template.title),
                    titleRes = template.title,
                    descriptionRes = template.description,
                    description = stringResource(template.description),
                    selected = false,
                    style = SelectionStyle.ACTION,
                    onClick = { onLoad(json) },
                    leading = { NeslandSelectionIcon(template.icon) },
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
    }
}
