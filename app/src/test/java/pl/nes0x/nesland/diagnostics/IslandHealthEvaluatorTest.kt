package pl.nes0x.nesland.diagnostics

import com.sameerasw.essentials.island.model.IslandHardwareBlock
import com.sameerasw.essentials.island.plugins.alarm.AlarmReadStatus
import pl.nes0x.nesland.R
import com.sameerasw.essentials.island.plugins.flashlight.IslandFlashlightStatus
import com.sameerasw.essentials.island.plugins.navigation.IslandNavigationStatus
import com.sameerasw.essentials.island.plugins.timer.IslandTimerStatus
import com.sameerasw.essentials.island.ui.IslandBackdropBlurSupport
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import org.junit.Assert.*
import org.junit.Test

class IslandHealthEvaluatorTest {
    private val ready = IslandHealthFacts(enabled = true, accessibility = true, accessibilityConnected = true,
        notificationAccess = true, notificationConnected = true, privilegedAccess = true)
    private fun report(facts: IslandHealthFacts) = IslandHealthEvaluator.evaluate(facts)

    @Test fun intentionalPauseIsNotAnError() {
        for (f in listOf(ready.copy(enabled = false), ready.copy(paused = true, accessibility = false))) {
            val result = report(f)
            assertEquals(0, result.errors)
            assertEquals(0, result.warnings)
            assertEquals(MessageSeverity.Information, result.issues.single().severity)
        }
    }

    @Test fun missingNotificationPermissionIsGroupedAndRelevantOnly() {
        val missing = ready.copy(notificationAccess = false, notificationConnected = false,
            configured = setOf("timer", "navigation", "notifications", "battery"))
        val issue = report(missing).issues.single()
        assertEquals("notifications", issue.id)
        assertEquals(3, issue.affectedSources.size)
        assertEquals(listOf("NOTIFICATION_LISTENER"), issue.permissions)
        assertTrue(report(missing.copy(configured = setOf("battery"))).issues.isEmpty())
        assertEquals("notifications", report(missing.copy(configured = emptySet(), learnedRules = 1)).issues.single().id)
    }

    @Test fun unavailableHardwareDoesNotDuplicateMissingPermission() {
        val result = report(ready.copy(blockedHardware = mapOf("devices" to IslandHardwareBlock.NoBluetooth),
            missingSourcePermissions = setOf("devices")))
        assertEquals(1, result.warnings)
        assertEquals("hardware:devices", result.issues.single().id)
    }

    @Test fun waitingAndIntentionalFiltersAreNotFailures() {
        val result = report(ready.copy(configured = setOf("timer", "navigation"), timer = IslandTimerStatus.Waiting,
            navigation = IslandNavigationStatus.Waiting))
        assertTrue(result.issues.isEmpty())
        val filtered = report(ready.copy(configured = setOf("timer", "navigation"), timer = IslandTimerStatus.Filtered,
            navigation = IslandNavigationStatus.HiddenInAndroidAuto))
        assertEquals(0, filtered.errors + filtered.warnings)
        assertEquals(2, filtered.issues.size)
    }

    @Test fun realSourceFailuresAndCapabilityWarningsAreCategorized() {
        val result = report(ready.copy(configured = setOf("flashlight", "nfc"), flashlight = IslandFlashlightStatus.CannotObserve,
            nfcDisable = true, nfcAccess = true, nfcDisableFailed = true, blur = IslandBackdropBlurSupport.Status.WindowBlurDisabled))
        assertEquals(2, result.errors)
        assertEquals(1, result.warnings)
        assertEquals(setOf("torch", "nfc_failure", "blur"), result.issues.map { it.id }.toSet())
    }

    @Test fun restrictedTorchLinksToPrivilegedReadOnlySetupInsteadOfUnsafeControl() {
        val issue = report(ready.copy(blockedHardware = mapOf("flashlight" to IslandHardwareBlock.FlashlightSafetyRestriction))).issues.single()
        assertEquals(HealthAction.PRIVILEGED_MODE, issue.action)
    }

    @Test fun readOnlyTorchReportsUnknownAsWarningAndDoesNotTreatOffAsFailure() {
        val configured = ready.copy(configured = setOf("flashlight"))
        assertTrue(report(configured.copy(flashlight = IslandFlashlightStatus.ReadOnlyOn)).issues.isEmpty())
        assertTrue(report(configured.copy(flashlight = IslandFlashlightStatus.ReadOnlyOff)).issues.isEmpty())
        val issue = report(configured.copy(flashlight = IslandFlashlightStatus.ReadOnlyUnavailable)).issues.single()
        assertEquals("torch_read_only", issue.id)
        assertEquals(MessageSeverity.Warning, issue.severity)
        assertTrue(report(ready.copy(flashlight = IslandFlashlightStatus.ReadOnlyUnavailable)).issues.isEmpty())
    }

    @Test fun privilegedTorchOffFailureIsReportedWithoutDuplicatingUnknownStateWarning() {
        val configured = ready.copy(configured = setOf("flashlight"))
        val failed = configured.copy(flashlight = IslandFlashlightStatus.ReadOnlyOn, flashlightPrivilegedOffFailed = true)
        val issue = report(failed).issues.single()
        assertEquals("torch_privileged_off", issue.id)
        assertEquals(MessageSeverity.Warning, issue.severity)
        assertEquals("torch_privileged_off", report(failed.copy(flashlight = IslandFlashlightStatus.ReadOnlyUnavailable)).issues.single().id)
        assertTrue(report(failed.copy(flashlight = IslandFlashlightStatus.ReadOnlyOff, flashlightPrivilegedOffFailed = false)).issues.isEmpty())
        assertTrue(report(failed.copy(configured = emptySet())).issues.isEmpty())
    }

    @Test fun nfcAccessDoesNotWarnForPlainSettingsTap() {
        assertTrue(report(ready.copy(configured = setOf("nfc"), nfcAccess = false)).issues.isEmpty())
        val issue = report(ready.copy(configured = setOf("nfc"), nfcDisable = true, nfcAccess = false, privilegedAccess = false)).issues.single()
        assertEquals("nfc_access", issue.id)
        assertEquals(HealthAction.PERMISSIONS, issue.action)
    }

    @Test fun missingNfcHardwareNeverSuggestsGrantingAnIneffectivePermission() {
        val facts = ready.copy(configured = setOf("nfc"), blockedHardware = mapOf("nfc" to IslandHardwareBlock.NoNfc),
            nfcDisable = true, nfcDisableFailed = true)
        for (access in listOf(true, false)) {
            assertEquals("hardware:nfc", report(facts.copy(nfcAccess = access)).issues.single().id)
        }
    }

    @Test fun noAlarmIsNotAProblemAndReaderFailureDependsOnConfiguredSource() {
        assertTrue(report(ready.copy(alarmRelevant = true, alarmStatus = AlarmReadStatus.NO_ALARM)).issues.isEmpty())
        assertTrue(report(ready.copy(alarmRelevant = false, alarmStatus = AlarmReadStatus.READ_FAILED)).issues.isEmpty())
        assertEquals("alarm_read", report(ready.copy(alarmRelevant = true, alarmStatus = AlarmReadStatus.READ_FAILED)).issues.single().id)
    }

    @Test fun failedCompatibilityRecoveryIsNotReportedAsAnIntentionalPause() {
        val result = report(ready.copy(paused = true, accessibility = false, recoveryProblem = R.string.compatibility_recovery_write_failed))
        assertEquals(1, result.errors)
        assertEquals("compatibility_recovery", result.issues.single().id)
    }

    @Test fun sourceCountsRespectRealConnectionsAndObservedHardwareFailures() {
        val all = setOf("battery", "media", "flashlight", "navigation")
        val facts = ready.copy(configured = all, notificationConnected = false,
            flashlight = IslandFlashlightStatus.ReadOnlyUnavailable, navigation = IslandNavigationStatus.HiddenInAndroidAuto)
        assertEquals(setOf("battery"), IslandHealthEvaluator.available(facts, all))
        assertEquals(setOf("notifications_connection", "torch_read_only"), report(facts).issues.map { it.id }.toSet())
        assertTrue(IslandHealthEvaluator.available(facts.copy(accessibilityConnected = false), all).isEmpty())
        assertTrue(IslandHealthEvaluator.available(facts.copy(paused = true), all).isEmpty())
        assertEquals(all, IslandHealthEvaluator.available(ready.copy(flashlight = IslandFlashlightStatus.ReadOnlyOff), all))
    }
    @Test fun problematicProvidersHaveOneWarningAndOpenTheAddOnSection() {
        val issue = report(ready.copy(unverifiedProviders = 2)).issues.single()
        assertEquals("providers", issue.id)
        assertEquals(MessageSeverity.Warning, issue.severity)
        assertEquals(HealthAction.PROVIDERS, issue.action)
        assertTrue(report(ready.copy(unverifiedProviders = 0)).issues.isEmpty())
    }
}
