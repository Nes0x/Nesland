package com.sameerasw.essentials.ui.core.sheets

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import pl.nes0x.nesland.ui.design.NeslandDialog
import pl.nes0x.nesland.ui.design.NeslandDialogPrimaryButton
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.utils.LogManager
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.R

private const val MAX_PREVIEW_CHARS = 50_000

@Composable
fun CrashReportsBottomSheet(onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var revision by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<File?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    val reports by produceState<List<File>?>(null, context, revision) {
        value = withContext(Dispatchers.IO) { runCatching { LogManager.getAllCrashReports(context) }.getOrDefault(emptyList()) }
    }
    val reportResult by produceState<Result<String>?>(null, selected, revision) {
        value = selected?.let { file ->
            withContext(Dispatchers.IO) { runCatching { readReportPreview(file) } }
        }
    }

    fun toast(message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    EssentialsBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TranslatableText(stringResId = R.string.crash_reports_title, style = MaterialTheme.typography.headlineSmall)
            TranslatableText(stringResId = R.string.crash_reports_privacy,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val file = selected
            if (file == null) {
                val list = reports
                when {
                    list == null -> androidx.compose.material3.CircularProgressIndicator()
                    list.isEmpty() -> TranslatableText(stringResId = R.string.crash_reports_empty, style = MaterialTheme.typography.bodyMedium)
                    else -> {
                        RoundedCardContainer {
                            list.forEach { report ->
                                IconToggleItem(
                                    iconRes = R.drawable.rounded_bug_report_24,
                                    title = DateFormat.getDateTimeInstance().format(Date(report.lastModified())),
                                    description = report.name,
                                    showToggle = false,
                                    onClick = { selected = report },
                                )
                            }
                        }
                        TextButton(modifier = Modifier.translationEditTarget(R.string.crash_reports_clear), onClick = { confirmClear = true }) { Text(stringResource(R.string.crash_reports_clear)) }
                    }
                }
            } else {
                TextButton(modifier = Modifier.translationEditTarget(R.string.crash_reports_back), onClick = { selected = null }) { Text(stringResource(R.string.crash_reports_back)) }
                Text(file.name, style = MaterialTheme.typography.titleMedium)
                val text = reportResult?.getOrNull()
                if (text == null) {
                    TranslatableText(stringResId = if (reportResult == null) R.string.crash_reports_reading else R.string.crash_reports_error, style = MaterialTheme.typography.bodyMedium)
                } else {
                    if (text.length >= MAX_PREVIEW_CHARS) TranslatableText(stringResId = R.string.crash_reports_preview_limit,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SelectionContainer {
                        Text(text, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        modifier = Modifier.translationEditTarget(R.string.crash_reports_copy),
                        onClick = {
                            scope.launch {
                                val full = withContext(Dispatchers.IO) {
                                    runCatching { readReportForCopy(file) }.getOrNull()
                                }
                                if (full == null) {
                                    toast(R.string.crash_reports_error)
                                } else {
                                    val copied = runCatching {
                                        requireNotNull(context.getSystemService(ClipboardManager::class.java))
                                            .setPrimaryClip(ClipData.newPlainText(file.name, full))
                                    }.isSuccess
                                    toast(if (copied) R.string.crash_reports_copied else R.string.crash_reports_error)
                                }
                            }
                        },
                    ) { Text(stringResource(R.string.crash_reports_copy)) }
                    Button(modifier = Modifier.translationEditTarget(R.string.crash_reports_share), onClick = {
                        scope.launch {
                            val share = withContext(Dispatchers.IO) {
                                runCatching { createCrashShareIntent(context, file) }.getOrNull()
                            }
                            if (share == null) toast(R.string.crash_reports_error)
                            else if (runCatching { context.startActivity(Intent.createChooser(share, null)) }.isFailure) {
                                toast(R.string.crash_reports_error)
                            }
                        }
                    }) { Text(stringResource(R.string.crash_reports_share)) }
                }
            }
        }
    }
    if (confirmClear) {
        NeslandDialog(
            severity = MessageSeverity.Warning,
            onDismissRequest = { confirmClear = false },
            title = { TranslatableText(stringResId = R.string.crash_reports_clear) },
            text = { TranslatableText(stringResId = R.string.crash_reports_clear_confirm) },
            confirmButton = {
                NeslandDialogPrimaryButton(modifier = Modifier.translationEditTarget(R.string.crash_reports_clear), destructive = true, onClick = {
                    confirmClear = false
                    scope.launch {
                        withContext(Dispatchers.IO) { LogManager.clearAllCrashReports(context) }
                        selected = null
                        revision++
                    }
                }) { Text(stringResource(R.string.crash_reports_clear)) }
            },
            dismissButton = { TextButton(modifier = Modifier.translationEditTarget(R.string.action_cancel), onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

private fun readReportPreview(file: File): String =
    file.bufferedReader().use { reader ->
        val buffer = CharArray(MAX_PREVIEW_CHARS)
        var used = 0
        while (used < buffer.size) {
            val count = reader.read(buffer, used, buffer.size - used)
            if (count < 0) break
            used += count
        }
        String(buffer, 0, used)
    }

private fun readReportForCopy(file: File): String {
    // Binder transactions have a size limit. Large legacy reports remain shareable as files.
    require(file.length() <= 384_000)
    return file.readText()
}

private fun createCrashShareIntent(context: Context, report: File): Intent {
    val dir = File(context.cacheDir, "crash_report_shares").apply { mkdirs() }
    val file = File(dir, report.name)
    report.copyTo(file, overwrite = true)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, file.name)
        clipData = ClipData.newRawUri(file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
