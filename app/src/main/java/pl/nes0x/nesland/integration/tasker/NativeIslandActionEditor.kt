package pl.nes0x.nesland.integration.tasker

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import pl.nes0x.nesland.ui.design.resourceSelectionOption

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.island.model.IslandPresentationAction
import com.sameerasw.essentials.island.model.IslandPresentationCommand
import com.sameerasw.essentials.island.model.IslandPresentationSources
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.builder.CardStudioScreen
import pl.nes0x.nesland.integration.cards.CardExport
import pl.nes0x.nesland.integration.host.NativeIslandActions
import pl.nes0x.nesland.ui.design.NeslandChoiceSheet
import pl.nes0x.nesland.ui.design.NeslandNavRow
import pl.nes0x.nesland.ui.design.SelectionOption
import pl.nes0x.nesland.ui.design.SelectionStyle
import pl.nes0x.nesland.ui.shell.NeslandDockRow
import pl.nes0x.nesland.ui.shell.NeslandDockSurface
import pl.nes0x.taskerislandintegration.design.PluginScreenHeader

private const val CUSTOM_ACTION = "custom_builder"
private const val HIDE_ALL_CHOICE = "hide_everything"
private const val RESTORE_ALL_CHOICE = "restore_everything"

/** The custom builder remains unchanged. Native commands use a separate explicit target. */
@Composable
internal fun NativeIslandActionEditor(
    initial: IslandConfiguration,
    onCancel: () -> Unit,
    onSave: (IslandConfiguration) -> Unit,
) {
    val cleaned = initial - "token"
    val initialNative = NativeIslandActions.action(cleaned)
    val existingCustom = cleaned.isNotEmpty() && initialNative == null
    var choice by rememberSaveable { mutableStateOf(initialNative?.wire ?: CUSTOM_ACTION.takeIf { existingCustom }.orEmpty()) }
    var target by rememberSaveable { mutableStateOf(cleaned[NativeIslandActions.SOURCE_FIELD].orEmpty()) }
    var duration by rememberSaveable {
        mutableStateOf(cleaned[NativeIslandActions.PEEK_FIELD] ?: IslandPresentationCommand.DEFAULT_PEEK_MS.toString())
    }
    var pickerOpen by rememberSaveable { mutableStateOf(choice.isEmpty()) }
    var sourceOpen by rememberSaveable { mutableStateOf(false) }
    if (choice == CUSTOM_ACTION) {
        CardStudioScreen(
            initialJson = cleaned.takeIf { existingCustom }?.let(CardExport::compact),
            onClose = {
                if (existingCustom) onCancel()
                else { choice = ""; pickerOpen = true }
            },
            onSave = onSave,
        )
        return
    }

    val action = IslandPresentationAction.fromWire(choice)
    val peekMs = IslandPresentationCommand.parsePeekMs(duration.takeIf { action == IslandPresentationAction.PEEK })
    val ready = action != null && IslandPresentationSources.supports(target, action) && peekMs != null
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        ),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PluginScreenHeader(
                title = stringResource(R.string.island_native_action_title),
                leading = { Icon(painterResource(R.drawable.rounded_bolt_24), null, tint = MaterialTheme.colorScheme.primary) },
            )
            TranslatableText(stringResId = R.string.island_native_action_intro, color = MaterialTheme.colorScheme.onSurfaceVariant)
            NeslandNavRow(
                title = action?.let { stringResource(NativeIslandActions.label(it)) } ?: stringResource(R.string.island_native_choose_action),
                iconRes = action?.let(NativeIslandActions::icon) ?: R.drawable.rounded_bolt_24,
                onClick = { pickerOpen = true },
            )
            if (action != null) {
                TranslatableText(stringResId = R.string.island_native_target, style = MaterialTheme.typography.labelLarge)
                NeslandNavRow(
                    title = NativeIslandActions.sourceLabel(target)?.let { stringResource(it) } ?: stringResource(R.string.island_native_choose_source),
                    iconRes = NativeIslandActions.sourceIcon(target),
                    onClick = { sourceOpen = true },
                )
                TranslatableText(stringResId = when (action) {
                        IslandPresentationAction.HIDE -> R.string.island_native_hide_hint
                        IslandPresentationAction.RESTORE -> R.string.island_native_restore_hint
                        IslandPresentationAction.COLLAPSE -> R.string.island_native_collapse_hint
                        IslandPresentationAction.EXPAND, IslandPresentationAction.PEEK -> R.string.island_native_active_hint
                    }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (target == IslandPresentationSources.ALL_ELEMENTS)
                    TranslatableText(stringResId = R.string.island_native_all_hint, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (action == IslandPresentationAction.PEEK) {
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it },
                        label = { TranslatableText(stringResId = R.string.island_native_duration) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        isError = peekMs == null,
                    )
                }
            }
        }
        NeslandDockSurface {
            NeslandDockRow {
                IconButton(modifier = Modifier.translationEditTarget(R.string.action_cancel), onClick = onCancel) { Icon(painterResource(R.drawable.rounded_close_24), stringResource(R.string.action_cancel)) }
                Button(
                    onClick = {
                        if (action != null && ready && peekMs != null) onSave(NativeIslandActions.configuration(
                            IslandPresentationCommand(action, target, peekMs),
                        ))
                    },
                    enabled = ready,
                    modifier = Modifier.translationEditTarget(R.string.action_save).weight(1f),
                ) { Text(stringResource(R.string.action_save)) }
            }
        }
    }

    if (pickerOpen) {
        fun section(id: String, title: String, icon: Int, section: Int, description: String? = null,
                    titleRes: Int? = null, descriptionRes: Int? = null) =
            TaskerPickerCategory(id, title, listOf(TaskerPickerItem(id, title, description, icon, titleRes, descriptionRes)),
                summary = description, iconRes = icon, sectionTitleRes = section,
                titleRes = titleRes, summaryRes = descriptionRes)
        val nativeSection = R.string.tasker_picker_builtin_elements_section
        val categories = listOf(
            section(CUSTOM_ACTION, stringResource(R.string.island_native_custom_builder), R.drawable.rounded_widgets_24,
                R.string.tasker_picker_custom_elements_section, stringResource(R.string.island_native_custom_hint),
                R.string.island_native_custom_builder, R.string.island_native_custom_hint),
            section(HIDE_ALL_CHOICE, stringResource(R.string.island_native_hide_all), R.drawable.rounded_visibility_off_24,
                nativeSection, stringResource(R.string.island_native_all_hint),
                R.string.island_native_hide_all, R.string.island_native_all_hint),
            section(RESTORE_ALL_CHOICE, stringResource(R.string.island_native_restore_all), R.drawable.rounded_visibility_24,
                nativeSection, titleRes = R.string.island_native_restore_all),
        ) + IslandPresentationAction.entries.map {
            section(it.wire, stringResource(NativeIslandActions.label(it)), NativeIslandActions.icon(it), nativeSection, titleRes = NativeIslandActions.label(it))
        }
        TaskerCatalogPicker(
            title = stringResource(R.string.island_native_choose_action),
            categories = categories,
            selected = choice.takeIf(String::isNotBlank),
            onClose = { pickerOpen = false; if (choice.isEmpty()) onCancel() },
            onSelect = { next ->
                pickerOpen = false
                val operation = when (next) {
                    HIDE_ALL_CHOICE -> IslandPresentationAction.HIDE
                    RESTORE_ALL_CHOICE -> IslandPresentationAction.RESTORE
                    else -> IslandPresentationAction.fromWire(next)
                }
                choice = operation?.wire ?: CUSTOM_ACTION
                target = when {
                    next == HIDE_ALL_CHOICE || next == RESTORE_ALL_CHOICE -> IslandPresentationSources.ALL_ELEMENTS
                    operation == null -> ""
                    IslandPresentationSources.supports(target, operation) -> target
                    operation.requiresSource -> ""
                    else -> IslandPresentationSources.ALL_BUILT_IN
                }
            },
        )
    }

    if (sourceOpen && action != null) {
        val options = (listOf(IslandPresentationSources.ALL_BUILT_IN, IslandPresentationSources.ALL_ELEMENTS) + NativeIslandActions.targets)
            .filter { IslandPresentationSources.supports(it, action) }
            .mapNotNull { id ->
                NativeIslandActions.sourceLabel(id)?.let { label ->
                    resourceSelectionOption(id, label, iconRes = NativeIslandActions.sourceIcon(id))
                }
            }
        NeslandChoiceSheet(
            title = stringResource(R.string.island_native_choose_source),
            titleRes = R.string.island_native_choose_source,
            options = options,
            selected = setOf(target),
            style = SelectionStyle.SINGLE,
            onChoose = { target = it; sourceOpen = false },
            onDismissRequest = { sourceOpen = false },
        )
    }
}
