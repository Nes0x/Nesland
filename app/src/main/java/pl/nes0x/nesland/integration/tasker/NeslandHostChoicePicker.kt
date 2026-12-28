package pl.nes0x.nesland.integration.tasker

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.res.painterResource
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.CardEvent
import pl.nes0x.islandkit.cards.configuration.CardEventCategory
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.island.IslandLifecycleGesture
import pl.nes0x.nesland.integration.island.IslandLifecycleGroup
import pl.nes0x.nesland.ui.design.NeslandNavRow
import pl.nes0x.nesland.ui.shell.NeslandDockRow
import pl.nes0x.nesland.ui.shell.NeslandDockSurface
import pl.nes0x.taskerislandintegration.design.HostChoiceOption
import pl.nes0x.taskerislandintegration.design.HostChoiceRequest
import pl.nes0x.taskerislandintegration.design.HostChoiceScope
import pl.nes0x.taskerislandintegration.design.LocalHostChoicePicker
import pl.nes0x.taskerislandintegration.tasker.LocalTaskerPluginFooter
import pl.nes0x.taskerislandintegration.tasker.TaskerPluginFooter
import pl.nes0x.taskerislandintegration.tasker.IslandQueryType

/** Classification is presentation-only; unknown future choices remain visible in Other. */
internal fun nativeChoiceCategory(scope: HostChoiceScope, value: String): Int = when (scope) {
    HostChoiceScope.BUILDER_MODE -> when (value) {
        CardCommand.MODE -> R.string.tasker_picker_commands
        CardKind.ITEM.wire, CardKind.BRIEF.wire, CardKind.OPTION.wire, CardKind.ATTACH.wire -> R.string.tasker_picker_elements
        else -> R.string.tasker_picker_other
    }
    HostChoiceScope.BUILDER_COMMAND -> when (CardCommand.fromWire(value)) {
        CardCommand.EXPAND, CardCommand.COLLAPSE, CardCommand.PEEK, CardCommand.DISMISS -> R.string.tasker_picker_visibility
        CardCommand.REMOVE, CardCommand.CLEAR, CardCommand.BATCH, CardCommand.REPUBLISH,
        CardCommand.KEEP_ALIVE -> R.string.tasker_picker_manage_elements
        CardCommand.OPEN_APP -> R.string.tasker_picker_apps
        else -> R.string.tasker_picker_other
    }
    HostChoiceScope.ISLAND_EVENT -> IslandLifecycleGesture.fromWire(value)?.let { nativeLifecycleCategory(it.group) } ?: when {
        CardEvent.fromWire(value) == CardEvent.ANY -> R.string.tasker_picker_any_event
        CardEvent.fromWire(value)?.category == CardEventCategory.GESTURE -> R.string.tasker_picker_interactions
        CardEvent.fromWire(value)?.category == CardEventCategory.LIFECYCLE -> R.string.tasker_picker_element_lifecycle
        else -> R.string.tasker_picker_other
    }
    HostChoiceScope.ISLAND_QUERY -> when (IslandQueryType.entries.firstOrNull { it.name == value }) {
        IslandQueryType.Active, IslandQueryType.Items -> R.string.tasker_picker_elements
        IslandQueryType.Connected, IslandQueryType.Version, IslandQueryType.Installed, IslandQueryType.Fork -> R.string.tasker_picker_host
        else -> R.string.tasker_picker_other
    }
}

internal fun nativeLifecycleCategory(group: IslandLifecycleGroup): Int = when (group) {
    IslandLifecycleGroup.ISLAND -> R.string.tasker_picker_island_events
    IslandLifecycleGroup.SOURCES -> R.string.tasker_picker_builtin_sources
    IslandLifecycleGroup.INTERACTION -> R.string.tasker_picker_builtin_interactions
    IslandLifecycleGroup.VISIBILITY -> R.string.tasker_picker_builtin_visibility
    IslandLifecycleGroup.ANY -> R.string.tasker_picker_builtin_any
}

internal fun nativeChoiceSection(scope: HostChoiceScope, value: String): Int? =
    if (scope != HostChoiceScope.ISLAND_EVENT) null
    else if (IslandLifecycleGesture.fromWire(value) != null) R.string.tasker_picker_builtin_elements_section
    else R.string.tasker_picker_custom_elements_section

/** Wildcard cards lead their own sections; every other choice keeps its catalog order. */
internal fun orderNativeChoices(scope: HostChoiceScope, choices: List<HostChoiceOption>): List<HostChoiceOption> =
    if (scope != HostChoiceScope.ISLAND_EVENT) choices else choices.sortedBy {
        when (nativeChoiceCategory(scope, it.value)) {
            R.string.tasker_picker_any_event, R.string.tasker_picker_builtin_any -> 0
            else -> 1
        }
    }

@Composable
internal fun NeslandHostChoicePicker(request: HostChoiceRequest) {
    val selected = request.choices.firstOrNull { it.value == request.selected }
    var open by rememberSaveable { mutableStateOf(false) }
    NeslandNavRow(
        title = request.title,
        titleRes = request.titleRes,
        iconRes = when (request.scope) {
            HostChoiceScope.ISLAND_EVENT -> R.drawable.rounded_event_24
            HostChoiceScope.BUILDER_COMMAND -> R.drawable.rounded_bolt_24
            else -> R.drawable.rounded_settings_24
        },
        description = selected?.label ?: request.selected.takeIf(String::isNotBlank) ?: stringResource(R.string.tasker_picker_choose_option),
        onClick = { open = true },
    )
    if (open) {
        val categories = orderNativeChoices(request.scope, request.choices).groupBy {
            nativeChoiceSection(request.scope, it.value) to nativeChoiceCategory(request.scope, it.value)
        }.map { (group, choices) ->
            val (section, resource) = group
            TaskerPickerCategory(
                key = "$section:$resource",
                sectionTitleRes = section,
                title = stringResource(resource),
                titleRes = resource,
                summaryRes = categoryDescription(resource),
                items = choices.map { TaskerPickerItem(it.value, it.label, it.description, nativeChoiceIcon(request.scope, it.value), titleRes = it.labelRes, summaryRes = it.descriptionRes) },
                summary = categoryDescription(resource)?.let { stringResource(it) },
                iconRes = taskerCategoryIcon(resource),
            )
        }
        TaskerCatalogPicker(request.title, categories, request.selected, onSelect = {
            open = false
            request.onSelected(it)
        }, onClose = { open = false }, titleRes = request.titleRes)
    }
}

private fun categoryDescription(resource: Int): Int? = when (resource) {
    R.string.tasker_picker_commands -> R.string.tasker_picker_commands_summary
    R.string.tasker_picker_elements -> R.string.tasker_picker_elements_summary
    R.string.tasker_picker_visibility -> R.string.tasker_picker_visibility_summary
    R.string.tasker_picker_manage_elements -> R.string.tasker_picker_manage_summary
    R.string.tasker_picker_apps -> R.string.tasker_picker_apps_summary
    R.string.tasker_picker_island_events -> R.string.tasker_picker_island_events_summary
    R.string.tasker_picker_builtin_sources -> R.string.tasker_picker_builtin_sources_summary
    R.string.tasker_picker_builtin_interactions -> R.string.tasker_picker_builtin_interactions_summary
    R.string.tasker_picker_builtin_visibility -> R.string.tasker_picker_builtin_visibility_summary
    R.string.tasker_picker_builtin_any -> R.string.tasker_picker_builtin_any_summary
    R.string.tasker_picker_any_event -> R.string.tasker_picker_any_event_summary
    R.string.tasker_picker_interactions -> R.string.tasker_picker_interactions_summary
    R.string.tasker_picker_element_lifecycle -> R.string.tasker_picker_element_lifecycle_summary
    R.string.tasker_picker_host -> R.string.tasker_picker_host_summary
    else -> null
}

/** Applied only inside Nesland's automation-host Activity, not in the built-in Creator. */
@Composable
internal fun NeslandTaskerPresentation(content: @Composable () -> Unit) {
    val picker: @Composable (HostChoiceRequest) -> Unit = { NeslandHostChoicePicker(it) }
    val footer: @Composable (TaskerPluginFooter) -> Unit = { actions ->
        NeslandDockSurface {
            NeslandDockRow {
                IconButton(modifier = Modifier.translationEditTarget(R.string.action_cancel), onClick = actions.onCancel) {
                    Icon(painterResource(R.drawable.rounded_close_24), stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = actions.onSave,
                    enabled = actions.enabled,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(actions.saveLabel)
                }
            }
        }
    }
    CompositionLocalProvider(
        LocalHostChoicePicker provides picker,
        LocalTaskerPluginFooter provides footer,
        content = content,
    )
}
