package com.sameerasw.essentials.ui.features.display

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import com.sameerasw.essentials.translation.TranslatableText

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.*
import com.sameerasw.essentials.ui.core.cards.MessageIcon

@Composable
internal fun IslandRuleCheckScreen(
    onBack: () -> Unit,
    settings: SettingsRepository = rememberRuleSettings(),
) {
    val (store, apps, labels) = rememberRuleData(settings)
    val policy = remember(store.rules) { IslandDisplayPolicy(store.rules) }
    val hiding = remember(settings) { settings.islandHiding() }
    val unknown = stringResource(R.string.island_rule_unknown)
    val choices = remember(apps, unknown) { mapOf("" to unknown) + apps }
    val groups = remember(labels) { labels.groups - "" }
    var group by rememberSaveable { mutableStateOf(NOTIFICATION_RULE_GROUP) }
    var source by rememberSaveable { mutableStateOf("") }
    var foreground by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var channel by rememberSaveable(source) { mutableStateOf("") }
    var landscape by rememberSaveable { mutableStateOf(false) }
    var fullscreen by rememberSaveable { mutableStateOf(false) }
    val hasTextRules = remember(store.rules) { store.rules.any { it.enabled && it.target.notificationText != null } }
    val showText = group == NOTIFICATION_RULE_GROUP && hasTextRules
    val channelChoices = notificationChannelChoices(source.takeIf { group == NOTIFICATION_RULE_GROUP && it.isNotEmpty() },
        store.rules.filter { source in it.target.sources }.mapNotNull { it.target.notificationChannelId }.toSet())
    val categoryChoices = notificationCategoryChoices(category)
    val input = RulePreviewInput(
        PreviewSource(group, source.ifEmpty { null }, foreground.ifEmpty { null }),
        PreviewScreen(landscape, fullscreen),
        if (showText) title else "",
        if (showText) body else "",
        channel.ifEmpty { null }.takeIf { group == NOTIFICATION_RULE_GROUP },
        category.ifEmpty { null }.takeIf { group == NOTIFICATION_RULE_GROUP },
    )
    val result = remember(policy, input, hiding) { policy.preview(input, hiding) }

    RulePage(R.string.island_rule_check, onBack) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = pl.nes0x.nesland.ui.shell.LocalNeslandDockContentInset.current),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PreviewResult(result, labels, group)
            TranslatableText(stringResId = R.string.island_rule_check_intro, style = MaterialTheme.typography.bodyMedium)

            TranslatableText(stringResId = R.string.island_rule_step_content, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            RuleChoice(
                stringResource(R.string.island_rule_group), groups, group,
                icon = R.drawable.rounded_notifications_24,
                optionsProvider = { rememberRuleSourceOptions(it, settings) },
            ) { group = it }
            RuleAppChoice(labels.sourceLabel, choices, source, R.drawable.rounded_apps_24) { source = it }
            if (group == NOTIFICATION_RULE_GROUP) {
                var filtersExpanded by rememberSaveable { mutableStateOf(false) }
                val filterSummary = listOfNotNull(
                    category.takeIf { it.isNotEmpty() }?.let { categoryChoices[it] },
                    channel.takeIf { it.isNotEmpty() }?.let { channelChoices[it] },
                    title.takeIf { showText && it.isNotBlank() },
                    body.takeIf { showText && it.isNotBlank() },
                ).joinToString(" · ").takeIf { it.isNotBlank() }
                RuleDisclosure(
                    title = stringResource(R.string.island_rule_advanced_filters),
                    summary = filterSummary,
                    expanded = filtersExpanded,
                    onToggle = { filtersExpanded = !filtersExpanded },
                    icon = R.drawable.rounded_filter_alt_24,
                ) {
                    RuleChoice(stringResource(R.string.island_rule_notification_category), categoryChoices, category) { category = it }
                    if (source.isNotEmpty()) RuleChoice(stringResource(R.string.island_rule_notification_channel), channelChoices, channel) { channel = it }
                    if (showText) {
                        OutlinedTextField(
                            title, { title = it }, Modifier.fillMaxWidth(), singleLine = true,
                            label = { TranslatableText(stringResId = R.string.island_rule_test_title) },
                            leadingIcon = { RuleAccentIcon(R.drawable.rounded_label_24) },
                        )
                        OutlinedTextField(
                            body, { body = it }, Modifier.fillMaxWidth(), maxLines = 4,
                            label = { TranslatableText(stringResId = R.string.island_rule_test_body) },
                            leadingIcon = { RuleAccentIcon(R.drawable.rounded_description_24) },
                        )
                    }
                }
            }

            TranslatableText(stringResId = R.string.island_rule_step_when, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                repeat(2) { index ->
                    SegmentedButton(
                        selected = landscape == (index == 1),
                        onClick = { landscape = index == 1 },
                        shape = SegmentedButtonDefaults.itemShape(index, 2),
                    ) {
                        TranslatableText(stringResId = if (index == 1) R.string.island_rule_landscape else R.string.island_rule_portrait)
                    }
                }
            }
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .toggleable(fullscreen, role = Role.Switch) { fullscreen = it }.padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RuleAccentIcon(R.drawable.rounded_fullscreen_portrait_24)
                    TranslatableText(stringResId = R.string.island_rule_fullscreen, modifier = Modifier.weight(1f))
                    Switch(fullscreen, onCheckedChange = null)
                }
            }
            RuleAppChoice(labels.foregroundLabel, choices, foreground, R.drawable.rounded_smartphone_24) { foreground = it }
            if (source.isNotEmpty() && source != foreground) {
                TextButton(modifier = Modifier.translationEditTarget(R.string.island_rule_test_open_source), onClick = { foreground = source }) { Text(stringResource(R.string.island_rule_test_open_source)) }
            } else if (source.isNotEmpty()) {
                apps.keys.firstOrNull { it != source }?.let { other ->
                    TextButton(modifier = Modifier.translationEditTarget(R.string.island_rule_test_other_app), onClick = { foreground = other }) { Text(stringResource(R.string.island_rule_test_other_app)) }
                }
            }
        }
    }
}

@Composable
private fun PreviewResult(result: RulePreviewResult, labels: IslandRuleLabels, group: String) {
    val details = remember(result, labels) {
        if (group == NOTIFICATION_RULE_GROUP && result.style != Presentation.HIDDEN) {
            labels.notificationSummary(result.grouping, result.options).orEmpty()
        } else ""
    }
    var expanded by remember(result) { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("rule_preview_result"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RuleAccentIcon(ruleStyleIcon(result.style))
                Column(Modifier.weight(1f)) {
                    TranslatableText(stringResId = R.string.island_rule_result, style = MaterialTheme.typography.labelMedium)
                    Text(labels.styleLabel(result.style, group == NOTIFICATION_RULE_GROUP), style = MaterialTheme.typography.titleLarge)
                    if (result.name != null) Text(result.name, style = MaterialTheme.typography.bodyMedium)
                }
                val scope = stringResource(R.string.island_rule_scope)
                val help = if (group == PROVIDER_RULE_GROUP) scope + "\n" + stringResource(R.string.island_rule_provider_tester_help) else scope
                MessageIcon(message = help, buttonSize = 48.dp)
            }
            if (details.isNotEmpty()) {
                RuleDisclosure(stringResource(R.string.island_section_notifications), expanded, { expanded = !expanded }, icon = R.drawable.rounded_notifications_24) {
                    Text(details, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
