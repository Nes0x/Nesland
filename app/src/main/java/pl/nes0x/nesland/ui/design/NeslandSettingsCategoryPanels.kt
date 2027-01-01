package pl.nes0x.nesland.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.domain.model.SearchSetting
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheet
import com.sameerasw.essentials.ui.modifiers.LocalHighlightSetting
import com.sameerasw.essentials.ui.modifiers.LocalWhatsNewScope
import com.sameerasw.essentials.ui.modifiers.linkKey
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.ui.navigation.AppRoute
import com.sameerasw.essentials.ui.navigation.Destinations
import com.sameerasw.essentials.ui.navigation.LocalPaneNavigation
import pl.nes0x.nesland.R

internal enum class SettingsCategoryPresentation(
    val indicatorIconRes: Int,
    val indicatorDescriptionRes: Int,
) {
    Sheet(R.drawable.rounded_keyboard_arrow_up_24, R.string.settings_category_open_sheet),
    Page(R.drawable.rounded_chevron_right_24, R.string.settings_category_open_page),
}

/** One metadata contract for a category row, searchable controls and existing copied links. */
internal interface NeslandSettingsCategory {
    val key: String
    val titleRes: Int
    val descriptionRes: Int
    val iconRes: Int
    val settings: List<SearchSetting>
    val presentation: SettingsCategoryPresentation get() = SettingsCategoryPresentation.Sheet
    val legacyKeys: Set<String> get() = emptySet()
    val legacyPrefixes: List<String> get() = emptyList()

    fun owns(setting: String): Boolean =
        setting == key || settings.any { it.targetSettingHighlightKey == setting } ||
            setting in legacyKeys || legacyPrefixes.any { setting.startsWith(it) }
}

internal fun <T : NeslandSettingsCategory> List<T>.categoryForSetting(setting: String?): T? =
    setting?.let { key -> firstOrNull { it.owns(key) } }

internal fun List<NeslandSettingsCategory>.categorySearchSettings(): List<SearchSetting> =
    flatMap { category ->
        listOf(SearchSetting(category.titleRes, category.descriptionRes, category.key)) + category.settings
    }

/**
 * Master controls belong to the category index, not its hosted child pages.
 * A deep link into a disabled child remains read-only and links back to the index.
 */
@Composable
internal fun NeslandSettingsCategoryGate(
    categories: List<NeslandSettingsCategory>,
    featureId: String,
    highlightSetting: String?,
    canConfigure: Boolean,
    blockedReason: String? = null,
    master: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val isChildPage = categories.categoryForSetting(highlightSetting)?.presentation == SettingsCategoryPresentation.Page
    if (!isChildPage) master()
    if (canConfigure) {
        content()
    } else if (isChildPage) {
        val context = LocalContext.current
        val navigation = LocalPaneNavigation.current
        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_settings_24,
                title = stringResource(R.string.settings_category_open_parent),
                titleRes = R.string.settings_category_open_parent,
                description = blockedReason ?: stringResource(R.string.settings_category_enable_in_parent),
                descriptionRes = R.string.settings_category_enable_in_parent.takeIf { blockedReason == null },
                showToggle = false,
                onClick = {
                    val navigate = navigation?.navigate
                    if (navigation != null && navigate != null) {
                        navigation.pop()
                        navigate(AppRoute.FeatureSettings(featureId))
                    } else {
                        Destinations.openFeature(context, featureId)
                    }
                },
                trailingContent = { Icon(painterResource(R.drawable.rounded_chevron_right_24), null) },
            )
        }
    }
}

/**
 * Shared index for longer settings destinations. Keep any persistent preview or master
 * controls outside this index. Only the selected category is composed; each panel uses
 * the ordinary drag-to-dismiss sheet or an actual hosted detail page. Manual reopening
 * never replays an old search pulse.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T : NeslandSettingsCategory> NeslandSettingsCategoryPanels(
    categories: List<T>,
    featureId: String,
    highlightSetting: String?,
    content: @Composable (T, String?) -> Unit,
) {
    val target = categories.categoryForSetting(highlightSetting)
    if (target?.presentation == SettingsCategoryPresentation.Page) {
        CompositionLocalProvider(
            LocalHighlightSetting provides highlightSetting,
            LocalWhatsNewScope provides featureId,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                content(target, highlightSetting)
            }
        }
        return
    }

    val context = LocalContext.current
    val navigation = LocalPaneNavigation.current
    var selectedKey by rememberSaveable(featureId, highlightSetting) {
        mutableStateOf(target?.key)
    }
    var sheetHighlight by rememberSaveable(featureId, highlightSetting) { mutableStateOf(highlightSetting) }

    RoundedCardContainer {
        categories.forEach { category ->
            val rowModifier = category.settings.fold(
                Modifier.linkKey(category.key, featureId).whatsNewSetting(category.key, featureId),
            ) { row, setting -> row.whatsNewSetting(setting.targetSettingHighlightKey, featureId) }
            IconToggleItem(
                iconRes = category.iconRes,
                title = stringResource(category.titleRes),
                titleRes = category.titleRes,
                description = stringResource(category.descriptionRes),
                descriptionRes = category.descriptionRes,
                showToggle = false,
                onClick = {
                    if (category.presentation == SettingsCategoryPresentation.Page) {
                        val route = AppRoute.FeatureSettings(featureId, category.key)
                        val navigate = navigation?.navigate
                        if (navigate != null) navigate(route)
                        else Destinations.openFeature(context, featureId, category.key)
                    } else {
                        sheetHighlight = null
                        selectedKey = category.key
                    }
                },
                trailingContent = {
                    Icon(
                        painterResource(category.presentation.indicatorIconRes),
                        contentDescription = stringResource(category.presentation.indicatorDescriptionRes),
                    )
                },
                modifier = rowModifier,
            )
        }
    }

    val category = categories.firstOrNull { it.key == selectedKey }
    if (category != null) {
        CompositionLocalProvider(
            LocalHighlightSetting provides sheetHighlight,
            LocalWhatsNewScope provides featureId,
        ) {
            EssentialsBottomSheet(
                onDismissRequest = {
                    selectedKey = null
                    sheetHighlight = null
                },
                scrollState = rememberScrollState(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    TranslatableText(
                        stringResId = category.titleRes,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                    content(category, sheetHighlight)
                }
            }
        }
    }
}
