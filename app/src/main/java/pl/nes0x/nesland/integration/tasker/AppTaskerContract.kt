package pl.nes0x.nesland.integration.tasker

import androidx.annotation.StringRes
import pl.nes0x.nesland.R

/** Native App block contract; independent from the shared Island/companion protocol. */
enum class AppTaskerBlock(val wire: String, @StringRes val title: Int, val activityName: String) {
    ACTION("action", R.string.app_tasker_label_action, "EditAppAction"),
    STATE("state", R.string.app_tasker_label_state, "EditAppState"),
    EVENT("event", R.string.app_tasker_label_event, "EditAppEvent");

    val activity: String get() = "pl.nes0x.nesland.integration.tasker." + activityName
    val isCondition: Boolean get() = this != ACTION

    companion object {
        fun fromWire(value: String?) = entries.firstOrNull { it.wire == value }
    }
}

internal enum class AppTaskerOperation(val wire: String, @StringRes val title: Int) {
    SET("set", R.string.app_tasker_set),
    TOGGLE("toggle", R.string.app_tasker_toggle),
    READ("read", R.string.app_tasker_read),
    EQUALS("equals", R.string.app_tasker_equals),
    NOT_EQUALS("not_equals", R.string.app_tasker_not_equals),
    ANY("any", R.string.app_tasker_any);

    fun supports(block: AppTaskerBlock): Boolean = when (block) {
        AppTaskerBlock.ACTION -> this in listOf(SET, TOGGLE, READ)
        AppTaskerBlock.STATE -> this in listOf(EQUALS, NOT_EQUALS)
        AppTaskerBlock.EVENT -> this in listOf(ANY, EQUALS)
    }

    val needsValue: Boolean get() = this == SET || this == EQUALS || this == NOT_EQUALS
    fun matches(actual: String, expected: String?): Boolean = when (this) {
        ANY -> true
        EQUALS -> actual == expected
        NOT_EQUALS -> actual != expected
        else -> false
    }

    companion object {
        fun fromWire(value: String?) = entries.firstOrNull { it.wire == value }
    }
}

internal object AppTaskerFields {
    const val BLOCK = "nesland_app_block"
    const val SETTING = "setting"
    const val OPERATION = "operation"
    const val VALUE = "value"
    const val PREVIOUS = "previous"
    const val TOKEN = "token"
    const val NONCE = "nesland_app_nonce"
    const val PREFIX = "nesland_app_"
    val configKeys = setOf(SETTING, OPERATION, VALUE, TOKEN)
    val resultKeys = listOf(SETTING, VALUE)
    val eventKeys = resultKeys + PREVIOUS
}

internal data class AppSettingChange(val setting: String, val previous: String, val value: String) {
    fun fields(): Map<String, String> = mapOf(
        AppTaskerFields.SETTING to setting,
        AppTaskerFields.VALUE to value,
        AppTaskerFields.PREVIOUS to previous,
    )

    fun matches(settingFilter: String, operation: AppTaskerOperation, expected: String?): Boolean =
        (settingFilter.isEmpty() || setting == settingFilter) && operation.matches(value, expected)

    companion object {
        fun fromFields(fields: Map<String, String>): AppSettingChange? {
            val setting = fields[AppTaskerFields.SETTING] ?: return null
            val previous = fields[AppTaskerFields.PREVIOUS] ?: return null
            val value = fields[AppTaskerFields.VALUE] ?: return null
            return AppSettingChange(setting, previous, value)
        }
    }
}
