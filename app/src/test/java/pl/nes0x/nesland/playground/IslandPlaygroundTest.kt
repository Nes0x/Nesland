package pl.nes0x.nesland.playground

import android.app.Application
import android.content.Context
import com.sameerasw.essentials.data.repository.SettingsRepository
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class IslandPlaygroundTest {
    @After fun reset() { IslandPlayground.stop() }

    @Test fun ordinaryScreensAndRendererSeeDraftWithoutPersistingOrOverridingSystemFlags() {
        val app = RuntimeEnvironment.getApplication()
        val live = SettingsRepository(app)
        live.setIslandShowGlowEnabled(true)
        live.setIslandAnimationStyle("smooth")
        live.putBoolean(SettingsRepository.KEY_ISLAND_SUPPRESS_SYSTEM_HEADS_UP, false)
        val editor = SettingsRepository.islandEditor(app)
        val render = SettingsRepository.islandRenderer(app, IslandRenderSettings::accepts)
        IslandPlayground.start()
        editor.setIslandShowGlowEnabled(false)
        editor.setIslandAnimationStyle("bloom")
        editor.setIslandSuppressSystemHeadsUpEnabled(true)
        assertFalse(editor.isIslandShowGlowEnabled())
        assertFalse(render.isIslandShowGlowEnabled())
        assertEquals("bloom", render.getIslandAnimationStyle())
        assertTrue(editor.isIslandSuppressSystemHeadsUpEnabled())
        assertFalse(render.isIslandSuppressSystemHeadsUpEnabled())
        assertTrue(live.isIslandShowGlowEnabled())
        assertEquals("smooth", live.getIslandAnimationStyle())
        assertFalse(live.isIslandSuppressSystemHeadsUpEnabled())
        IslandPlayground.stop()
        assertTrue(editor.isIslandShowGlowEnabled())
        assertEquals("smooth", render.getIslandAnimationStyle())
        assertFalse(editor.isIslandSuppressSystemHeadsUpEnabled())
    }

    @Test fun normalEditorWritesPersistOnlyOutsideTestModeAndExpiredEditorsCannotReplay() {
        val app = RuntimeEnvironment.getApplication()
        val editor = IslandPlayground.editor(app)
        val disk = app.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
        val key = SettingsRepository.KEY_ISLAND_SHOW_GLOW
        editor.edit().putBoolean(key, true).apply()
        assertTrue(disk.getBoolean(key, false))
        IslandPlayground.start()
        val delayed = editor.edit().putBoolean(key, false)
        editor.edit().putBoolean(key, false).apply()
        assertFalse(editor.getBoolean(key, true))
        IslandPlayground.stop()
        assertFalse(delayed.commit())
        assertTrue(disk.getBoolean(key, false))
        assertTrue(editor.getBoolean(key, false))
    }

    @Test fun independentExternalEditsRemainRealAndAreNotRolledBack() {
        val app = RuntimeEnvironment.getApplication()
        val live = SettingsRepository(app)
        val editor = SettingsRepository.islandEditor(app)
        live.setIslandAnimationStyle("smooth")
        IslandPlayground.start()
        editor.setIslandAnimationStyle("bloom")
        live.setIslandAnimationStyle("quick")
        assertEquals("bloom", editor.getIslandAnimationStyle())
        assertEquals("quick", live.getIslandAnimationStyle())
        IslandPlayground.stop()
        assertEquals("quick", editor.getIslandAnimationStyle())
    }

    @Test fun renderAllowlistDoesNotIncludeSystemOrTrustSettings() {
        assertTrue(IslandRenderSettings.accepts(SettingsRepository.KEY_ISLAND_CAMERA_OFFSET_X + "@1080x2400"))
        assertTrue(IslandRenderSettings.accepts(SettingsRepository.KEY_ISLAND_ANIMATION_STYLE))
        assertFalse(IslandRenderSettings.accepts(SettingsRepository.KEY_ISLAND_ENABLED))
        assertFalse(IslandRenderSettings.accepts(SettingsRepository.KEY_ISLAND_HIDE_STATUS_BAR_INSETS))
        assertFalse(IslandRenderSettings.accepts(SettingsRepository.KEY_ISLAND_SUPPRESS_SYSTEM_HEADS_UP))
        assertFalse(IslandRenderSettings.accepts(SettingsRepository.KEY_ISLAND_DISPLAY_RULES_V1))
    }

    @Test fun sampleSourceDoesNotRequireNativeFlashlightOrNotificationAccess() {
        val app = RuntimeEnvironment.getApplication()
        val editor = SettingsRepository.islandEditor(app)
        IslandPlayground.start()
        editor.setIslandShowFlashlightEnabled(true)
        editor.setIslandShowNotificationsEnabled(true)
        val snapshot = PlaygroundItems.snapshot(editor)
        assertTrue("flashlight" in snapshot.enabled)
        assertTrue("notifications" in snapshot.enabled)
        assertTrue(PlaygroundItems.create(app, snapshot).all { it.key.startsWith("playground:") && it.onOpen == null })
    }
}
