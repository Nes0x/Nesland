package com.sameerasw.essentials.ui.features.display

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import com.sameerasw.essentials.translation.TranslatableText

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.island.model.*
import com.sameerasw.essentials.ui.core.cards.MessageDialog
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import pl.nes0x.nesland.R

internal enum class RuleEditorSection(val title: Int, val hint: Int, val tag: String) {
    CONTENT(R.string.island_rule_step_content_tab, R.string.island_rule_step_content_hint, "rule_editor_content"),
    WHEN(R.string.island_rule_step_when_tab, R.string.island_rule_step_when_hint, "rule_editor_when"),
    HOW(R.string.island_rule_step_how_tab, R.string.island_rule_step_how_hint, "rule_editor_how");

    val previous get() = entries.getOrNull(ordinal - 1)
    val next get() = entries.getOrNull(ordinal + 1)
}

internal data class RuleSummaries(
    val content: String,
    val timing: String,
    val changes: String,
    val filters: String? = null,
) {
    operator fun get(section: RuleEditorSection) = when (section) {
        RuleEditorSection.CONTENT -> content
        RuleEditorSection.WHEN -> timing
        RuleEditorSection.HOW -> changes
    }
}

/** Translate the saved rule rather than infer the displayed effect from its name. */
@Composable
internal fun ruleSummaries(
    rule: DisplayRule,
    labels: IslandRuleLabels,
    apps: Map<String, String>,
    channelChoices: Map<String, String> = emptyMap(),
    categoryChoices: Map<String, String> = notificationCategoryChoices(rule.target.notificationCategory),
): RuleSummaries {
    val target = rule.target
    val appChoices = mapOf("" to stringResource(R.string.island_rule_all)) + apps
    val filters = listOfNotNull(
        target.providerSurface?.let { labels.providerSurfaces[it] },
        target.providerItemId?.let { stringResource(R.string.island_rule_provider_id_summary, it) },
        target.notificationChannelId?.let { channelChoices[it] ?: stringResource(R.string.island_rule_channel_unavailable, it) },
        target.notificationCategory?.let { categoryChoices[it] ?: it },
        target.notificationText?.let {
            stringResource(R.string.island_rule_text_summary, labels.textFields.getValue(it.field), labels.textMatches.getValue(it.match), it.query)
        },
    ).joinToString(" · ").takeIf { it.isNotBlank() }
    val content = listOfNotNull(
        target.sources.takeIf { it.isNotEmpty() }?.let { ruleSelectionSummary(it, appChoices, "") },
        ruleSelectionSummary(target.groups, labels.groups, ""), filters,
    ).joinToString(" · ")
    val modes = target.screenModes - ScreenMode.ALWAYS
    val timing = listOfNotNull(
        modes.takeIf { it.isNotEmpty() }?.let { ruleSelectionSummary(it, labels.modes, ScreenMode.ALWAYS) },
        target.foregroundApps.takeIf { it.isNotEmpty() }?.let {
            stringResource(R.string.island_rule_foreground_summary, ruleSelectionSummary(it, appChoices, ""))
        },
        labels.ownerConditionSummary(target.ownerAppCondition),
    ).joinToString(" · ").ifEmpty { labels.modes.getValue(ScreenMode.ALWAYS) }
    val changes = labels.changes(rule)
    return RuleSummaries(content, timing, changes, filters)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RuleStepSelector(
    current: RuleEditorSection,
    onSelect: (RuleEditorSection) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: (RuleEditorSection) -> Boolean = { true },
) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth().testTag("rule_editor_step_selector")) {
        RuleEditorSection.entries.forEach { step ->
            SegmentedButton(
                selected = current == step,
                enabled = isEnabled(step),
                onClick = { onSelect(step) },
                shape = SegmentedButtonDefaults.itemShape(step.ordinal, RuleEditorSection.entries.size),
                modifier = Modifier.testTag(step.tag),
            ) {
                TranslatableText(stringResId = step.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun RuleStepHeading(step: RuleEditorSection, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().testTag("rule_editor_step_heading"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TranslatableText(stringResId = R.string.island_rule_step_progress, formatArgs = listOf(step.ordinal + 1, RuleEditorSection.entries.size), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        TranslatableText(stringResId = step.hint, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
internal fun RuleAccentIcon(icon: Int) {
    Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
}

@Composable
internal fun RuleSummaryRows(summaries: RuleSummaries) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RuleEditorSection.entries.forEach { step ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TranslatableText(stringResId = step.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    summaries[step],
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (step == RuleEditorSection.HOW) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun RuleInlineHelp(message: Int) {
    var open by remember { mutableStateOf(false) }
    TextButton(modifier = Modifier.translationEditTarget(R.string.island_rule_more_info), onClick = { open = true }) {
        RuleAccentIcon(R.drawable.rounded_help_24)
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.island_rule_more_info))
    }
    if (open) MessageDialog(stringResource(message), MessageSeverity.Information, messageRes = message) { open = false }
}
