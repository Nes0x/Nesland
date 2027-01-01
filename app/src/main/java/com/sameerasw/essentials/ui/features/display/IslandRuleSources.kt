package com.sameerasw.essentials.ui.features.display

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.sameerasw.essentials.ui.core.pickers.SegmentedPicker
import com.sameerasw.essentials.ui.navigation.AppRoute
import com.sameerasw.essentials.ui.navigation.ISLAND_SOURCE_SETTINGS_SEARCH
import com.sameerasw.essentials.ui.navigation.ISLAND_SOURCE_BULK_SEARCH
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.ui.shell.LocalNeslandDockContentInset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.selectionSectionRows
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandPriorityEntries
import com.sameerasw.essentials.island.remote.ProviderDiscovery
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.features.display.sheets.IslandVisibilityOptions
import com.sameerasw.essentials.ui.modifiers.LocalHighlightSetting
import com.sameerasw.essentials.ui.modifiers.LocalWhatsNewScope
import com.sameerasw.essentials.ui.modifiers.LocalCopyLinkPage
import com.sameerasw.essentials.ui.modifiers.linkTarget
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.utils.HapticUtil

@Composable
internal fun IslandSourcesPage(
    viewModel: MainViewModel,
    route: AppRoute.IslandRuleSources,
    onBack: () -> Unit,
    onOpenSource: (String) -> Unit,
    onOpenBulk: () -> Unit,
    isActive: Boolean,
) {
    var elements by rememberSaveable(route.showElements) { mutableStateOf(route.showElements) }
    var target by rememberSaveable(route.highlightSetting) { mutableStateOf(route.highlightSetting) }
    val tabs: @Composable () -> Unit = {
        val content = stringResource(R.string.ux_island_source_settings)
        val display = stringResource(R.string.ux_island_source_visibility)
        SegmentedPicker(
            items = listOf(true, false),
            selectedItem = elements,
            labelProvider = { if (it) content else display },
            onItemSelected = {
                if (elements != it) target = null
                elements = it
            },
            modifier = Modifier.fillMaxWidth()
                .linkTarget(rulePageLink(if (elements) R.string.island_sources_title else R.string.island_rule_sources_title))
                .whatsNewSetting(ISLAND_SOURCE_SETTINGS_SEARCH, ISLAND_BEHAVIOR_FEATURE_ID),
        )
    }
    if (route.openBulk || !elements) {
        IslandRuleSourceList(onBack, onOpenSource, onOpenBulk, isActive, route.openBulk, header = tabs)
        return
    }
    val page = rulePageLink(R.string.island_sources_title)
    RulePage(R.string.island_sources_title, onBack) {
        CompositionLocalProvider(
            LocalCopyLinkPage provides page,
            LocalWhatsNewScope provides ISLAND_ELEMENTS_FEATURE_ID,
            LocalHighlightSetting provides target,
        ) {
            IslandSettingsUI(
                viewModel = viewModel,
                highlightSetting = target,
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                contentPadding = PaddingValues(bottom = LocalNeslandDockContentInset.current),
                header = tabs,
            )
        }
    }
}

@Composable
internal fun IslandRuleSourceList(
    onBack: () -> Unit,
    onOpenSource: (String) -> Unit,
    onOpenBulk: () -> Unit,
    isActive: Boolean = true,
    openBulk: Boolean = false,
    settings: SettingsRepository = rememberRuleSettings(),
    header: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val resources = context.resources
    val availability = rememberIslandSourceSelection(settings)
    val builtIn = (islandSourceLabels - availability.disabledTools).map { (id, label) -> id to resources.getString(label.title) }
    val providers = availability.providers
    val sources = remember(builtIn, providers) {
        (builtIn + providers.orEmpty().map { it.id to it.label })
            .distinctBy { it.first }.sortedBy { it.second.lowercase() }
    }
    val options = remember(sources, availability) { sourceSelectionOptions(sources.toMap(), availability.activeIds) }
    val listState = rememberLazyListState()
    if (openBulk) {
        if (providers == null) {
            RulePage(R.string.island_source_bulk_title, onBack) { CircularProgressIndicator() }
        } else {
            IslandSourceBulkEditor(sources.map { it.first }, settings, onClose = onBack, isActive = isActive)
        }
        return
    }
    RulePage(R.string.island_rule_sources_title, onBack) {
        header()
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(bottom = LocalNeslandDockContentInset.current),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                RoundedCardContainer {
                    IconToggleItem(
                        iconRes = R.drawable.rounded_checklist_24,
                        title = stringResource(R.string.island_source_bulk_title),
                        titleRes = R.string.island_source_bulk_title,
                        modifier = Modifier.linkTarget(rulePageLink(R.string.island_source_bulk_title))
                            .whatsNewSetting(ISLAND_SOURCE_BULK_SEARCH, ISLAND_BEHAVIOR_FEATURE_ID),
                        showToggle = false,
                        enabled = providers != null,
                        onClick = {
                            if (providers != null) {
                                HapticUtil.performVirtualKeyHaptic(view)
                                onOpenBulk()
                            }
                        },
                    )
                }
            }
            options.groupBy { it.section }.forEach { (section, rows) ->
                selectionSectionRows(section, rows, key = { it.value }) { _, _, option, appearance ->
                    val id = option.value
                    val providerIcon = if (IslandPriorityEntries.isProvider(id)) ProviderAppIcon(IslandPriorityEntries.providerPackage(id)) else null
                    RoundedCardContainer(modifier = appearance) {
                        IconToggleItem(
                            iconRes = if (providerIcon == null) islandSourceIcon(id) else 0,
                            leadingIcon = providerIcon,
                            title = option.title,
                            modifier = Modifier.linkTarget(DeepLinkTarget.Feature(ISLAND_BEHAVIOR_FEATURE_ID, "island_source_page:" + id)),
                            showToggle = false,
                            onClick = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                onOpenSource(id)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun IslandRuleSourceScreen(entryId: String, onBack: () -> Unit, highlightSetting: String? = null) {
    val context = LocalContext.current
    val settings = remember(context) { SettingsRepository.islandEditor(context) }
    val provider = entryId.takeIf(IslandPriorityEntries::isProvider)?.let(IslandPriorityEntries::providerPackage)
    val label = if (provider == null) islandSourceLabels[entryId]?.let { stringResource(it.title) } ?: entryId
        else remember(context, provider) { ProviderDiscovery.find(context, provider)?.label ?: provider }
    RulePage(
        title = R.string.island_rule_sources_title,
        onBack = onBack,
        displayTitle = label,
        displayTitleRes = if (provider == null) islandSourceLabels[entryId]?.title else null,
        helpText = R.string.island_help_source_detail,
        pageLink = DeepLinkTarget.Feature(ISLAND_BEHAVIOR_FEATURE_ID, "island_source_page:$entryId"),
        sourceId = entryId,
    ) {
        CompositionLocalProvider(
            LocalHighlightSetting provides highlightSetting,
            LocalWhatsNewScope provides ISLAND_BEHAVIOR_FEATURE_ID,
            LocalCopyLinkPage provides DeepLinkTarget.Feature(ISLAND_BEHAVIOR_FEATURE_ID, "island_source_page:$entryId"),
        ) {
            key(entryId) {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = LocalNeslandDockContentInset.current), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        IslandVisibilityOptions(entryId, settings)
                    }
                }
            }
        }
    }
}

internal const val TIME_CHIP_HIGHLIGHT = "island_time_options_island_time_chip_title"
internal const val STARLINK_CHIP_HIGHLIGHT = "island_starlink_options_island_time_chip_title"
