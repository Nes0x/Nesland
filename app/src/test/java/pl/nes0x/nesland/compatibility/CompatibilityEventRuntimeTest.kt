package pl.nes0x.nesland.compatibility

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf
import android.content.Context
import android.content.ContextWrapper
import android.os.Looper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CompatibilityEventRuntimeTest {
    private val selected = "com.example.protected"
    private val ordinary = "com.example.ordinary"
    private val disabled = "com.example.disabled"
    private val config = CompatibilityConfig(
        mapOf(selected to CompatibilityAppPolicy(suspendAccessibility = true),
            disabled to CompatibilityAppPolicy(suspendAccessibility = false)),
        manualPaused = false,
    )

    @Test fun ordinaryWindowChangesAndDuplicateSelectedEventsDoNotStartSessions() {
        val trigger = AccessibilityEntryTrigger()
        repeat(1000) { assertFalse(trigger.onApp(ordinary, config)) }
        assertFalse(trigger.onApp(disabled, config))
        assertTrue(trigger.onApp(selected, config))
        repeat(1000) { assertFalse(trigger.onApp(selected, config)) }
        assertFalse(trigger.onApp("com.android.systemui", config))
        assertFalse(trigger.onApp(null, config))
        assertFalse(trigger.onApp(selected, config))
        assertFalse(trigger.onApp(ordinary, config))
        assertTrue(trigger.onApp(selected, config))
    }

    @Test fun manualPauseAndExistingSuspensionNeverStartAnotherSession() {
        val trigger = AccessibilityEntryTrigger()
        assertFalse(trigger.onApp(selected, config.copy(manualPaused = true)))
        trigger.reset()
        assertFalse(trigger.onApp(selected, config.copy(ownAccessibilityDisabled = true)))
        trigger.reset()
        assertTrue(trigger.onApp(selected, config))
    }

    @Test fun reconnectObservesOnlyTheCurrentPausePreferences() {
        val app = RuntimeEnvironment.getApplication()
        val previous = object : ContextWrapper(app) {
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(name: String, mode: Int) =
                super.getSharedPreferences("previous_$name", mode)
        }
        val runtime = CompatibilityRuntime
        val owner = Any()
        val transitions = mutableListOf<Boolean>()
        CompatibilitySettings.setManualPaused(previous, true)
        CompatibilitySettings.setManualPaused(app, false)
        try {
            runtime.connect(previous, owner) { transitions.add(it) }
            runtime.disconnect(owner)
            runtime.connect(app, owner) { transitions.add(it) }
            CompatibilitySettings.setManualPaused(app, true)
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(runtime.isPaused)
            CompatibilitySettings.setManualPaused(previous, false)
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(runtime.isPaused)
            assertEquals(listOf(true, false, true), transitions)
        } finally {
            runtime.disconnect(owner)
            CompatibilitySettings.setManualPaused(app, false)
            CompatibilitySettings.setManualPaused(previous, false)
        }
    }

    @Test fun configuredAppsAndOwnServiceMarkerDoNotPauseNotificationData() {
        val app = RuntimeEnvironment.getApplication()
        val runtime = CompatibilityRuntime
        val owner = Any()
        CompatibilitySettings.setManualPaused(app, false)
        CompatibilitySettings.setApps(app, setOf(selected))
        CompatibilitySettings.setPolicy(app, selected, CompatibilityAppPolicy(suspendAccessibility = true))
        val transitions = mutableListOf<Boolean>()
        runtime.connect(app, owner) { transitions.add(it) }
        try {
            val epoch = runtime.epoch
            assertFalse(runtime.isPaused)
            repeat(100) { runtime.onAppChanged(owner, ordinary) }
            assertTrue(CompatibilitySettings.markOwnAccessibilityDisabled(app))
            shadowOf(Looper.getMainLooper()).idle()
            assertFalse(runtime.isPaused)
            assertEquals(epoch, runtime.epoch)
            assertEquals(listOf(false), transitions)
            CompatibilitySettings.onOwnAccessibilityConnected(app)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(epoch, runtime.epoch)
            assertEquals(listOf(false), transitions)
            CompatibilitySettings.setManualPaused(app, true)
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(runtime.isPaused)
            assertEquals(epoch + 1, runtime.epoch)
            CompatibilitySettings.setManualPaused(app, false)
            shadowOf(Looper.getMainLooper()).idle()
            assertFalse(runtime.isPaused)
            assertEquals(listOf(false, true, false), transitions)
        } finally {
            runtime.disconnect(owner)
            CompatibilitySettings.setManualPaused(app, false)
            CompatibilitySettings.setApps(app, emptySet())
        }
    }
}
