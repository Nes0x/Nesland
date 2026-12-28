package pl.nes0x.nesland.compatibility

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import com.sameerasw.essentials.services.tiles.ScreenOffAccessibilityService
import com.sameerasw.essentials.shizuku.ShizukuProcessHelper
import com.sameerasw.essentials.utils.ShizukuUtils
import java.util.concurrent.TimeUnit

/** Restore only our own explicitly suspended service. Other entries are read live and preserved. */
internal object CompatibilityOwnServiceRecovery {
    fun own(context: Context) = ComponentName(context, ScreenOffAccessibilityService::class.java)
    fun shizukuReady(): Boolean = ShizukuUtils.isShizukuAvailable() && ShizukuUtils.hasPermission()

    fun enabledServices(context: Context): CompatibilityServiceList? = runCatching {
        CompatibilityServiceList.parse(Settings.Secure.getString(
            context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return null)
    }.getOrNull()

    fun preflight(context: Context): CompatibilityServiceList? {
        if (Build.VERSION.SDK_INT < 31 || Process.myUserHandle() != UserHandle.getUserHandleForUid(0) || !shizukuReady()) return null
        val component = own(context)
        return enabledServices(context)?.takeIf {
            it.canSuspend(component.flattenToString(), component.flattenToShortString(),
                CompatibilitySettings.read(context).preserveOtherServicesOnRecovery)
        }
    }

    /** Legacy opt-in paths share the exact same live-list guard. Never set global flags. */
    @Synchronized
    fun enableIfAllowed(context: Context): Boolean {
        if (!CompatibilitySettings.mayAutoEnableAccessibility(context)) return false
        val current = enabledServices(context) ?: return false
        val component = own(context)
        val target = current.appendOwn(component.flattenToString(), component.flattenToShortString(),
            CompatibilitySettings.read(context).preserveOtherServicesOnRecovery) ?: return false
        if (!CompatibilitySettings.mayAutoEnableAccessibility(context) || enabledServices(context) != current) return false
        return runCatching {
            Settings.Secure.putString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, target) &&
                enabledServices(context)?.raw == target
        }.getOrDefault(false)
    }

    fun restore(
        context: Context,
        expected: CompatibilityServiceList,
        stillValid: () -> Boolean,
        unchanged: () -> Boolean,
    ): CompatibilityRecoveryStatus {
        val config = CompatibilitySettings.read(context)
        if (!config.ownAccessibilityDisabled || config.manualPaused) return CompatibilityRecoveryStatus.STOPPED
        if (!shizukuReady()) return CompatibilityRecoveryStatus.PERMISSION_UNAVAILABLE
        val component = own(context)
        val ownName = component.flattenToString()
        val shortName = component.flattenToShortString()
        val current = enabledServices(context) ?: return CompatibilityRecoveryStatus.CONFLICT
        if (current != expected || current.containsOwn(ownName, shortName)) return CompatibilityRecoveryStatus.CONFLICT
        val target = current.appendOwn(ownName, shortName, config.preserveOtherServicesOnRecovery)
            ?: return CompatibilityRecoveryStatus.CONFLICT
        // If the owner already granted secure-settings access, use the direct platform write
        // rather than spawning a child process. Never request a new permission here.
        val direct = context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
        if (!stillValid() || !shizukuReady() || CompatibilitySettings.read(context) != config ||
            enabledServices(context) != current || !unchanged()
        ) {
            return CompatibilityRecoveryStatus.CONFLICT
        }
        val written = if (direct) {
            runCatching { Settings.Secure.putString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, target) }
                .getOrDefault(false)
        } else {
            val process = ShizukuProcessHelper.newProcess(arrayOf(
                "settings", "--user", "0", "put", "secure",
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, target,
            )) ?: return CompatibilityRecoveryStatus.WRITE_FAILED
            try {
                process.waitFor(5, TimeUnit.SECONDS) && process.exitValue() == 0
            } catch (_: Exception) {
                false
            } finally { process.destroy() }
        }
        // No retry or rollback: the platform may have accepted the write asynchronously.
        if (!written) return CompatibilityRecoveryStatus.WRITE_FAILED
        return if (enabledServices(context)?.raw == target) {
            CompatibilityRecoveryStatus.REQUESTED
        } else CompatibilityRecoveryStatus.UNCONFIRMED
    }
}
