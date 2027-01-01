package pl.nes0x.nesland.ui.shell

import com.sameerasw.essentials.domain.registry.FeatureDependencies
import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.domain.deeplink.IslandDisplaySettingLinks
import com.sameerasw.essentials.domain.model.SearchableItem
import com.sameerasw.essentials.domain.registry.AppSettingsRegistry
import com.sameerasw.essentials.domain.registry.SearchRegistry
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheet
import com.sameerasw.essentials.ui.core.sheets.PermissionItem
import com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID
import com.sameerasw.essentials.ui.navigation.Destinations
import com.sameerasw.essentials.ui.modifiers.linkTarget
import com.sameerasw.essentials.utils.PermissionUIHelper
import com.sameerasw.essentials.viewmodels.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.sameerasw.essentials.ui.features.display.ISLAND_HAPTICS_FEATURE_ID
import pl.nes0x.nesland.haptics.rememberIslandHapticCapabilities
import pl.nes0x.nesland.haptics.islandHapticUnavailableReason
import pl.nes0x.nesland.haptics.islandHapticRecoveryAction
import pl.nes0x.nesland.R
import pl.nes0x.taskerislandintegration.builder.BuilderLink
import pl.nes0x.nesland.ui.design.NeslandTokens
import com.sameerasw.essentials.domain.registry.normalizeSettingSearch

internal data class SettingSearchEntry(
    val item: SearchableItem,
    val target: DeepLinkTarget,
    @StringRes val titleRes: Int? = null,
) {
    val title = normalizeSettingSearch(item.title)
    val context = normalizeSettingSearch(listOfNotNull(item.parentFeature, item.category).joinToString(" "))
    val details = normalizeSettingSearch((listOf(item.description) + item.keywords).joinToString(" "))

    fun score(query: String, words: List<String>): Int {
        if (words.any { it !in title && it !in context && it !in details }) return -1
        return when {
            title == query -> 4
            title.startsWith(query) -> 3
            words.all { it in title } -> 2
            words.all { it in title || it in context } -> 1
            else -> 0
        }
    }
}



internal fun SearchableItem.searchTarget(): DeepLinkTarget =
    when {
        featureKey == AppSettingsRegistry.FEATURE_KEY -> DeepLinkTarget.Settings(targetSettingHighlightKey)
        featureKey == "Island" && com.sameerasw.essentials.ui.navigation.isIslandTabSetting(targetSettingHighlightKey) ->
            DeepLinkTarget.Shell(NeslandTab.ISLAND, targetSettingHighlightKey)
        featureKey == "Island" && IslandDisplaySettingLinks.ownerFor(featureKey, targetSettingHighlightKey) == null ->
            DeepLinkTarget.Feature(ISLAND_ELEMENTS_FEATURE_ID, targetSettingHighlightKey)
        else -> DeepLinkTarget.Feature(featureKey, targetSettingHighlightKey)
    }

internal fun settingsIndex(context: Context, permissions: List<PermissionItem>): List<SettingSearchEntry> {
    val entries = SearchRegistry.index(context, includeUnsupportedFeatures = true)
        .filterNot { it.featureKey in setOf("Notifications", "Input", "Display") }
        // The overview switch already opens this page with the same title and description.
        .filterNot { it.featureKey == ISLAND_BRIEF_FEATURE_ID && it.targetSettingHighlightKey == null }
        .map { SettingSearchEntry(it, it.searchTarget()) }
        .toMutableList()

    fun add(
        @StringRes title: Int,
        target: DeepLinkTarget,
        tab: NeslandTab,
        @StringRes description: Int? = null,
        keywords: List<String> = emptyList(),
    ) {
        val parent = context.getString(tab.label)
        entries.add(
            SettingSearchEntry(
                SearchableItem(
                    title = pl.nes0x.taskerislandintegration.translation.TranslationStore.get(context).resolve(context, title),
                    description = description?.let(context::getString).orEmpty(),
                    category = parent,
                    parentFeature = parent,
                    icon = tab.icon,
                    featureKey = tab.name,
                    keywords = keywords,
                ),
                target,
                titleRes = title,
            ),
        )
    }

    add(R.string.island_enable_title, DeepLinkTarget.Shell(NeslandTab.ISLAND, "island_enabled"), NeslandTab.ISLAND)
    add(R.string.playground_mode_title,
        DeepLinkTarget.Shell(NeslandTab.ISLAND, pl.nes0x.nesland.playground.IslandPlayground.SETTING),
        NeslandTab.ISLAND, R.string.playground_mode_desc,
        keywords = context.resources.getStringArray(R.array.keywords_playground).toList())
    add(R.string.island_source_custom_items, DeepLinkTarget.Feature(ISLAND_BEHAVIOR_FEATURE_ID, "island_source_page:nesland_cards"), NeslandTab.ISLAND,
        R.string.creator_visibility_description)
    add(R.string.ux_search_media_visibility, DeepLinkTarget.Feature(ISLAND_BEHAVIOR_FEATURE_ID, "island_source_page:media"), NeslandTab.ISLAND,
        R.string.duo_show_media_title)
    add(R.string.nesland_tab_builder, DeepLinkTarget.Shell(NeslandTab.BUILDER), NeslandTab.BUILDER)
    BuilderLink.entries.forEach { destination ->
        add(destination.label, DeepLinkTarget.Shell(NeslandTab.BUILDER, destination.key), NeslandTab.BUILDER,
            keywords = listOfNotNull(destination.field, destination.field?.replace('_', ' ')))
    }
    add(R.string.nesland_tab_integrations, DeepLinkTarget.Shell(NeslandTab.INTEGRATIONS), NeslandTab.INTEGRATIONS)
    add(R.string.automation_plugin_hosts_title, DeepLinkTarget.Shell(NeslandTab.INTEGRATIONS, "integrations_hosts"), NeslandTab.INTEGRATIONS,
        keywords = listOf("Tasker", "MacroDroid", "Automate"))
    add(R.string.app_tasker_access_title, DeepLinkTarget.Shell(NeslandTab.INTEGRATIONS, "integrations_app_automation"), NeslandTab.INTEGRATIONS,
        R.string.app_tasker_access_summary, keywords = listOf("Tasker", "App Action", "App State", "App Event"))
    add(R.string.automation_plugin_templates, DeepLinkTarget.Shell(NeslandTab.INTEGRATIONS, "integrations_guide"), NeslandTab.INTEGRATIONS,
        R.string.ux_integrations_guide_desc)
    add(R.string.ns_settings_advanced, DeepLinkTarget.Shell(NeslandTab.INTEGRATIONS, "integrations_advanced"), NeslandTab.INTEGRATIONS,
        R.string.ux_integrations_advanced_desc)
    add(R.string.automation_plugin_allow_open, DeepLinkTarget.Shell(NeslandTab.INTEGRATIONS, "integrations_allow_open"), NeslandTab.INTEGRATIONS,
        R.string.automation_plugin_allow_open_desc)
    add(R.string.integrations_external_title, DeepLinkTarget.Shell(NeslandTab.INTEGRATIONS, "integrations_external"), NeslandTab.INTEGRATIONS,
        R.string.integrations_external_desc)
    add(R.string.nesland_tab_tools, DeepLinkTarget.Shell(NeslandTab.TOOLS), NeslandTab.TOOLS)
    add(R.string.nesland_tab_settings, DeepLinkTarget.Shell(NeslandTab.SETTINGS), NeslandTab.SETTINGS)
    add(R.string.ns_settings_reset_info, DeepLinkTarget.Settings("backup_reset_info"), NeslandTab.SETTINGS)
    permissions.forEach { permission ->
        val title = when (val value = permission.title) {
            is Int -> context.getString(value)
            else -> value.toString()
        }
        val key = AppSettingsRegistry.PERMISSION_PREFIX + when (val value = permission.title) {
            is Int -> context.resources.getResourceEntryName(value)
            else -> value.toString().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        }
        val description = when (val value = permission.description) {
            is Int -> context.getString(value)
            else -> value.toString()
        }
        val category = context.getString(R.string.settings_section_permissions)
        entries.add(
            SettingSearchEntry(
                SearchableItem(
                    title = title,
                    description = description,
                    category = category,
                    parentFeature = category,
                    icon = permission.iconRes,
                    featureKey = AppSettingsRegistry.FEATURE_KEY,
                    targetSettingHighlightKey = key,
                ),
                DeepLinkTarget.Settings(key),
            ),
        )
    }
    return entries.distinctBy { it.target to it.item.title }
}

/** Match a localized query across setting names, paths, descriptions and aliases. */
internal fun searchSettings(entries: List<SettingSearchEntry>, query: String): List<SettingSearchEntry> {
    val q = normalizeSettingSearch(query)
    if (q.isEmpty()) return emptyList()
    val words = q.split(Regex("\\s+"))
    return entries.mapNotNull { entry ->
        val score = entry.score(q, words)
        if (score >= 0) entry to score else null
    }.sortedByDescending { it.second }.map { it.first }
}

@Composable
internal fun NeslandSettingsSearch(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onOpen: (DeepLinkTarget) -> Unit,
) {
    val context = LocalContext.current
    val hapticCapabilities = rememberIslandHapticCapabilities()
    val hapticUnavailableReason = islandHapticUnavailableReason(hapticCapabilities)?.let { stringResource(it) }
    val hapticRecovery = islandHapticRecoveryAction(context, hapticCapabilities)
    var query by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val rootEnabled = viewModel.isRootEnabled.value
    val permissions = remember(context, rootEnabled) { PermissionUIHelper.getAllPermissionItems(context, viewModel) }
    val index by produceState<List<SettingSearchEntry>?>(null, context, permissions) {
        value = withContext(Dispatchers.Default) { settingsIndex(context, permissions) }
    }
    val disabled = FeatureDependencies.islandEntryToFeature.keys.filterNot { FeatureDependencies.isIslandEntryAvailable(it, viewModel) }
    val results = remember(query, index, disabled) {
        searchSettings(index.orEmpty(), query).filterNot { entry ->
            val key = entry.item.targetSettingHighlightKey.orEmpty()
            disabled.any { id ->
                key == "island_show_$id" || key.startsWith("island_${id}_options_") ||
                    key == "island_source_page:$id" || key.startsWith("island_visibility_${id}_")
            }
        }
    }
    EssentialsBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.82f).padding(horizontal = NeslandTokens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TranslatableText(stringResId = R.string.ux_search_title,
                style = MaterialTheme.typography.headlineSmall,
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                singleLine = true,
                shape = RoundedCornerShape(NeslandTokens.CardCorner),
                placeholder = { TranslatableText(stringResId = R.string.ux_search_hint) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.rounded_search_24), contentDescription = null)
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(modifier = Modifier.translationEditTarget(R.string.ux_search_clear), onClick = { query = "" }) {
                            Icon(painterResource(R.drawable.rounded_close_24), stringResource(R.string.ux_search_clear))
                        }
                    }
                } else null,
            )
            when {
                query.isBlank() -> TranslatableText(stringResId = R.string.ux_search_intro,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                index == null -> CircularProgressIndicator()
                results.isEmpty() -> TranslatableText(stringResId = R.string.search_no_results, formatArgs = listOf(query.trim()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(results) { entry ->
                        RoundedCardContainer(cornerRadius = NeslandTokens.CardCorner, spacing = 2.dp) {
                            IconToggleItem(
                                iconRes = entry.item.icon ?: R.drawable.rounded_settings_24,
                                title = entry.item.title,
                                titleRes = entry.titleRes,
                                description = entry.item.parentFeature ?: entry.item.category,
                                unavailableReason = if (entry.item.featureKey == ISLAND_HAPTICS_FEATURE_ID) hapticUnavailableReason
                                else Destinations.unavailableFeatureReason(context, entry.item.featureKey, entry.item.targetSettingHighlightKey),
                                onUnavailableOpenSettings = hapticRecovery.takeIf { entry.item.featureKey == ISLAND_HAPTICS_FEATURE_ID },
                                modifier = Modifier.linkTarget(entry.target),
                                showToggle = false,
                                trailingContent = {
                                    Icon(painterResource(R.drawable.rounded_chevron_right_24), contentDescription = null)
                                },
                                onClick = {
                                    onDismiss()
                                    onOpen(entry.target)
                                },
                            )
                        }
                    }
                }
            }
        }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
    }
}
