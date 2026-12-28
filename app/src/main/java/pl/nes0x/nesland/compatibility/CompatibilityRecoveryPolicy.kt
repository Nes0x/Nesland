package pl.nes0x.nesland.compatibility

/** Automatic recovery requires positive app identity, not merely the absence of a match. */
internal object CompatibilityRecoveryPolicy {
    fun requiresSuspension(config: CompatibilityConfig, visible: Set<String>?): Boolean =
        visible.orEmpty().any { pkg ->
            config.apps[pkg]?.let { it.enabled && it.suspendAccessibility } == true
        }

    fun mayRestore(config: CompatibilityConfig, visible: Set<String>?): Boolean =
        config.ownAccessibilityDisabled && !config.manualPaused &&
            !visible.isNullOrEmpty() && UNVERIFIED_FOREGROUND !in visible &&
            !requiresSuspension(config, visible)

    fun mayAttemptRestore(config: CompatibilityConfig, entry: Set<String>, current: Set<String>?): Boolean =
        requiresSuspension(config, entry) && mayRestore(config, current)

    fun exitDelay(config: CompatibilityConfig, entryPackages: Set<String>): Long =
        entryPackages.mapNotNull { config.apps[it]?.resumeDelayMs }.maxOrNull()?.coerceAtLeast(500L) ?: 500L
}
