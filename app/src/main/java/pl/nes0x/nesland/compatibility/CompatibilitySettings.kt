package pl.nes0x.nesland.compatibility

import android.content.Context
import android.content.SharedPreferences

data class CompatibilityAppPolicy(
    val enabled: Boolean = true,
    val resumeDelayMs: Long = 0L,
    val suspendAccessibility: Boolean = false,
) {
    internal fun normalized() = copy(resumeDelayMs = resumeDelayMs.coerceIn(0L, 5000L))
}

data class CompatibilityConfig(
    val apps: Map<String, CompatibilityAppPolicy>,
    val manualPaused: Boolean,
    val ownAccessibilityDisabled: Boolean = false,
    val preserveOtherServicesOnRecovery: Boolean = false,
)

/** Local, explicitly selected package policies. Not part of Tasker settings, backup or privileged APIs. */
object CompatibilitySettings {
    const val preferencesName = "nesland_compatibility"
    private const val APPS = "protected_apps"
    private const val MANUAL_PAUSED = "manual_paused"
    private const val OWN_ACCESSIBILITY_DISABLED = "own_accessibility_disabled"
    private const val PRESERVE_OTHER_SERVICES = "preserve_other_services_on_recovery"
    private const val ENABLED = "policy_enabled:"
    private const val DELAY = "policy_delay_ms:"
    private const val SUSPEND_ACCESSIBILITY = "policy_suspend_accessibility:"
    private val packagePattern = Regex("[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+")
    val excludedPackages = setOf("android", "com.android.systemui")

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)

    internal fun isSelectablePackage(packageName: String, ownPackage: String): Boolean =
        packageName != ownPackage && packageName !in excludedPackages &&
            packageName.length <= 255 && packagePattern.matches(packageName)

    @Synchronized
    fun read(context: Context): CompatibilityConfig {
        // Read one atomic snapshot, so a selection change never exposes a partially written policy.
        val snapshot = prefs(context).all
        val applications = (snapshot[APPS] as? Set<*>).orEmpty().filterIsInstance<String>()
            .filter { isSelectablePackage(it, context.packageName) }
        return CompatibilityConfig(
            apps = applications.associateWith { pkg ->
                CompatibilityAppPolicy(
                    enabled = snapshot[ENABLED + pkg] as? Boolean ?: true,
                    resumeDelayMs = snapshot[DELAY + pkg] as? Long ?: 0L,
                    suspendAccessibility = snapshot[SUSPEND_ACCESSIBILITY + pkg] as? Boolean ?: false,
                ).normalized()
            },
            manualPaused = snapshot[MANUAL_PAUSED] as? Boolean ?: false,
            ownAccessibilityDisabled = snapshot[OWN_ACCESSIBILITY_DISABLED] as? Boolean ?: false,
            preserveOtherServicesOnRecovery = snapshot[PRESERVE_OTHER_SERVICES] as? Boolean ?: false,
        )
    }

    @Synchronized
    fun setApps(context: Context, apps: Set<String>) {
        val safeApps = apps.filter { isSelectablePackage(it, context.packageName) }.toSet()
        val previous = read(context).apps.keys
        prefs(context).edit().apply {
            putStringSet(APPS, safeApps)
            // Newly selected packages consent to the new service-only behavior; older overlay-only
            // policies stay inactive until the owner explicitly enables their app switch.
            (safeApps - previous).forEach { putBoolean(SUSPEND_ACCESSIBILITY + it, true) }
            (previous - safeApps).forEach {
                remove(ENABLED + it)
                remove(DELAY + it)
                remove(SUSPEND_ACCESSIBILITY + it)
            }
        }.apply()
    }

    @Synchronized
    fun setPolicy(context: Context, packageName: String, policy: CompatibilityAppPolicy) {
        if (packageName !in read(context).apps) return
        val normalized = policy.normalized()
        prefs(context).edit()
            .putBoolean(ENABLED + packageName, normalized.enabled)
            .putLong(DELAY + packageName, normalized.resumeDelayMs)
            .putBoolean(SUSPEND_ACCESSIBILITY + packageName, normalized.suspendAccessibility)
            .apply()
    }

    @Synchronized
    fun setManualPaused(context: Context, paused: Boolean) {
        prefs(context).edit().putBoolean(MANUAL_PAUSED, paused).apply()
    }

    @Synchronized
    fun setPreserveOtherServicesOnRecovery(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(PRESERVE_OTHER_SERVICES, enabled).apply()
    }

    /** Legacy permission automation must not undo the owner's explicit pause or disable action. */
    @Synchronized
    fun mayAutoEnableAccessibility(context: Context): Boolean {
        val configuration = read(context)
        return !configuration.manualPaused && configuration.apps.values.none { it.enabled && it.suspendAccessibility } &&
            !configuration.ownAccessibilityDisabled
    }

    internal fun markOwnAccessibilityDisabled(context: Context): Boolean =
        prefs(context).edit().putBoolean(OWN_ACCESSIBILITY_DISABLED, true).commit()

    @Synchronized
    internal fun cancelPendingDisable(context: Context) {
        if (!read(context).manualPaused) prefs(context).edit().remove(OWN_ACCESSIBILITY_DISABLED).apply()
    }

    @Synchronized
    internal fun onOwnAccessibilityConnected(context: Context) {
        if (read(context).ownAccessibilityDisabled) CompatibilityRecoveryStatus.record(context, CompatibilityRecoveryStatus.CONNECTED)
        prefs(context).edit().remove(OWN_ACCESSIBILITY_DISABLED).apply()
    }
}
