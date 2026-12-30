package com.sameerasw.essentials.utils.chronometer

import android.app.Application
import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.os.Process
import android.service.notification.StatusBarNotification
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ChronometerActionTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val timers = ChronometerRepository

    @After fun reset() = timers.clear()

    private fun post(label: String, request: Int): ChronometerAction {
        val intent = PendingIntent.getBroadcast(app, request, Intent(label).setPackage(app.packageName), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(app, "timer")
            .setOngoing(true).setUsesChronometer(true).setWhen(System.currentTimeMillis())
            .addAction(Notification.Action.Builder(null, label, intent).build()).build()
        timers.onPosted(app, StatusBarNotification("com.android.deskclock", "com.android.deskclock",
            1, null, 1000, 0, 0, n, Process.myUserHandle(), 10L))
        return timers.entries.value.single().actions.single()
    }

    @Test fun onlyTheCurrentClockButtonIsSentAndCancelledActionsReportFailure() {
        val reset = post("Reset", 1)
        assertTrue(timers.performAction(app, reset))
        val stop = post("Stop", 2)
        assertFalse(timers.performAction(app, reset))
        assertTrue(timers.performAction(app, stop))
        assertEquals(listOf("Reset", "Stop"), shadowOf(app).broadcastIntents.map { it.action }.filter { it in setOf("Reset", "Stop") })
        stop.intent!!.cancel()
        assertFalse(timers.performAction(app, stop))
        val removed = post("Stop", 3)
        timers.clear()
        assertFalse(timers.performAction(app, removed))
    }

    @Test fun customButtonsReportFailureAndNeverDispatchTheSameActionTwice() {
        var calls = 0
        val button = ChronometerAction("Reset", null) { calls++; false }
        assertFalse(button.perform(app))
        assertEquals(1, calls)
        assertFalse(ChronometerAction("Stop", null) { error("detached") }.perform(app))
        assertTrue(ChronometerAction("Stop", null) { true }.perform(app))
    }
}
