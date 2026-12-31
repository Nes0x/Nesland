package pl.nes0x.nesland.ui.playground

import android.app.Application
import android.content.Context
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandAnimationPhase
import com.sameerasw.essentials.island.model.IslandAnimationStyle
import com.sameerasw.essentials.island.ui.IslandMotion
import com.sameerasw.essentials.island.ui.IslandMotionProfile
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PlaygroundSessionTest {
    @Test fun previewSettingsAreIsolatedAndOnlyChangedPresentationSettingsTransfer() {
        val app = RuntimeEnvironment.getApplication()
        val live = SettingsRepository(app)
        live.setIslandShowGlowEnabled(true)
        live.setIslandAnimationStyle("smooth")
        val key = SettingsRepository.KEY_ISLAND_SHOW_GLOW
        val draft = PlaygroundSettings.newSession(app)
        val glow = PlaygroundSettings.entries.first { it.id == key }
        val animation = PlaygroundSettings.entries.first { it.id == SettingsRepository.KEY_ISLAND_ANIMATION_STYLE }
        PlaygroundSettings.write(glow, draft, "false")
        PlaygroundSettings.write(animation, draft, "bloom")
        draft.putBoolean(SettingsRepository.KEY_ISLAND_ENABLED, true)
        val uncopied = app.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).all
        assertTrue(live.isIslandShowGlowEnabled())
        assertEquals("smooth", live.getIslandAnimationStyle())
        assertFalse(draft.isIslandShowGlowEnabled())
        assertEquals("bloom", draft.getIslandAnimationStyle())
        assertFalse(SettingsRepository.KEY_ISLAND_ENABLED in draft.previewChangedKeys(PlaygroundSettings.transferableKeys))
        assertTrue(draft.applyPreview(PlaygroundSettings.transferableKeys))
        assertFalse(live.isIslandShowGlowEnabled())
        assertEquals("bloom", live.getIslandAnimationStyle())
        assertEquals(uncopied[SettingsRepository.KEY_ISLAND_ENABLED],
            app.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).all[SettingsRepository.KEY_ISLAND_ENABLED])
    }

    @Test fun applyDoesNotOverwriteConflictingLiveSettings() {
        val app = RuntimeEnvironment.getApplication()
        val live = SettingsRepository(app)
        live.setIslandAnimationStyle("smooth")
        live.setIslandShowGlowEnabled(true)
        val draft = PlaygroundSettings.newSession(app)
        draft.setIslandAnimationStyle("bloom")
        draft.setIslandShowGlowEnabled(false)
        live.setIslandAnimationStyle("quick")
        assertFalse(draft.applyPreview(PlaygroundSettings.transferableKeys))
        assertEquals("quick", live.getIslandAnimationStyle())
        assertTrue(live.isIslandShowGlowEnabled())
    }

    @Test fun previewMotionDoesNotChangeTheLiveProfile() {
        val live = SettingsRepository(RuntimeEnvironment.getApplication())
        IslandMotion.bind(live)
        live.setIslandAnimationStyle("smooth")
        val draft = PlaygroundSettings.newSession(RuntimeEnvironment.getApplication())
        draft.setIslandAnimationStyle("quick")
        draft.setIslandAnimationPhaseStyle(IslandAnimationPhase.Expand, "unfold")
        val motion = IslandMotionProfile(draft.islandAnimationConfig())
        assertEquals(IslandAnimationStyle.Smooth, IslandMotion.style)
        assertEquals(IslandAnimationStyle.Quick, motion.style)
        assertEquals(IslandAnimationStyle.Unfold, motion.styleFor(IslandAnimationPhase.Expand))
        assertNotSame(IslandMotion, motion)
    }

    @Test fun testCatalogHasNoMasterToggleOrPrivilegedActions() {
        val entries = PlaygroundSettings.entries
        assertTrue(entries.size >= 45)
        assertEquals(entries.map { it.id }.distinct(), entries.map { it.id })
        assertFalse(SettingsRepository.KEY_ISLAND_ENABLED in PlaygroundSettings.transferableKeys)
        assertFalse(SettingsRepository.KEY_ISLAND_SUPPRESS_SYSTEM_HEADS_UP in PlaygroundSettings.transferableKeys)
        assertTrue(entries.all { it.previewAccess != null })
    }
}
