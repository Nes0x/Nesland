package pl.nes0x.nesland.config

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.api.IslandApiAccess
import pl.nes0x.nesland.integration.tasker.PluginHosts
import pl.nes0x.nesland.migration.TaskerXmlMigration
import pl.nes0x.nesland.ui.design.NeslandSelectionConfirmFooter
import pl.nes0x.nesland.ui.design.NeslandSelectionSheetFrame

/** The copy can contain credentials. Do not send it to a cloud document provider. */
internal class CreateLocalTaskerMigrationFile : ActivityResultContracts.CreateDocument("text/xml") {
    override fun createIntent(context: Context, input: String): Intent =
        super.createIntent(context, input).putExtra(Intent.EXTRA_LOCAL_ONLY, true)
}

internal fun isLocalTaskerMigrationDestination(uri: Uri): Boolean =
    uri.scheme == ContentResolver.SCHEME_CONTENT && uri.authority in setOf(
        "com.android.externalstorage.documents",
        "com.android.providers.downloads.documents",
        "com.android.providers.media.documents",
    )

internal fun isSameTaskerMigrationFile(input: Uri, output: Uri): Boolean =
    input == output || (input.authority == output.authority && runCatching {
        DocumentsContract.getDocumentId(input) == DocumentsContract.getDocumentId(output)
    }.getOrDefault(false))

/** Part of the existing configuration-load flow. Only prepares a copy; Tasker imports it itself. */
@Composable
internal fun TaskerMigrationSheet(
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    initialUri: Uri? = null,
    initialShareInvalid: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var plan by remember { mutableStateOf<TaskerXmlMigration.Plan?>(null) }
    var source by remember { mutableStateOf<Uri?>(null) }
    var hasKey by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var waitingForDestination by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Int?>(if (initialShareInvalid) R.string.tasker_migration_share_invalid else null) }
    var saved by remember { mutableStateOf(false) }
    var handedOff by remember { mutableStateOf(false) }
    var directUnavailable by remember { mutableStateOf(false) }

    fun inspect(uri: Uri) {
        if (busy) return
        busy = true
        plan = null
        source = null
        status = null
        handedOff = false
        directUnavailable = false
        scope.launch {
            val (reviewed, available) = withContext(Dispatchers.IO) {
                val reviewed = NeslandBackupFiles.read(context, uri)?.let(TaskerXmlMigration::inspect)
                reviewed to runCatching { IslandApiAccess.existingToken(context) != null }.getOrDefault(false)
            }
            busy = false
            plan = reviewed
            if (reviewed != null) {
                source = uri
                hasKey = available
            } else status = R.string.tasker_migration_invalid
        }
    }

    LaunchedEffect(initialUri) {
        withContext(Dispatchers.IO) { runCatching { TaskerMigrationTransfer.cleanup(context) } }
        initialUri?.let(::inspect)
    }

    val selectFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(::inspect)
    }

    val saveFile = rememberLauncherForActivityResult(CreateLocalTaskerMigrationFile()) { uri ->
        if (!waitingForDestination) return@rememberLauncherForActivityResult
        waitingForDestination = false
        val reviewed = plan
        val input = source
        if (uri == null || reviewed == null || input == null || reviewed.converted == 0) return@rememberLauncherForActivityResult
        if (!isLocalTaskerMigrationDestination(uri) || isSameTaskerMigrationFile(input, uri)) {
            status = R.string.tasker_migration_private_destination
            return@rememberLauncherForActivityResult
        }
        busy = true
        status = null
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val key = if (hasKey) requireNotNull(IslandApiAccess.existingToken(context)) else null
                    context.contentResolver.openOutputStream(uri, "wt")?.use {
                        reviewed.writeCopy(it, key)
                        it.flush()
                        true
                    } ?: false
                }.getOrDefault(false)
            }
            busy = false
            saved = ok
            if (ok) {
                handedOff = false
                source = null
                plan = null
            } else status = R.string.tasker_migration_failed
        }
    }

    fun chooseFile() {
        status = null
        runCatching { selectFile.launch(arrayOf("application/xml", "text/xml", "text/plain", "application/octet-stream")) }
            .onFailure { status = R.string.tasker_migration_failed }
    }

    fun saveCopy(reviewed: TaskerXmlMigration.Plan) {
        status = null
        waitingForDestination = true
        runCatching { saveFile.launch(reviewed.kind.filename) }.onFailure {
            waitingForDestination = false
            status = R.string.tasker_migration_failed
        }
    }

    fun openImport(reviewed: TaskerXmlMigration.Plan) {
        if (busy || waitingForDestination) return
        busy = true
        status = null
        val withKey = hasKey
        scope.launch {
            val prepared = withContext(Dispatchers.IO) {
                TaskerMigrationTransfer.prepare(context, reviewed, withKey)
            }
            handedOff = prepared != null && TaskerMigrationTransfer.open(context, prepared)
            busy = false
            if (!handedOff) {
                directUnavailable = true
                status = R.string.tasker_migration_direct_unavailable
            }
        }
    }

    val reviewed = plan
    val locked = busy || waitingForDestination
    val taskerInstalled = PluginHosts.isInstalled(context, PluginHosts.TASKER)
    val canOpenDirectly = taskerInstalled && !directUnavailable
    val footerLabel = when {
        saved || handedOff -> R.string.tasker_migration_done
        reviewed != null && reviewed.converted > 0 && canOpenDirectly -> R.string.tasker_migration_direct_import
        reviewed != null && reviewed.converted > 0 -> R.string.tasker_migration_save_copy
        else -> R.string.tasker_migration_pick
    }
    NeslandSelectionSheetFrame(
        title = stringResource(R.string.tasker_migration_title),
        titleRes = R.string.tasker_migration_title,
        onDismissRequest = { if (!locked) onBack() },
        canDismiss = !locked,
        footer = {
            NeslandSelectionConfirmFooter(
                confirmLabel = stringResource(footerLabel),
                enabled = !locked,
                cancelEnabled = !locked,
                onCancel = if (saved || handedOff) null else onBack,
                onConfirm = {
                    when {
                        saved || handedOff -> onDismiss()
                        reviewed != null && reviewed.converted > 0 && canOpenDirectly -> openImport(reviewed)
                        reviewed != null && reviewed.converted > 0 -> saveCopy(reviewed)
                        else -> chooseFile()
                    }
                },
            )
        },
    ) {
        item(key = "migration_content") {
            Column(
                Modifier.fillMaxWidth().padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    handedOff && reviewed != null -> {
                        TranslatableText(stringResId = R.string.tasker_migration_direct_opened, style = MaterialTheme.typography.titleMedium)
                        TranslatableText(stringResId = R.string.tasker_migration_direct_finish)
                        TextButton(modifier = Modifier.translationEditTarget(R.string.tasker_migration_save_copy), enabled = !locked, onClick = { saveCopy(reviewed) }) { Text(stringResource(R.string.tasker_migration_save_copy)) }
                    }
                    saved -> {
                        TranslatableText(stringResId = R.string.tasker_migration_saved, style = MaterialTheme.typography.titleMedium)
                        TranslatableText(stringResId = R.string.tasker_migration_import_next)
                        TranslatableText(stringResId = R.string.tasker_migration_keep_private, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (PluginHosts.isInstalled(context, PluginHosts.TASKER)) {
                            TextButton(modifier = Modifier.translationEditTarget(R.string.tasker_migration_open_tasker), onClick = {
                                runCatching {
                                    context.packageManager.getLaunchIntentForPackage(PluginHosts.TASKER)?.let(context::startActivity)
                                }
                            }) { Text(stringResource(R.string.tasker_migration_open_tasker)) }
                        }
                    }
                    reviewed == null -> {
                        TranslatableText(stringResId = R.string.tasker_migration_intro)
                        TranslatableText(stringResId = R.string.tasker_migration_export_help, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TranslatableText(stringResId = R.string.tasker_migration_share_help, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> {
                        TranslatableText(stringResId = R.string.tasker_migration_review, style = MaterialTheme.typography.titleMedium)
                        MigrationCount(R.string.tasker_migration_actions, reviewed.actions)
                        MigrationCount(R.string.tasker_migration_events, reviewed.events)
                        MigrationCount(R.string.tasker_migration_states, reviewed.states)
                        if (reviewed.unsupported > 0) {
                            MigrationCount(R.string.tasker_migration_unsupported, reviewed.unsupported)
                            TranslatableText(stringResId = R.string.tasker_migration_unsupported_hint, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (reviewed.converted == 0) {
                            TranslatableText(stringResId = R.string.tasker_migration_none, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            TranslatableText(stringResId = R.string.tasker_migration_preserves)
                            TranslatableText(stringResId = if (hasKey) R.string.tasker_migration_key_notice else R.string.tasker_migration_no_key, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TranslatableText(stringResId = R.string.tasker_migration_keep_private, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (canOpenDirectly) {
                                TranslatableText(stringResId = R.string.tasker_migration_direct_notice, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(modifier = Modifier.translationEditTarget(R.string.tasker_migration_save_copy), enabled = !locked, onClick = { saveCopy(reviewed) }) { Text(stringResource(R.string.tasker_migration_save_copy)) }
                            }
                            TextButton(modifier = Modifier.translationEditTarget(R.string.tasker_migration_pick), enabled = !locked, onClick = ::chooseFile) { Text(stringResource(R.string.tasker_migration_pick)) }
                        }
                    }
                }
                if (busy) CircularProgressIndicator()
                status?.let { TranslatableText(stringResId = it, color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
private fun MigrationCount(label: Int, count: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TranslatableText(stringResId = label)
        Text(count.toString(), style = MaterialTheme.typography.titleMedium)
    }
}
