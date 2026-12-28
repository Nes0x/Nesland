package com.sameerasw.essentials.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandNotificationGateTest {
    @Test fun notificationDependentFeaturesCannotBeEnabledWhenNotificationsAreOff() {
        assertFalse(IslandNotificationGate.effective(enabled = true, showNotifications = false))
        assertFalse(IslandNotificationGate.effective(enabled = false, showNotifications = false))
    }

    @Test fun notificationDependentFeaturesKeepTheirValueWhenNotificationsAreOn() {
        assertTrue(IslandNotificationGate.effective(enabled = true, showNotifications = true))
        assertFalse(IslandNotificationGate.effective(enabled = false, showNotifications = true))
    }
}
