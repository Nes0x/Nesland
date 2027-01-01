package pl.nes0x.nesland.playground

import android.app.Application
import android.content.Context
import com.sameerasw.essentials.data.repository.SettingsRepository
import org.junit.After
import org.junit.Before
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class IslandPlaygroundTest {
    @Before fun bindApplication() {
        IslandPlayground.editor(RuntimeEnvironment.getApplication())
    }

    @After fun reset() { IslandPlayground.stop() }

    @Test fun reusedEditorNeverReplaysAppliedKeysOrClearAcrossIndependentEdits() {
        val app = RuntimeEnvironment.getApplication()
        val editor = IslandPlayground.editor(app)
        val live = SettingsRepository(app)
        val first = SettingsRepository.KEY_ISLAND_SHOW_GLOW
        val second = SettingsRepository.KEY_ISLAND_BALANCE_COMPACT
        val batch = editor.edit()
        batch.clear().putBoolean(first, true).apply()
        live.putBoolean(first, false)
        batch.putBoolean(second, true).apply()
        assertTrue(live.contains(first))
        assertFalse(live.getBoolean(first, true))

        IslandPlayground.start()
        val draft = editor.edit()
        draft.putBoolean(first, true).apply()
        assertTrue(IslandPlayground.hasDraft.value)
        val review = requireNotNull(IslandPlayground.review(app))
        assertTrue(IslandPlayground.applyChanges(app, review, setOf(first)))
        assertFalse(IslandPlayground.hasDraft.value)
        live.putBoolean(first, false)
        draft.putBoolean(second, false).apply()
        assertFalse(editor.getBoolean(first, true))
        IslandPlayground.stop()
        assertFalse(IslandPlayground.hasDraft.value)
        assertTrue(live.getBoolean(second, false))
    }

    @Test fun applyOnlySelectedReviewKeepsOtherDraftValuesAndNeverTransfersSystemFlags() {
        val app = RuntimeEnvironment.getApplication()
        val live = SettingsRepository(app)
        live.setIslandShowGlowEnabled(true)
        live.setIslandAnimationStyle("smooth")
        live.putBoolean(SettingsRepository.KEY_ISLAND_SUPPRESS_SYSTEM_HEADS_UP, false)
        IslandPlayground.start()
        val editor = SettingsRepository.islandEditor(app)
        editor.setIslandShowGlowEnabled(false)
        editor.setIslandAnimationStyle("bloom")
        editor.putBoolean(SettingsRepository.KEY_ISLAND_SUPPRESS_SYSTEM_HEADS_UP, true)
        val review = requireNotNull(IslandPlayground.review(app))
        assertEquals(setOf(SettingsRepository.KEY_ISLAND_SHOW_GLOW, SettingsRepository.KEY_ISLAND_ANIMATION_STYLE), review.ids)
        assertEquals(1, review.unavailableCount)
        assertTrue(IslandPlayground.applyChanges(app, review, setOf(SettingsRepository.KEY_ISLAND_SHOW_GLOW)))
        assertFalse(live.isIslandShowGlowEnabled())
        assertEquals("smooth", live.getIslandAnimationStyle())
        assertEquals("bloom", editor.getIslandAnimationStyle())
        assertFalse(live.isIslandSuppressSystemHeadsUpEnabled())
        IslandPlayground.stop()
        assertEquals("smooth", live.getIslandAnimationStyle())
    }

    @Test fun visibilityDraftRespectsLegacyPreferenceAndRejectsAnExternalRestore() {
        val app = RuntimeEnvironment.getApplication()
        val live = SettingsRepository(app)
        val legacy = SettingsRepository.KEY_ISLAND_HIDE_WHEN_SCREEN_OFF
        live.putBoolean(legacy, false)
        IslandPlayground.start()
        val editor = SettingsRepository.islandEditor(app)
        editor.setIslandShowWhen(SettingsRepository.ISLAND_SHOW_WHEN_SCREEN_ON)
        val review = requireNotNull(IslandPlayground.review(app))
        assertEquals(SettingsRepository.ISLAND_SHOW_WHEN_ALWAYS, review.changes.single().displayBefore)

        live.putBoolean(legacy, true)
        assertFalse(IslandPlayground.applyChanges(app, review, review.ids))
        assertEquals(1, requireNotNull(IslandPlayground.review(app)).conflictCount)
        assertFalse(live.contains(SettingsRepository.KEY_ISLAND_SHOW_WHEN))
        assertEquals(SettingsRepository.ISLAND_SHOW_WHEN_UNLOCKED, live.getIslandShowWhen())
        assertEquals(SettingsRepository.ISLAND_SHOW_WHEN_SCREEN_ON, editor.getIslandShowWhen())
    }

    @Test fun staleReviewAndIndependentEditsCannotOverwriteLiveSettings() {
        val app = RuntimeEnvironment.getApplication()
        val live = SettingsRepository(app)
        live.setIslandAnimationStyle("smooth")
        IslandPlayground.start()
        val editor = SettingsRepository.islandEditor(app)
        editor.setIslandAnimationStyle("bloom")
        val review = requireNotNull(IslandPlayground.review(app))
        live.setIslandAnimationStyle("quick")
        assertFalse(IslandPlayground.applyChanges(app, review, review.ids))
        val next = requireNotNull(IslandPlayground.review(app))
        assertEquals(1, next.conflictCount)
        assertTrue(next.changes.isEmpty())
        assertEquals("quick", live.getIslandAnimationStyle())
        IslandPlayground.stop()
        IslandPlayground.start()
        assertFalse(IslandPlayground.applyChanges(app, review, review.ids))
    }

    @Test fun selectedDisplayProfileAndPaletteValuesUseTheirExactStorageKeys() {
        val app = RuntimeEnvironment.getApplication()
        val disk = app.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
        val repo = SettingsRepository(app)
        val scoped = SettingsRepository.KEY_ISLAND_CAMERA_OFFSET_X + "@1080x2400@portrait"
        disk.edit().putFloat(scoped, 50f).apply()
        repo.setIslandIconColorSelection("dynamic")
        IslandPlayground.start()
        val editor = IslandPlayground.editor(app)
        editor.edit().putFloat(scoped, 42f).apply()
        SettingsRepository.islandEditor(app).setIslandIconColorSelection("custom")
        val review = requireNotNull(IslandPlayground.review(app))
        assertTrue(scoped in review.ids)
        assertTrue(SettingsRepository.KEY_ISLAND_ICON_COLOR_MODE in review.ids)
        assertTrue(IslandPlayground.applyChanges(app, review, review.ids))
        assertEquals(42f, disk.getFloat(scoped, 0f), 0f)
        assertEquals("custom", repo.getIslandIconColorSelection())
    }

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
        assertFalse(IslandRenderSettings.accepts(SettingsRepository.KEY_ISLAND_HIDE_PORTRAIT))
        assertFalse(IslandRenderSettings.accepts(SettingsRepository.KEY_ISLAND_HIDE_LANDSCAPE + "@1080x2400"))
        assertTrue(IslandRenderSettings.accepts(SettingsRepository.KEY_ISLAND_MEDIA_KEEP_EXPANDED))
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
        assertNull(session.nextTickDelay(snapshot))

        session.answerCall()
        now += 5_000L
        val connected = session.items(snapshot).single()
        assertEquals("call.timer", connected.compact.last().key)
        assertEquals("00:05", connected.line?.end)
        assertNotNull(session.nextTickDelay(snapshot))
        session.endCall()
        assertTrue(session.items(snapshot).isEmpty())
        assertNull(session.nextTickDelay(snapshot))
        assertEquals(2, changes)

        session.close()
        session.answerCall()
        assertEquals(2, changes)
        assertTrue(session.items(snapshot).isEmpty())
        assertNull(session.nextTickDelay(snapshot))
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
        session.toggleTimer()
        assertSame(first.getValue("nfc"), session.items(snapshot).single { it.key == "nfc" })
        session.close()
    }

    @Test fun closedSessionDoesNotReceiveCallbacksFromDiskOrSubsequentDrafts() {
        val app = RuntimeEnvironment.getApplication()
        val key = SettingsRepository.KEY_ISLAND_SHOW_GLOW
        val live = SettingsRepository(app)
        live.putBoolean(key, false)
        IslandPlayground.start()
        val editor = IslandPlayground.editor(app)
        var calls = 0
        editor.registerOnSharedPreferenceChangeListener { _, changed -> if (changed == key) calls++ }
        editor.edit().putBoolean(key, true).apply()
        assertEquals(1, calls)
        IslandPlayground.stop()
        live.putBoolean(key, true)
        IslandPlayground.start()
        IslandPlayground.editor(app).edit().putBoolean(key, false).apply()
        assertEquals(1, calls)
    }

    @Test fun delayedSaveCannotAcquireAFreshDiskEditorAfterTheDraftEnds() {
        val app = RuntimeEnvironment.getApplication()
        val key = SettingsRepository.KEY_ISLAND_SHOW_GLOW
        val disk = SettingsRepository(app)
        disk.putBoolean(key, false)
        IslandPlayground.start()
        val session = IslandPlayground.editor(app)
        IslandPlayground.stop()
        assertFalse(session.edit().putBoolean(key, true).commit())
        assertFalse(disk.getBoolean(key, false))
        IslandPlayground.start()
        assertFalse(session.edit().putBoolean(key, true).commit())
        assertFalse(IslandPlayground.editor(app).getBoolean(key, false))
    }

    @Test fun networkSamplesUseDraftFiltersWithoutReadingRealConnections() {
        val app = RuntimeEnvironment.getApplication()
        val live = SettingsRepository(app)
        live.setIslandShowNetworkEnabled(false)
        IslandPlayground.start()
        val editor = SettingsRepository.islandEditor(app)
        editor.setIslandShowNetworkEnabled(true)
        editor.setIslandNetworkActivityEnabled(true)
        editor.setIslandNetworkVpnEnabled(true)
        editor.setIslandShowSignalEnabled(true)
        editor.setIslandSignalWifiEnabled(false)
        editor.setIslandSignalLowOnlyEnabled(true)
        editor.setIslandSignalShowModeEnabled(true)
        editor.setIslandSignalNetworkTypes(setOf(com.sameerasw.essentials.ui.core.pickers.NetworkType.NETWORK_4G))
        val session = PlaygroundItems.Session(app, editor, {})
        fun snapshot() = PlaygroundItems.snapshot(editor).copy(enabled = setOf("network"))
        val sample = snapshot()
        assertEquals(1, sample.signal?.mobileLevel)
        assertEquals("4G", sample.signal?.label)
        val items = session.items(sample)
        assertEquals(setOf("network.wifi", "network.vpn", "signal"), items.map { it.key }.toSet())
        assertTrue(items.all { it.onOpen == null })
        editor.setIslandNetworkActivityEnabled(false)
        editor.setIslandNetworkVpnEnabled(false)
        editor.setIslandSignalNetworkTypes(emptySet())
        assertTrue(session.items(snapshot()).isEmpty())
        assertFalse(live.isIslandShowNetworkEnabled())
    }

    @Test fun gateCountdownExpiresAndRestartsWithoutAnExternalAction() {
        val app = RuntimeEnvironment.getApplication()
        val editor = SettingsRepository.islandEditor(app)
        IslandPlayground.start()
        var now = 0L
        val session = PlaygroundItems.Session(app, editor, {}, clock = { now })
        val snapshot = PlaygroundItems.snapshot(editor).copy(enabled = setOf("conscious_gate"))
        val gate = session.items(snapshot).single()
        assertNull(gate.onOpen)
        assertEquals("00:05", gate.line?.end)
        now += 5_000L
        assertTrue(session.items(snapshot).isEmpty())
        assertNull(session.nextTickDelay(snapshot))
        session.restart("conscious_gate")
        assertEquals("00:05", session.items(snapshot).single().line?.end)
    }

    @Test fun counterWakeupsFollowTheNextDisplayedSecondInEitherDirection() {
        assertEquals(252L, com.sameerasw.essentials.island.plugins.timer.nextCounterTickMs(2_250L, true))
        assertEquals(752L, com.sameerasw.essentials.island.plugins.timer.nextCounterTickMs(2_250L, false))
        assertEquals(1_002L, com.sameerasw.essentials.island.plugins.timer.nextCounterTickMs(2_000L, true))
    }

    @Test fun pauseUsesTheTapTimeAndAnOldSessionCannotMutateANewOne() {
        val app = RuntimeEnvironment.getApplication()
        IslandPlayground.start()
        val settings = SettingsRepository.islandEditor(app)
        var now = 0L
        var changes = 0
        val session = PlaygroundItems.Session(app, settings, { changes++ }, clock = { now })
        val snapshot = PlaygroundItems.snapshot(settings).copy(enabled = setOf("timer"))
        session.items(snapshot)
        now += 1_750L
        session.toggleTimer()
        assertNull(session.nextTickDelay(snapshot))
        now += 5_000L
        assertEquals("2:34", session.items(snapshot).single().line?.end)
        session.toggleTimer()
        assertEquals(252L, requireNotNull(session.nextTickDelay(snapshot)))
        now += 252L
        assertEquals("2:33", session.items(snapshot).single().line?.end)
        IslandPlayground.stop()
        IslandPlayground.start()
        session.toggleTimer()
        assertEquals(2, changes)
        assertTrue(session.items(snapshot).isEmpty())
    }
}
