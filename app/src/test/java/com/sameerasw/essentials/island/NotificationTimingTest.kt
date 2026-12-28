package com.sameerasw.essentials.island

import com.sameerasw.essentials.island.plugins.notifications.NotificationDurations
import com.sameerasw.essentials.island.plugins.notifications.PopupMode
import com.sameerasw.essentials.island.plugins.notifications.PopupTimer
import com.sameerasw.essentials.island.plugins.notifications.nextAgeTick
import com.sameerasw.essentials.island.plugins.notifications.notificationAge
import com.sameerasw.essentials.island.state.Cancellable
import com.sameerasw.essentials.island.state.DelayScheduler
import com.sameerasw.essentials.services.notificationPostTime
import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.nesland.R

class NotificationTimingTest {
    private val durations = NotificationDurations(4_500, 7_000, 12_000, null)
    private var now = 0L
    private var fired = 0
    private val tasks = mutableMapOf<() -> Unit, Long>()
    private val scheduler = DelayScheduler { delay, task ->
        tasks[task] = now + delay
        Cancellable { tasks.remove(task) }
    }
    private val timer = PopupTimer(scheduler, { now }) { fired++ }

    @Test fun delayedExtractionAndReopeningDoNotResetAge() {
        val posted = 2_000L
        val live = notificationPostTime(posted, 1_000, 10_000)
        val snapshot = notificationPostTime(posted, 1_000, 182_000)
        assertEquals(posted, live)
        assertEquals(live, snapshot)
        assertEquals(3L, notificationAge(182_000 - snapshot).count)
        assertEquals(1_000L, notificationPostTime(0, 1_000, 2_000))
        assertEquals(2_000L, notificationPostTime(3_000, 0, 2_000))
    }

    @Test fun labelsChangeAtTheAlertBoundaryAndTolerateClockRollback() {
        assertEquals(1L, nextAgeTick(59_999))
        assertEquals(60_000L, nextAgeTick(60_000))
        assertEquals(60_000L, nextAgeTick(-100))
        assertEquals(R.string.island_time_ago_now, notificationAge(-1).label)
        assertEquals(R.string.island_time_ago_now, notificationAge(59_999).label)
        assertEquals(R.string.island_time_ago_min, notificationAge(60_000).label)
        assertEquals(R.string.island_time_ago_hr, notificationAge(3_600_000).label)
        assertEquals(R.string.island_time_ago_day, notificationAge(31 * 3_600_000L).label)
    }

    @Test fun manualExpansionReplacesRemainingPreviewEvenWhileHeld() {
        timer.restart(durations.forMode(PopupMode.PREVIEW))
        assertEquals(7_000L, tasks.values.single())
        now = 6_950
        timer.hold(true)
        timer.restart(durations.forMode(PopupMode.MANUAL_CARD))
        assertTrue(tasks.isEmpty())
        now = 8_000
        timer.hold(false)
        assertEquals(20_000L, tasks.values.single())
        now = 10_500
        timer.hold(true)
        now = 12_000
        timer.hold(false)
        assertEquals(21_500L, tasks.values.single())
        tasks.keys.single().invoke()
        assertEquals(1, fired)
    }

    @Test fun zeroCancelsOldDeadlineAndDoesNotAdvanceTheQueue() {
        timer.restart(100)
        timer.hold(true)
        timer.restart(durations.copy(expandedMs = 0).forMode(PopupMode.MANUAL_CARD))
        timer.hold(false)
        assertTrue(tasks.isEmpty())
        timer.restart(durations.forMode(PopupMode.AUTOMATIC_CARD))
        assertEquals(7_000L, tasks.values.single())
        timer.cancel()
        assertTrue(tasks.isEmpty())
    }

    @Test fun otpHasPrecedenceInEveryMode() {
        for (mode in PopupMode.entries) {
            assertEquals(60_000L, durations.copy(otpMs = 60_000, expandedMs = 0).forMode(mode))
        }
    }
}
