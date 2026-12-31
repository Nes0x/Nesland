package pl.nes0x.nesland.haptics

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.ui.IslandHapticCue
import com.sameerasw.essentials.island.ui.IslandHapticHandler
import com.sameerasw.essentials.utils.HapticUtil

/** Shared-preferences persistence for the global Island vibration settings. */
object IslandHapticSettingsStore {
    @Volatile
    private var cached: Pair<Context, IslandHapticSettings>? = null

    private fun prefs(context: Context, testing: Boolean): SharedPreferences =
        if (testing) pl.nes0x.nesland.playground.IslandPlayground.editor(context) else context.applicationContext.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    fun get(context: Context, testing: Boolean = false): IslandHapticSettings {
        val app = context.applicationContext
        if (!testing) cached?.takeIf { it.first === app }?.let { return it.second }
        val prefs = prefs(app, testing)
        val settings = IslandHapticCodec.decode { key -> prefs.getString(key, null) }
        if (!testing) cached = app to settings
        return settings
    }

    fun update(context: Context, testing: Boolean = false, transform: (IslandHapticSettings) -> IslandHapticSettings): IslandHapticSettings {
        synchronized(this) {
            val app = context.applicationContext
            val updated = transform(get(app, testing))
            val map = IslandHapticCodec.encode(updated)
            val editor = prefs(app, testing).edit()
            // Clear stale per-target keys omitted from the encoded map.
            IslandHapticTarget.entries.forEach { target ->
                val key = IslandHapticCodec.targetKey(target)
                if (key !in map) editor.remove(key)
            }
            map.forEach { (key, value) -> editor.putString(key, value) }
            editor.apply()
            if (!testing) cached = app to updated
            return updated
        }
    }

    fun invalidate() {
        cached = null
    }
}

object IslandHapticCapabilitiesReader {
    fun read(context: Context): IslandHapticCapabilities {
        val vibrator = HapticUtil.vibrator(context)
        val hasVibrator = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)
        val amplitude = runCatching { vibrator?.hasAmplitudeControl() == true }.getOrDefault(false)
        val system = runCatching {
            HapticUtil.isSystemHapticsEnabled(context)
        }.getOrDefault(true)
        return IslandHapticCapabilities(hasVibrator, system, amplitude)
    }
}

object IslandHapticEngine : IslandHapticHandler {
    override fun play(
        context: Context,
        cue: IslandHapticCue,
        target: IslandHapticTarget,
        override: IslandHapticOverride?,
        intensity: Float,
        durationMs: Long,
    ) {
        if (cue == IslandHapticCue.SWIPE_RUMBLE_STOP || cue == IslandHapticCue.HOLD_RUMBLE_STOP) {
            HapticUtil.stopHoldHaptic(context)
            return
        }
        // A sample gesture cannot start a real vibration or a repeating hold.
        // The explicit vibration test in settings has its own entry point.
        if (pl.nes0x.nesland.playground.IslandPlayground.active.value) return
        val settings = IslandHapticSettingsStore.get(context)
        val capabilities = IslandHapticCapabilitiesReader.read(context)
        val resolution = IslandHapticResolver.resolve(
            settings = settings,
            target = target,
            cueType = cue.defaultType,
            cueIntensity = intensity,
            element = override,
            capabilities = capabilities,
        )
        if (!resolution.play) return
        when (cue) {
            IslandHapticCue.SWIPE_RUMBLE -> {
                val nativeRumble = resolution.type == IslandHapticType.RUMBLE
                if (nativeRumble) {
                    HapticUtil.performRumblePulse(context, resolution.intensity, durationMs.coerceAtLeast(16L))
                } else {
                    IslandHapticPlayer.play(context, resolution.type, resolution.intensity)
                }
            }
            IslandHapticCue.HOLD_RUMBLE_START -> {
                if (resolution.type == IslandHapticType.RUMBLE) {
                    HapticUtil.startRampingHoldHaptic(context, durationMs, resolution.intensity)
                } else {
                    IslandHapticPlayer.play(context, resolution.type, resolution.intensity)
                }
            }
            IslandHapticCue.HOLD_TICK_RAMP_START -> {
                if (resolution.type == IslandHapticType.RUMBLE) {
                    HapticUtil.startTickRampHaptic(context, durationMs, resolution.intensity)
                } else {
                    IslandHapticPlayer.play(context, resolution.type, resolution.intensity)
                }
            }
            else -> IslandHapticPlayer.play(
                context = context,
                type = resolution.type.takeIf { it != IslandHapticType.DEFAULT } ?: cue.defaultType,
                strength = resolution.intensity,
            )
        }
    }

    fun test(context: Context, target: IslandHapticTarget, override: IslandHapticOverride? = null) {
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
            IslandHapticPlayer.play(context, resolution.type, resolution.intensity)
        }
    }
}

object IslandHapticPlayer {
    fun play(context: Context, type: IslandHapticType, strength: Float) {
        val scale = strength.coerceIn(0.05f, 1f)
        when (type) {
            IslandHapticType.DEFAULT, IslandHapticType.SUBTLE -> HapticUtil.performCustomHaptic(context, 0.25f * scale)
            IslandHapticType.TICK -> HapticUtil.performCustomHaptic(context, 0.45f * scale)
            IslandHapticType.CLICK -> HapticUtil.performCustomHaptic(context, 0.85f * scale)
            IslandHapticType.DOUBLE -> HapticUtil.performDoubleHaptic(context, scale)
            IslandHapticType.STRONG -> HapticUtil.performStrongTickHaptic(context, scale)
            IslandHapticType.RUMBLE -> HapticUtil.performRumbleHaptic(context, scale)
        }
    }
}
