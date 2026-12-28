package pl.nes0x.nesland.ui.onboarding

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import pl.nes0x.nesland.ui.design.NeslandDialog
import pl.nes0x.nesland.ui.design.NeslandDialogPrimaryButton
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sameerasw.essentials.domain.registry.FeatureRegistry
import com.sameerasw.essentials.ui.core.cards.CheckboxListItem
import com.sameerasw.essentials.ui.core.cards.SettingsIconBadge
import com.sameerasw.essentials.ui.core.sheets.messageRes
import com.sameerasw.essentials.ui.navigation.PredictiveBackAction
import com.sameerasw.essentials.viewmodels.MainViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.R
import pl.nes0x.nesland.migration.EssentialsInstallation
import pl.nes0x.nesland.migration.EssentialsMigration
import pl.nes0x.nesland.migration.MigrationPlan
import pl.nes0x.nesland.migration.MigrationReadResult
import pl.nes0x.nesland.ui.design.NeslandTokens
import pl.nes0x.nesland.ui.shell.NeslandDockRow
import pl.nes0x.nesland.ui.shell.NeslandDockSurface

/** A single package-manager check on entry/resume, not a background monitor. */
@Composable
internal fun rememberEssentialsInstallation(): EssentialsInstallation? {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var revision by remember { mutableIntStateOf(0) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) revision++
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val installation by produceState<EssentialsInstallation?>(null, context, revision) {
        value = withContext(Dispatchers.IO) { runCatching { EssentialsMigration.detect(context) }.getOrNull() }
    }
    return installation
}

@Composable
internal fun EssentialsConflictNotice(
    installation: EssentialsInstallation?,
    modifier: Modifier = Modifier,
) {
    if (installation?.installed != true) return
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NeslandTokens.CardCorner),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Row(
            Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            SettingsIconBadge(
                iconRes = R.drawable.rounded_warning_24,
                colorKey = R.drawable.rounded_warning_24,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TranslatableText(stringResId = R.string.migration_conflict_title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                TranslatableText(stringResId = if (installation.accessibilityEnabled || installation.notificationAccessEnabled)
                            R.string.migration_conflict_active
                        else R.string.migration_conflict_description, style = MaterialTheme.typography.bodySmall)
                TranslatableText(stringResId = R.string.migration_conflict_manual, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Reused by the first-launch migration path and the Settings import row. */
@Composable
internal fun EssentialsMigrationScreen(
    viewModel: MainViewModel,
    firstRun: Boolean,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    onTutorial: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val installation = rememberEssentialsInstallation()
    var uriText by rememberSaveable { mutableStateOf<String?>(null) }
    var readRevision by rememberSaveable { mutableIntStateOf(0) }
    var selectedIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var initializedSelection by rememberSaveable { mutableStateOf(false) }
    var appliedCount by rememberSaveable { mutableStateOf<Int?>(null) }
    var plan by remember { mutableStateOf<MigrationPlan?>(null) }
    var error by rememberSaveable { mutableStateOf<Int?>(null) }
    var loading by remember { mutableStateOf(false) }
    var applying by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            uriText = uri.toString()
            readRevision++
            initializedSelection = false
            selectedIds = arrayListOf()
            plan = null
            error = null
            appliedCount = null
        }
    }
    fun chooseFile() = picker.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
    LaunchedEffect(uriText, readRevision, appliedCount) {
        val uri = uriText?.let(Uri::parse) ?: return@LaunchedEffect
        if (appliedCount != null) return@LaunchedEffect
        loading = true
        error = null
        try {
            when (val result = EssentialsMigration.read(context, uri)) {
                is MigrationReadResult.Success -> {
                    plan = result.plan
                    if (!initializedSelection) {
                        selectedIds = ArrayList(result.plan.defaultSectionIds)
                        initializedSelection = true
                    }
                }
                is MigrationReadResult.Failure -> {
                    plan = null
                    error = result.error.messageRes()
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            plan = null
            error = R.string.config_import_error_invalid
        } finally {
            loading = false
        }
    }
    PredictiveBackAction(enabled = applying) { /* Do not leave while a confirmed write is in flight. */ }

    if (confirm) {
        NeslandDialog(
            severity = MessageSeverity.Warning,
            onDismissRequest = { confirm = false },
            title = { TranslatableText(stringResId = R.string.migration_confirm_title) },
            text = { TranslatableText(stringResId = R.string.migration_confirm_body) },
            confirmButton = {
                NeslandDialogPrimaryButton(modifier = Modifier.translationEditTarget(R.string.migration_apply), onClick = {
                    val reviewedPlan = plan ?: return@NeslandDialogPrimaryButton
                    val reviewedIds = selectedIds.toSet()
                    if (reviewedIds.isEmpty()) return@NeslandDialogPrimaryButton
                    confirm = false
                    applying = true
                    scope.launch {
                        try {
                            val count = withContext(Dispatchers.IO) {
                                EssentialsMigration.apply(context, reviewedPlan, reviewedIds)
                            }
                            if (count > 0) {
                                appliedCount = count
                                error = null
                                viewModel.check(context)
                            } else {
                                error = R.string.migration_no_changes
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            if (appliedCount == null) error = R.string.migration_apply_failed
                        } finally {
                            applying = false
                        }
                    }
                }) { Text(stringResource(R.string.migration_apply)) }
            },
            dismissButton = { TextButton(modifier = Modifier.translationEditTarget(R.string.migration_cancel), onClick = { confirm = false }) { Text(stringResource(R.string.migration_cancel)) } },
        )
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState()).padding(horizontal = NeslandTokens.ScreenPadding)
                .padding(top = 16.dp, bottom = NeslandTokens.DockItemHeight + 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TranslatableText(stringResId = R.string.migration_title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                EssentialsConflictNotice(installation)
                if (appliedCount != null) {
                    TranslatableText(stringResId = R.string.migration_success, formatArgs = listOf(appliedCount ?: 0), style = MaterialTheme.typography.titleLarge)
                    TranslatableText(stringResId = R.string.migration_success_note, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (firstRun) {
                        TextButton(onClick = onTutorial, modifier = Modifier.translationEditTarget(R.string.welcome_start_tutorial).fillMaxWidth()) { Text(stringResource(R.string.welcome_start_tutorial)) }
                    }
                } else {
                    TranslatableText(stringResId = R.string.migration_instructions, style = MaterialTheme.typography.bodyMedium)
                    TranslatableText(stringResId = R.string.migration_privacy,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (loading || applying) LinearProgressIndicator(Modifier.fillMaxWidth())
                    error?.let { res ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ) {
                            TranslatableText(stringResId = res, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    val current = plan
                    if (current != null) {
                        TranslatableText(stringResId = R.string.migration_select_title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (current.ignoredCount > 0) {
                            TranslatableText(stringResId = R.string.migration_ignored, formatArgs = listOf(current.ignoredCount), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        current.sections.groupBy { it.featureId }.forEach { (featureId, sections) ->
                            val featureTitle = FeatureRegistry.ALL_FEATURES.firstOrNull { it.id == featureId }?.title
                                ?: R.string.migration_group_general
                            TranslatableText(stringResId = featureTitle, style = MaterialTheme.typography.titleSmall)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                sections.forEachIndexed { index, section ->
                                    CheckboxListItem(
                                        title = stringResource(R.string.migration_section_count, stringResource(section.titleRes), section.count),
                                        checked = section.id in selectedIds,
                                        onCheckedChange = { checked ->
                                            selectedIds = ArrayList(
                                                if (checked) (selectedIds + section.id).distinct()
                                                else selectedIds.filterNot { it == section.id },
                                            )
                                        },
                                        index = index,
                                        count = sections.size,
                                        enabled = !applying && !loading,
                                    )
                                }
                            }
                        }
                        TextButton(onClick = ::chooseFile, enabled = !loading && !applying, modifier = Modifier.translationEditTarget(R.string.migration_choose_another).align(Alignment.CenterHorizontally)) { Text(stringResource(R.string.migration_choose_another)) }
                    }
                }
            }
        }
        NeslandDockSurface(modifier = Modifier.align(Alignment.BottomCenter)) {
            NeslandDockRow {
                IconButton(modifier = Modifier.translationEditTarget(R.string.migration_back), onClick = onBack, enabled = !applying) {
                    Icon(painterResource(R.drawable.rounded_arrow_back_24), contentDescription = stringResource(R.string.migration_back))
                }
                Button(
                    modifier = Modifier.weight(1f),
                    enabled = !loading && !applying && (appliedCount != null || plan == null || selectedIds.isNotEmpty()),
                    onClick = {
                        when {
                            appliedCount != null -> onFinish()
                            plan != null -> confirm = true
                            else -> chooseFile()
                        }
                    },
                ) {
                    TranslatableText(stringResId = when {
                        appliedCount != null -> R.string.migration_done
                        plan != null -> R.string.migration_apply
                        else -> R.string.migration_choose_file
                    })
                }
            }
        }
    }
}