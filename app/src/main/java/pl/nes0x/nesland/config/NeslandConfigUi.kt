package pl.nes0x.nesland.config

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import pl.nes0x.nesland.ui.onboarding.TutorialIslandExample
import pl.nes0x.nesland.ui.onboarding.TutorialRuntimeIsland
import pl.nes0x.nesland.ui.design.NeslandSelectionSheetFrame
import pl.nes0x.nesland.ui.design.NeslandSelectionRow
import pl.nes0x.nesland.ui.design.NeslandSelectionIcon
import pl.nes0x.nesland.ui.design.NeslandSelectionConfirmFooter
import pl.nes0x.nesland.ui.design.SelectionStyle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.R
import pl.nes0x.nesland.migration.MigrationPlan
import pl.nes0x.nesland.ui.design.NeslandNavRow

@Composable
fun NeslandPresetChooser(onApplied: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var choice by remember { mutableStateOf<NeslandPreset?>(null) }
    var plan by remember { mutableStateOf<MigrationPlan?>(null) }
    var busy by remember { mutableStateOf(false) }
    RoundedCardContainer {
        NeslandPreset.entries.forEach { preset ->
            NeslandNavRow(
                title = stringResource(preset.titleRes),
                titleRes = preset.titleRes,
                description = stringResource(preset.descriptionRes),
                descriptionRes = preset.descriptionRes,
                iconRes = when (preset) {
                    NeslandPreset.MINIMAL -> R.drawable.rounded_settings_24
                    NeslandPreset.DAILY -> R.drawable.rounded_settings_heart_24
                    NeslandPreset.ACTIVE -> R.drawable.rounded_notification_settings_24
                },
                onClick = {
                    plan = NeslandConfigs.preview(context, preset)
                    choice = preset
                },
            )
        }
    }
    val preset = choice
    val reviewed = plan
    if (preset != null) {
        val example = remember(preset) { presetIslandExample(preset) }
        NeslandSelectionSheetFrame(
            title = stringResource(preset.titleRes),
            titleRes = preset.titleRes,
            onDismissRequest = { if (!busy) choice = null },
            canDismiss = !busy,
            footer = {
                NeslandSelectionConfirmFooter(
                    confirmLabel = stringResource(R.string.preset_apply),
                    confirmLabelRes = R.string.preset_apply,
                    enabled = reviewed != null && !busy,
                    cancelEnabled = !busy,
                    onCancel = { if (!busy) choice = null },
                    onConfirm = {
                        val confirmed = reviewed ?: return@NeslandSelectionConfirmFooter
                        busy = true
                        scope.launch {
                            val count = withContext(Dispatchers.IO) {
                                runCatching { NeslandConfigs.applyPreset(context, confirmed, preset) }.getOrDefault(0)
                            }
                            busy = false
                            choice = null
                            Toast.makeText(context, if (count > 0) R.string.config_import_done else R.string.config_share_failed, Toast.LENGTH_SHORT).show()
                            if (count > 0) onApplied()
                        }
                    },
                )
            },
        ) {
            item {
                Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TutorialRuntimeIsland(example)
                    TranslatableText(stringResId = R.string.preset_preview_notice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TranslatableText(stringResId = R.string.preset_includes, style = MaterialTheme.typography.titleMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PresetBullet(R.string.preset_feature_base)
                        if (preset != NeslandPreset.MINIMAL) {
                            PresetBullet(R.string.preset_feature_daily)
                            PresetBullet(R.string.preset_feature_overview)
                        }
                        if (preset == NeslandPreset.ACTIVE) PresetBullet(R.string.preset_feature_active)
                        PresetBullet(R.string.preset_feature_max_items, example.maxItems)
                        PresetBullet(if (preset == NeslandPreset.MINIMAL) R.string.preset_feature_clean_status else R.string.preset_feature_normal_status)
                    }
                    TranslatableText(stringResId = R.string.preset_confirm_notice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TranslatableText(stringResId = R.string.preset_permissions_notice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (preset == NeslandPreset.MINIMAL)
                        TranslatableText(stringResId = R.string.preset_status_bar_notice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (reviewed == null) TranslatableText(stringResId = R.string.personal_config_empty, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

/** Preview sources and limits come from the very same configuration that is applied. */
internal fun presetIslandExample(preset: NeslandPreset): TutorialIslandExample.Preset {
    val values = NeslandConfigs.presetValues(preset)
    fun enabled(key: String) = values[key] == true
    return TutorialIslandExample.Preset(
        elements = TutorialIslandExample.Elements(
            time = enabled("island_show_time_battery"),
            battery = enabled("island_show_battery"),
            media = enabled("island_show_media"),
            overview = enabled("island_brief_enabled"),
        ),
        notifications = enabled("island_show_notifications"),
        network = enabled("island_show_network"),
        maxItems = values.getValue("island_max_items") as Int,
        navigation = enabled("island_show_navigation"),
        calendar = enabled("island_show_calendar"),
        alarm = enabled("island_show_alarm"),
        signal = enabled("island_show_signal"),
        sound = enabled("island_show_sound_mode"),
    )
}

@Composable
private fun PresetBullet(@StringRes textRes: Int, vararg formatArgs: Any) {
    Row(Modifier.fillMaxWidth().translationEditTarget(textRes), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Text("\u2022", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(textRes, *formatArgs), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun PresetCatalogDialog(onDismiss: () -> Unit, onApplied: () -> Unit) {
    NeslandSelectionSheetFrame(
        title = stringResource(R.string.preset_catalog_title),
        titleRes = R.string.preset_catalog_title,
        onDismissRequest = onDismiss,
    ) {
        item { NeslandPresetChooser(onApplied) }
    }
}

@Composable
fun PersonalConfigDialog(export: Boolean, importPlan: MigrationPlan? = null, onDismiss: () -> Unit, onApplied: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val plan = remember(export, importPlan) { if (export) NeslandConfigs.snapshot(context) else importPlan }
    var selected by remember { mutableStateOf(plan?.defaultSectionIds.orEmpty()) }
    var name by remember { mutableStateOf("") }
    var pendingText by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val text = pendingText
        pendingText = null
        if (uri != null && text != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null }.getOrDefault(false)
            }
            Toast.makeText(context, if (ok) R.string.config_share_saved else R.string.config_share_failed, Toast.LENGTH_SHORT).show()
            if (ok) onDismiss()
        }
    }
    val reviewed = plan
    if (reviewed != null || export) {
        NeslandSelectionSheetFrame(
            title = stringResource(if (export) R.string.backup_selected_title else R.string.backup_load_title),
            titleRes = if (export) R.string.backup_selected_title else R.string.backup_load_title,
            onDismissRequest = { if (!busy) onDismiss() },
            fullHeight = true,
            canDismiss = !busy,
            footer = {
                NeslandSelectionConfirmFooter(
                    confirmLabel = stringResource(if (export) R.string.personal_config_save else R.string.preset_apply),
                    confirmLabelRes = if (export) R.string.personal_config_save else R.string.preset_apply,
                    enabled = !busy && selected.isNotEmpty() && (!export || name.isNotBlank()),
                    onCancel = onDismiss,
                    cancelEnabled = !busy,
                    onConfirm = {
                        val confirmed = reviewed ?: return@NeslandSelectionConfirmFooter
                        if (export) {
                            pendingText = NeslandConfigs.export(confirmed, name, selected)
                            if (pendingText == null) Toast.makeText(context, R.string.config_share_failed, Toast.LENGTH_SHORT).show()
                            else {
                                val file = name.trim().replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").take(60).ifBlank { "nesland" }
                                saveLauncher.launch("${file}.nesland.json")
                            }
                        } else {
                            busy = true
                            val confirmedSelection = selected
                            scope.launch {
                                val count = withContext(Dispatchers.IO) {
                                    runCatching { NeslandConfigs.apply(context, confirmed, confirmedSelection) }.getOrDefault(0)
                                }
                                busy = false
                                Toast.makeText(context, if (count > 0) R.string.config_import_done else R.string.config_share_failed, Toast.LENGTH_SHORT).show()
                                if (count > 0) { onApplied(); onDismiss() }
                            }
                        }
                    },
                )
            },
        ) {
            item {
                TranslatableText(stringResId = if (export) R.string.personal_config_export_notice else R.string.personal_config_import_notice)
                if (export) OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    singleLine = true,
                    label = { TranslatableText(stringResId = R.string.personal_config_name) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                )
            }
            if (reviewed == null) item { TranslatableText(stringResId = R.string.personal_config_empty) }
            else reviewed.sections.groupBy { it.featureId }.forEach { (feature, sections) ->
                item(key = "section:$feature") {
                    TranslatableText(stringResId = when (feature) {
                        "Island" -> R.string.personal_config_group_island
                        "Duo" -> R.string.personal_config_group_duo
                        else -> R.string.personal_config_group_status
                    }, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))
                }
                items(sections.size, key = { sections[it].id }) { index ->
                    val section = sections[index]
                    NeslandSelectionRow(
                        title = stringResource(R.string.personal_config_section_count, stringResource(section.titleRes), section.count),
                        titleRes = section.titleRes,
                        selected = section.id in selected,
                        style = SelectionStyle.MULTIPLE,
                        leading = { NeslandSelectionIcon(configSectionIcon(section.titleRes)) },
                        enabled = !busy,
                        onClick = { selected = if (section.id in selected) selected - section.id else selected + section.id },
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
            }
        }
    }
}

private fun configSectionIcon(titleRes: Int): Int = when (titleRes) {
    R.string.config_share_section_placement -> R.drawable.rounded_padding_24
    R.string.config_share_section_visuals -> R.drawable.rounded_palette_24
    R.string.config_share_section_plugins -> R.drawable.rounded_widgets_24
    R.string.config_share_section_interactions -> R.drawable.rounded_touch_app_24
    R.string.config_share_section_timing -> R.drawable.rounded_timer_24
    R.string.config_share_section_device -> R.drawable.rounded_devices_24
    R.string.config_share_section_icons -> R.drawable.rounded_grid_view_24
    R.string.config_share_section_smart -> R.drawable.rounded_settings_24
    R.string.config_share_section_clock_battery -> R.drawable.rounded_schedule_24
    R.string.config_share_section_hiding -> R.drawable.rounded_visibility_off_24
    else -> R.drawable.rounded_settings_24
}
