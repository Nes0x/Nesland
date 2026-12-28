package pl.nes0x.nesland.integration.tasker

import pl.nes0x.taskerislandintegration.tasker.requestPluginQuery
import pl.nes0x.nesland.integration.api.IslandApiAccess

import android.content.Context
import pl.nes0x.nesland.compatibility.CompatibilityRuntime
import pl.nes0x.nesland.integration.api.IslandEventContract
import android.content.Intent
import android.os.Bundle
import android.os.Parcel
import com.joaomgcd.taskerpluginlibrary.TaskerPluginConstants
import pl.nes0x.nesland.BuildConfig
import pl.nes0x.nesland.R
import net.dinglisch.android.tasker.TaskerPlugin
import pl.nes0x.taskerislandintegration.tasker.TaskerEventBuffer
import pl.nes0x.nesland.integration.island.IslandLifecycleEvents
import pl.nes0x.nesland.integration.island.IslandLifecycleGesture
import pl.nes0x.nesland.integration.island.IslandLifecycleSource
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.CardEventData
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.MAX_TASKER_RESULT_BYTES
import pl.nes0x.islandkit.cards.configuration.parseConfiguration
import pl.nes0x.islandkit.cards.configuration.stringValue
import pl.nes0x.islandkit.cards.configuration.targetKey
import pl.nes0x.islandkit.cards.configuration.validation.actionLabelResource
import pl.nes0x.islandkit.cards.configuration.validation.configurationMode
import pl.nes0x.islandkit.cards.configuration.validation.modeLabelResource
import pl.nes0x.nesland.integration.cards.CardEntries
import pl.nes0x.nesland.integration.cards.CardStore
import pl.nes0x.nesland.integration.host.IslandApiRuntime
import pl.nes0x.nesland.integration.host.NativeIslandActions
import pl.nes0x.nesland.integration.host.NeslandInProcessHostAdapter
import pl.nes0x.taskerislandintegration.tasker.IslandQueryType
import pl.nes0x.taskerislandintegration.tasker.TaskerBlock
import pl.nes0x.taskerislandintegration.tasker.TaskerEventFilter
import pl.nes0x.taskerislandintegration.tasker.TaskerBlockType
import pl.nes0x.taskerislandintegration.tasker.TaskerFields

/** Locale/Tasker plugin protocol shared by Tasker, MacroDroid, Automate and similar hosts. */
object NeslandTaskerProtocol {
    private const val EVENT_NONCE = "nesland_nonce"
    internal const val BLOCK_KEY = "nesland_block"
    internal const val MIGRATED_OUTPUT_KEY = "nesland_legacy_output"
    private const val PREFIX = "nesland_"
    private const val LEGACY_PREFIX = "ti_"

    internal fun usesMigratedOutputs(intent: Intent?): Boolean =
        intent?.getBundleExtra(TaskerPluginConstants.EXTRA_BUNDLE)?.getBoolean(MIGRATED_OUTPUT_KEY, false) == true

    internal fun outputPrefix(migrated: Boolean): String = if (migrated) LEGACY_PREFIX else PREFIX
    private const val EVENT_FIELD = IslandEventContract.GESTURE
    private val eventKeys = IslandEventContract.fields
    private val variableResources = mapOf(
        "delivery" to R.string.island_tasker_var_delivery,
        "feedback" to R.string.island_tasker_var_feedback,
        "installed" to R.string.island_tasker_var_installed,
        "connected" to R.string.island_tasker_var_connected,
        "version" to R.string.island_tasker_var_version,
        "isfork" to R.string.island_tasker_var_fork,
        "active" to R.string.island_tasker_var_active,
        "items()" to R.string.island_tasker_var_items,
        "kind" to R.string.island_tasker_var_kind,
        "key" to R.string.island_tasker_var_key,
        "gesture" to R.string.island_tasker_var_gesture,
        "id" to R.string.island_tasker_var_id,
        "value" to R.string.island_tasker_var_value,
        "data" to R.string.island_tasker_var_data,
    )

    fun activity(block: TaskerBlock): String = "pl.nes0x.nesland.integration.tasker.Edit${if (block == TaskerBlock.AnyEvent) "IslandEvent" else block.name}"

    fun eventVariableHelp(context: Context, migrated: Boolean = false): String = eventKeys.joinToString("\n") { name ->
        "%${outputPrefix(migrated)}$name · ${context.getString(variableResources.getValue(name))}"
    }

    private fun configurationBundle(block: TaskerBlock, configuration: IslandConfiguration, migrated: Boolean) = Bundle().apply {
        putString(BLOCK_KEY, block.name)
        if (migrated) putBoolean(MIGRATED_OUTPUT_KEY, true)
        TaskerPlugin.Setting.setVariableReplaceKeys(this, TaskerFields.write(this, configuration))
    }

    fun createConfigurationIntent(
        context: Context,
        block: TaskerBlock,
        configuration: IslandConfiguration,
        migrated: Boolean = false,
    ): Intent {
        val fields = configurationBundle(block, configuration, migrated)
        val query = IslandQueryType.from(configuration).takeIf { block == TaskerBlock.IslandQuery }
        val outputs = when {
            block == TaskerBlock.IslandQuery -> listOfNotNull(query?.output)
            block.type == TaskerBlockType.EVENT -> eventKeys
            block.type == TaskerBlockType.STATE -> listOf(block.operation)
            else -> listOf("delivery", "feedback")
        }
        val title = context.getString(block.label)
        val operation = when (block) {
            TaskerBlock.IslandAction -> configuration.stringValue(CardCommand.FIELD).takeIf { it.isNotBlank() }
                ?.let { action -> NativeIslandActions.action(configuration)?.let { context.getString(NativeIslandActions.label(it)) }
                    ?: actionLabelResource(action)?.let(context::getString) ?: action }
                ?: modeLabelResource(configurationMode(context, configuration))?.let(context::getString).orEmpty()
            TaskerBlock.IslandQuery -> query?.let { context.getString(it.label) }.orEmpty()
            TaskerBlock.AnyEvent -> configuration.stringValue(EVENT_FIELD).takeIf { it.isNotBlank() }?.let { gesture ->
                (IslandLifecycleGesture.fromWire(gesture)?.title ?: TaskerEventFilter.fromGesture(gesture)?.label)
                    ?.let(context::getString) ?: gesture
            }.orEmpty()
            else -> configuration.stringValue(EVENT_FIELD)
        }
        val kind = configuration.stringValue("kind")
        val type = modeLabelResource(kind)?.let(context::getString) ?: kind
        val key = configuration.stringValue("key")
        val keyLabel = if (block == TaskerBlock.AnyEvent && IslandLifecycleEvents.isLifecycleFilter(configuration, EVENT_FIELD)) {
            IslandLifecycleSource.fromPlugin(key)?.label?.let(context::getString) ?: key
        } else key
        val nativeSource = NativeIslandActions.action(configuration)?.let {
            NativeIslandActions.sourceLabel(configuration.stringValue(NativeIslandActions.SOURCE_FIELD))?.let(context::getString)
        }
        val summary = listOf(title, operation, type.takeUnless { it == operation }.orEmpty(), nativeSource.orEmpty(), keyLabel, configuration.stringValue("id"))
            .filter { it.isNotBlank() }
        return Intent().apply {
            putExtra(TaskerPluginConstants.EXTRA_BUNDLE, fields)
            putExtra(TaskerPluginConstants.EXTRA_STRING_BLURB, summary.joinToString(" · ").take(120))
            TaskerPlugin.addRelevantVariableList(this, relevantVariables(context, outputs, outputPrefix(migrated)))
            if (block.type !in setOf(TaskerBlockType.EVENT, TaskerBlockType.STATE)) {
                TaskerPlugin.Setting.requestTimeoutMS(this, 5000)
            }
        }
    }

    fun fitsTaskerResultBudget(intent: Intent): Boolean {
        val parcel = Parcel.obtain()
        return try {
            intent.writeToParcel(parcel, 0)
            parcel.dataSize() <= MAX_TASKER_RESULT_BYTES
        } finally {
            parcel.recycle()
        }
    }

    private fun relevantVariables(context: Context, outputs: List<String>, prefix: String): Array<String> =
        outputs.map { output ->
            val description = context.getString(
            requireNotNull(variableResources[output]) { context.getString(R.string.island_tasker_err_unknown_var, output) },
        )
            "%$prefix$output\n$output\n$description"
        }.toTypedArray()

    fun read(intent: Intent?): Pair<TaskerBlock, IslandConfiguration>? {
        val bundle = intent?.getBundleExtra(TaskerPluginConstants.EXTRA_BUNDLE) ?: return null
        val block = TaskerBlock.entries.firstOrNull { it.name == bundle.getString(BLOCK_KEY) } ?: return null
        return block to TaskerFields.read(bundle)
    }

    private fun request(context: Context, block: TaskerBlock, nonce: String? = null) {
        requestPluginQuery(context, activity(block), EVENT_NONCE, nonce)
    }

    fun notifyStateChanged(context: Context, block: TaskerBlock) {
        require(block.type == TaskerBlockType.STATE)
        if (!CompatibilityRuntime.isPaused(context)) request(context, block)
    }

    private val pending by lazy { TaskerEventBuffer.onAndroid(capacity = 32) }
    // Activity bursts must not evict pending custom-element events.
    private val lifecyclePending by lazy { TaskerEventBuffer.onAndroid(capacity = 32) }

    fun emit(context: Context, kind: String, key: String, gesture: String, identifier: String, value: String, data: String) =
        emit(context, CardEventData(kind, key, gesture, identifier, value, data))

    fun emit(context: Context, event: CardEventData) {
        val epoch = CompatibilityRuntime.epoch
        if (CompatibilityRuntime.isPaused(context)) return
        val buffer = if (event.kind == IslandLifecycleEvents.KIND) lifecyclePending else pending
        val nonce = compatibilityEventNonce(epoch, buffer.add(event.fields()))
        if (!CompatibilityRuntime.isPaused(context) && CompatibilityRuntime.epoch == epoch) {
            request(context, TaskerBlock.AnyEvent, nonce)
        }
    }

    private fun eventResult(context: Context, configuration: IslandConfiguration, intent: Intent, prefix: String): Bundle? {
        if (CompatibilityRuntime.isPaused(context)) return null
        val scopedNonce = TaskerPlugin.Event.retrievePassThroughData(intent)?.getString(EVENT_NONCE) ?: return null
        val nonce = currentCompatibilityNonce(CompatibilityRuntime.epoch, scopedNonce) ?: return null
        val buffer = if (IslandLifecycleEvents.isLifecycleFilter(configuration, EVENT_FIELD)) lifecyclePending else pending
        val entry = buffer[nonce] ?: return null
        if (!IslandLifecycleEvents.matches(configuration, entry, EVENT_FIELD)) return null
        return Bundle().apply {
            entry.forEach { (name, value) -> putString("%$prefix$name", value) }
        }
    }

    fun execute(context: Context, intent: Intent): Bundle? {
        val bundle = requireNotNull(intent.getBundleExtra(TaskerPluginConstants.EXTRA_BUNDLE)) {
            context.getString(R.string.island_tasker_err_configuration)
        }
        require(IslandApiAccess.isAuthorized(context, TaskerFields.token(bundle)?.takeIf(String::isNotBlank))) {
            context.getString(R.string.island_tasker_err_token)
        }
        val (block, configuration) = requireNotNull(read(intent)) {
            context.getString(R.string.island_tasker_err_configuration)
        }
        val condition = block.type == TaskerBlockType.EVENT || block.type == TaskerBlockType.STATE
        require(intent.action == if (condition) TaskerPluginConstants.ACTION_QUERY_CONDITION else TaskerPluginConstants.ACTION_FIRE_SETTING) {
            context.getString(R.string.island_tasker_err_action)
        }
        val prefix = outputPrefix(usesMigratedOutputs(intent))
        return when (block.type) {
            TaskerBlockType.EVENT -> eventResult(context, configuration, intent, prefix)
            TaskerBlockType.QUERY, TaskerBlockType.STATE -> queryResult(context, block, configuration, prefix)
            TaskerBlockType.COMMAND -> commandResult(context, block, configuration, prefix)
        }
    }

    private fun commandResult(context: Context, block: TaskerBlock, configuration: IslandConfiguration, prefix: String): Bundle {
        val cleaned = configuration - "token"
        val effective = if (block == TaskerBlock.Json) {
            parseConfiguration(context, cleaned.stringValue("json")) - "token"
        } else if (block == TaskerBlock.IslandAction && NativeIslandActions.action(cleaned) != null) {
            cleaned
        } else {
            TaskerFields.resolvedAction(context, cleaned, nativePresentationEnabled = true)
        }
        val result = NeslandInProcessHostAdapter.handle(context, effective)
        return Bundle().apply {
            putString("%${prefix}delivery", result.deliveryCode())
            putString("%${prefix}feedback", result.message(context))
        }
    }

    private fun queryResult(context: Context, block: TaskerBlock, configuration: IslandConfiguration, prefix: String): Bundle? {
        val operation = if (block == TaskerBlock.IslandQuery) {
            requireNotNull(IslandQueryType.from(configuration)) {
                context.getString(R.string.island_tasker_err_query)
            }.operation
        } else block.operation
        val kindFilter = configuration.stringValue("kind")
        val now = System.currentTimeMillis()
        fun activeKeys(): List<String> = if (CompatibilityRuntime.isPaused(context)) emptyList() else CardEntries.kinds.asSequence()
            .filter { kindFilter.isBlank() || it == kindFilter }
            .flatMap { kind -> CardStore.load(context, kind).filter { CardEntries.isLive(it, now) }.map { it.stringValue("key") } }
            .toList()
        return Bundle().apply {
            if (operation == "items") {
                activeKeys().forEachIndexed { index, key -> putString("%${prefix}items${index + 1}", key) }
            } else {
                val value = when (operation) {
                    "installed" -> "true"
                    "connected" -> IslandApiRuntime.connected.toString()
                    "version" -> BuildConfig.VERSION_NAME
                    "isfork" -> "true"
                    "active" -> (targetKey(configuration) in activeKeys()).toString()
                    else -> error(context.getString(R.string.island_tasker_err_query))
                }
                val output = taskerQueryValue(block.type, value) ?: return null
                putString("%${prefix}$operation", output)
            }
        }
    }
}

/** States return an unsatisfied condition for false, while query actions still return false as data. */
internal fun taskerQueryValue(type: TaskerBlockType, value: String): String? =
    value.takeIf { type != TaskerBlockType.STATE || it == "true" }
