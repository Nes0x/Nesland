package pl.nes0x.nesland.learning

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.services.NotificationListener
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.RuleAccentIcon
import com.sameerasw.essentials.ui.features.display.RuleEditorSection
import com.sameerasw.essentials.ui.features.display.RuleSourceIcon
import com.sameerasw.essentials.ui.features.display.RuleStepSelector
import com.sameerasw.essentials.ui.features.display.notificationCategoryChoices
import com.sameerasw.essentials.ui.features.display.notificationChannelChoices
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.utils.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.*
import com.sameerasw.essentials.translation.translatedStringResource as stringResource

internal const val LEARN_SETTINGS_LINK = "learned_sources"

@Composable
internal fun LearnedSourcesEntry(source: LearnedSource? = null) {
    val playground by pl.nes0x.nesland.playground.IslandPlayground.active.collectAsState()
    if (playground) return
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
    val settings = remember(context) { SettingsRepository.islandEditor(context) }
    var rules by remember(settings) { mutableStateOf(LearnedSources.rules(settings)) }
    var source by remember { mutableStateOf<LearnedSource?>(null) }
    var original by remember { mutableStateOf<LearnedRule?>(null) }
    var draft by remember { mutableStateOf<LearnedRule?>(null) }
    var selectedKey by remember { mutableStateOf<String?>(null) }
    var step by remember { mutableStateOf(RuleEditorSection.CONTENT) }
    var query by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<Int?>(null) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val editing = source != null
    var resumed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(context) {
        resumed = true
        onPauseOrDispose { resumed = false }
    }
    // Drop live text and unsubscribe on pause. Keep only the rule draft and selected key.
    val snapshot = if (editing && resumed) produceState(emptyList<LearnedSample>(), refresh) {
        NotificationListener.learnedChanges.observe().collectLatest {
            value = withContext(Dispatchers.IO) { NotificationListener.instance?.learnedSamples().orEmpty() }
        }
    }.value else emptyList()
    val packages = remember(snapshot, rules) {
        (snapshot.map { it.pattern.packageName } + rules.map { it.pattern.packageName }).toSet()
    }
    val labels by produceState(emptyMap<String, String>(), packages, context) {
        value = withContext(Dispatchers.IO) { packages.associateWith { appLabel(context, it) } }
    }
    fun label(rule: LearnedRule) = labels[rule.pattern.packageName] ?: rule.pattern.packageName
    val rule = draft
    val selected = remember(snapshot, rule, selectedKey) {
        rule?.let { LearnedSources.previewSample(snapshot, it, selectedKey) }
    }
    val visible = remember(snapshot, labels, query) {
        snapshot.filter { sample ->
            query.isBlank() || (labels[sample.pattern.packageName] ?: sample.pattern.packageName).contains(query, true) ||
                sample.compact(LearnedField.BOTH).contains(query, true)
        }
    }
    val (suggested, others) = remember(visible, source) {
        visible.partition { source?.recommends(it) == true }
    }
    val needsLive = original == null || original?.pattern != rule?.pattern || selectedKey != null
    val preview = remember(rule, selected) {
        if (rule != null && selected != null && rule.accepts(selected)) rule.render(selected) else null
    }
    val canSave = rule?.valid() == true && (!needsLive || preview != null) && !saving

    fun write(next: List<LearnedRule>?): Boolean {
        if (next == null || !LearnedSources.save(settings, next)) {
            error = R.string.learn_limit
            return false
        }
        error = null
        rules = next
        return true
    }
    fun reset() {
        rules = LearnedSources.rules(settings)
        source = null; original = null; draft = null; selectedKey = null
        step = RuleEditorSection.CONTENT; query = ""; error = null
    }
    fun start(type: LearnedSource, existing: LearnedRule? = null) {
        source = type; original = existing; draft = existing; selectedKey = null
        step = RuleEditorSection.CONTENT; query = ""; error = null
    }
    fun select(sample: LearnedSample) {
        val requested = requireNotNull(source)
        // If a notification cannot belong to the requested native source, it can still
        // be explicitly tracked as a custom notification without pretending to be that source.
        val type = requested.takeIf { it.acceptsPackage(sample.pattern.packageName) &&
            (!sample.transientCategory || it == LearnedSource.CUSTOM) } ?: LearnedSource.CUSTOM
        selectedKey = sample.key
        draft = (draft?.takeIf { it.pattern == sample.pattern && it.source == type }
            ?: LearnedRule(type, sample.pattern)).copy(allowOtherNotifications = !type.accepts(sample))
        error = null
        step = RuleEditorSection.WHEN
    }
    fun requestClose() {
        if (saving) return
        if (editing && draft != original) confirmDiscard = true
        else if (editing) reset() else dismiss()
    }
    fun back() {
        if (saving) return
        if (editing && step.previous != null) step = requireNotNull(step.previous) else requestClose()
    }
    fun canSelectStep(target: RuleEditorSection): Boolean =
        target == RuleEditorSection.CONTENT || draft != null
    fun save() {
        val current = draft ?: return
        if (!canSave || saving) return
        val key = selectedKey
        saving = true
        // Run the live check off the UI thread, never persist the sample text.
        scope.launch {
            val live = if (needsLive)
                withContext(Dispatchers.IO) {
                    NotificationListener.instance?.learnedSamples(setOf(current.pattern))?.firstOrNull { it.key == key }
                } else null
            if (draft != current || selectedKey != key) {
                saving = false
                return@launch
            }
            if (needsLive && (live == null || !current.accepts(live) || current.render(live) == null)) {
                error = R.string.learn_sample_gone
            } else {
                val latest = LearnedSources.rules(settings)
                if (!LearnedSources.targetsUnchanged(rules, latest, original, current)) {
                    error = R.string.learn_changed
                } else {
                    val next = LearnedSources.upsert(latest.filterNot { it == original }, current)
                    if (write(next)) reset()
                }
            }
            saving = false
        }
    }
    LaunchedEffect(editing, step) { listState.scrollToItem(0) }
    val title = if (!editing) {
        if (initialSource == null) R.string.learn_sources_title else R.string.learn_choose
    } else if (original == null) R.string.learn_new_rule else R.string.learn_edit
    val footer: (@Composable () -> Unit)? = if (editing) {
        {
            val last = step == RuleEditorSection.HOW
            NeslandSelectionConfirmFooter(
                confirmLabel = stringResource(if (last) R.string.action_save else R.string.island_rule_step_next),
                confirmLabelRes = if (last) R.string.action_save else R.string.island_rule_step_next,
                enabled = if (last) canSave else draft != null && !saving,
                onCancel = ::requestClose,
                onConfirm = { if (last) save() else step.next?.let { step = it } },
            )
        }
    } else null
    NeslandSelectionSheetFrame(
        title = stringResource(title), titleRes = title,
        onDismissRequest = ::requestClose, fullHeight = true, listState = listState,
        canDismiss = !editing && !saving, onBack = ::back, footer = footer,
        titleAction = if (editing && step == RuleEditorSection.CONTENT) {
            { IconButton(onClick = { refresh++ }) { Icon(painterResource(R.drawable.rounded_refresh_24), stringResource(R.string.learn_refresh)) } }
        } else null,
    ) {
        if (!editing) {
            item("intro") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.learn_summary), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { start(initialSource ?: LearnedSource.CUSTOM) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(painterResource(R.drawable.rounded_add_24), null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.learn_new_rule))
                    }
                }
            }
            val current = rules.filter { initialSource == null || it.source == initialSource }
                .sortedByDescending { it.enabled }
            if (current.isEmpty()) item("empty") {
                Surface(Modifier.fillMaxWidth().padding(top = 12.dp), shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RuleAccentIcon(R.drawable.rounded_school_24)
                        Text(stringResource(R.string.learn_empty_rules), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else item("saved_heading") { LearnHeading(R.string.learn_saved_rules) }
            items(current, key = { it.identity.toString() }) { saved ->
                LearnedRuleCard(saved, label(saved),
                    onEdit = { start(saved.source, saved) },
                    onToggle = { enabled ->
                        val latest = LearnedSources.rules(settings)
                        if (saved in latest) write(latest.map { if (it == saved) it.copy(enabled = enabled) else it })
                        else {
                            rules = latest
                            error = R.string.learn_changed
                        }
                    })
            }
            if (initialSource == null) {
                item("native_heading") { LearnHeading(R.string.learn_source_suggestions) }
                items(LearnedSource.entries.filter { it != LearnedSource.CUSTOM }, key = { it.name }) { type ->
                    NeslandSelectionRow(title = stringResource(type.label), titleRes = type.label,
                        selected = false, style = SelectionStyle.ACTION,
                        leading = { RuleAccentIcon(type.icon) }, description = stringResource(R.string.learn_add),
                        descriptionRes = R.string.learn_add, onClick = { start(type) },
                        modifier = Modifier.padding(bottom = 4.dp))
                }
            }
        } else {
            item("steps") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RuleStepSelector(step, { if (canSelectStep(it)) step = it }, isEnabled = ::canSelectStep)
                    Text(stringResource(R.string.island_rule_step_progress, step.ordinal + 1, RuleEditorSection.entries.size),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            when (step) {
                RuleEditorSection.CONTENT -> {
                    item("search") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.learn_choose_desc), style = MaterialTheme.typography.bodyMedium)
                            if (original != null && rule != null) {
                                LearnedRuleCard(rule, label(rule),
                                    onEdit = { step = RuleEditorSection.WHEN }, onToggle = null)
                            }
                            NeslandSelectionSearch(query, { query = it }, stringResource(R.string.action_search),
                                modifier = Modifier.fillMaxWidth(), placeholderRes = R.string.action_search)
                        }
                    }
                    if (visible.isEmpty()) item("no_candidates") {
                        Surface(Modifier.fillMaxWidth().padding(top = 12.dp), shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                RuleAccentIcon(R.drawable.rounded_notifications_24)
                                Text(stringResource(if (snapshot.isEmpty()) R.string.learn_no_samples else R.string.learn_no_search_results))
                                if (!PermissionUtils.hasNotificationListenerPermission(context)) {
                                    Button(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } }) {
                                        Text(stringResource(R.string.learn_notification_access))
                                    }
                                }
                                OutlinedButton(onClick = { refresh++ }) { Text(stringResource(R.string.learn_refresh)) }
                            }
                        }
                    }
                    if (suggested.isNotEmpty()) item("suggested_heading") { LearnHeading(R.string.learn_suggested) }
                    items(suggested, key = { it.key }) { sample ->
                        LearnedCandidateRow(sample, labels[sample.pattern.packageName].orEmpty(), selectedKey == sample.key) { select(sample) }
                    }
                    if (others.isNotEmpty()) item("other_heading") { LearnHeading(R.string.learn_other_notifications) }
                    items(others, key = { it.key }) { sample ->
                        LearnedCandidateRow(sample, labels[sample.pattern.packageName].orEmpty(), selectedKey == sample.key) { select(sample) }
                    }
                }
                RuleEditorSection.WHEN -> if (rule != null) item("conditions") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.learn_match_title), style = MaterialTheme.typography.titleLarge)
                        val channels = notificationChannelChoices(rule.pattern.packageName, setOf(rule.pattern.channel))
                        val categories = notificationCategoryChoices(rule.pattern.category)
                        Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DetailLine(R.string.learn_app_label, label(rule))
                                DetailLine(R.string.learn_channel_label, channels[rule.pattern.channel] ?: rule.pattern.channel)
                                rule.pattern.category?.let { DetailLine(R.string.learn_category_label, categories[it] ?: it) }
                                DetailLine(R.string.learn_rule_type, stringResource(rule.source.label))
                            }
                        }
                        Text(stringResource(R.string.learn_scope), style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = rule.matchingText, onValueChange = { if (it.length <= 256 && it.none(Char::isISOControl)) draft = rule.copy(matchingText = it) },
                            label = { Text(stringResource(R.string.learn_match_text)) },
                            supportingText = { Text(stringResource(R.string.learn_match_text_hint)) },
                            modifier = Modifier.fillMaxWidth(), singleLine = true, shape = MaterialTheme.shapes.medium)
                        IconToggleItem(iconRes = R.drawable.rounded_timer_24, title = stringResource(R.string.learn_ongoing_only),
                            titleRes = R.string.learn_ongoing_only, isChecked = rule.ongoingOnly,
                            onCheckedChange = { draft = rule.copy(ongoingOnly = it) })
                        if (selected != null && !rule.accepts(selected)) {
                            Text(stringResource(R.string.learn_no_match), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                RuleEditorSection.HOW -> if (rule != null) item("appearance") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.learn_preview_title), style = MaterialTheme.typography.titleLarge)
                        Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.large) {
                            Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                                if (preview == null) Text(stringResource(if (selected == null) R.string.learn_no_preview else R.string.learn_no_match))
                                else Surface(color = Color.Black, shape = MaterialTheme.shapes.extraLarge) {
                                    Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { LearnedCompact(rule, preview) }
                                }
                            }
                        }
                        OutlinedTextField(value = rule.name, onValueChange = { if (it.length <= 80 && it.none(Char::isISOControl)) draft = rule.copy(name = it) },
                            label = { Text(stringResource(R.string.island_rule_name)) }, modifier = Modifier.fillMaxWidth(),
                            singleLine = true, shape = MaterialTheme.shapes.medium,
                            leadingIcon = { RuleAccentIcon(R.drawable.rounded_edit_note_24) })
                        if (rule.isCustom) LearnedCustomAppearance(rule) { draft = it }
                        Text(stringResource(R.string.learn_field_title), style = MaterialTheme.typography.titleMedium)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LearnedField.entries.forEach { choice ->
                                NeslandSelectionRow(title = stringResource(choice.label), titleRes = choice.label,
                                    selected = rule.field == choice, style = SelectionStyle.SINGLE,
                                    onClick = { draft = rule.copy(field = choice) })
                            }
                        }
                        LearnedRegexEditor(rule.transform) { draft = rule.copy(transform = it) }
                        if (!rule.source.enabled(settings)) Text(stringResource(R.string.learn_source_disabled), color = MaterialTheme.colorScheme.error)
                        if (rule.source == LearnedSource.SPORTS && settings.sportsOptions().let {
                                it.filter.isNotBlank() || it.fields != com.sameerasw.essentials.domain.model.ScoreField.entries.toSet()
                            }) Text(stringResource(R.string.learn_sports_restriction), style = MaterialTheme.typography.bodySmall)
                        rules.firstOrNull { it.identity == rule.identity && it.identity != original?.identity }?.let {
                            Text(stringResource(R.string.learn_replaces, it.name.ifBlank { stringResource(it.source.label) }), color = MaterialTheme.colorScheme.error)
                        }
                        if (original != null) TextButton(enabled = !saving, onClick = { confirmDelete = true }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                            Icon(painterResource(R.drawable.rounded_delete_24), null)
                            Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.action_delete))
                        }
                    }
                }
            }
        }
        error?.let { res -> item("error") { Text(stringResource(res), color = MaterialTheme.colorScheme.error) } }
        item("bottom_gap") { Spacer(Modifier.height(16.dp)) }
    }
    if (confirmDiscard) NeslandDialog(
        severity = MessageSeverity.Warning, onDismissRequest = { confirmDiscard = false },
        title = { Text(stringResource(R.string.island_discard_title)) },
        text = { Text(stringResource(R.string.island_discard_desc)) },
        confirmButton = { NeslandDialogPrimaryButton(onClick = { confirmDiscard = false; reset() }, destructive = true) { Text(stringResource(R.string.island_discard_action)) } },
        dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text(stringResource(R.string.island_discard_stay)) } },
    )
    if (confirmDelete) NeslandDialog(
        severity = MessageSeverity.Warning, onDismissRequest = { confirmDelete = false },
        title = { Text(stringResource(R.string.island_rule_delete_confirm)) },
        confirmButton = { NeslandDialogPrimaryButton(onClick = {
            confirmDelete = false
            val latest = LearnedSources.rules(settings)
            if (latest.none { it == original }) error = R.string.learn_changed
            else if (write(latest.filterNot { it == original })) reset()
        }, destructive = true) { Text(stringResource(R.string.action_delete)) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun LearnHeading(res: Int) {
    Text(stringResource(res), Modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun DetailLine(label: Int, value: String) {
    Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun LearnedRuleCard(rule: LearnedRule, label: String, onEdit: () -> Unit, onToggle: ((Boolean) -> Unit)?) {
    Surface(Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable(onClick = onEdit),
        shape = MaterialTheme.shapes.large, color = if (rule.enabled) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RuleSourceIcon(rule.pattern.packageName, rule.source.icon)
                Text(rule.name.ifBlank { label }, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onEdit) { Icon(painterResource(R.drawable.rounded_edit_note_24), stringResource(R.string.learn_edit), tint = MaterialTheme.colorScheme.primary) }
                if (onToggle != null) Switch(rule.enabled, onCheckedChange = onToggle)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DetailLine(R.string.learn_app_label, label)
            DetailLine(R.string.learn_rule_type, stringResource(rule.source.label))
            DetailLine(R.string.learn_field_title, stringResource(rule.field.label))
            if (rule.isCustom) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RuleAccentIcon(rule.iconRes)
                    Text(stringResource(rule.customIcon.label), style = MaterialTheme.typography.bodyMedium)
                }
                if (rule.opensNotification) Text(stringResource(R.string.learn_open_notification), style = MaterialTheme.typography.bodySmall)
            }
            if (rule.matchingText.isNotBlank()) DetailLine(R.string.learn_match_text, rule.matchingText)
        }
    }
}

@Composable
private fun LearnedCandidateRow(sample: LearnedSample, label: String, selected: Boolean, onClick: () -> Unit) {
    NeslandSelectionRow(title = label.ifBlank { sample.pattern.packageName },
        description = sample.compact(LearnedField.BOTH).take(200),
        selected = selected, style = SelectionStyle.SINGLE, onClick = onClick,
        modifier = Modifier.padding(bottom = 4.dp),
        leading = { RuleSourceIcon(sample.pattern.packageName, R.drawable.rounded_notifications_24) })
}

private fun appLabel(context: android.content.Context, packageName: String): String = runCatching {
    val pm = context.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
}.getOrDefault(packageName)

@Composable
private fun LearnedCustomAppearance(rule: LearnedRule, onChange: (LearnedRule) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    NeslandSelectionRow(
        title = stringResource(R.string.learn_choose_icon), titleRes = R.string.learn_choose_icon,
        description = stringResource(rule.customIcon.label), descriptionRes = rule.customIcon.label,
        selected = false, style = SelectionStyle.ACTION, leading = { RuleAccentIcon(rule.iconRes) },
        onClick = { choosing = true },
    )
    IconToggleItem(
        iconRes = R.drawable.rounded_touch_app_24,
        title = stringResource(R.string.learn_open_notification), titleRes = R.string.learn_open_notification,
        description = stringResource(R.string.learn_open_notification_desc),
        descriptionRes = R.string.learn_open_notification_desc,
        isChecked = rule.openNotificationOnTap,
        onCheckedChange = { onChange(rule.copy(openNotificationOnTap = it)) },
    )
    if (choosing) NeslandChoiceSheet(
        title = stringResource(R.string.learn_choose_icon), titleRes = R.string.learn_choose_icon,
        options = LearnedIcon.entries.map { resourceSelectionOption(it, it.label, iconRes = it.drawable) },
        selected = setOf(rule.customIcon), style = SelectionStyle.SINGLE,
        onDismissRequest = { choosing = false },
        onChoose = { onChange(rule.copy(customIcon = it)); choosing = false },
    )
}

@Composable
private fun LearnedRegexEditor(config: LearnedTransform?, onChange: (LearnedTransform?) -> Unit) {
    IconToggleItem(
        iconRes = R.drawable.rounded_edit_note_24,
        title = stringResource(R.string.learn_advanced),
        titleRes = R.string.learn_advanced,
        description = stringResource(R.string.learn_advanced_desc),
        descriptionRes = R.string.learn_advanced_desc,
        isChecked = config != null,
        onCheckedChange = { onChange(if (it) LearnedTransform("") else null) },
    )
    if (config != null) {
        val (regex, template) = config
        var showPresets by remember { mutableStateOf(false) }
        TextButton(onClick = { showPresets = true }) { Text(stringResource(R.string.learn_presets)) }
        if (showPresets) NeslandChoiceSheet(
            title = stringResource(R.string.learn_presets), titleRes = R.string.learn_presets,
            options = LearnedPreset.entries.map { resourceSelectionOption(it, it.label) },
            selected = emptySet(), style = SelectionStyle.SINGLE,
            onDismissRequest = { showPresets = false },
            onChoose = {
                onChange(it.transform)
                showPresets = false
            },
        )
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = regex,
            onValueChange = { if (it.length <= LearnedTransform.MAX_REGEX) onChange(config.copy(regex = it)) },
            label = { Text(stringResource(R.string.learn_regex)) },
            singleLine = true,
            isError = regex.isNotBlank() && !config.valid(),
            supportingText = { Text(stringResource(R.string.learn_regex_example)) },
        )
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = template,
            onValueChange = { if (it.length <= LearnedTransform.MAX_TEMPLATE) onChange(config.copy(template = it)) },
            label = { Text(stringResource(R.string.learn_template)) },
            singleLine = true,
            supportingText = { Text(stringResource(R.string.learn_template_example)) },
        )
        if (!config.valid()) Text(stringResource(R.string.learn_regex_invalid), color = MaterialTheme.colorScheme.error)
    }
}
