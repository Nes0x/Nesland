package com.sameerasw.essentials.ui.features.display

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.ui.modifiers.LocalHighlightSetting
import com.sameerasw.essentials.ui.modifiers.LocalWhatsNewScope
import com.sameerasw.essentials.ui.modifiers.LocalCopyLinkPage
import com.sameerasw.essentials.ui.navigation.islandDefaultsCategoryForHighlight
import com.sameerasw.essentials.ui.navigation.islandSettingsCategoryPage
import com.sameerasw.essentials.viewmodels.MainViewModel

enum class IslandDefaultsCategory(val title: Int, val description: Int, val icon: Int) {
    VISIBILITY(R.string.island_defaults_visibility_title, R.string.island_defaults_visibility_desc, R.drawable.rounded_visibility_24),
    BUBBLES(R.string.island_defaults_bubbles_title, R.string.island_defaults_bubbles_desc, R.drawable.rounded_bubble_24),
    BRIEF(R.string.island_settings_daily_summary, R.string.island_defaults_brief_desc, R.drawable.rounded_calendar_today_24),
}

/** The main Island tab is the single defaults index. This route owns one actual page. */
@Composable
internal fun IslandRuleDefaultsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    highlightSetting: String?,
    initialCategory: IslandDefaultsCategory? = null,
) {
    val category = initialCategory ?: islandDefaultsCategoryForHighlight(highlightSetting) ?: IslandDefaultsCategory.VISIBILITY
    val featureId = if (category == IslandDefaultsCategory.BRIEF) ISLAND_BRIEF_FEATURE_ID else ISLAND_BEHAVIOR_FEATURE_ID
    val categoryPage = com.sameerasw.essentials.ui.navigation.islandSettingsCategoryPage(featureId, highlightSetting)
    RulePage(
        category.title,
        onBack,
        displayTitleRes = categoryPage?.titleRes,
        pageLink = categoryPage?.let { com.sameerasw.essentials.domain.deeplink.DeepLinkTarget.Feature(featureId, it.key) }
            ?: rulePageLink(category.title),
    ) {
        CompositionLocalProvider(
            LocalHighlightSetting provides highlightSetting,
            LocalWhatsNewScope provides ISLAND_BEHAVIOR_FEATURE_ID,
            LocalCopyLinkPage provides rulePageLink(category.title),
        ) {
            key(category) {
                IslandBehaviorDefaults(
                    viewModel = viewModel,
                    category = category,
                    highlightSetting = highlightSetting,
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = pl.nes0x.nesland.ui.shell.LocalNeslandDockContentInset.current),
                )
            }
        }
    }
}

@Composable
internal fun IslandRuleTimingScreen(viewModel: MainViewModel, onBack: () -> Unit, highlightSetting: String?) {
    val categoryPage = islandSettingsCategoryPage(ISLAND_DURATION_FEATURE_ID, highlightSetting)
    RulePage(
        R.string.island_section_duration,
        onBack,
        displayTitleRes = categoryPage?.titleRes,
        pageLink = categoryPage?.let { com.sameerasw.essentials.domain.deeplink.DeepLinkTarget.Feature(ISLAND_DURATION_FEATURE_ID, it.key) }
            ?: rulePageLink(R.string.island_section_duration),
    ) {
        CompositionLocalProvider(
            LocalHighlightSetting provides highlightSetting,
            LocalWhatsNewScope provides ISLAND_DURATION_FEATURE_ID,
            LocalCopyLinkPage provides rulePageLink(R.string.island_section_duration),
        ) {
            IslandDurationSettingsUI(
                viewModel = viewModel,
                highlightSetting = highlightSetting,
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = pl.nes0x.nesland.ui.shell.LocalNeslandDockContentInset.current),
                contentPadding = PaddingValues(0.dp),
            )
        }
    }
}
