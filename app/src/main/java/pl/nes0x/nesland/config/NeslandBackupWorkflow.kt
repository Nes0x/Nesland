package pl.nes0x.nesland.config

import com.sameerasw.essentials.translation.TranslatableText

import pl.nes0x.nesland.ui.design.resourceSelectionOption

import androidx.compose.material3.CircularProgressIndicator
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.configshare.ConfigParseResult
import com.sameerasw.essentials.domain.configshare.ConfigShareManager
import com.sameerasw.essentials.domain.configshare.ConfigShareRegistry
import com.sameerasw.essentials.domain.configshare.ParsedConfig
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.sheets.ConfigImportSheet
import com.sameerasw.essentials.ui.core.sheets.ImportConfigConfirmationSheet
import com.sameerasw.essentials.ui.features.system.ImportBackupPickerSheet
import com.sameerasw.essentials.utils.AutoBackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.R
import pl.nes0x.nesland.migration.MigrationPlan
import pl.nes0x.nesland.ui.design.NeslandDialog
import pl.nes0x.nesland.ui.design.NeslandChoiceSheet
import pl.nes0x.nesland.ui.design.SelectionOption
import pl.nes0x.nesland.ui.design.SelectionStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class BackupAction { SAVE, LOAD }
private enum class BackupStep { CHOOSE, WAIT_FILE, LOCAL_BACKUPS, SELECTIVE, FULL, FEATURE, TASKER }
private enum class BackupChoice { FULL, SELECTIVE, NESLAND, ESSENTIALS, TASKER }

/** Single entry per intent, preserving each format's existing restoration semantics. */
@Composable
fun NeslandBackupWorkflow(action: BackupAction, onDismiss: () -> Unit, onApplied: () -> Unit, onEssentialsMigration: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember(action) { mutableStateOf(BackupStep.CHOOSE) }
    var busy by remember { mutableStateOf(false) }
    var fullText by remember { mutableStateOf<String?>(null) }
    var selectivePlan by remember { mutableStateOf<MigrationPlan?>(null) }
    var featureConfig by remember { mutableStateOf<ParsedConfig?>(null) }
    val mimeTypes = arrayOf("application/json", "text/plain", "application/octet-stream")

    fun notify(res: Int) = Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
    fun accept(uri: Uri) {
        step = BackupStep.WAIT_FILE
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                val text = NeslandBackupFiles.read(context, uri) ?: return@withContext null
                runCatching {
                    when (NeslandBackupFiles.kind(text)) {
                        BackupFileKind.FULL -> BackupRead.Full(text)
                        BackupFileKind.SELECTIVE -> NeslandConfigs.parse(context, text)?.let { BackupRead.Selective(it) }
                        BackupFileKind.FEATURE -> (ConfigShareManager.parse(context, text) as? ConfigParseResult.Success)?.config?.let { BackupRead.Feature(it) }
                        BackupFileKind.ESSENTIALS_FEATURE -> BackupRead.Essentials
                        null -> null
                    }
                }.getOrNull()
            }
            busy = false
            when (result) {
                is BackupRead.Full -> { fullText = result.text; step = BackupStep.FULL }
                is BackupRead.Selective -> { selectivePlan = result.plan; step = BackupStep.SELECTIVE }
                is BackupRead.Feature -> { featureConfig = result.config; step = BackupStep.FEATURE }
                BackupRead.Essentials -> { notify(R.string.backup_choose_essentials_notice); step = BackupStep.CHOOSE }
                null -> { notify(R.string.personal_config_invalid); step = BackupStep.CHOOSE }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) step = BackupStep.CHOOSE else accept(uri)
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) step = BackupStep.CHOOSE
        else scope.launch {
            busy = true
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = SettingsRepository(context).getAllConfigsAsJsonString()
                    if (NeslandBackupFiles.kind(json) != BackupFileKind.FULL) false
                    else context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)); it.flush(); true } ?: false
                }.getOrDefault(false)
            }
            busy = false
            notify(if (ok) R.string.settings_config_exported else R.string.settings_config_export_failed)
            if (ok) onDismiss() else step = BackupStep.CHOOSE
        }
    }

    fun chooseDocument() {
        step = BackupStep.WAIT_FILE
        importLauncher.launch(mimeTypes)
    }
    fun restoreFull(keepPrefs: Boolean) {
        val text = fullText ?: return
        if (busy) return
        busy = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val repository = SettingsRepository(context)
                    val restored = repository.importConfigs(text.byteInputStream(Charsets.UTF_8), keepPrefs)
                    if (restored) repository.syncSystemSettingsWithSaved()
                    restored
                }.getOrDefault(false)
            }
            busy = false
            notify(if (ok) R.string.settings_config_imported else R.string.settings_config_import_failed)
            if (ok) { onApplied(); onDismiss() }
        }
    }

    when (step) {
        BackupStep.CHOOSE -> NeslandChoiceSheet(
            title = stringResource(if (action == BackupAction.SAVE) R.string.backup_save_title else R.string.backup_load_title),
            titleRes = if (action == BackupAction.SAVE) R.string.backup_save_title else R.string.backup_load_title,
            options = if (action == BackupAction.SAVE) listOf(
                resourceSelectionOption(BackupChoice.FULL, R.string.backup_all_title, R.string.backup_all_desc, R.drawable.rounded_vertical_align_top_24),
                resourceSelectionOption(BackupChoice.SELECTIVE, R.string.backup_selected_title, R.string.backup_selected_desc, R.drawable.rounded_save_24),
            ) else listOf(
                resourceSelectionOption(BackupChoice.NESLAND, R.string.backup_source_nesland, R.string.backup_source_nesland_desc, R.drawable.rounded_folder_24),
                resourceSelectionOption(BackupChoice.ESSENTIALS, R.string.migration_title, R.string.settings_essentials_import_desc, R.drawable.rounded_download_24),
                resourceSelectionOption(BackupChoice.TASKER, R.string.tasker_migration_source, R.string.tasker_migration_source_desc, R.drawable.rounded_extension_24),
            ),
            selected = emptySet(),
            style = SelectionStyle.ACTION,
            onDismissRequest = onDismiss,
            onChoose = { choice ->
                when (choice) {
                    BackupChoice.FULL -> {
                        step = BackupStep.WAIT_FILE
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                        exportLauncher.launch("nesland_backup_$stamp.json")
                    }
                    BackupChoice.SELECTIVE -> step = BackupStep.SELECTIVE
                    BackupChoice.NESLAND -> {
                        if (AutoBackupManager.canListBackups(context)) step = BackupStep.LOCAL_BACKUPS else chooseDocument()
                    }
                    BackupChoice.ESSENTIALS -> { onDismiss(); onEssentialsMigration() }
                    BackupChoice.TASKER -> step = BackupStep.TASKER
                }
            },
        )

        BackupStep.LOCAL_BACKUPS -> ImportBackupPickerSheet(
            onDismissRequest = { step = BackupStep.CHOOSE }, onBackupSelected = ::accept, onPickCustom = ::chooseDocument,
        )
        BackupStep.FULL -> ImportConfigConfirmationSheet(
            onDismissRequest = { if (!busy) { fullText = null; step = BackupStep.CHOOSE } },
            onConfirmOverride = { restoreFull(false) }, onConfirmMerge = { restoreFull(true) }, busy = busy,
        )
        BackupStep.SELECTIVE -> PersonalConfigDialog(
            export = action == BackupAction.SAVE, importPlan = selectivePlan,
            onDismiss = onDismiss, onApplied = onApplied,
        )
        BackupStep.FEATURE -> featureConfig?.let { config ->
            ConfigShareRegistry.descriptorFor(config.featureId)?.let { descriptor ->
                ConfigImportSheet(descriptor, config, onDismissRequest = onDismiss, onApplied = onApplied)
            }
        }
        BackupStep.TASKER -> TaskerMigrationSheet(onBack = { step = BackupStep.CHOOSE }, onDismiss = onDismiss)
        BackupStep.WAIT_FILE -> if (busy) NeslandDialog(
            onDismissRequest = {}, title = { TranslatableText(stringResId = if (action == BackupAction.SAVE) R.string.backup_save_title else R.string.backup_load_title) },
            text = { CircularProgressIndicator() }, confirmButton = {}, scrollContent = false,
        ) else Unit
    }
}

private sealed interface BackupRead {
    data class Full(val text: String) : BackupRead
    data class Selective(val plan: MigrationPlan) : BackupRead
    data class Feature(val config: ParsedConfig) : BackupRead
    data object Essentials : BackupRead
}
