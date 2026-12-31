package pl.nes0x.nesland.haptics

import android.content.Context

/**
 * Settings-only preview helpers. They use the same capabilities, global switch and player as
 * real interactions, so a preview never plays when the device or the master switch forbids it.
 */
object IslandHapticsTestSupport {
    fun testProfile(context: Context, type: IslandHapticType, intensity: Float) {
        val settings = IslandHapticSettingsStore.get(context, pl.nes0x.nesland.playground.IslandPlayground.active.value)
        val capabilities = IslandHapticCapabilitiesReader.read(context)
        if (!settings.enabled || !capabilities.hasVibrator || !capabilities.systemHapticsEnabled) return
        val effective = if (type == IslandHapticType.DEFAULT) IslandHapticType.CLICK else type
        IslandHapticPlayer.play(context, effective, intensity.coerceIn(0.1f, 1f))
    }

    fun testTarget(context: Context, target: IslandHapticTarget, override: IslandHapticOverride? = null) {
        val settings = IslandHapticSettingsStore.get(context, pl.nes0x.nesland.playground.IslandPlayground.active.value)
        val capabilities = IslandHapticCapabilitiesReader.read(context)
        val resolution = IslandHapticResolver.resolve(
            settings = settings,
            target = target,
            cueType = IslandHapticType.CLICK,
            cueIntensity = 1f,
            element = override,
            capabilities = capabilities,
        )
        if (resolution.play) {
            IslandHapticPlayer.play(context, resolution.type.takeIf { it != IslandHapticType.DEFAULT } ?: IslandHapticType.CLICK, resolution.intensity)
        }
    }
}
