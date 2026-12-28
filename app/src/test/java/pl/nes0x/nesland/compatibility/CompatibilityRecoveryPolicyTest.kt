package pl.nes0x.nesland.compatibility

import org.junit.Assert.*
import org.junit.Test

class CompatibilityRecoveryPolicyTest {
    private val protectedApp = "com.example.protected"
    private val ordinaryPause = "com.example.pause"
    private val regular = "com.example.home"
    private val selected = CompatibilityConfig(
        mapOf(
            protectedApp to CompatibilityAppPolicy(resumeDelayMs = 1000, suspendAccessibility = true),
            ordinaryPause to CompatibilityAppPolicy(resumeDelayMs = 3000),
        ),
        manualPaused = false,
    )

    @Test fun suspensionRequiresAnExplicitEnabledPolicyAndKnownPackage() {
        assertFalse(CompatibilityRecoveryPolicy.requiresSuspension(selected, null))
        assertFalse(CompatibilityRecoveryPolicy.requiresSuspension(selected, setOf(UNVERIFIED_FOREGROUND)))
        assertFalse(CompatibilityRecoveryPolicy.requiresSuspension(selected, setOf(ordinaryPause)))
        assertTrue(CompatibilityRecoveryPolicy.requiresSuspension(selected, setOf(protectedApp, regular)))
        assertFalse(CompatibilityRecoveryPolicy.requiresSuspension(
            selected.copy(apps = mapOf(protectedApp to CompatibilityAppPolicy(enabled = false, suspendAccessibility = true))),
            setOf(protectedApp),
        ))
    }

    @Test fun restorationRequiresLiveSuspensionAndAllProtectedAppsToBeGone() {
        val paused = selected.copy(ownAccessibilityDisabled = true)
        assertFalse(CompatibilityRecoveryPolicy.mayRestore(selected, setOf(regular)))
        assertFalse(CompatibilityRecoveryPolicy.mayRestore(paused, null))
        assertFalse(CompatibilityRecoveryPolicy.mayRestore(paused, emptySet()))
        assertFalse(CompatibilityRecoveryPolicy.mayRestore(paused, setOf(regular, UNVERIFIED_FOREGROUND)))
        assertFalse(CompatibilityRecoveryPolicy.mayRestore(paused, setOf(regular, protectedApp)))
        assertTrue(CompatibilityRecoveryPolicy.mayRestore(paused, setOf(regular, ordinaryPause)))
        assertFalse(CompatibilityRecoveryPolicy.mayRestore(paused.copy(manualPaused = true), setOf(regular)))
        assertTrue(CompatibilityRecoveryPolicy.mayRestore(paused, setOf(regular)))
    }

    @Test fun delayKeepsTheLongestSelectedPolicyAndAConfirmationMinimum() {
        assertEquals(3000L, CompatibilityRecoveryPolicy.exitDelay(selected, setOf(protectedApp, ordinaryPause)))
        assertEquals(1000L, CompatibilityRecoveryPolicy.exitDelay(selected, setOf(protectedApp)))
        assertEquals(500L, CompatibilityRecoveryPolicy.exitDelay(selected, setOf(regular)))
    }
    @Test fun transientFinalCheckMustNotAuthorizeAWriteAndLaterVerifiedExitCan() {
        val paused = selected.copy(ownAccessibilityDisabled = true)
        val entry = setOf(protectedApp)
        assertFalse(CompatibilityRecoveryPolicy.mayAttemptRestore(paused, entry, null))
        assertFalse(CompatibilityRecoveryPolicy.mayAttemptRestore(paused, entry, setOf(protectedApp)))
        assertTrue(CompatibilityRecoveryPolicy.mayAttemptRestore(paused, entry, setOf(regular)))
        assertFalse(CompatibilityRecoveryPolicy.mayAttemptRestore(paused.copy(manualPaused = true), entry, setOf(regular)))
        assertFalse(CompatibilityRecoveryPolicy.mayAttemptRestore(paused.copy(apps = emptyMap()), entry, setOf(regular)))
    }
}
