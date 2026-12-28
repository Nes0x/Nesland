package com.sameerasw.essentials.island

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.model.ActiveNotificationAlert
import com.sameerasw.essentials.island.model.IslandPluginContext
import com.sameerasw.essentials.island.model.IslandStage
import com.sameerasw.essentials.island.model.PluginRequest
import com.sameerasw.essentials.island.plugins.notifications.NotificationsPlugin
import com.sameerasw.essentials.island.state.IslandController
import com.sameerasw.essentials.island.state.delayScheduler
import com.sameerasw.essentials.services.NotificationListener
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationExpansionTest {
    @Test fun explicitExpansionReplacesStickyPreviewAndResumesAfterTouch() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext
        val context = object : ContextWrapper(app) {
            override fun getSharedPreferences(name: String, mode: Int) =
                app.getSharedPreferences("test_notification_expansion", Context.MODE_PRIVATE)
        }
        val plugin = NotificationsPlugin()
        val main = Handler(Looper.getMainLooper())
        val scope = MainScope()
        val controller = IslandController(main.delayScheduler())
        val collapse = CountDownLatch(1)
        val state = controller.state
        val service = object : AccessibilityService() {
            init { attachBaseContext(context) }
            override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
            override fun onInterrupt() = Unit
        }
        try {
            instrumentation.runOnMainSync {
                val settings = SettingsRepository(context).apply {
                    setIslandLineStageEnabled(true)
                    setIslandNotifPeekStyle(SettingsRepository.ISLAND_NOTIF_PEEK_STYLE_FULL)
                    setIslandTimeoutMs(10_000)
                    setIslandExpandedTimeoutMs(500)
                }
                controller.managesOwnTimeout = { plugin.ownsExpandedTimeout }
                controller.onManualExpand = { plugin.beginManualExpansion() }
                controller.onStateChanged = { plugin.onFocusChanged(it.stage, it.focusedKey) }
                plugin.start(IslandPluginContext(
                    service, settings, scope, main,
                    request = { request ->
                        main.post {
                            controller.setItems(plugin.id, plugin.items.value)
                            controller.handle(request)
                            if (request is PluginRequest.Collapse) collapse.countDown()
                        }
                    },
                    isContentSuppressed = { false },
                    currentStage = { state.value.stage },
                    focusedKey = { state.value.focusedKey },
                ))
                NotificationListener.notifyAlertPosted(
                    ActiveNotificationAlert("simulated_timing", "test.chat", "Test", "Message", null, null),
                )
            }
            instrumentation.waitForIdleSync()
            assertEquals(IslandStage.Line, state.value.stage)
            instrumentation.runOnMainSync {
                plugin.onTouchPauseChanged(true)
                controller.onTap(null)
            }
            assertEquals(IslandStage.Expanded, state.value.stage)
            assertFalse(collapse.await(650, TimeUnit.MILLISECONDS))
            instrumentation.runOnMainSync { plugin.onTouchPauseChanged(false) }
            assertTrue(collapse.await(3, TimeUnit.SECONDS))
            assertEquals(IslandStage.Compact, state.value.stage)
        } finally {
            instrumentation.runOnMainSync {
                controller.onStateChanged = null
                plugin.stop()
                scope.cancel()
                app.deleteSharedPreferences("test_notification_expansion")
            }
        }
    }
}
