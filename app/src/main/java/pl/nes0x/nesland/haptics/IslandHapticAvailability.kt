package pl.nes0x.nesland.haptics

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import pl.nes0x.nesland.R

internal fun islandHapticUnavailableReason(capabilities: IslandHapticCapabilities): Int? = when {
    !capabilities.hasVibrator -> R.string.island_haptics_no_vibrator
    !capabilities.systemHapticsEnabled -> R.string.island_haptics_system_disabled_desc
    else -> null
}

/** The same recovery action is offered in settings, search and the Creator. A device
 * without a vibrator is not recoverable through Android settings. */
internal fun islandHapticRecoveryAction(
    context: Context,
    capabilities: IslandHapticCapabilities,
): (() -> Unit)? {
    if (islandHapticUnavailableReason(capabilities) != R.string.island_haptics_system_disabled_desc) return null
    val intent = Intent(Settings.ACTION_SOUND_SETTINGS)
    if (intent.resolveActivity(context.packageManager) == null) return null
    return { context.startActivity(intent) }
}

/** Observe device support and system feedback changes while an Island settings surface is open. */
@Composable
internal fun rememberIslandHapticCapabilities(): IslandHapticCapabilities {
    val context = LocalContext.current
    var capabilities by remember(context) { mutableStateOf(IslandHapticCapabilitiesReader.read(context)) }
    LifecycleResumeEffect(context) {
        capabilities = IslandHapticCapabilitiesReader.read(context)
        onPauseOrDispose {}
    }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                capabilities = IslandHapticCapabilitiesReader.read(context)
            }
        }
        val registered = runCatching {
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.HAPTIC_FEEDBACK_ENABLED), false, observer,
            )
        }.isSuccess
        onDispose { if (registered) context.contentResolver.unregisterContentObserver(observer) }
    }
    return capabilities
}