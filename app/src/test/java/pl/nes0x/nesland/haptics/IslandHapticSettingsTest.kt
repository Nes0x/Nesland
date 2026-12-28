package pl.nes0x.nesland.haptics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandHapticSettingsTest {
    @Test
    fun `defaults enable vibration with the native profile`() {
        val settings = IslandHapticSettingsStoreDefaults.defaultSettings
        assertTrue(settings.enabled)
        assertEquals(IslandHapticType.DEFAULT, settings.base.type)
        assertEquals(1f, settings.base.intensity, 0.0001f)
        assertTrue(settings.targets.isEmpty())
    }

    @Test
    fun `codec preserves the base profile and every target override`() {
        val original = IslandHapticSettings(
            enabled = true,
            base = IslandHapticProfile(IslandHapticType.CLICK, 0.7f),
            targets = mapOf(
                IslandHapticTarget.PILL to IslandHapticOverride(IslandHapticOverrideMode.DISABLED),
                IslandHapticTarget.CARD to IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.STRONG, 0.4f),
                IslandHapticTarget.BUTTON to IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.DEFAULT, 0.3f),
            ),
        )
        val stored = IslandHapticCodec.encode(original)
        val restored = IslandHapticCodec.decode(stored::get)
        assertEquals(original, restored)
    }

    @Test
    fun `codec falls back to defaults for missing and invalid values`() {
        val restored = IslandHapticCodec.decode {
            when (it) {
                IslandHapticCodec.ENABLED -> "false"
                IslandHapticCodec.BASE_TYPE -> "unknown"
                IslandHapticCodec.BASE_INTENSITY -> "9"
                IslandHapticCodec.targetKey(IslandHapticTarget.PILL) -> "off"
                else -> null
            }
        }
        assertFalse(restored.enabled)
        assertEquals(IslandHapticType.DEFAULT, restored.base.type)
        assertEquals(1f, restored.base.intensity, 0.0001f)
        assertEquals(IslandHapticOverride(IslandHapticOverrideMode.DISABLED), restored.target(IslandHapticTarget.PILL))
    }

    @Test
    fun `override wire format rejects malformed values`() {
        assertTrue(CardHapticsSupport.isValidOverride("default"))
        assertTrue(CardHapticsSupport.isValidOverride("off"))
        assertTrue(CardHapticsSupport.isValidOverride("strong:80"))
        assertTrue(CardHapticsSupport.isValidOverride("default:10"))
        assertFalse(CardHapticsSupport.isValidOverride("strong:0"))
        assertFalse(CardHapticsSupport.isValidOverride("strong:101"))
        assertFalse(CardHapticsSupport.isValidOverride("loud:50"))
        assertFalse(CardHapticsSupport.isValidOverride("off:50"))
    }

    @Test
    fun `global off has priority over target and element custom overrides`() {
        val settings = IslandHapticSettings(
            enabled = false,
            base = IslandHapticProfile(IslandHapticType.STRONG, 1f),
            targets = mapOf(
                IslandHapticTarget.BUTTON to IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.CLICK, 1f),
            ),
        )
        val result = IslandHapticResolver.resolve(
            settings = settings,
            target = IslandHapticTarget.BUTTON,
            cueType = IslandHapticType.CLICK,
            cueIntensity = 0.5f,
            element = IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.DOUBLE, 1f),
        )
        assertFalse(result.play)
    }

    @Test
    fun `missing hardware or disabled system haptics silences playback`() {
        val settings = IslandHapticSettings()
        assertFalse(
            IslandHapticResolver.resolve(
                settings, IslandHapticTarget.PILL, IslandHapticType.CLICK, 1f,
                capabilities = IslandHapticCapabilities(hasVibrator = false),
            ).play,
        )
        assertFalse(
            IslandHapticResolver.resolve(
                settings, IslandHapticTarget.PILL, IslandHapticType.CLICK, 1f,
                capabilities = IslandHapticCapabilities(systemHapticsEnabled = false),
            ).play,
        )
    }

    @Test
    fun `default target inherits base type and scales the native cue intensity`() {
        val settings = IslandHapticSettings(
            enabled = true,
            base = IslandHapticProfile(IslandHapticType.DEFAULT, 0.5f),
        )
        val result = IslandHapticResolver.resolve(
            settings, IslandHapticTarget.PILL, IslandHapticType.TICK, 0.8f,
        )
        assertTrue(result.play)
        assertEquals(IslandHapticType.TICK, result.type)
        assertEquals(0.4f, result.intensity, 0.0001f)
    }

    @Test
    fun `target custom overrides base and custom intensity is used directly`() {
        val settings = IslandHapticSettings(
            enabled = true,
            base = IslandHapticProfile(IslandHapticType.SUBTLE, 0.6f),
            targets = mapOf(
                IslandHapticTarget.BUTTON to IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.STRONG, 0.3f),
            ),
        )
        val result = IslandHapticResolver.resolve(
            settings, IslandHapticTarget.BUTTON, IslandHapticType.CLICK, 0.5f,
        )
        assertTrue(result.play)
        assertEquals(IslandHapticType.STRONG, result.type)
        assertEquals(0.3f, result.intensity, 0.0001f)
    }

    @Test
    fun `default element inherits target custom and element override wins over target`() {
        val settings = IslandHapticSettings(
            enabled = true,
            base = IslandHapticProfile(IslandHapticType.CLICK, 0.9f),
            targets = mapOf(
                IslandHapticTarget.CARD to IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.DOUBLE, 0.7f),
            ),
        )
        val inherited = IslandHapticResolver.resolve(
            settings, IslandHapticTarget.CARD, IslandHapticType.CLICK, 0.5f,
            element = IslandHapticOverride.Default,
        )
        assertEquals(IslandHapticType.DOUBLE, inherited.type)
        assertEquals(0.7f, inherited.intensity, 0.0001f)

        val custom = IslandHapticResolver.resolve(
            settings, IslandHapticTarget.CARD, IslandHapticType.CLICK, 0.5f,
            element = IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.TICK, 0.2f),
        )
        assertEquals(IslandHapticType.TICK, custom.type)
        assertEquals(0.2f, custom.intensity, 0.0001f)
    }

    @Test
    fun `disabled element silences even when target is custom and default restores it`() {
        val settings = IslandHapticSettings(
            enabled = true,
            base = IslandHapticProfile(IslandHapticType.CLICK, 1f),
            targets = mapOf(
                IslandHapticTarget.CARD to IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.STRONG, 1f),
            ),
        )
        assertFalse(
            IslandHapticResolver.resolve(
                settings, IslandHapticTarget.CARD, IslandHapticType.CLICK, 1f,
                element = IslandHapticOverride(IslandHapticOverrideMode.DISABLED),
            ).play,
        )
        assertTrue(
            IslandHapticResolver.resolve(
                settings, IslandHapticTarget.CARD, IslandHapticType.CLICK, 1f,
                element = IslandHapticOverride.Default,
            ).play,
        )
    }

    @Test
    fun `disabled target silences default elements but an element custom can override it`() {
        val settings = IslandHapticSettings(
            enabled = true,
            targets = mapOf(IslandHapticTarget.LINE to IslandHapticOverride(IslandHapticOverrideMode.DISABLED)),
        )
        assertFalse(IslandHapticResolver.resolve(settings, IslandHapticTarget.LINE, IslandHapticType.CLICK, 1f).play)
        val custom = IslandHapticResolver.resolve(
            settings, IslandHapticTarget.LINE, IslandHapticType.CLICK, 1f,
            element = IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.TICK, 0.5f),
        )
        assertTrue(custom.play)
        assertEquals(0.5f, custom.intensity, 0.0001f)
    }
}

object IslandHapticSettingsStoreDefaults {
    val defaultSettings = IslandHapticCodec.decode { null }
}

object CardHapticsSupport {
    fun isValidOverride(raw: String): Boolean {
        val value = raw.trim()
        if (value.isEmpty() || value == "default" || value == "off") return true
        val parts = value.split(':')
        if (parts.size != 2) return false
        if (parts[0].lowercase() !in IslandHapticType.entries.map { it.wire }) return false
        val intensity = parts[1].toIntOrNull() ?: return false
        return intensity in 10..100
    }
}
