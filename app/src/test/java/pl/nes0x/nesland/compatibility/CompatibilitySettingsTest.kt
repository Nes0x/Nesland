package pl.nes0x.nesland.compatibility

import org.junit.Assert.*
import org.junit.Test

class CompatibilitySettingsTest {
    @Test
    fun onlyAppPackagesAreSelectableAndOwnServiceCannotBeLockedOut() {
        val own = "pl.nes0x.nesland"
        assertTrue(CompatibilitySettings.isSelectablePackage("com.example.bank", own))
        assertTrue(CompatibilitySettings.isSelectablePackage("com.example_bank.mobile", own))
        listOf("", "android", "com.android.systemui", own, "com.example bank", "com.example/other")
            .forEach { assertFalse(it, CompatibilitySettings.isSelectablePackage(it, own)) }
    }

    @Test
    fun restorationDelayIsBoundedAndNeverChangesEnabledPolicy() {
        assertEquals(CompatibilityAppPolicy(false, 0), CompatibilityAppPolicy(false, -1).normalized())
        assertEquals(CompatibilityAppPolicy(true, 5000), CompatibilityAppPolicy(true, Long.MAX_VALUE).normalized())
        assertEquals(CompatibilityAppPolicy(true, 3000), CompatibilityAppPolicy(true, 3000).normalized())
    }
}
