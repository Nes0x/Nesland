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
        val session = PlaygroundItems.Session(app, editor, onChange = {})
        val items = session.items(snapshot.copy(enabled = setOf("flashlight", "notifications")))
        assertEquals(setOf("flashlight", "notifications"), items.map { it.key }.toSet())
        assertTrue(items.all { it.expanded != null && it.onOpen == null })
        session.close()
    }

    @Test fun sampleCallUsesLiveCallPresentationAndOnlySessionState() {
        val app = RuntimeEnvironment.getApplication()
        val editor = SettingsRepository.islandEditor(app)
        IslandPlayground.start()
        editor.setIslandShowCallsEnabled(true)
        var now = 100_000L
        var changes = 0
        val session = PlaygroundItems.Session(app, editor, onChange = { changes++ }, clock = { now })
        val snapshot = PlaygroundItems.snapshot(editor).copy(enabled = setOf("calls"))
        val ringing = session.items(snapshot).single()
        assertEquals("call", ringing.key)
        assertEquals(com.sameerasw.essentials.island.model.IslandPriority.CALL, ringing.priority)
        assertEquals("call.ringing", ringing.compact.last().key)
        assertNotNull(ringing.expanded)
        assertNotNull(ringing.line?.endSlot)
        assertNull(ringing.onOpen)
        assertFalse(session.needsTick(snapshot))

        session.answerCall()
        now += 5_000L
        val connected = session.items(snapshot).single()
        assertEquals("call.timer", connected.compact.last().key)
        assertEquals("00:05", connected.line?.end)
        assertTrue(session.needsTick(snapshot))
        session.endCall()
        assertTrue(session.items(snapshot).isEmpty())
        assertFalse(session.needsTick(snapshot))
        assertEquals(2, changes)

        session.close()
        session.answerCall()
        assertEquals(2, changes)
        assertTrue(session.items(snapshot).isEmpty())
        assertFalse(session.needsTick(snapshot))
    }

    @Test fun onlyChangingSampleNeedsARebuiltItemWithoutRealSourceAccess() {
        val app = RuntimeEnvironment.getApplication()
        val editor = SettingsRepository.islandEditor(app)
        IslandPlayground.start()
        var now = 100_000L
        val session = PlaygroundItems.Session(app, editor, onChange = {}, clock = { now })
        val snapshot = PlaygroundItems.snapshot(editor).copy(enabled = setOf("timer", "nfc"))
        val first = session.items(snapshot).associateBy { it.key }
        assertEquals("2:35", first.getValue("timer").line?.end)
        assertNull(first.getValue("nfc").expanded)
        now += 1_000L
        val second = session.items(snapshot).associateBy { it.key }
        assertEquals("2:34", second.getValue("timer").line?.end)
        assertSame(first.getValue("nfc"), second.getValue("nfc"))
        assertNotSame(first.getValue("timer"), second.getValue("timer"))
        session.close()
    }
}
