package com.sameerasw.essentials.island.plugins.alarm

import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class NextAlarmTest {
    private val zone = ZoneId.of("Europe/Warsaw")
    private fun time(day: Int, hour: Int, minute: Int) =
        LocalDateTime.of(2026, 12, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test fun noFalseTaskerWakeUpEvenWhenItIsInTheNextMinute() {
        val now = time(22, 13, 25)
        assertNull(displayableAlarmTime(time(22, 13, 26), "net.dinglisch.android.taskerm", now))
        assertEquals(time(22, 13, 26), displayableAlarmTime(time(22, 13, 26), "com.google.android.deskclock", now))
        assertEquals(time(23, 10, 0), displayableAlarmTime(time(23, 10, 0), "com.google.android.deskclock", now))
        assertNull(displayableAlarmTime(now, "com.google.android.deskclock", now))
    }

    @Test fun unrelatedClockAppsAreNotBlockedJustBecauseTheyAreThirdParty() {
        val now = time(22, 13, 25)
        assertEquals(time(23, 10, 0), displayableAlarmTime(time(23, 10, 0), "other.clock.app", now))
        assertEquals(time(23, 10, 0), displayableAlarmTime(time(23, 10, 0), null, now))
    }

    @Test fun briefDistinguishesTodayTomorrowAndLaterInTheDeviceTimezone() {
        val now = time(22, 13, 25)
        assertEquals(AlarmDay.TODAY, alarmDay(time(22, 14, 0), now, zone))
        assertEquals(AlarmDay.TOMORROW, alarmDay(time(23, 10, 0), now, zone))
        assertEquals(AlarmDay.LATER, alarmDay(time(24, 10, 0), now, zone))
    }

    @Test fun privilegedReadFailureLeavesTheAlarmUnavailable() = runBlocking {
        assertNull(readAlarmSafely<Long> { throw SecurityException("binder permission changed") })
        assertNull(readAlarmSafely<Long> { throw IllegalStateException("binder unavailable") })
        assertNull(readAlarmSafely<Long> { throw NoSuchMethodError("unsupported vendor API") })
        assertEquals(123L, readAlarmSafely { 123L })
    }

    @Test fun readErrorsReportFailureWithoutTurningCancellationIntoAnError() = runBlocking {
        var failures = 0
        assertNull(readAlarmSafely<Long>(onFailure = { failures++ }) { throw SecurityException("denied") })
        assertEquals(1, failures)
        assertEquals("alarm", readAlarmSafely(onFailure = { failures++ }) { "alarm" })
        val cancelled = runCatching {
            readAlarmSafely<Long>(onFailure = { failures++ }) { throw CancellationException("closed") }
        }
        assertTrue(cancelled.exceptionOrNull() is CancellationException)
        assertEquals(1, failures)
    }

    @Test fun missingPublicAlarmRequiresExplicitRecoveryOrAnActiveVerifiedRecovery() {
        assertFalse(mayRecoverAlarm(false, false, false, false))
        assertTrue(mayRecoverAlarm(false, false, true, false))
        assertTrue(mayRecoverAlarm(false, false, false, true))
        assertFalse(mayRecoverAlarm(true, false, true, true))
        assertTrue(mayRecoverAlarm(true, true, false, false))
    }

    @Test fun verifiedManualRecoverySurvivesDeletingAndReplacingAnAlarm() {
        var active = keepManualRecovery(false, explicitCheck = true, verifiedRecovery = true)
        assertTrue(active)
        active = keepManualRecovery(active, explicitCheck = false, verifiedRecovery = false)
        assertTrue(active)
        assertTrue(mayRecoverAlarm(false, false, false, active))
        assertTrue(keepManualRecovery(active, explicitCheck = false, verifiedRecovery = true))
    }

    @Test fun failedOrAutomaticLookupDoesNotOptInToMissingPublicAlarmRecovery() {
        assertFalse(keepManualRecovery(false, explicitCheck = true, verifiedRecovery = false))
        assertFalse(keepManualRecovery(false, explicitCheck = false, verifiedRecovery = true))
    }

    @Test fun hiddenAlarmsOnlyUseFrequentPollingWhileEditingTheClock() {
        assertEquals(5_000L, alarmRefreshIntervalMs(true))
        assertEquals(60_000L, alarmRefreshIntervalMs(false))
    }

    @Test fun clockChangeOrExplicitCheckInvalidatesEvenFreshFallbackCache() {
        assertTrue(isAlarmCacheFresh(2L, 2L, 100L, 5_000L, false))
        assertFalse(isAlarmCacheFresh(2L, 3L, 100L, 5_000L, false))
        assertFalse(isAlarmCacheFresh(2L, 2L, 100L, 5_000L, true))
        assertFalse(isAlarmCacheFresh(2L, 2L, 5_000L, 5_000L, false))
        assertFalse(isAlarmCacheFresh(2L, 2L, -1L, 5_000L, false))
        assertFalse(isAlarmCacheFresh(2L, 2L, 0L, 0L, false))
    }

    @Test fun aNormalRefreshRetainsOnlyAnUnexpiredVerifiedAlarmWithinTheWindow() {
        assertTrue(canRetainAlarmDuringRefresh(10_000L, 1_000L, 10_000L, true))
        assertFalse(canRetainAlarmDuringRefresh(null, 1_000L, 10_000L, true))
        assertFalse(canRetainAlarmDuringRefresh(1_000L, 1_000L, 10_000L, true))
        assertFalse(canRetainAlarmDuringRefresh(10_000L, 1_000L, 5_000L, true))
        assertFalse(canRetainAlarmDuringRefresh(10_000L, 1_000L, 10_000L, false))
    }

    @Test fun unchangedAlarmPresentationDoesNotRequirePublishingANewIslandItem() {
        val alarm = ResolvedClockAlarm(10_000L, "clock")
        val item = AlarmPresentation(alarm, "Alarm", "08:00", "08:00", "08:00", "In 1 hour")
        assertEquals(item, item.copy(alarm = alarm.copy()))
        assertNotEquals(item, item.copy(alarm = alarm.copy(triggerTime = 20_000L)))
        assertNotEquals(item, item.copy(alarm = alarm.copy(sourcePackage = "other.clock")))
        assertNotEquals(item, item.copy(remainingFull = "In 59 minutes"))
        assertNotEquals(item, item.copy(compactText = null))
    }

    @Test fun alarmReadCancellationIsNotSwallowed() = runBlocking {
        val result = runCatching { readAlarmSafely<Long> { throw CancellationException("closed") } }
        assertTrue(result.exceptionOrNull() is CancellationException)
    }

    @Test fun countdownRefreshNeverOutlivesTheAlarm() {
        assertEquals(1L, alarmPresentationDelayMs(1L))
        assertEquals(59_980L, alarmPresentationDelayMs(59_980L))
        assertEquals(50L, alarmPresentationDelayMs(60_000L))
        assertEquals(1_050L, alarmPresentationDelayMs(61_000L))
    }
}
