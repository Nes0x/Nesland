package pl.nes0x.nesland.haptics

import kotlin.math.roundToInt

enum class IslandHapticType(val wire: String) {
    DEFAULT("default"),
    SUBTLE("subtle"),
    TICK("tick"),
    CLICK("click"),
    DOUBLE("double"),
    STRONG("strong"),
    RUMBLE("rumble");

    companion object {
        fun fromWire(raw: String?): IslandHapticType =
            entries.firstOrNull { it.wire == raw?.trim()?.lowercase() } ?: DEFAULT
        val selectable: List<IslandHapticType> = entries.filter { it != DEFAULT }
    }
}

enum class IslandHapticOverrideMode { DEFAULT, DISABLED, CUSTOM }

/** One override layer. [DEFAULT] inherits the parent layer, [DISABLED] silences it, [CUSTOM] overrides it. */
data class IslandHapticOverride(
    val mode: IslandHapticOverrideMode = IslandHapticOverrideMode.DEFAULT,
    val type: IslandHapticType = IslandHapticType.DEFAULT,
    val intensity: Float = 1f,
) {
    fun encode(): String = when (mode) {
        IslandHapticOverrideMode.DEFAULT -> "default"
        IslandHapticOverrideMode.DISABLED -> "off"
        IslandHapticOverrideMode.CUSTOM ->
            "${type.wire}:${(intensity.coerceIn(0.1f, 1f) * 100f).roundToInt().coerceIn(10, 100)}"
    }

    companion object {
        val Default = IslandHapticOverride()

        fun parse(raw: String?): IslandHapticOverride {
            val value = raw?.trim()?.lowercase().orEmpty()
            if (value.isEmpty() || value == "default") return Default
            if (value == "off" || value == "disabled") return IslandHapticOverride(IslandHapticOverrideMode.DISABLED)
            val parts = value.split(':')
            val type = IslandHapticType.fromWire(parts.getOrNull(0))
            val percent = parts.getOrNull(1)?.toIntOrNull()
            if (type == IslandHapticType.DEFAULT && percent == null) return Default
            val intensity = ((percent ?: 100).coerceIn(10, 100)) / 100f
            return IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, type, intensity)
        }
    }
}

data class IslandHapticProfile(
    val type: IslandHapticType = IslandHapticType.DEFAULT,
    val intensity: Float = 1f,
)

enum class IslandHapticTarget(val key: String) {
    PILL("pill"),
    LINE("line"),
    CARD("card"),
    BUTTON("button"),
    SWITCH("switch"),
    NOTIFICATION("notification"),
    GESTURE("gesture"),
    HOLD("hold"),
    THRESHOLD("threshold"),
    ISLAND_SURFACE("island");

    companion object {
        fun fromKey(key: String?): IslandHapticTarget? = entries.firstOrNull { it.key == key }
    }
}

data class IslandHapticSettings(
    val enabled: Boolean = true,
    val base: IslandHapticProfile = IslandHapticProfile(),
    val targets: Map<IslandHapticTarget, IslandHapticOverride> = emptyMap(),
) {
    fun target(target: IslandHapticTarget): IslandHapticOverride =
        targets[target] ?: IslandHapticOverride.Default
}

object IslandHapticCodec {
    const val ENABLED = "island_haptics_enabled"
    const val BASE_TYPE = "island_haptics_base_type"
    const val BASE_INTENSITY = "island_haptics_base_intensity"
    fun targetKey(target: IslandHapticTarget): String = "island_haptics_${target.key}_value"

    fun encode(settings: IslandHapticSettings): Map<String, String> = buildMap {
        put(ENABLED, settings.enabled.toString())
        put(BASE_TYPE, settings.base.type.wire)
        put(BASE_INTENSITY, settings.base.intensity.coerceIn(0.1f, 1f).toString())
        IslandHapticTarget.entries.forEach { target ->
            val override = settings.targets[target] ?: IslandHapticOverride.Default
            if (override != IslandHapticOverride.Default) put(targetKey(target), override.encode())
        }
    }

    fun decode(read: (String) -> String?): IslandHapticSettings {
        val enabled = read(ENABLED)?.trim()?.lowercase()?.let { it != "false" && it != "0" } ?: true
        val baseType = IslandHapticType.fromWire(read(BASE_TYPE))
        val baseIntensity = read(BASE_INTENSITY)?.toFloatOrNull()?.coerceIn(0.1f, 1f) ?: 1f
        val targets = buildMap {
            IslandHapticTarget.entries.forEach { target ->
                val override = IslandHapticOverride.parse(read(targetKey(target)))
                if (override != IslandHapticOverride.Default) put(target, override)
            }
        }
        return IslandHapticSettings(enabled, IslandHapticProfile(baseType, baseIntensity), targets)
    }
}

data class IslandHapticCapabilities(
    val hasVibrator: Boolean = true,
    val systemHapticsEnabled: Boolean = true,
    val hasAmplitudeControl: Boolean = true,
)

data class IslandHapticResolution(
    val play: Boolean,
    val type: IslandHapticType,
    val intensity: Float,
)

/**
 * Resolves one cue through the full hierarchy:
 * global switch -> base profile -> target override -> element/card override -> device capabilities.
 * Global off always wins.
 */
object IslandHapticResolver {
    fun resolve(
        settings: IslandHapticSettings,
        target: IslandHapticTarget,
        cueType: IslandHapticType,
        cueIntensity: Float,
        element: IslandHapticOverride? = null,
        capabilities: IslandHapticCapabilities = IslandHapticCapabilities(),
    ): IslandHapticResolution {
        if (!settings.enabled || !capabilities.hasVibrator || !capabilities.systemHapticsEnabled) {
            return IslandHapticResolution(false, cueType, 0f)
        }
        var type = settings.base.type
        var intensity = settings.base.intensity.coerceIn(0.1f, 1f)
        var disabled = false

        fun apply(override: IslandHapticOverride?) {
            when (override?.mode) {
                IslandHapticOverrideMode.DISABLED -> disabled = true
                IslandHapticOverrideMode.CUSTOM -> {
                    disabled = false
                    if (override.type != IslandHapticType.DEFAULT) type = override.type
                    intensity = override.intensity.coerceIn(0.1f, 1f)
                }
                IslandHapticOverrideMode.DEFAULT, null -> Unit
            }
        }

        apply(settings.targets[target])
        apply(element)
        if (disabled) return IslandHapticResolution(false, cueType, 0f)

        val effectiveType = if (type == IslandHapticType.DEFAULT) cueType else type
        val strength = if (type == IslandHapticType.DEFAULT) {
            cueIntensity * intensity
        } else {
            intensity
        }.coerceIn(0f, 1f)
        if (strength <= 0.01f) return IslandHapticResolution(false, effectiveType, 0f)
        return IslandHapticResolution(true, effectiveType, strength)
    }
}

/** Overrides carried by a single item or card. Missing fields inherit the target/global settings. */
data class IslandHapticOverrides(
    val pill: IslandHapticOverride? = null,
    val line: IslandHapticOverride? = null,
    val card: IslandHapticOverride? = null,
    val longPress: IslandHapticOverride? = null,
    val background: IslandHapticOverride? = null,
    val button: IslandHapticOverride? = null,
    val switch: IslandHapticOverride? = null,
) {
    companion object {
        val Empty = IslandHapticOverrides()
    }
}
