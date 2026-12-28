package pl.nes0x.nesland.integration.automation.app

import androidx.annotation.StringRes

/** Stable wire values, independent of Tasker forms and Android preference storage. */
data class AppAutomationChoice(val wire: String, @StringRes val labelRes: Int? = null)

sealed interface AppAutomationValue {
    fun normalize(raw: String): String

    data object Bool : AppAutomationValue {
        override fun normalize(raw: String): String = when (raw.trim().lowercase()) {
            "true", "1", "on" -> "true"
            "false", "0", "off" -> "false"
            else -> throw IllegalArgumentException()
        }
    }

    data class IntRange(val min: Int, val max: Int) : AppAutomationValue {
        override fun normalize(raw: String): String =
            raw.trim().toIntOrNull()?.takeIf { it in min..max }?.toString()
                ?: throw IllegalArgumentException()
    }

    data class LongRange(val min: Long, val max: Long) : AppAutomationValue {
        override fun normalize(raw: String): String =
            raw.trim().toLongOrNull()?.takeIf { it in min..max }?.toString()
                ?: throw IllegalArgumentException()
    }

    data class FloatRange(val min: Float, val max: Float, val zeroIsAuto: Boolean = false) : AppAutomationValue {
        override fun normalize(raw: String): String =
            raw.trim().toFloatOrNull()?.takeIf {
                it.isFinite() && (it in min..max || (zeroIsAuto && it == 0f))
            }?.let { if (it == 0f) "0.0" else it.toString() } ?: throw IllegalArgumentException()
    }

    data class Choice(val options: List<AppAutomationChoice>) : AppAutomationValue {
        override fun normalize(raw: String): String =
            options.firstOrNull { it.wire.equals(raw.trim(), ignoreCase = true) }?.wire
                ?: throw IllegalArgumentException()
    }

    data class Text(val maxLength: Int, private val validator: (String) -> Boolean = { true }) : AppAutomationValue {
        override fun normalize(raw: String): String =
            raw.takeIf { it.length <= maxLength && !it.startsWith('%') && validator(it) }
                ?: throw IllegalArgumentException()
    }
}
