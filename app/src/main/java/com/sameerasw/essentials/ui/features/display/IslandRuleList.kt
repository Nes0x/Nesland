package com.sameerasw.essentials.ui.features.display

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import com.sameerasw.essentials.translation.TranslatableText

import pl.nes0x.islandkit.cards.ui.R as KitR
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandDisplayPolicy
import com.sameerasw.essentials.ui.navigation.BottomBarSpec
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.ui.navigation.LocalHostedDetailRoute
import com.sameerasw.essentials.ui.navigation.ProvideBottomBar
import pl.nes0x.nesland.ui.shell.NeslandDetailDock
import pl.nes0x.nesland.ui.design.NavigationSwipeActions
import pl.nes0x.nesland.ui.design.navigationStepSwipe
import pl.nes0x.nesland.ui.shell.NeslandDetailDockAction
import com.sameerasw.essentials.ui.core.sheets.FeatureHelpBottomSheet
import com.sameerasw.essentials.ui.core.sheets.FeatureHelpPage
import com.sameerasw.essentials.ui.core.sheets.HelpPermissionPolicy
import com.sameerasw.essentials.ui.navigation.findFragmentActivity
import com.sameerasw.essentials.viewmodels.MainViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerasw.essentials.ui.navigation.Destinations
import com.sameerasw.essentials.utils.HapticUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RulePage(
    title: Int,
    onBack: () -> Unit,
    displayTitle: String? = null,
    displayTitleRes: Int? = null,
    helpText: Int = rulePageHelp(title),
    pageLink: DeepLinkTarget = rulePageLink(title),
    sourceId: String? = null,
    reserveDockSpace: Boolean = false,
    swipe: NavigationSwipeActions? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val context = LocalContext.current
    val resolvedTitleRes = displayTitleRes ?: title.takeIf { displayTitle == null }
    val resolvedTitle = resolvedTitleRes?.let { stringResource(it) } ?: displayTitle.orEmpty()
    var showHelp by rememberSaveable(title, displayTitle) { mutableStateOf(false) }
    val route = LocalHostedDetailRoute.current
    val copyLink = { Destinations.copyLink(context, pageLink) }
    if (route != null) {
        ProvideBottomBar(route, BottomBarSpec(title = resolvedTitle, titleRes = resolvedTitleRes, onBack = onBack, onHelpClick = { showHelp = true }, onCopyLink = copyLink))
    }
    val standaloneDock: (@Composable () -> Unit)? = if (route != null) null else {
        {
            NeslandDetailDock(resolvedTitle, onBack, copyLink, titleRes = resolvedTitleRes, action = {
                NeslandDetailDockAction(R.drawable.rounded_help_24, R.string.action_help_guide) { showHelp = true }
            })
        }
    }
    pl.nes0x.nesland.ui.shell.NeslandFloatingPage(
        reserveDockSpace = reserveDockSpace,
        dock = standaloneDock,
        modifier = Modifier.navigationStepSwipe(swipe.takeUnless { showHelp }),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 680.dp).fillMaxWidth().fillMaxHeight()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                content()
            }
        }
    }
    if (showHelp) {
        FeatureHelpBottomSheet(
            onDismissRequest = { showHelp = false },
            page = FeatureHelpPage(
                title = resolvedTitle,
                iconRes = sourceId?.let(::islandSourceIcon) ?: ruleHelpIcon(title),
                descriptionRes = helpText,
                link = pageLink,
                permissions = HelpPermissionPolicy.forRulePage(title, sourceId),
            ),
            suppliedViewModel = viewModel<MainViewModel>(viewModelStoreOwner = context.findFragmentActivity()),
        )
    }
}

private fun ruleHelpIcon(title: Int): Int = when (title) {
    R.string.island_rule_defaults_title -> R.drawable.rounded_settings_24
    R.string.island_defaults_visibility_title -> R.drawable.rounded_visibility_24
    R.string.island_defaults_bubbles_title -> R.drawable.rounded_bubble_24
    R.string.island_settings_daily_summary -> R.drawable.rounded_calendar_today_24
    R.string.island_section_duration -> R.drawable.rounded_timer_24
    R.string.island_sources_title, R.string.island_rule_sources_title -> R.drawable.rounded_apps_24
    R.string.island_source_bulk_title, R.string.island_rule_add, R.string.island_rule_edit -> KitR.drawable.rounded_edit_24
    R.string.island_rule_check -> R.drawable.rounded_check_24
    else -> R.drawable.rounded_filter_alt_24
}

internal fun rulePageHelp(title: Int): Int = when (title) {
    R.string.island_rule_defaults_title -> R.string.island_help_defaults
    R.string.island_defaults_visibility_title -> R.string.island_help_visibility
    R.string.island_defaults_bubbles_title -> R.string.island_help_bubbles
    R.string.island_settings_daily_summary -> R.string.island_help_brief
    R.string.island_section_duration -> R.string.island_help_timing
    R.string.island_sources_title, R.string.island_rule_sources_title -> R.string.island_help_sources
    R.string.island_source_bulk_title -> R.string.island_help_bulk
    R.string.island_rule_check -> R.string.island_help_check
    R.string.island_rule_add, R.string.island_rule_edit -> R.string.island_help_editor
    else -> R.string.island_help_rules
}

internal fun rulePageLink(title: Int): DeepLinkTarget = when (title) {
    R.string.island_rule_defaults_title -> DeepLinkTarget.Feature(ISLAND_BEHAVIOR_FEATURE_ID, "island_display_defaults")
    R.string.island_defaults_visibility_title -> DeepLinkTarget.Feature(ISLAND_BEHAVIOR_FEATURE_ID, "island_defaults_visibility")
    R.string.island_defaults_bubbles_title -> DeepLinkTarget.Feature(ISLAND_BEHAVIOR_FEATURE_ID, "island_defaults_bubbles")
    R.string.island_settings_daily_summary -> DeepLinkTarget.Feature(ISLAND_BRIEF_FEATURE_ID)
    R.string.island_section_duration -> DeepLinkTarget.Feature(ISLAND_DURATION_FEATURE_ID)
    R.string.island_sources_title -> DeepLinkTarget.Feature(ISLAND_ELEMENTS_FEATURE_ID)
    R.string.island_rule_sources_title -> DeepLinkTarget.Feature(ISLAND_BEHAVIOR_FEATURE_ID, com.sameerasw.essentials.ui.navigation.ISLAND_SOURCE_SETTINGS_SEARCH)
    R.string.island_source_bulk_title -> DeepLinkTarget.Feature(ISLAND_BEHAVIOR_FEATURE_ID, com.sameerasw.essentials.ui.navigation.ISLAND_SOURCE_BULK_SEARCH)
    else -> DeepLinkTarget.Feature(ISLAND_BEHAVIOR_FEATURE_ID)
}

@Composable
internal fun IslandRuleList(
    onBack: () -> Unit,
    onCheck: () -> Unit,
    onOpenRule: (String?) -> Unit,
    settings: SettingsRepository = rememberRuleSettings(),
) {
    val (store, apps, labels) = rememberRuleData(settings)
    val rules = store.rules
    val view = LocalView.current
    fun haptic() = HapticUtil.performVirtualKeyHaptic(view)
    val ordered = remember(rules) { IslandDisplayPolicy(rules).ordered }
    RulePage(R.string.island_rule_title, onBack) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = pl.nes0x.nesland.ui.shell.LocalNeslandDockContentInset.current),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                TranslatableText(stringResId = R.string.island_rule_list_intro, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { haptic(); onOpenRule(null) }, modifier = Modifier.translationEditTarget(R.string.island_rule_add).weight(1f).heightIn(min = 48.dp)) { Text(stringResource(R.string.island_rule_add)) }
                    OutlinedButton(onClick = { haptic(); onCheck() }, modifier = Modifier.translationEditTarget(R.string.island_rule_check).weight(1f).heightIn(min = 48.dp)) { Text(stringResource(R.string.island_rule_check)) }
                }
            }
            if (rules.isEmpty()) item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RuleAccentIcon(R.drawable.rounded_filter_alt_24)
                        TranslatableText(stringResId = R.string.island_rule_empty, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else item {
                TranslatableText(stringResId = R.string.island_rule_list_count, formatArgs = listOf(rules.size), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
            }
            itemsIndexed(ordered, key = { index, rule -> "$index:${rule.encode()}" }) { index, rule ->
                val edit = { haptic(); onOpenRule(rule.encode()) }
                val name = rule.name ?: stringResource(R.string.island_rule_unnamed, index + 1)
                val summaries = ruleSummaries(rule, labels, apps)
                val toggleLabel = stringResource(R.string.island_rule_enabled)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = if (rule.enabled) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RuleSourceIcon(rule.target.sources.singleOrNull(), ruleStyleIcon(rule.presentation))
                            Text(
                                name,
                                modifier = Modifier.weight(1f).clickable(onClick = edit),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            IconButton(onClick = edit) {
                                Icon(painterResource(KitR.drawable.rounded_edit_24), stringResource(R.string.island_rule_edit))
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { enabled ->
                                    haptic()
                                    store.replace(rule, rule.copy(enabled = enabled))
                                },
                                modifier = Modifier.semantics { contentDescription = "$toggleLabel: $name" },
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(Modifier.fillMaxWidth().whatsNewSetting("island_display_rules", ISLAND_BEHAVIOR_FEATURE_ID).clickable(onClick = edit)) {
                            RuleSummaryRows(summaries)
                        }
                    }
                }
            }
            if (rules.isNotEmpty()) item {
                RuleHelpDisclosure(
                    stringResource(R.string.island_rule_priority_title),
                    R.string.island_rule_priority_help,
                    R.string.island_rule_options_inheritance,
                    icon = R.drawable.rounded_checklist_24,
                )
            }
        }
    }
}
