package pl.nes0x.nesland.compatibility

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CompatibilitySettingsPersistenceTest {
    private val context = InstrumentationRegistry.getInstrumentation().context
    private val prefs = context.getSharedPreferences(CompatibilitySettings.preferencesName, Context.MODE_PRIVATE)

    @Before
    fun resetBefore() { prefs.edit().clear().commit() }

    @After
    fun resetAfter() { prefs.edit().clear().commit() }

    @Test
    fun choicesRemainIndependentOfManualPauseAndArePreservedOnReselection() {
        val bank = "com.example.bank"
        val wallet = "com.example.wallet"
        CompatibilitySettings.setApps(context, setOf(bank, wallet))
        CompatibilitySettings.setPolicy(context, bank, CompatibilityAppPolicy(false, 3000))
        CompatibilitySettings.setManualPaused(context, true)
        CompatibilitySettings.setApps(context, setOf(bank))
        assertEquals(
            CompatibilityConfig(mapOf(bank to CompatibilityAppPolicy(false, 3000)), true),
            CompatibilitySettings.read(context),
        )
        CompatibilitySettings.setManualPaused(context, false)
        CompatibilitySettings.setApps(context, setOf(bank, wallet))
        assertEquals(
            CompatibilityConfig(mapOf(bank to CompatibilityAppPolicy(false, 3000), wallet to CompatibilityAppPolicy(suspendAccessibility = true)), false),
            CompatibilitySettings.read(context),
        )
    }

    @Test
    fun explicitDisableCannotBeUndoneByLegacyPermissionAutomation() {
        CompatibilitySettings.markOwnAccessibilityDisabled(context)
        assertFalse(CompatibilitySettings.read(context).manualPaused)
        assertTrue(CompatibilitySettings.read(context).ownAccessibilityDisabled)
        CompatibilitySettings.setManualPaused(context, false)
        assertFalse(CompatibilitySettings.mayAutoEnableAccessibility(context))
        CompatibilitySettings.onOwnAccessibilityConnected(context)
        assertTrue(CompatibilitySettings.mayAutoEnableAccessibility(context))
        CompatibilitySettings.setApps(context, setOf("com.example.bank"))
        assertFalse(CompatibilitySettings.mayAutoEnableAccessibility(context))
    }

    @Test
    fun removingAnAppAlsoRemovesItsOldPolicy() {
        val bank = "com.example.bank"
        CompatibilitySettings.setApps(context, setOf(bank))
        CompatibilitySettings.setPolicy(context, bank, CompatibilityAppPolicy(false, 1000))
        CompatibilitySettings.setApps(context, emptySet())
        CompatibilitySettings.setPolicy(context, bank, CompatibilityAppPolicy(false, 5000))
        CompatibilitySettings.setApps(context, setOf(bank))
        assertEquals(CompatibilityAppPolicy(suspendAccessibility = true), CompatibilitySettings.read(context).apps[bank])
    }
    @Test
    fun automaticPauseRemembersOptInWithoutChangingManualPause() {
        val pkg = "com.example.protected"
        CompatibilitySettings.setApps(context, setOf(pkg))
        CompatibilitySettings.setPolicy(context, pkg, CompatibilityAppPolicy(suspendAccessibility = true))
        assertTrue(CompatibilitySettings.read(context).apps.getValue(pkg).suspendAccessibility)
        assertTrue(CompatibilitySettings.markOwnAccessibilityDisabled(context))
        val suspended = CompatibilitySettings.read(context)
        assertTrue(suspended.ownAccessibilityDisabled)
        assertFalse(suspended.manualPaused)
        assertFalse(CompatibilitySettings.mayAutoEnableAccessibility(context))
        CompatibilitySettings.onOwnAccessibilityConnected(context)
        assertFalse(CompatibilitySettings.read(context).ownAccessibilityDisabled)
        CompatibilitySettings.setApps(context, emptySet())
        CompatibilitySettings.setApps(context, setOf(pkg))
        assertTrue(CompatibilitySettings.read(context).apps.getValue(pkg).suspendAccessibility)
    }

    @Test
    fun sharedListRecoveryRequiresSeparateLocalOptIn() {
        assertFalse(CompatibilitySettings.read(context).preserveOtherServicesOnRecovery)
        CompatibilitySettings.setPreserveOtherServicesOnRecovery(context, true)
        assertTrue(CompatibilitySettings.read(context).preserveOtherServicesOnRecovery)
        CompatibilitySettings.setPreserveOtherServicesOnRecovery(context, false)
        assertFalse(CompatibilitySettings.read(context).preserveOtherServicesOnRecovery)
    }
}
