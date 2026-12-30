package com.sameerasw.essentials.island

import android.app.Application
import com.google.gson.JsonPrimitive
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.configshare.SharedSettingSchema
import com.sameerasw.essentials.island.model.IslandAnimationStyle
import com.sameerasw.essentials.island.model.IslandAnimationPhase
import com.sameerasw.essentials.island.model.settingKey
import com.sameerasw.essentials.island.ui.IslandMotion
import pl.nes0x.nesland.integration.automation.app.AppAutomationCatalog
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class IslandAnimationPreferenceTest {
    @Test fun automationUpdatesTheSharedMotionSnapshotWithoutAnActivityResume() {
        val app = RuntimeEnvironment.getApplication()
        val settings = SettingsRepository(app)
        IslandMotion.bind(settings)
        val main = requireNotNull(AppAutomationCatalog.find(SettingsRepository.KEY_ISLAND_ANIMATION_STYLE))
        val phase = requireNotNull(AppAutomationCatalog.find(IslandAnimationPhase.Collapse.settingKey))
        main.write(app, "quick")
        phase.write(app, "glide")
        assertEquals(IslandAnimationStyle.Quick, IslandMotion.configuration.style)
        assertEquals(IslandAnimationStyle.Glide, IslandMotion.styleFor(IslandAnimationPhase.Collapse))
        phase.write(app, "inherit")
        assertTrue(IslandMotion.configuration.phaseStyles.isEmpty())
        assertEquals(IslandAnimationStyle.Quick, IslandMotion.styleFor(IslandAnimationPhase.Collapse))
    }

    @Test fun oldSmoothSelectionIsRememberedWhenSwitchingFamilies() {
        val settings = SettingsRepository(RuntimeEnvironment.getApplication())
        // An existing 1.0.1 test build stored only the effective style.
        settings.putString(SettingsRepository.KEY_ISLAND_ANIMATION_STYLE, "spring")
        assertEquals("spring", settings.getIslandAnimationSmoothVariant())
        settings.setIslandAnimationStyle("unfold")
        assertEquals("unfold", settings.getIslandAnimationStyle())
        assertEquals("spring", settings.getIslandAnimationSmoothVariant())
        val reopened = SettingsRepository(RuntimeEnvironment.getApplication())
        assertEquals("spring", reopened.getIslandAnimationSmoothVariant())
        reopened.setIslandAnimationStyle(reopened.getIslandAnimationSmoothVariant())
        assertEquals("spring", reopened.getIslandAnimationStyle())
        reopened.setIslandAnimationStyle("minimal")
        reopened.setIslandAnimationStyle("reveal")
        assertEquals("minimal", reopened.getIslandAnimationSmoothVariant())
    }

    @Test fun separatePhaseOverridesPersistAndInheritWithoutChangingMainStyle() {
        val settings = SettingsRepository(RuntimeEnvironment.getApplication())
        settings.setIslandAnimationStyle("spring")
        assertTrue(settings.getIslandAnimationPhaseStyles().isEmpty())
        settings.setIslandAnimationPhaseStyle(IslandAnimationPhase.Expand, "unfold")
        settings.setIslandAnimationPhaseStyle(IslandAnimationPhase.Collapse, "bloom")
        val reopened = SettingsRepository(RuntimeEnvironment.getApplication())
        assertEquals(mapOf(IslandAnimationPhase.Expand to IslandAnimationStyle.Unfold,
            IslandAnimationPhase.Collapse to IslandAnimationStyle.Bloom), reopened.getIslandAnimationPhaseStyles())
        reopened.setIslandAnimationStyle("quick")
        assertEquals("bloom", reopened.getIslandAnimationPhaseStyle(IslandAnimationPhase.Collapse))
        reopened.setIslandAnimationPhaseStyle(IslandAnimationPhase.Collapse, "inherit")
        assertEquals("quick", reopened.getIslandAnimationStyle())
        assertFalse(IslandAnimationPhase.Collapse in reopened.getIslandAnimationPhaseStyles())
        for (phase in IslandAnimationPhase.entries) {
            assertTrue(SettingsRepository.isBackupKey(phase.settingKey))
            assertEquals("inherit", SharedSettingSchema.clean(phase.settingKey, JsonPrimitive("inherit")))
            assertEquals("reveal", SharedSettingSchema.clean(phase.settingKey, JsonPrimitive("reveal")))
            assertNull(SharedSettingSchema.clean(phase.settingKey, JsonPrimitive("unknown")))
        }
    }

    @Test fun allFamiliesAndRememberedVariantsParticipateInConfiguration() {
        val effectiveKey = SettingsRepository.KEY_ISLAND_ANIMATION_STYLE
        val variantKey = SettingsRepository.KEY_ISLAND_ANIMATION_SMOOTH_VARIANT
        assertTrue(SettingsRepository.isBackupKey(effectiveKey))
        assertTrue(SettingsRepository.isBackupKey(variantKey))
        assertEquals(5, IslandAnimationStyle.smoothVariants.size)
        assertEquals(9, IslandAnimationStyle.entries.size)
        for (style in IslandAnimationStyle.entries) {
            assertEquals(style.key, SharedSettingSchema.clean(effectiveKey, JsonPrimitive(style.key)))
            val remembered = SharedSettingSchema.clean(variantKey, JsonPrimitive(style.key))
            if (style.isSmoothVariant) assertEquals(style.key, remembered) else assertNull(remembered)
        }
    }
}
