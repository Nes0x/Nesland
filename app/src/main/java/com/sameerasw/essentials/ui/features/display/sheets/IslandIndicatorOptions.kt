package com.sameerasw.essentials.ui.features.display.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.island.plugins.flashlight.PrivilegedTorchReader
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.model.FinalWindow
import com.sameerasw.essentials.domain.model.NfcTap
import com.sameerasw.essentials.domain.model.FlashlightTap
import com.sameerasw.essentials.domain.model.ScoreField
import com.sameerasw.essentials.domain.model.SportsOptions
import com.sameerasw.essentials.domain.model.SportsTap
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.core.cards.ConfigPickerItem
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheet
import com.sameerasw.essentials.ui.modifiers.LocalHighlightSetting
import com.sameerasw.essentials.ui.modifiers.highlight
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandChoiceSheet
import pl.nes0x.nesland.ui.design.NeslandDialog
import pl.nes0x.nesland.ui.design.NeslandDialogPrimaryButton
import pl.nes0x.nesland.ui.design.SelectionStyle
import pl.nes0x.nesland.ui.design.resourceSelectionOption

@Composable
internal fun NfcOptions(settings: SettingsRepository, dismiss: () -> Unit) {
    NeslandChoiceSheet(
        title = stringResource(R.string.nfc_tap),
        titleRes = R.string.nfc_tap,
        options = listOf(
            resourceSelectionOption(NfcTap.SETTINGS, NfcTap.SETTINGS.label, iconRes = R.drawable.rounded_settings_24),
            resourceSelectionOption(NfcTap.DISABLE, NfcTap.DISABLE.label, R.string.nfc_access_help,
                iconRes = R.drawable.rounded_power_settings_new_24),
        ),
        selected = setOf(settings.nfcTap()),
        style = SelectionStyle.SINGLE,
        onDismissRequest = dismiss,
        onChoose = {
            settings.setNfcTap(it)
            dismiss()
        },
    )
}

@Composable
internal fun FlashlightOptions(settings: SettingsRepository, canControl: Boolean, dismiss: () -> Unit) {
    val context = LocalContext.current
    val canPrivileged = PrivilegedTorchReader.hasAccess(context)
    var confirming by rememberSaveable { mutableStateOf(false) }
    if (confirming) {
        NeslandDialog(
            onDismissRequest = { confirming = false },
            title = { TranslatableText(R.string.island_flashlight_privileged_off_warning_title) },
            text = { TranslatableText(R.string.island_flashlight_privileged_off_warning) },
            confirmButton = {
                NeslandDialogPrimaryButton(onClick = {
                    if (PrivilegedTorchReader.hasAccess(context)) settings.setFlashlightTap(FlashlightTap.PRIVILEGED_TURN_OFF)
                    dismiss()
                }) { TranslatableText(R.string.island_flashlight_privileged_off_confirm) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { TranslatableText(R.string.action_cancel) }
            },
        )
    } else {
        NeslandChoiceSheet(
            title = stringResource(R.string.island_flashlight_tap),
            titleRes = R.string.island_flashlight_tap,
            options = listOf(
                resourceSelectionOption(FlashlightTap.EXPAND, FlashlightTap.EXPAND.label,
                    iconRes = R.drawable.rounded_touch_app_24),
                resourceSelectionOption(FlashlightTap.TURN_OFF, FlashlightTap.TURN_OFF.label,
                    if (canControl) null else R.string.island_flashlight_tap_unavailable,
                    iconRes = R.drawable.rounded_power_settings_new_24, enabled = canControl),
                resourceSelectionOption(FlashlightTap.PRIVILEGED_TURN_OFF, FlashlightTap.PRIVILEGED_TURN_OFF.label,
                    if (canPrivileged) R.string.island_flashlight_privileged_off_help else R.string.island_flashlight_privileged_off_access,
                    iconRes = R.drawable.rounded_power_settings_new_24, enabled = canPrivileged),
                resourceSelectionOption(FlashlightTap.QUICK_SETTINGS, FlashlightTap.QUICK_SETTINGS.label,
                    iconRes = R.drawable.rounded_settings_24),
            ),
            selected = setOf(settings.flashlightTap()),
            style = SelectionStyle.SINGLE,
            onDismissRequest = dismiss,
            onChoose = {
                if (it == FlashlightTap.PRIVILEGED_TURN_OFF) {
                    if (PrivilegedTorchReader.hasAccess(context)) confirming = true
                } else {
                    if (it != FlashlightTap.TURN_OFF || canControl) settings.setFlashlightTap(it)
                    dismiss()
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SportsOptionsSheet(settings: SettingsRepository, dismiss: () -> Unit) {
    val options by produceState(remember(settings) { settings.sportsOptions() }, settings) {
        settings.observeKeyChanges().collect { key ->
            if (key == null || key in SportsOptions.keys) value = settings.sportsOptions()
        }
    }
    EssentialsBottomSheet(onDismissRequest = dismiss, scrollState = rememberScrollState()) {
        Column(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TranslatableText(stringResId = R.string.island_show_google_sports_title, style = MaterialTheme.typography.titleLarge)
            pl.nes0x.nesland.learning.LearnedSourcesEntry(pl.nes0x.nesland.learning.LearnedSource.SPORTS)
            RoundedCardContainer {
                TeamFilter(options.filter, settings::setSportsFilter)
                SportsChoice(SportsTap.KEY, R.string.sports_tap, R.drawable.rounded_touch_app_24,
                    options.tap, SportsTap.entries, SportsTap::label, settings::setSportsTap, R.string.sports_tap_help)
            }
            TranslatableText(stringResId = R.string.sports_information, style = MaterialTheme.typography.titleMedium)
            RoundedCardContainer {
                ScoreField.entries.forEach { field ->
                    val checked = field in options.fields
                    val last = checked && options.fields.size == 1
                    IconToggleItem(
                        iconRes = field.icon,
                        title = stringResource(field.label),
                        titleRes = field.label,
                        isChecked = checked,
                        enabled = !last,
                        description = if (last) stringResource(R.string.sports_keep_one) else null,
                        descriptionRes = R.string.sports_keep_one.takeIf { last },
                        onCheckedChange = { settings.setSportsField(field, it) },
                        modifier = Modifier.highlight(field.key),
                    )
                }
            }
            RoundedCardContainer {
                IconToggleItem(
                    iconRes = R.drawable.rounded_flag_24,
                    title = stringResource(R.string.sports_finished),
                    titleRes = R.string.sports_finished,
                    helpText = stringResource(R.string.sports_finished_help),
                    helpTextRes = R.string.sports_finished_help,
                    isChecked = options.showFinished,
                    onCheckedChange = settings::setSportsFinished,
                    modifier = Modifier.highlight(SportsOptions.FINISHED),
                )
                if (options.showFinished || LocalHighlightSetting.current == FinalWindow.KEY) {
                    SportsChoice(FinalWindow.KEY, R.string.sports_duration, R.drawable.rounded_timer_24,
                        options.window, FinalWindow.entries, FinalWindow::label, settings::setSportsWindow,
                        enabled = options.showFinished)
                }
            }
        }
    }
}

@Composable
private fun <T : Any> SportsChoice(
    key: String, title: Int, icon: Int, selected: T, entries: List<T>, label: (T) -> Int,
    choose: (T) -> Unit, help: Int? = null, enabled: Boolean = true,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    ConfigPickerItem(
        title = stringResource(title),
        titleRes = title,
        selectedValue = stringResource(label(selected)),
        iconRes = icon,
        description = help?.let { stringResource(it) },
        descriptionRes = help,
        isEnabled = enabled,
        onOpenPicker = { open = true },
        modifier = Modifier.highlight(key),
    ) {}
    if (open && enabled) NeslandChoiceSheet(
        title = stringResource(title),
        titleRes = title,
        options = entries.map { resourceSelectionOption(it, label(it)) },
        selected = setOf(selected),
        style = SelectionStyle.SINGLE,
        onDismissRequest = { open = false },
        onChoose = {
            choose(it)
            open = false
        },
    )
}

@Composable
private fun TeamFilter(filter: String, save: (String) -> Unit) {
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    ConfigPickerItem(
        title = stringResource(R.string.sports_filter),
        titleRes = R.string.sports_filter,
        selectedValue = filter.ifBlank { stringResource(R.string.sports_all) },
        iconRes = R.drawable.rounded_filter_alt_24,
        onOpenPicker = { draft = filter },
        modifier = Modifier.highlight(SportsOptions.FILTER),
    ) {}
    val text = draft ?: return
    NeslandDialog(
        onDismissRequest = { draft = null },
        title = { TranslatableText(stringResId = R.string.sports_filter) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (SportsOptions.validFilter(it)) draft = it },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                singleLine = true,
                label = { TranslatableText(stringResId = R.string.sports_team_names) },
                supportingText = { TranslatableText(stringResId = R.string.sports_filter_help) },
            )
        },
        confirmButton = {
            NeslandDialogPrimaryButton(onClick = {
                save(text.split(',').map(String::trim).filter(String::isNotEmpty).distinct().joinToString(","))
                draft = null
            }) { TranslatableText(stringResId = R.string.action_save) }
        },
        dismissButton = {
            TextButton(onClick = { draft = null }) { TranslatableText(stringResId = R.string.action_cancel) }
        },
    )
}
