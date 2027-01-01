package pl.nes0x.nesland.playground

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheet
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandDisclosure
import pl.nes0x.nesland.ui.design.NeslandDisclosureChevron
import pl.nes0x.nesland.ui.design.NeslandTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaygroundReviewSheet(
    review: PlaygroundReview,
    exiting: Boolean,
    onDismiss: () -> Unit,
    onApply: (Set<String>) -> Boolean,
    onDiscard: () -> Unit,
) {
    var choosing by remember(review.session, exiting) { mutableStateOf(!exiting) }
    var selected by remember(review.session) { mutableStateOf(review.ids) }
    LaunchedEffect(review.ids) { selected = selected intersect review.ids }
    var expanded by remember(review.session) { mutableStateOf(setOf<Int>()) }
    var stale by remember(review.session) { mutableStateOf(false) }
    fun apply(ids: Set<String>) { stale = !onApply(ids) }
    EssentialsBottomSheet(onDismissRequest = onDismiss, scrollState = rememberScrollState()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(if (exiting && !choosing) R.string.playground_finish_title else R.string.playground_review_title),
                style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(if (exiting) R.string.playground_review_exit_body else R.string.playground_review_body),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!review.hasEdits) Text(stringResource(R.string.playground_no_changes))
            if (review.unavailableCount > 0) Text(stringResource(R.string.playground_unavailable_changes, review.unavailableCount),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            if (review.conflictCount > 0) Text(stringResource(R.string.playground_conflicting_changes, review.conflictCount),
                color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            if (stale) Text(stringResource(R.string.playground_review_stale), color = MaterialTheme.colorScheme.error)
            if (!choosing) {
                Button(onClick = { apply(review.ids) }, enabled = review.changes.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.playground_apply_all))
                }
                TextButton(onClick = { choosing = true }, enabled = review.changes.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.playground_choose_changes))
                }
            } else if (review.changes.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.playground_selected_count, selected.size, review.changes.size),
                        modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { selected = if (selected == review.ids) emptySet() else review.ids }) {
                        Text(stringResource(if (selected == review.ids) R.string.playground_deselect_all else R.string.playground_select_all))
                    }
                }
                val categories = remember(review) { review.changes.groupBy { it.category } }
                categories.forEach { (category, rows) ->
                    val ids = remember(rows) { rows.mapTo(linkedSetOf()) { it.id } }
                    val selectedCount = ids.count { it in selected }
                    val open = category in expanded
                    Surface(shape = RoundedCornerShape(NeslandTokens.CardCorner), color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                TriStateCheckbox(state = when (selectedCount) {
                                    0 -> ToggleableState.Off
                                    ids.size -> ToggleableState.On
                                    else -> ToggleableState.Indeterminate
                                }, onClick = { selected = if (selectedCount == ids.size) selected - ids else selected + ids })
                                Row(Modifier.weight(1f).clickable { expanded = if (open) expanded - category else expanded + category }
                                    .padding(vertical = 14.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.playground_category_count, stringResource(category), rows.size),
                                        modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                    NeslandDisclosureChevron(open)
                                }
                            }
                            NeslandDisclosure(open) {
                                rows.forEach { change ->
                                    Row(Modifier.fillMaxWidth().clickable {
                                        selected = if (change.id in selected) selected - change.id else selected + change.id
                                    }.padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = change.id in selected, onCheckedChange = null, modifier = Modifier.padding(end = 12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(stringResource(change.title), style = MaterialTheme.typography.bodyLarge)
                                            change.scopeTitle?.let { Text(stringResource(it), style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                            val profile = change.id.substringAfter('@', "")
                                            if (profile.isNotEmpty()) Text(profile.replace("@portrait", " · ${stringResource(R.string.playground_portrait)}")
                                                .replace("@landscape", " · ${stringResource(R.string.playground_landscape)}"), style = MaterialTheme.typography.bodySmall)
                                            val from = playgroundValue(change, change.displayBefore)
                                            val to = playgroundValue(change, change.displayAfter)
                                            Text(if (from == to) stringResource(R.string.playground_changed_value) else "$from → $to",
                                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Button(onClick = { apply(selected) }, enabled = selected.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.playground_apply_count, selected.size))
                }
            }
            if (exiting) TextButton(onClick = onDiscard, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.playground_discard_changes), color = MaterialTheme.colorScheme.error)
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.playground_continue_testing)) }
        }
    }
}

@Composable
private fun playgroundValue(change: PlaygroundChange, value: Any?): String = when (value) {
    null -> stringResource(R.string.playground_default_value)
    true, "true" -> stringResource(R.string.playground_on)
    false, "false" -> stringResource(R.string.playground_off)
    is Number -> value.toString()
    is String -> change.choices.firstOrNull { it.wire == value }?.labelRes?.let { stringResource(it) }
        ?: if (value.startsWith("#")) value else stringResource(R.string.playground_changed_value)
    else -> stringResource(R.string.playground_changed_value)
}
