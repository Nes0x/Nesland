package com.sameerasw.essentials.island.plugins.travel

import com.sameerasw.essentials.data.repository.LocationReachedRepository
import com.sameerasw.essentials.data.repository.SettingsRepository
import org.junit.Assert.*
import org.junit.Test

class TravelPublicationTest {
    @Test
    fun activeTripIsOnlyPublishedWhenTheToolAndIslandSourceAreEnabled() {
        assertTrue(shouldPublishTravel(toolEnabled = true, showTravel = true, hasActiveAlarm = true, active = true, arrived = false))
        assertFalse(shouldPublishTravel(toolEnabled = false, showTravel = true, hasActiveAlarm = true, active = true, arrived = false))
        assertFalse(shouldPublishTravel(toolEnabled = true, showTravel = false, hasActiveAlarm = true, active = true, arrived = false))
        assertFalse(shouldPublishTravel(toolEnabled = true, showTravel = true, hasActiveAlarm = true, active = false, arrived = false))
        assertFalse(shouldPublishTravel(toolEnabled = true, showTravel = true, hasActiveAlarm = true, active = true, arrived = true))
        // Legacy snapshots can still claim to be active after the user stops a trip.
        assertFalse(shouldPublishTravel(toolEnabled = true, showTravel = true, hasActiveAlarm = false, active = true, arrived = false))
    }

    @Test
    fun toolToggleImmediatelyRefreshesTheTravelSource() {
        val keys = TravelPlugin().settingKeys
        assertTrue(SettingsRepository.KEY_LOCATION_REACHED_TOOL_ENABLED in keys)
        assertTrue(LocationReachedRepository.KEY_ACTIVE_ALARM_ID in keys)
    }
}
