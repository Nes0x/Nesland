package pl.nes0x.nesland.integration.tasker

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import pl.nes0x.nesland.ui.design.NeslandDialog
import pl.nes0x.nesland.ui.design.NeslandDialogPrimaryButton
import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import pl.nes0x.islandkit.cards.configuration.dynamic
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.automation.app.AppAutomationCatalog
import pl.nes0x.nesland.integration.automation.app.AppAutomationSetting
import pl.nes0x.nesland.integration.automation.app.AppAutomationValue
import pl.nes0x.nesland.ui.design.NeslandNavRow
import pl.nes0x.nesland.ui.shell.NeslandDockRow
import pl.nes0x.nesland.ui.shell.NeslandDockSurface
import pl.nes0x.taskerislandintegration.builder.variableSupport
import pl.nes0x.taskerislandintegration.design.FieldTitle
import pl.nes0x.taskerislandintegration.design.PluginScreenHeader

/** New entry points, independent of the existing Island Activity and Kit block contracts. */
abstract class AppTaskerEditorActivity(private val block: AppTaskerBlock) : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!PluginHosts.isEditorCaller(callingPackage)) {
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }
        enableEdgeToEdge()
        val previous = AppTaskerProtocol.read(intent)?.takeIf { it.first == block }?.second.orEmpty()
        setContent {
            EssentialsTheme(pitchBlackTheme = false) {
                var confirmGrant by remember { mutableStateOf(false) }
                var pendingDraft by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
                AppTaskerForm(block, previous, onCancel = { finish() }) { configuration ->
                    if (AppAutomationAccess.isEnabled(this)) save(configuration)
                    else {
                        pendingDraft = configuration
                        confirmGrant = true
                    }
                }
                if (confirmGrant) {
                    NeslandDialog(
                        severity = MessageSeverity.Warning,
                        onDismissRequest = { confirmGrant = false },
                        title = { TranslatableText(stringResId = R.string.app_tasker_access_title) },
                        text = { TranslatableText(stringResId = R.string.app_tasker_access_consent) },
                        confirmButton = {
                            NeslandDialogPrimaryButton(modifier = Modifier.translationEditTarget(R.string.app_tasker_allow), onClick = {
                                confirmGrant = false
                                runCatching { AppAutomationAccess.setEnabled(this@AppTaskerEditorActivity, true) }
                                    .onSuccess { if (pendingDraft.isNotEmpty()) save(pendingDraft) }
                                    .onFailure { Toast.makeText(this@AppTaskerEditorActivity, R.string.app_tasker_change_failed, Toast.LENGTH_SHORT).show() }
                            }) { Text(stringResource(R.string.app_tasker_allow)) }
                        },
                        dismissButton = {
                            TextButton(modifier = Modifier.translationEditTarget(R.string.action_cancel), onClick = { confirmGrant = false }) { Text(stringResource(R.string.action_cancel)) }
                        },
                    )
                }
            }
        }
    }

    private fun save(configuration: Map<String, String>) {
        if (!PluginHosts.isEditorCaller(callingPackage)) {
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }
        runCatching {
            val token = AppAutomationAccess.tokenForEditor(this)
            val result = AppTaskerProtocol.createIntent(this, block, configuration, token)
            if (!NeslandTaskerProtocol.fitsTaskerResultBudget(result)) {
                Toast.makeText(this, R.string.island_tasker_size_reduce, Toast.LENGTH_SHORT).show()
            } else {
                setResult(Activity.RESULT_OK, result)
                finish()
            }
        }.onFailure { Toast.makeText(this, R.string.app_tasker_access_denied, Toast.LENGTH_SHORT).show() }
    }
}

class EditAppAction : AppTaskerEditorActivity(AppTaskerBlock.ACTION)
class EditAppState : AppTaskerEditorActivity(AppTaskerBlock.STATE)
class EditAppEvent : AppTaskerEditorActivity(AppTaskerBlock.EVENT)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppTaskerForm(
    block: AppTaskerBlock,
    initial: Map<String, String>,
    onCancel: () -> Unit,
    onSave: (Map<String, String>) -> Unit,
) {
    val context = LocalContext.current
    var settingId by rememberSaveable { mutableStateOf(initial[AppTaskerFields.SETTING].orEmpty()) }
    val setting = AppAutomationCatalog.find(settingId)
    var scopePicked by rememberSaveable {
        mutableStateOf(initial.isNotEmpty() && (setting != null || block == AppTaskerBlock.EVENT && settingId.isEmpty()))
    }
    var pickerOpen by rememberSaveable { mutableStateOf(!scopePicked) }
    val operations = AppTaskerOperation.entries.filter {
        it.supports(block) &&
            (setting != null || it == AppTaskerOperation.ANY) &&
            (setting?.canWrite != false || it != AppTaskerOperation.SET && it != AppTaskerOperation.TOGGLE) &&
            (it != AppTaskerOperation.TOGGLE || setting?.type == AppAutomationValue.Bool)
    }
    var operationWire by rememberSaveable {
        mutableStateOf(initial[AppTaskerFields.OPERATION].orEmpty())
    }
    val operation = AppTaskerOperation.fromWire(operationWire)?.takeIf { it in operations }
        ?: AppTaskerOperation.ANY.takeIf { block == AppTaskerBlock.EVENT && it in operations }
        ?: operations.firstOrNull()
    fun readSetting(item: AppAutomationSetting?): String =
        item?.let { runCatching { it.read(context) }.getOrNull() }.orEmpty()
    var value by rememberSaveable { mutableStateOf(initial[AppTaskerFields.VALUE] ?: readSetting(setting)) }
    var variable by rememberSaveable { mutableStateOf(value.dynamic()) }
    val validSetting = scopePicked && (setting != null || block == AppTaskerBlock.EVENT && settingId.isEmpty())
    val valueReady = operation?.needsValue != true || setting != null && if (variable) {
        value.dynamic()
    } else {
        runCatching { setting.normalize(value) }.isSuccess
    }
    val ready = validSetting && operation != null && valueReady
    val theme = MaterialTheme.colorScheme

    Surface(Modifier.fillMaxSize(), color = theme.background) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        )) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PluginScreenHeader(
                    title = stringResource(block.title),
                    leading = {
                        Icon(
                            painterResource(
                                when (block) {
                                    AppTaskerBlock.ACTION -> R.drawable.rounded_bolt_24
                                    AppTaskerBlock.STATE -> R.drawable.rounded_settings_24
                                    AppTaskerBlock.EVENT -> R.drawable.rounded_event_24
                                },
                            ),
                            contentDescription = null,
                            tint = theme.primary,
                        )
                    },
                )
                TranslatableText(stringResId = when (block) {
                        AppTaskerBlock.ACTION -> R.string.app_tasker_action_summary
                        AppTaskerBlock.STATE -> R.string.app_tasker_state_summary
                        AppTaskerBlock.EVENT -> R.string.app_tasker_event_summary
                    }, color = theme.onSurfaceVariant)
                if (!AppAutomationAccess.isEnabled(context)) {
                    TranslatableText(stringResId = R.string.app_tasker_grant_on_save, color = theme.onSurfaceVariant)
                }
                Surface(color = theme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TranslatableText(stringResId = R.string.app_tasker_setting, style = MaterialTheme.typography.labelLarge)
                        NeslandNavRow(
                            title = setting?.let { stringResource(it.titleRes) }
                                ?: if (scopePicked && block == AppTaskerBlock.EVENT && settingId.isEmpty()) stringResource(R.string.app_tasker_all_settings)
                                else stringResource(R.string.app_tasker_choose_setting),
                            description = setting?.let { appTaskerCategoryPath(it).map { resource -> stringResource(resource) }.joinToString(" / ") }
                                ?: stringResource(R.string.tasker_picker_category_intro),
                            iconRes = R.drawable.rounded_settings_24,
                            onClick = { pickerOpen = true },
                        )
                        if (validSetting && operation != null) {
                            TranslatableText(stringResId = R.string.app_tasker_operation, style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                operations.forEach { next ->
                                    FilterChip(
                                        selected = next == operation,
                                        label = { TranslatableText(stringResId = next.title) },
                                        onClick = { operationWire = next.wire },
                                    )
                                }
                            }
                        }
                        if (setting != null && operation?.needsValue == true) {
                            AppValueEditor(
                                setting = setting,
                                value = value,
                                usingVariable = variable,
                                onValue = { value = it },
                                onVariable = {
                                    variable = it
                                    value = if (it) "" else readSetting(setting)
                                },
                            )
                        }
                    }
                }
                FieldTitle(
                    label = stringResource(R.string.app_tasker_outputs),
                    help = stringResource(
                        if (block == AppTaskerBlock.EVENT) R.string.app_tasker_event_output_help
                        else R.string.app_tasker_output_help,
                    ),
                )
            }
            NeslandDockSurface {
                NeslandDockRow {
                    IconButton(modifier = Modifier.translationEditTarget(R.string.action_cancel), onClick = onCancel) {
                        Icon(painterResource(R.drawable.rounded_close_24), stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = {
                            if (operation != null) {
                                val fields = mutableMapOf(
                                    AppTaskerFields.SETTING to settingId,
                                    AppTaskerFields.OPERATION to operation.wire,
                                )
                                if (operation.needsValue && setting != null) {
                                    fields[AppTaskerFields.VALUE] = if (variable) value else setting.normalize(value)
                                }
                                onSave(fields)
                            }
                        },
                        enabled = ready,
                        modifier = Modifier.translationEditTarget(R.string.action_save).weight(1f),
                    ) { Text(stringResource(R.string.action_save)) }
                }
            }
        }
    }
    if (pickerOpen) {
        val entries = AppAutomationCatalog.entries
        val labels = entries.flatMap { appTaskerCategoryPath(it) + it.titleRes }.distinct()
            .associateWith { stringResource(it) }
        val categories = remember(entries, labels) { appTaskerPickerCategories(entries, labels::getValue) }
        val choices = if (block == AppTaskerBlock.EVENT) {
            val allLabel = stringResource(R.string.app_tasker_all_settings)
            listOf(TaskerPickerCategory(
                key = "all",
                iconRes = taskerCategoryIcon(R.string.app_tasker_all_settings),
                title = allLabel,
                titleRes = R.string.app_tasker_all_settings,
                summaryRes = R.string.tasker_picker_all_changes_summary,
                summary = stringResource(R.string.tasker_picker_all_changes_summary),
                items = listOf(TaskerPickerItem("", allLabel, iconRes = R.drawable.rounded_event_repeat_24, titleRes = R.string.app_tasker_all_settings)),
            )) + categories
        } else categories
        TaskerCatalogPicker(
            title = stringResource(R.string.app_tasker_choose_setting),
            titleRes = R.string.app_tasker_choose_setting,
            categories = choices,
            selected = settingId.takeIf { scopePicked },
            onSelect = { next ->
                pickerOpen = false
                if (!scopePicked || next != settingId) {
                    settingId = next
                    operationWire = ""
                    value = readSetting(AppAutomationCatalog.find(next))
                    variable = false
                    scopePicked = true
                }
            },
            onClose = { pickerOpen = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppValueEditor(
    setting: AppAutomationSetting,
    value: String,
    usingVariable: Boolean,
    onValue: (String) -> Unit,
    onVariable: (Boolean) -> Unit,
) {
    TranslatableText(stringResId = R.string.app_tasker_value, style = MaterialTheme.typography.labelLarge)
    FilterChip(
        modifier = Modifier.translationEditTarget(R.string.app_tasker_variable),
        selected = usingVariable,
        onClick = { onVariable(!usingVariable) },
        label = { Text(stringResource(R.string.app_tasker_variable)) },
    )
    val type = setting.type
    if (usingVariable) {
        OutlinedTextField(
            value = value,
            onValueChange = onValue,
            label = { TranslatableText(stringResId = R.string.app_tasker_variable) },
            placeholder = { TranslatableText(stringResId = R.string.app_tasker_variable_example) },
            supportingText = variableSupport("value", value) ?: { TranslatableText(stringResId = R.string.app_tasker_variable_hint) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            singleLine = true,
        )
        return
    }
    when (type) {
        AppAutomationValue.Bool -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(modifier = Modifier.translationEditTarget(R.string.app_tasker_on), selected = value == "true", onClick = { onValue("true") },
                label = { Text(stringResource(R.string.app_tasker_on)) })
            FilterChip(modifier = Modifier.translationEditTarget(R.string.app_tasker_off), selected = value == "false", onClick = { onValue("false") },
                label = { Text(stringResource(R.string.app_tasker_off)) })
        }
        is AppAutomationValue.Choice -> {
            val options = type.options.map { option ->
                TaskerPickerItem(option.wire, option.labelRes?.let { stringResource(it) } ?: option.wire, iconRes = automationValueIcon(option.wire), titleRes = option.labelRes)
            }
            if (options.size <= 6) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { option ->
                        FilterChip(
                            selected = option.id == value,
                            modifier = option.titleRes?.let { Modifier.translationEditTarget(it) } ?: Modifier,
                            label = { Text(option.titleRes?.let { stringResource(it) } ?: option.title) },
                            onClick = { onValue(option.id) },
                        )
                    }
                }
            } else {
                var open by rememberSaveable(setting.id) { mutableStateOf(false) }
                val choose = stringResource(R.string.app_tasker_choose_value)
                NeslandNavRow(
                    title = options.firstOrNull { it.id == value }?.title ?: choose,
                    iconRes = R.drawable.rounded_settings_24,
                    onClick = { open = true },
                )
                if (open) {
                    TaskerCatalogPicker(
                        title = choose,
                        titleRes = R.string.app_tasker_choose_value,
                        categories = listOf(TaskerPickerCategory("values", choose, options, titleRes = R.string.app_tasker_choose_value)),
                        selected = value,
                        onSelect = { open = false; onValue(it) },
                        onClose = { open = false },
                    )
                }
            }
        }
        else -> {
            val hint = when (type) {
                is AppAutomationValue.IntRange -> stringResource(R.string.app_tasker_range_hint, type.min.toString(), type.max.toString())
                is AppAutomationValue.LongRange -> stringResource(R.string.app_tasker_range_hint, type.min.toString(), type.max.toString())
                is AppAutomationValue.FloatRange -> stringResource(R.string.app_tasker_range_hint, type.min.toString(), type.max.toString())
                is AppAutomationValue.Text -> stringResource(R.string.app_tasker_text_hint, type.maxLength)
                else -> ""
            }
            OutlinedTextField(
                value = value,
                onValueChange = onValue,
                label = { TranslatableText(stringResId = R.string.app_tasker_value) },
                supportingText = { Text(hint) },
                isError = runCatching { setting.normalize(value) }.isFailure,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                singleLine = true,
            )
        }
    }
}
