package pl.nes0x.nesland.learning

import android.provider.Settings
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.services.NotificationListener
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID
import com.sameerasw.essentials.utils.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandChoiceSheet
import pl.nes0x.nesland.ui.design.resourceSelectionOption
import pl.nes0x.nesland.ui.design.NeslandSelectionRow
import pl.nes0x.nesland.ui.design.NeslandSelectionSheetFrame
import pl.nes0x.nesland.ui.design.SelectionStyle

internal const val LEARN_SETTINGS_LINK = "learned_sources"

@Composable
internal fun LearnedSourcesEntry(source: LearnedSource? = null) {
    var open by remember { mutableStateOf(false) }
    val title = if (source == null) R.string.learn_sources_title else R.string.learn_missing
    IconToggleItem(
        iconRes = R.drawable.rounded_school_24,
        title = stringResource(title),
        titleRes = title,
        description = stringResource(R.string.learn_sources_desc),
        descriptionRes = R.string.learn_sources_desc,
        showToggle = false,
        onClick = { open = true },
        modifier = Modifier.whatsNewSetting(LEARN_SETTINGS_LINK, ISLAND_ELEMENTS_FEATURE_ID)
            .highlight(LEARN_SETTINGS_LINK),
    )
    if (open) LearnedSourcesSheet(source) { open = false }
}

@Composable
private fun LearnedSourcesSheet(initialSource: LearnedSource?, dismiss: () -> Unit) {
    val context = LocalContext.current
    val settings = remember(context) { SettingsRepository(context) }
    var rules by remember(settings) { mutableStateOf(LearnedSources.rules(settings)) }
    var source by remember { mutableStateOf(initialSource) }
    var choosing by remember { mutableStateOf(false) }
    var selectedKey by remember { mutableStateOf<String?>(null) }
    var field by remember { mutableStateOf(LearnedField.BOTH) }
    var regex by remember { mutableStateOf("") }
    var template by remember { mutableStateOf("{0}") }
    var advanced by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    var refresh by remember { mutableStateOf(0) }
    var editing by remember { mutableStateOf<LearnedPattern?>(null) }

    val snapshot by produceState(emptyList<LearnedSample>(), choosing, editing, refresh, source) {
        value = emptyList()
        if (choosing || editing != null) NotificationListener.learnedNotificationChanges.collectLatest {
            val patterns = if (choosing) null else editing?.let { setOf(it) }
            val packageFilter = if (choosing && source == LearnedSource.SPORTS)
                com.sameerasw.essentials.domain.model.GoogleSports.PACKAGE else null
            value = withContext(Dispatchers.IO) { NotificationListener.instance?.learnedSamples(patterns, packageFilter).orEmpty() }
        }
    }
    val candidates = if (choosing) snapshot.filter { source?.accepts(it) == true } else emptyList()
    val selected = candidates.firstOrNull { it.key == selectedKey }
    // Never persist an example notification in saveable state or a rule.
    fun back() {
        when {
            selectedKey != null -> selectedKey = null
            choosing -> { choosing = false; if (initialSource == null) source = null }
            else -> dismiss()
        }
        error = null
    }
    fun transform() = if (advanced) LearnedTransform(regex, template) else null
    fun load(rule: LearnedRule?) {
        field = rule?.field ?: LearnedField.BOTH
        advanced = rule?.transform != null
        regex = rule?.transform?.regex.orEmpty()
        template = rule?.transform?.template ?: "{0}"
    }
    fun write(next: List<LearnedRule>) {
        LearnedSources.save(settings, next)
        rules = next
    }
    val title = if (choosing) R.string.learn_choose else R.string.learn_sources_title
    NeslandSelectionSheetFrame(
        title = stringResource(title),
        titleRes = title,
        onDismissRequest = dismiss,
        fullHeight = true,
        onBack = ::back,
    ) {
        item("learn_explanation") {
            Text(stringResource(if (choosing) R.string.learn_choose_desc else R.string.learn_summary),
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 16.dp))
        }
        if (!choosing) {
            val current = rules.filter { initialSource == null || it.source == initialSource }
            items(current, key = { it.pattern.packageName + "|" + it.pattern.channel + "|" + it.pattern.category }) { rule ->
                val label = remember(rule.pattern.packageName) { appLabel(context, rule.pattern.packageName) }
                Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    NeslandSelectionRow(
                        title = label,
                        selected = rule.enabled,
                        description = stringResource(rule.source.label) + " · " + stringResource(rule.field.label) +
                            if (rules.count { it.source == rule.source && it.pattern.packageName == rule.pattern.packageName } > 1)
                                " · " + rule.pattern.channel else "",
                        style = SelectionStyle.MULTIPLE,
                        onClick = { write(rules.map { if (it.pattern == rule.pattern) it.copy(enabled = !it.enabled) else it }) },
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            if (editing == rule.pattern) editing = null
                            else { load(rule); editing = rule.pattern }
                        }) {
                            Text(stringResource(R.string.learn_edit))
                        }
                        TextButton(onClick = { write(rules.filterNot { it.pattern == rule.pattern }); editing = null }) {
                            Text(stringResource(R.string.learn_forget))
                        }
                    }
                    if (editing == rule.pattern) {
                        LearnedField.entries.forEach { choice ->
                            NeslandSelectionRow(
                                title = stringResource(choice.label), titleRes = choice.label,
                                selected = choice == field, style = SelectionStyle.SINGLE,
                                onClick = { field = choice },
                            )
                        }
                        LearnedRegexEditor(advanced, regex, template, { advanced = it },
                            { regex = it }, { template = it })
                        val sample = snapshot.firstOrNull { it.pattern == rule.pattern }
                        val output = sample?.let { rule.copy(field = field, transform = transform()).render(it) }
                        if (sample != null) {
                            Text(stringResource(R.string.learn_preview_title), style = MaterialTheme.typography.titleMedium)
                            Text(output ?: stringResource(R.string.learn_no_match))
                        }
                        Button(enabled = transform()?.valid() != false, onClick = {
                            write(rules.map { if (it.pattern == rule.pattern) it.copy(field = field, transform = transform()) else it })
                            editing = null
                        }) { Text(stringResource(R.string.action_save)) }
                    }
                }
            }
            if (initialSource == null) {
                items(LearnedSource.entries, key = { it.name }) { type ->
                    NeslandSelectionRow(title = stringResource(type.label), titleRes = type.label,
                        selected = false, style = SelectionStyle.ACTION,
                        description = stringResource(R.string.learn_add),
                        descriptionRes = R.string.learn_add,
                        onClick = { source = type; choosing = true; error = null })
                }
            } else item("add_example") {
                Button(onClick = { source = initialSource; choosing = true; error = null }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.learn_add))
                }
            }
        } else if (selectedKey == null) {
            if (candidates.isEmpty()) item("no_candidates") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.learn_no_samples))
                    if (!PermissionUtils.hasNotificationListenerPermission(context)) {
                        Button(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } }) {
                            Text(stringResource(R.string.learn_notification_access))
                        }
                    }
                    TextButton(onClick = { refresh++ }) { Text(stringResource(R.string.learn_refresh)) }
                }
            }
            items(candidates, key = { it.key }) { sample ->
                val label = remember(sample.pattern.packageName) { appLabel(context, sample.pattern.packageName) }
                NeslandSelectionRow(
                    title = label,
                    description = sample.compact(LearnedField.BOTH),
                    selected = false,
                    style = SelectionStyle.ACTION,
                    onClick = { selectedKey = sample.key; load(rules.firstOrNull { it.pattern == sample.pattern }); error = null },
                )
            }
        } else {
            item("preview") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (selected == null || source == null) {
                        Text(stringResource(R.string.learn_sample_gone))
                    } else {
                        val sample = selected
                        val type = requireNotNull(source)
                        val draft = LearnedRule(type, sample.pattern, field, transform = transform())
                        val result = draft.render(sample)
                        Text(stringResource(R.string.learn_preview_title), style = MaterialTheme.typography.titleMedium)
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Surface(color = Color.Black, shape = MaterialTheme.shapes.extraLarge) {
                                Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                    if (result != null) LearnedCompact(type, result)
                                    else Text(stringResource(R.string.learn_no_match), color = Color.White)
                                }
                            }
                        }
                        LearnedField.entries.forEach { choice ->
                            NeslandSelectionRow(title = stringResource(choice.label), titleRes = choice.label,
                                selected = choice == field, style = SelectionStyle.SINGLE,
                                enabled = sample.compact(choice).isNotBlank(), onClick = { field = choice })
                        }
                        LearnedRegexEditor(advanced, regex, template, { advanced = it },
                            { regex = it }, { template = it })
                        Text(stringResource(R.string.learn_scope))
                        rules.firstOrNull { it.pattern == sample.pattern && it.source != type }?.let {
                            Text(stringResource(R.string.learn_replaces, stringResource(it.source.label)))
                        }
                        if (!type.enabled(settings)) Text(stringResource(R.string.learn_source_disabled))
                        if (type == LearnedSource.SPORTS && settings.sportsOptions().let {
                                it.filter.isNotBlank() || it.fields != com.sameerasw.essentials.domain.model.ScoreField.entries.toSet()
                            }) Text(stringResource(R.string.learn_sports_restriction))
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            enabled = draft.valid() && result != null,
                            onClick = {
                                // Re-read the active sample on save, so stale previews cannot grant a rule.
                                val live = NotificationListener.instance?.learnedSamples(setOf(sample.pattern))
                                    ?.firstOrNull { it.key == sample.key }
                                if (live == null || !type.accepts(live) || draft.render(live) == null) {
                                    error = R.string.learn_sample_gone
                                } else {
                                    val next = LearnedSources.upsert(LearnedSources.rules(settings), draft)
                                    if (next == null) error = R.string.learn_limit
                                    else {
                                        write(next)
                                        selectedKey = null
                                        choosing = false
                                        if (initialSource == null) source = null
                                        error = null
                                    }
                                }
                            },
                        ) { Text(stringResource(R.string.learn_save)) }
                    }
                    error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = ::back) { Text(stringResource(R.string.action_cancel)) }
                }
            }
        }
    }
}

private fun appLabel(context: android.content.Context, packageName: String): String = runCatching {
    val pm = context.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
}.getOrDefault(packageName)

@Composable
private fun LearnedRegexEditor(
    enabled: Boolean, regex: String, template: String,
    onEnabled: (Boolean) -> Unit, onRegex: (String) -> Unit, onTemplate: (String) -> Unit,
) {
    val config = remember(regex, template) { LearnedTransform(regex, template) }
    IconToggleItem(
        iconRes = R.drawable.rounded_edit_note_24,
        title = stringResource(R.string.learn_advanced),
        titleRes = R.string.learn_advanced,
        description = stringResource(R.string.learn_advanced_desc),
        descriptionRes = R.string.learn_advanced_desc,
        isChecked = enabled,
        onCheckedChange = onEnabled,
    )
    if (enabled) {
        var showPresets by remember { mutableStateOf(false) }
        TextButton(onClick = { showPresets = true }) { Text(stringResource(R.string.learn_presets)) }
        if (showPresets) NeslandChoiceSheet(
            title = stringResource(R.string.learn_presets), titleRes = R.string.learn_presets,
            options = LearnedPreset.entries.map { resourceSelectionOption(it, it.label) },
            selected = emptySet(), style = SelectionStyle.SINGLE,
            onDismissRequest = { showPresets = false },
            onChoose = {
                onRegex(it.transform.regex)
                onTemplate(it.transform.template)
                showPresets = false
            },
        )
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = regex,
            onValueChange = { if (it.length <= LearnedTransform.MAX_REGEX) onRegex(it) },
            label = { Text(stringResource(R.string.learn_regex)) },
            singleLine = true,
            isError = regex.isNotBlank() && !config.valid(),
            supportingText = { Text(stringResource(R.string.learn_regex_example)) },
        )
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = template,
            onValueChange = { if (it.length <= LearnedTransform.MAX_TEMPLATE) onTemplate(it) },
            label = { Text(stringResource(R.string.learn_template)) },
            singleLine = true,
            supportingText = { Text(stringResource(R.string.learn_template_example)) },
        )
        if (!config.valid()) Text(stringResource(R.string.learn_regex_invalid), color = MaterialTheme.colorScheme.error)
    }
}
