/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 */
package com.sameerasw.essentials.ui.core.pickers

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import pl.nes0x.taskerislandintegration.design.LanguageIcon
import pl.nes0x.taskerislandintegration.design.rememberLanguageChoices
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.core.cards.ConfigPickerItem
import com.sameerasw.essentials.utils.LanguageUtils
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandChoiceSheet
import pl.nes0x.nesland.ui.design.NeslandSelectionIcon
import pl.nes0x.nesland.ui.design.SelectionOption
import pl.nes0x.nesland.ui.design.SelectionStyle

@Composable
fun LanguagePicker(
    selectedLanguageCode: String,
    onLanguageSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    pastelIcon: Boolean = false,
) {
    var showLanguages by remember { mutableStateOf(false) }
    val selectedLanguage = LanguageUtils.getLanguage(selectedLanguageCode)
    val title = stringResource(R.string.label_app_language)
    val notice = stringResource(pl.nes0x.islandkit.cards.core.R.string.language_community_translation_notice)

    ConfigPickerItem(
        title = title,
        selectedValue = selectedLanguage.nativeName,
        description = notice.takeIf { selectedLanguage.isCommunityTranslation },
        iconRes = R.drawable.rounded_globe_24,
        pastelIcon = pastelIcon,
        onOpenPicker = { showLanguages = true },
        modifier = modifier.fillMaxWidth(),
    ) {}

    if (showLanguages) {
        val choices = rememberLanguageChoices()
        val options = remember(choices) {
            choices.map { SelectionOption(it.language, it.language.nativeName, it.description, searchKeywords = it.keywords) }
        }
        NeslandChoiceSheet(
            title = title,
            titleRes = R.string.label_app_language,
            options = options,
            selected = setOf(selectedLanguage),
            style = SelectionStyle.SINGLE,
            onDismissRequest = { showLanguages = false },
            onChoose = { language ->
                showLanguages = false
                onLanguageSelected(language.code)
            },
            searchable = true,
            header = {
                Text(notice, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            leadingContent = { language -> LanguageIcon(language) { NeslandSelectionIcon(R.drawable.rounded_globe_24) } },
        )
    }
}
