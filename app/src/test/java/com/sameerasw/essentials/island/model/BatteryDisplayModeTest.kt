package com.sameerasw.essentials.island.model

import org.junit.Assert.*
import org.junit.Test

class BatteryDisplayModeTest {
    @Test fun legacyConfigurationsKeepTheirBehavior() {
        assertEquals(BatteryDisplayMode.Always, BatteryDisplayMode.resolve(null, false))
        assertEquals(BatteryDisplayMode.Low, BatteryDisplayMode.resolve(null, true))
        assertEquals(BatteryDisplayMode.Low, BatteryDisplayMode.resolve("unknown", true))
        assertEquals(BatteryDisplayMode.Charging, BatteryDisplayMode.resolve("charging", true))
        assertEquals(BatteryDisplayMode.Low, BatteryDisplayMode.resolve("charging", true, devices = true))
        assertEquals(BatteryAlertMode.All, BatteryAlertMode.resolve(null, true))
        assertEquals(BatteryAlertMode.Off, BatteryAlertMode.resolve(null, false))
    }

    @Test fun persistentModesRespectCurrentStateAndExactThreshold() {
        assertTrue(BatteryDisplayMode.Always.shows(82, 20))
        assertFalse(BatteryDisplayMode.Always.shows(-1, 20))
        assertFalse(BatteryDisplayMode.Charging.shows(20, 20))
        assertTrue(BatteryDisplayMode.Charging.shows(100, 20, plugged = true))
        assertTrue(BatteryDisplayMode.Low.shows(20, 20))
        assertFalse(BatteryDisplayMode.Low.shows(21, 20))
        assertTrue(BatteryDisplayMode.ChargingOrLow.shows(80, 20, plugged = true))
        assertTrue(BatteryDisplayMode.ChargingOrLow.shows(19, 20))
        assertFalse(BatteryDisplayMode.ChargingOrLow.shows(21, 20))
        assertTrue(BatteryDisplayMode.PowerSaving.shows(60, 20, powerSaving = true))
        assertFalse(BatteryDisplayMode.PowerSaving.shows(60, 20))
        assertFalse(BatteryDisplayMode.AlertsOnly.shows(5, 20, plugged = true, powerSaving = true))
    }

    @Test fun alertSelectionFiltersEventsIndependentlyOfPersistentState() {
        assertTrue(BatteryAlert.entries.all(BatteryAlertMode.All::includes))
        assertFalse(BatteryAlert.entries.any(BatteryAlertMode.Off::includes))
        assertTrue(BatteryAlertMode.Charging.includes(BatteryAlert.Charging))
        assertFalse(BatteryAlertMode.Charging.includes(BatteryAlert.Low))
        assertTrue(BatteryAlertMode.Low.includes(BatteryAlert.Critical))
        assertFalse(BatteryAlertMode.Low.includes(BatteryAlert.Charging))
        assertTrue(BatteryAlertMode.ChargingOrLow.includes(BatteryAlert.Low))
        assertFalse(BatteryAlertMode.ChargingOrLow.includes(BatteryAlert.Saver))
        assertTrue(BatteryAlertMode.PowerSaving.includes(BatteryAlert.Saver))
        assertFalse(BatteryAlertMode.PowerSaving.includes(BatteryAlert.Critical))
    }
}
