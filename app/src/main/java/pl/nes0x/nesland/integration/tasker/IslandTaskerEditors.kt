package pl.nes0x.nesland.integration.tasker

import pl.nes0x.nesland.integration.api.IslandApiAccess

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import pl.nes0x.nesland.R
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.nesland.integration.builder.CardStudioScreen
import pl.nes0x.nesland.integration.cards.CardEntries
import pl.nes0x.nesland.integration.cards.CardExport
import pl.nes0x.nesland.integration.island.IslandLifecycleEvents
import pl.nes0x.taskerislandintegration.tasker.IslandQueryType
import pl.nes0x.taskerislandintegration.tasker.TaskerBlock
import pl.nes0x.taskerislandintegration.tasker.TaskerPluginForm

/** Shared save path for every Nesland plugin editor. */
internal object TaskerEditorSupport {
    fun readPrevious(activity: ComponentActivity): Pair<TaskerBlock, IslandConfiguration>? =
        if (PluginHosts.isEditorCaller(activity.callingPackage)) {
            runCatching { NeslandTaskerProtocol.read(activity.intent) }.getOrNull()
        } else null

    fun usesMigratedOutputs(activity: ComponentActivity): Boolean =
        PluginHosts.isEditorCaller(activity.callingPackage) &&
            runCatching { NeslandTaskerProtocol.usesMigratedOutputs(activity.intent) }.getOrDefault(false)

    fun save(activity: ComponentActivity, block: TaskerBlock, configuration: IslandConfiguration) {
        // Only a Locale/Tasker plugin host may receive the access token.
        if (!PluginHosts.isEditorCaller(activity.callingPackage)) {
            activity.setResult(Activity.RESULT_CANCELED)
            activity.finish()
            return
        }
        val withToken = (configuration - "token") + ("token" to IslandApiAccess.token(activity))
        val intent = NeslandTaskerProtocol.createConfigurationIntent(activity, block, withToken, usesMigratedOutputs(activity))
        if (!NeslandTaskerProtocol.fitsTaskerResultBudget(intent)) {
            Toast.makeText(activity, R.string.island_tasker_size_reduce, Toast.LENGTH_SHORT).show()
            return
        }
        activity.setResult(Activity.RESULT_OK, intent)
        activity.finish()
    }
}

abstract class TaskerEditorActivity(private val block: TaskerBlock) : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val previous = TaskerEditorSupport.readPrevious(this)?.takeIf { it.first == block }?.second.orEmpty()
        val migrated = TaskerEditorSupport.usesMigratedOutputs(this)
        setContent {
            EssentialsTheme(pitchBlackTheme = false) {
                NeslandTaskerPresentation {
                    if (block == TaskerBlock.IslandAction) {
                        NativeIslandActionEditor(
                            initial = previous,
                            onCancel = { finish() },
                            onSave = { configuration -> TaskerEditorSupport.save(this, block, configuration) },
                        )
                    } else {
                        var builderJson by remember { mutableStateOf<String?>(null) }
                        val json = builderJson
                        if (block == TaskerBlock.Json && json != null) {
                            CardStudioScreen(
                                initialJson = json,
                                onClose = { builderJson = null },
                                onSave = { configuration ->
                                    TaskerEditorSupport.save(this, block, mapOf("json" to CardExport.compact(configuration)))
                                },
                            )
                        } else {
                            TaskerPluginForm(
                                block = block,
                                initial = previous,
                                variablePrefix = "%${NeslandTaskerProtocol.outputPrefix(migrated)}",
                                saveLabel = stringResource(R.string.action_save),
                                eventVariableHelp = remember { NeslandTaskerProtocol.eventVariableHelp(this, migrated) },
                                eventField = "gesture",
                                availableKinds = CardEntries.kinds,
                                hostEventOptions = IslandLifecycleEvents.editorOptions,
                                availableQueries = setOf(
                                    IslandQueryType.Connected,
                                    IslandQueryType.Version,
                                    IslandQueryType.Active,
                                    IslandQueryType.Items,
                                ),
                                onCancel = { finish() },
                                onOpenBuilder = if (block == TaskerBlock.Json) {
                                    { text -> builderJson = text.trim().takeUnless { it == "{}" }.orEmpty() }
                                } else null,
                                onSave = { configuration -> TaskerEditorSupport.save(this, block, configuration) },
                            )
                        }
                    }
                }
            }
        }
    }
}

class EditIslandAction : TaskerEditorActivity(TaskerBlock.IslandAction)
class EditJson : TaskerEditorActivity(TaskerBlock.Json)
class EditIslandQuery : TaskerEditorActivity(TaskerBlock.IslandQuery)
class EditIslandEvent : TaskerEditorActivity(TaskerBlock.AnyEvent)
class EditInstalledState : TaskerEditorActivity(TaskerBlock.InstalledState)
class EditConnectedState : TaskerEditorActivity(TaskerBlock.ConnectedState)
class EditForkState : TaskerEditorActivity(TaskerBlock.ForkState)
class EditActiveState : TaskerEditorActivity(TaskerBlock.ActiveState)
