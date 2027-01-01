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
import pl.nes0x.nesland.R

/** One metadata contract for a category row, searchable controls and existing copied links. */
internal interface NeslandSettingsCategory {
    val key: String
    val titleRes: Int
    val descriptionRes: Int
    val iconRes: Int
    val settings: List<SearchSetting>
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
 * Shared index for longer settings destinations. Keep any persistent preview or master
 * controls outside this index. Only the selected category is composed; each panel uses
 * the ordinary drag-to-dismiss sheet. Manual reopening never replays an old search pulse.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T : NeslandSettingsCategory> NeslandSettingsCategoryPanels(
    categories: List<T>,
    featureId: String,
    highlightSetting: String?,
    content: @Composable (T, String?) -> Unit,
) {
    var selectedKey by rememberSaveable(featureId, highlightSetting) {
        mutableStateOf(categories.categoryForSetting(highlightSetting)?.key)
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
                    sheetHighlight = null
                    selectedKey = category.key
                },
                trailingContent = { Icon(painterResource(R.drawable.rounded_chevron_right_24), null) },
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
