package com.sameerasw.essentials.island.service

import android.app.Activity
import android.app.Application
import android.graphics.Rect
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.lang.reflect.Proxy
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SharedOverlayRecoveryTest {
    private val layer = SharedOverlayWindow.Layer.Island

    @After fun reset() {
        SharedOverlayWindow.detach(layer)
        SharedOverlayWindow.detach(SharedOverlayWindow.Layer.Duo)
    }

    /**
     * A controlled WindowManager that attaches roots to a real attached Activity view tree.
     * It models system detachment and a transient rejected add without testing Android internals.
     */
    private class Manager(val parent: FrameLayout) {
        var attempts = 0
        var failedAdds = 0
        var lastParams: WindowManager.LayoutParams? = null
        val windowManager: WindowManager = Proxy.newProxyInstance(
            WindowManager::class.java.classLoader,
            arrayOf(WindowManager::class.java),
        ) { _, method, args ->
            when (method.name) {
                "addView" -> {
                    attempts++
                    if (failedAdds > 0) {
                        failedAdds--
                        throw WindowManager.BadTokenException("Transient overlay attachment failure")
                    }
                    val view = args[0] as View
                    lastParams = WindowManager.LayoutParams().also {
                        it.copyFrom(args[1] as WindowManager.LayoutParams)
                    }
                    parent.addView(view)
                    null
                }
                "removeView", "removeViewImmediate" -> {
                    parent.removeView(args[0] as View)
                    null
                }
                "updateViewLayout" -> null
                else -> error("Unexpected WindowManager call: ${method.name}")
            }
        } as WindowManager

        fun loseRoot() = parent.removeAllViews()
    }

    private fun withWindow(block: (Activity, Manager, View) -> Unit) {
        val lifecycle = Robolectric.buildActivity(Activity::class.java).setup()
        val activity = lifecycle.get()
        val parent = FrameLayout(activity)
        activity.setContentView(parent)
        val clock = shadowOf(Looper.getMainLooper())
        clock.idle()
        try {
            assertTrue(parent.isAttachedToWindow)
            val manager = Manager(parent)
            val child = View(activity)
            assertTrue(SharedOverlayWindow.attach(activity, manager.windowManager, layer, child, Rect(20, 0, 300, 150)))
            clock.idleFor(Duration.ofMillis(900))
            assertTrue(child.isAttachedToWindow)
            assertEquals(1, manager.attempts)
            block(activity, manager, child)
        } finally {
            SharedOverlayWindow.detach(layer)
            lifecycle.pause().stop().destroy()
        }
    }

    @Test fun unexpectedDetachRecoversSameRegisteredChildAfterRejectedRebuild() = withWindow { _, manager, child ->
        val clock = shadowOf(Looper.getMainLooper())
        val shifted = Rect(10, 0, 310, 160)
        SharedOverlayWindow.setWindowRect(shifted, focusable = true)
        manager.failedAdds = 1
        manager.loseRoot()
        assertFalse(child.isAttachedToWindow)
        clock.idleFor(Duration.ofMillis(800))
        assertEquals(2, manager.attempts)
        assertFalse(child.isAttachedToWindow)
        assertTrue(SharedOverlayWindow.isAttached(layer))
        clock.idleFor(Duration.ofMillis(800))
        assertEquals(3, manager.attempts)
        assertTrue(child.isAttachedToWindow)
        assertTrue(SharedOverlayWindow.isAttached(layer))
        val params = requireNotNull(manager.lastParams)
        assertEquals(shifted.width(), params.width)
        assertEquals(shifted.height(), params.height)
        assertEquals(shifted.left, params.x)
        assertEquals(0, params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        clock.idleFor(Duration.ofSeconds(2))
        assertEquals(3, manager.attempts)
    }

    @Test fun removingLayerDuringFailedRecoveryNeverReattachesIt() = withWindow { _, manager, child ->
        val clock = shadowOf(Looper.getMainLooper())
        manager.failedAdds = 1
        manager.loseRoot()
        clock.idleFor(Duration.ofMillis(800))
        assertEquals(2, manager.attempts)
        SharedOverlayWindow.detach(layer, child)
        SharedOverlayWindow.revalidate(resetAttempts = true)
        clock.idleFor(Duration.ofSeconds(20))
        assertEquals(2, manager.attempts)
        assertFalse(child.isAttachedToWindow)
    }

    @Test fun replacementSurvivesOldOwnerDetachAndRepeatedConfigurationChanges() = withWindow { activity, manager, child ->
        val replacement = View(activity)
        assertTrue(SharedOverlayWindow.attach(activity, manager.windowManager, layer, replacement, Rect(0, 0, 80, 60)))
        val beforeLoss = manager.attempts
        SharedOverlayWindow.detach(layer, child)
        manager.loseRoot()
        repeat(4) { SharedOverlayWindow.revalidate(resetAttempts = true) }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        assertFalse(child.isAttachedToWindow)
        assertTrue(replacement.isAttachedToWindow)
        assertEquals(beforeLoss + 1, manager.attempts)
    }

    @Test fun ordinaryRefreshDoesNotPollAfterBudgetAndWakeCanRecover() = withWindow { _, manager, child ->
        val clock = shadowOf(Looper.getMainLooper())
        manager.failedAdds = 100
        manager.loseRoot()
        clock.idleFor(Duration.ofSeconds(20))
        val stopped = manager.attempts
        assertTrue(stopped > 1)
        repeat(10) { SharedOverlayWindow.revalidate() }
        clock.idleFor(Duration.ofSeconds(20))
        assertEquals(stopped, manager.attempts)
        manager.failedAdds = 0
        SharedOverlayWindow.revalidate(resetAttempts = true)
        clock.idle()
        assertTrue(child.isAttachedToWindow)
        assertEquals(stopped + 1, manager.attempts)
    }
}
