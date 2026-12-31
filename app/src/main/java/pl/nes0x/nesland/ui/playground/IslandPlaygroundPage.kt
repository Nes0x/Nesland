package pl.nes0x.nesland.ui.playground

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import com.sameerasw.essentials.domain.registry.normalizeSettingSearch
import com.sameerasw.essentials.island.model.IslandIconColorMode
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.components.sliders.ConfigSliderItem
import com.sameerasw.essentials.ui.core.cards.ConfigPickerItem
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.pickers.ColorSwatchPicker
import com.sameerasw.essentials.ui.core.pickers.ISLAND_ICON_PASTEL_COLORS
import kotlinx.coroutines.flow.conflate
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.automation.app.AppAutomationSetting
import pl.nes0x.nesland.integration.automation.app.AppAutomationValue
import pl.nes0x.nesland.ui.design.*
import pl.nes0x.nesland.ui.onboarding.TutorialIslandExample
import pl.nes0x.nesland.ui.onboarding.TutorialRuntimeIsland
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
internal fun IslandPlaygroundPage() {
    val context = LocalContext.current
    var session by remember { mutableStateOf<SettingsRepository?>(null) }
    var samples by remember { mutableStateOf(setOf("time", "battery", "media", "notifications")) }
    var visible by remember { mutableStateOf(true) }
    val draft = session

    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (draft == null) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.playground_description), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = {
                    samples = setOf("time", "battery", "media", "notifications")
                    visible = true
                    session = PlaygroundSettings.newSession(context)
                }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.playground_start)) }
            }
        } else {
            // The session, preview root, and all sample actions are owned by this page.
            // No saveable state or global preference is changed until the user expressly applies.
            val revision by produceState(0, draft) {
                draft.observeKeyChanges().conflate().collect { value++ }
            }
            val changed = remember(draft, revision) { draft.previewChangedKeys(PlaygroundSettings.transferableKeys) }
            var applyConfirmation by remember(draft) { mutableStateOf(false) }
            var conflict by remember(draft) { mutableStateOf(false) }
            var query by remember { mutableStateOf("") }
            var showSamples by remember { mutableStateOf(false) }
            var selectedGroup by remember { mutableStateOf<Int?>(null) }

            if (showSamples) {
                val choices = islandSourceLabels.map { (id, label) ->
                    resourceSelectionOption(id, label.title, iconRes = label.icon)
                }
                NeslandChoiceSheet(
                    title = stringResource(R.string.playground_samples),
                    options = choices,
                    selected = samples,
                    style = SelectionStyle.MULTIPLE,
                    onDismissRequest = { showSamples = false },
                    onChoose = { id -> samples = if (id in samples) samples - id else samples + id },
                    titleRes = R.string.playground_samples,
                )
            }

            if (applyConfirmation) {
                val names = PlaygroundSettings.entries
                    .filter { entry -> changed.any { it.substringBefore('@') in entry.preferenceKeys } }
                    .map { stringResource(it.titleRes) }
                    .plus(listOfNotNull(stringResource(R.string.island_icon_color_custom)
                        .takeIf { SettingsRepository.KEY_ISLAND_ICON_COLOR_CUSTOM in changed }))
                    .distinct()
                NeslandDialog(
                    onDismissRequest = { applyConfirmation = false },
                    title = { Text(stringResource(R.string.playground_apply)) },
                    text = {
                        Text(stringResource(R.string.playground_apply_explanation))
                        names.forEach { name -> Text("• $name", modifier = Modifier.padding(top = 4.dp)) }
                    },
                    confirmButton = {
                        NeslandDialogPrimaryButton(onClick = {
                            applyConfirmation = false
                            if (draft.applyPreview(PlaygroundSettings.transferableKeys)) {
                                // Rebase on newly applied settings, retaining only synthetic scenario selection.
                                session = PlaygroundSettings.newSession(context)
                            } else conflict = true
                        }) { Text(stringResource(R.string.playground_apply)) }
                    },
                    dismissButton = { TextButton(onClick = { applyConfirmation = false }) { Text(stringResource(R.string.playground_cancel)) } },
                )
            }
            if (conflict) {
                NeslandDialog(
                    onDismissRequest = { conflict = false },
                    title = { Text(stringResource(R.string.playground_conflict_title)) },
                    text = { Text(stringResource(R.string.playground_conflict_body)) },
                    confirmButton = { NeslandDialogPrimaryButton(onClick = {
                        conflict = false
                        session = PlaygroundSettings.newSession(context)
                    }) { Text(stringResource(R.string.playground_reset)) } },
                    dismissButton = { TextButton(onClick = { conflict = false }) { Text(stringResource(R.string.playground_cancel)) } },
                )
            }

            val active = if (visible) samples else emptySet()
            val example = TutorialIslandExample.Preset(
                elements = TutorialIslandExample.Elements(
                    time = "time" in active, battery = "battery" in active, media = "media" in active, overview = "brief" in active,
                ),
                notifications = "notifications" in active,
                network = "network" in active,
                maxItems = draft.getIslandMaxItems(),
                navigation = "navigation" in active,
                calendar = "calendar" in active,
                alarm = "alarm" in active,
                sound = "sound_mode" in active,
                extraSamples = active,
                playground = true,
            )
            val maxPreview = (maxHeight * 0.42f).coerceIn(112.dp, 260.dp)
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TutorialRuntimeIsland(example, previewSettings = draft, previewRevision = revision, playgroundMaxHeight = maxPreview)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(onClick = { showSamples = true }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.playground_samples))
                    }
                    FilledTonalButton(onClick = { visible = !visible }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(if (visible) R.string.playground_hide_sample else R.string.playground_show_sample))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { session = null }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.playground_stop)) }
                    TextButton(onClick = { session = PlaygroundSettings.newSession(context) }, modifier = Modifier.weight(1f),
                        enabled = changed.isNotEmpty()) { Text(stringResource(R.string.playground_reset)) }
                    Button(onClick = { applyConfirmation = true }, enabled = changed.isNotEmpty(), modifier = Modifier.weight(1.3f)) {
                        Text(stringResource(R.string.playground_apply))
                    }
                }
                NeslandSelectionSearch(query, { query = it }, stringResource(R.string.label_search), Modifier.fillMaxWidth(), placeholderRes = R.string.label_search)
                val normalized = normalizeSettingSearch(query)
                val groups = PlaygroundSettings.entries.groupBy { it.groupRes }
                val all = PlaygroundSettings.entries.filter { entry ->
                    (selectedGroup == null || query.isNotBlank() || entry.groupRes == selectedGroup) &&
                        (normalized.isEmpty() || normalizeSettingSearch(context.getString(entry.titleRes) + " " + context.getString(entry.groupRes)).contains(normalized))
                }
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    contentPadding = PaddingValues(bottom = NeslandTokens.DockContentInset),
                ) {
                    if (selectedGroup == null && query.isBlank()) {
                        item {
                            Text(stringResource(R.string.playground_settings), style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(vertical = 8.dp))
                        }
                        items(groups.keys.toList(), key = { it }) { group ->
                            NeslandSelectionRow(title = stringResource(group), selected = false, style = SelectionStyle.ACTION,
                                onClick = { selectedGroup = group }, titleRes = group)
                        }
                    } else {
                        if (selectedGroup != null && query.isBlank()) item {
                            TextButton(onClick = { selectedGroup = null }) { Text(stringResource(R.string.playground_all_groups)) }
                        }
                        items(all, key = { it.id }) { entry ->
                            PlaygroundSettingRow(entry, draft, revision)
                        }
                        if (all.any { it.id == SettingsRepository.KEY_ISLAND_ICON_COLOR_MODE } &&
                            draft.getIslandIconColorSelection() == IslandIconColorMode.Custom.wire) item("icon_color") {
                            ColorSwatchPicker(
                                selectedColorHex = draft.getString(SettingsRepository.KEY_ISLAND_ICON_COLOR_CUSTOM, "#FFFFFF") ?: "#FFFFFF",
                                onColorSelected = { value ->
                                    if (value.matches(Regex("#[0-9A-Fa-f]{6}"))) draft.putString(SettingsRepository.KEY_ISLAND_ICON_COLOR_CUSTOM, value)
                                },
                                colors = ISLAND_ICON_PASTEL_COLORS,
                            )
                        }
                        if (all.isEmpty()) item { Text(stringResource(R.string.tasker_picker_no_results)) }
                    }
                    item {
                        Text(stringResource(R.string.playground_limitations),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaygroundSettingRow(entry: AppAutomationSetting, draft: SettingsRepository, revision: Int) {
    val value = remember(draft, revision, entry) { PlaygroundSettings.read(entry, draft) }
    val title = stringResource(entry.titleRes)
    val update: (String) -> Unit = { PlaygroundSettings.write(entry, draft, it) }
    val type = entry.type
    when (type) {
        AppAutomationValue.Bool -> RoundedCardContainer {
            IconToggleItem(iconRes = R.drawable.rounded_settings_24, title = title, titleRes = entry.titleRes,
                isChecked = value.toBoolean(), onCheckedChange = { update(it.toString()) })
        }
        is AppAutomationValue.Choice -> {
            var show by remember { mutableStateOf(false) }
            val options = type.options.map { choice -> SelectionOption(choice.wire,
                choice.labelRes?.let { stringResource(it) } ?: choice.wire, titleRes = choice.labelRes) }
            RoundedCardContainer {
                ConfigPickerItem(title = title, titleRes = entry.titleRes,
                    selectedValue = options.firstOrNull { it.value == value }?.title ?: value,
                    onOpenPicker = { show = true }) {}
            }
            if (show) NeslandChoiceSheet(title, options, setOf(value), SelectionStyle.SINGLE,
                onDismissRequest = { show = false }, onChoose = { update(it); show = false }, titleRes = entry.titleRes)
        }
        is AppAutomationValue.IntRange -> ConfigSliderItem(titleRes = entry.titleRes, value = value.toFloat(),
            valueRange = type.min.toFloat()..type.max.toFloat(), increment = 1f,
            onValueChange = { update(it.roundToInt().coerceIn(type.min, type.max).toString()) })
        is AppAutomationValue.LongRange -> ConfigSliderItem(titleRes = entry.titleRes, value = value.toFloat(),
            valueRange = type.min.toFloat()..type.max.toFloat(), increment = 500f, valueFormatter = { "${it.roundToLong()} ms" },
            onValueChange = { update(it.roundToLong().coerceIn(type.min, type.max).toString()) })
        is AppAutomationValue.FloatRange -> {
            val low = if (type.zeroIsAuto) 0f else type.min
            ConfigSliderItem(titleRes = entry.titleRes, value = value.toFloat(),
                valueRange = low..type.max, increment = if (type.max - type.min > 30f) 1f else .05f,
                onValueChange = { v ->
                    val normalized = if (type.zeroIsAuto && v < type.min / 2f) 0f else v.coerceIn(type.min, type.max)
                    update(normalized.toString())
                })
        }
        is AppAutomationValue.Text -> Unit
    }
}
