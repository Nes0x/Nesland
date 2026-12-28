package pl.nes0x.nesland.compatibility

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.sameerasw.essentials.services.tiles.ScreenOffAccessibilityService

/** Disable only this app's own, currently bound service. Re-enabling requires a user action in Android. */
object CompatibilityServiceControl {
    fun isOwnAccessibilityConnected(): Boolean =
        ScreenOffAccessibilityService.instance?.isOwnAccessibilityConnected() == true

    suspend fun disableOwnAccessibility(): Boolean = disable(manual = true)

    internal suspend fun disableForAutomaticPause(valid: () -> Boolean): Boolean = disable(false, valid)

    private suspend fun disable(manual: Boolean, valid: () -> Boolean = { true }): Boolean {
        val service = ScreenOffAccessibilityService.instance ?: return false
        val binding = service.bindingIdentity ?: return false
        if (!service.isOwnAccessibilityConnected() || !valid()) return false
        // Persist the block before releasing the binding. Never hold a settings lock across disk or Binder.
        return withContext(Dispatchers.IO) {
            if (!CompatibilitySettings.markOwnAccessibilityDisabled(service)) return@withContext false
            if (!valid() || ScreenOffAccessibilityService.instance !== service || service.bindingIdentity !== binding ||
                !CompatibilitySettings.read(service).ownAccessibilityDisabled
            ) {
                // No disable request was issued. A still-live connection must not stay marked disabled.
                if (!manual && service.bindingIdentity === binding) CompatibilitySettings.cancelPendingDisable(service)
                return@withContext false
            }
            runCatching { service.disableSelf() }.isSuccess
        }
    }
}
