package com.sameerasw.essentials.services

import android.app.Application
import android.content.Context
import android.content.Intent
import com.sameerasw.essentials.data.repository.LocationReachedRepository
import com.sameerasw.essentials.domain.model.LocationAlarm
import com.sameerasw.essentials.ui.activities.LocationAlarmActivity
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ArrivalTripTest {
    private val app get() = RuntimeEnvironment.getApplication()

    @Test fun repeatedDestinationDoesNotInheritArrivalOrDistance() {
        val repository = LocationReachedRepository(app)
        repository.saveAlarms(listOf(LocationAlarm(id = "a", isPaused = true)))
        repository.beginTrip("a", 100)
        repository.saveStartDistance(1000f)
        app.getSharedPreferences("essentials_prefs", Context.MODE_PRIVATE).edit()
            .putBoolean(LocationReachedRepository.KEY_TRAVEL_ARRIVED, true).apply()
        assertTrue(repository.hasArrived())
        repository.beginTrip("a", 200)
        assertFalse(repository.hasArrived())
        assertFalse(repository.getAlarms().single().isPaused)
        assertFalse(repository.isCurrentTrip("a", 100))
        assertTrue(repository.isCurrentTrip("a", 200))
        assertEquals(0f, repository.getStartDistance(), 0f)
    }

    @Test fun restartingTheSameDestinationClosesThePreviousAlarmWindow() {
        val repository = LocationReachedRepository(app)
        repository.saveAlarms(listOf(LocationAlarm(id = "a")))
        repository.beginTrip("a", 100)
        app.getSharedPreferences("essentials_prefs", Context.MODE_PRIVATE).edit()
            .putBoolean(LocationReachedRepository.KEY_TRAVEL_ARRIVED, true).apply()
        val arrival = Intent(app, LocationAlarmActivity::class.java)
            .putExtra(LocationReachedService.EXTRA_TRIP_ID, "a")
            .putExtra(LocationReachedService.EXTRA_TRIP_START, 100L)
        val window = Robolectric.buildActivity(LocationAlarmActivity::class.java, arrival).create()
        try {
            assertFalse(window.get().isFinishing)
            repository.beginTrip("a", 200)
            assertTrue(window.get().isFinishing)
        } finally {
            window.destroy()
        }
        assertTrue(repository.isCurrentTrip("a", 200))
    }

    @Test fun delayedStopFromPreviousTripCannotCancelTheReplacement() {
        val repository = LocationReachedRepository(app)
        repository.saveAlarms(listOf(LocationAlarm(id = "a")))
        repository.beginTrip("a", 200)
        val controller = Robolectric.buildService(LocationReachedService::class.java).create()
        try {
            val stop = Intent(LocationReachedService.ACTION_STOP)
                .putExtra(LocationReachedService.EXTRA_TRIP_ID, "a")
                .putExtra(LocationReachedService.EXTRA_TRIP_START, 100L)
            controller.get().onStartCommand(stop, 0, 1)
            assertTrue(repository.isCurrentTrip("a", 200))
            controller.get().onStartCommand(stop.putExtra(LocationReachedService.EXTRA_TRIP_START, 200L), 0, 2)
            assertNull(repository.getActiveAlarmId())
        } finally {
            controller.destroy()
        }
    }
}
