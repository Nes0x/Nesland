package com.sameerasw.essentials.island.ui

import android.app.Application
import android.os.Handler
import android.os.Looper
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@LooperMode(LooperMode.Mode.PAUSED)
class NotificationHoldTest {
    @Test fun skippedAndSlowVisualsUseTheSameDeadlineAndReleaseCancelsRecognition() {
        val looper = Looper.getMainLooper()
        val clock = shadowOf(looper)
        val scope = CoroutineScope(Handler(looper).asCoroutineDispatcher().immediate)
        for (slow in listOf(false, true)) {
            var opened = false
            val job = scope.launch {
                awaitNotificationHold({ assertEquals(420L, it) }) { if (slow) awaitCancellation() }
                opened = true
            }
            clock.idleFor(Duration.ofMillis(539))
            assertFalse(opened)
            clock.idleFor(Duration.ofMillis(1))
            assertTrue(opened)
            assertTrue(job.isCompleted)
        }
        val cancelled = scope.launch { awaitNotificationHold({}) {}; fail("released") }
        clock.idleFor(Duration.ofMillis(500))
        cancelled.cancel()
        clock.idleFor(Duration.ofMillis(100))
        assertTrue(cancelled.isCancelled)
    }
}
