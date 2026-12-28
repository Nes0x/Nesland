package pl.nes0x.nesland.integration.tasker

import pl.nes0x.taskerislandintegration.tasker.requestPluginQuery
import android.content.Context
import pl.nes0x.nesland.compatibility.CompatibilityRuntime
import android.content.Intent
import android.os.Bundle
import com.joaomgcd.taskerpluginlibrary.TaskerPluginConstants
import net.dinglisch.android.tasker.TaskerPlugin
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.automation.app.AppAutomationCatalog
import pl.nes0x.nesland.integration.automation.app.AppAutomationSetting
import pl.nes0x.nesland.integration.automation.app.AppAutomationValue
import pl.nes0x.taskerislandintegration.tasker.TaskerEventBuffer
import pl.nes0x.taskerislandintegration.tasker.TaskerFields

/** Native Locale/Tasker transport for the explicit App automation catalog. */
internal object AppTaskerProtocol {
    @Volatile private var events: TaskerEventBuffer? = null

    @Synchronized
    private fun pending(): TaskerEventBuffer =
        events ?: TaskerEventBuffer.onAndroid(capacity = 128).also { events = it }

    @Synchronized
    fun resetEvents() { events = null }

    fun isAppBlock(intent: Intent): Boolean =
        intent.getBundleExtra(TaskerPluginConstants.EXTRA_BUNDLE)?.containsKey(AppTaskerFields.BLOCK) == true

    fun read(intent: Intent?): Pair<AppTaskerBlock, Map<String, String>>? {
        val bundle = intent?.getBundleExtra(TaskerPluginConstants.EXTRA_BUNDLE) ?: return null
        val block = AppTaskerBlock.fromWire(bundle.getString(AppTaskerFields.BLOCK)) ?: return null
        if (!TaskerFields.isVersioned(bundle)) return null
        val fields = TaskerFields.read(bundle)
        if (!fields.keys.all(AppTaskerFields.configKeys::contains)) return null
        return block to (fields - AppTaskerFields.TOKEN)
    }

    fun createIntent(context: Context, block: AppTaskerBlock, configuration: Map<String, String>, token: String): Intent {
        val fields = Bundle().apply {
            putString(AppTaskerFields.BLOCK, block.wire)
            // Only value is a variable target. IDs/operation remain an explicit catalog selection.
            TaskerFields.write(this, (configuration - AppTaskerFields.VALUE) + (AppTaskerFields.TOKEN to token))
            val replacements = configuration[AppTaskerFields.VALUE]?.let {
                TaskerFields.write(this, mapOf(AppTaskerFields.VALUE to it))
            } ?: emptyArray()
            TaskerPlugin.Setting.setVariableReplaceKeys(this, replacements)
        }
        val setting = configuration[AppTaskerFields.SETTING]?.let(AppAutomationCatalog::find)
        val operation = AppTaskerOperation.fromWire(configuration[AppTaskerFields.OPERATION])
        val summary = listOfNotNull(
            context.getString(block.title),
            setting?.let { context.getString(it.titleRes) } ?: context.getString(R.string.app_tasker_all_settings),
            operation?.let { context.getString(it.title) },
        ).joinToString(" · ")
        val outputNames = if (block == AppTaskerBlock.EVENT) AppTaskerFields.eventKeys else AppTaskerFields.resultKeys
        return Intent().apply {
            putExtra(TaskerPluginConstants.EXTRA_BUNDLE, fields)
            putExtra(TaskerPluginConstants.EXTRA_STRING_BLURB, summary.take(120))
            TaskerPlugin.addRelevantVariableList(this, outputNames.map { field ->
                val label = when (field) {
                    AppTaskerFields.SETTING -> R.string.app_tasker_var_setting
                    AppTaskerFields.PREVIOUS -> R.string.app_tasker_var_previous
                    else -> R.string.app_tasker_var_value
                }
                "%${AppTaskerFields.PREFIX}$field\n$field\n${context.getString(label)}"
            }.toTypedArray())
            if (!block.isCondition) TaskerPlugin.Setting.requestTimeoutMS(this, 5000)
        }
    }

    fun execute(context: Context, intent: Intent): Bundle? {
        val bundle = requireNotNull(intent.getBundleExtra(TaskerPluginConstants.EXTRA_BUNDLE)) {
            context.getString(R.string.island_tasker_err_configuration)
        }
        return AppAutomationAccess.authorized(
            context, TaskerFields.token(bundle),
            onUnauthorized = { throw IllegalArgumentException(context.getString(R.string.app_tasker_access_denied)) },
        ) {
            val (block, configuration) = requireNotNull(read(intent)) {
                context.getString(R.string.island_tasker_err_configuration)
            }
            val action = if (block.isCondition) TaskerPluginConstants.ACTION_QUERY_CONDITION
                else TaskerPluginConstants.ACTION_FIRE_SETTING
            require(intent.action == action) { context.getString(R.string.island_tasker_err_action) }
            val operation = AppTaskerOperation.fromWire(configuration[AppTaskerFields.OPERATION])
            require(operation != null && operation.supports(block)) { context.getString(R.string.app_tasker_invalid_operation) }
            val settingId = configuration[AppTaskerFields.SETTING].orEmpty()
            val setting = AppAutomationCatalog.find(settingId)
            val allChanges = block == AppTaskerBlock.EVENT && operation == AppTaskerOperation.ANY && settingId.isEmpty()
            require(allChanges || setting != null) { context.getString(R.string.app_tasker_unknown_setting) }
            val normalized = if (operation.needsValue) {
                val value = requireNotNull(configuration[AppTaskerFields.VALUE]) { context.getString(R.string.app_tasker_invalid_value) }
                normalize(context, requireNotNull(setting), value)
            } else null
            if (CompatibilityRuntime.isPaused(context)) {
                if (block.isCondition) return@authorized null
                throw IllegalArgumentException(context.getString(R.string.app_tasker_change_failed))
            }
            when (block) {
                AppTaskerBlock.ACTION -> command(context, requireNotNull(setting), operation, normalized)
                AppTaskerBlock.STATE -> state(context, requireNotNull(setting), operation, normalized)
                AppTaskerBlock.EVENT -> event(settingId, operation, normalized, intent)
            }
        }
    }

    private fun normalize(context: Context, setting: AppAutomationSetting, raw: String): String =
        runCatching { setting.normalize(raw) }.getOrElse { throw IllegalArgumentException(context.getString(R.string.app_tasker_invalid_value)) }

    private fun command(context: Context, setting: AppAutomationSetting, operation: AppTaskerOperation, value: String?): Bundle {
        if (operation != AppTaskerOperation.READ) {
            require(setting.canWrite) { context.getString(R.string.app_tasker_not_writable) }
        }
        val actual = runCatching {
            when (operation) {
                AppTaskerOperation.READ -> setting.read(context)
                AppTaskerOperation.SET -> setting.write(context, requireNotNull(value))
                AppTaskerOperation.TOGGLE -> {
                    require(setting.type == AppAutomationValue.Bool)
                    val enabled = setting.normalize(setting.read(context)).toBooleanStrict()
                    setting.write(context, (!enabled).toString())
                }
                else -> error("Invalid action")
            }
        }.getOrElse { throw IllegalArgumentException(context.getString(R.string.app_tasker_change_failed)) }
        return result(setting.id, actual)
    }

    private fun state(context: Context, setting: AppAutomationSetting, operation: AppTaskerOperation, expected: String?): Bundle? {
        val actual = runCatching { setting.normalize(setting.read(context)) }.getOrNull() ?: return null
        return if (operation.matches(actual, expected)) result(setting.id, actual) else null
    }

    private fun event(settingId: String, operation: AppTaskerOperation, expected: String?, intent: Intent): Bundle? {
        val scopedNonce = TaskerPlugin.Event.retrievePassThroughData(intent)?.getString(AppTaskerFields.NONCE) ?: return null
        val nonce = currentCompatibilityNonce(CompatibilityRuntime.epoch, scopedNonce) ?: return null
        val record = events?.get(nonce)?.let { AppSettingChange.fromFields(it) } ?: return null
        if (!record.matches(settingId, operation, expected)) return null
        return output(record.fields())
    }

    private fun result(settingId: String, value: String): Bundle =
        output(mapOf(AppTaskerFields.SETTING to settingId, AppTaskerFields.VALUE to value))

    private fun output(fields: Map<String, String>) = Bundle().apply {
        fields.forEach { (name, value) -> putString("%${AppTaskerFields.PREFIX}$name", value) }
    }

    /** Query requests carry a nonce only, never setting data or the authorization token. */
    fun emit(context: Context, changes: List<AppSettingChange>) {
        val epoch = CompatibilityRuntime.epoch
        if (!AppAutomationAccess.isEnabled(context) || changes.isEmpty() || CompatibilityRuntime.isPaused(context)) return
        changes.forEach { change ->
            if (CompatibilityRuntime.isPaused(context) || CompatibilityRuntime.epoch != epoch) return
            request(context, AppTaskerBlock.EVENT, compatibilityEventNonce(epoch, pending().add(change.fields())))
        }
        if (!CompatibilityRuntime.isPaused(context) && CompatibilityRuntime.epoch == epoch) request(context, AppTaskerBlock.STATE)
    }

    fun refreshStates(context: Context) {
        if (!CompatibilityRuntime.isPaused(context)) request(context, AppTaskerBlock.STATE)
    }

    private fun request(context: Context, block: AppTaskerBlock, nonce: String? = null) {
        requestPluginQuery(context, block.activity, AppTaskerFields.NONCE, nonce)
    }
}
