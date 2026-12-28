package pl.nes0x.nesland.compatibility

import com.sameerasw.essentials.domain.model.AppSelection
import com.sameerasw.essentials.domain.registry.AppSettingsRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import pl.nes0x.nesland.R

class CompatibilitySettingsUiTest {
    @Test
    fun appPickerKeepsDisabledPoliciesAndUninstalledPackagesUntilExplicitlyRemoved() {
        val configured = setOf("com.example.disabled", "com.example.remove", "com.example.uninstalled")
        val picker = listOf(
            AppSelection("com.example.disabled", true),
            AppSelection("com.example.remove", false),
            AppSelection("com.example.new", true),
            AppSelection("com.example.other", false),
        )

        assertEquals(
            setOf("com.example.disabled", "com.example.uninstalled", "com.example.new"),
            compatibilitySelectedPackages(configured, picker),
        )
        assertEquals(configured, compatibilitySelectedPackages(configured, emptyList()))
    }

    @Test
    fun resumeDelayChoicesMatchSupportedDefaultAndUserOptions() {
        assertEquals(listOf(0L, 1_000L, 3_000L, 5_000L), compatibilityResumeDelayOptionsMs)
        assertEquals(compatibilityResumeDelayOptionsMs.first(), CompatibilityAppPolicy().resumeDelayMs)
    }

    @Test
    fun settingsSearchAndCopiedLinksHaveOneCanonicalEntry() {
        val setting = AppSettingsRegistry.find(AppSettingsRegistry.COMPATIBILITY)
        assertNotNull(setting)
        assertEquals(R.string.compatibility_title, setting?.title)
        assertEquals(1, AppSettingsRegistry.ALL.count { it.key == AppSettingsRegistry.COMPATIBILITY })
    }
}