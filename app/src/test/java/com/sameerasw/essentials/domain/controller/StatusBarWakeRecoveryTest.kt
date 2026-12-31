package com.sameerasw.essentials.domain.controller

import com.sameerasw.essentials.utils.StatusBarManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusBarWakeRecoveryTest {
    @Test fun unchangedRequestedFlagsAreSentAfterWakeOnlyWhenForced() {
        val flags = setOf(StatusBarManager.FLAG_SYSTEM_ICONS, StatusBarManager.FLAG_CLOCK)
        assertFalse(StatusBarManager.shouldDispatchFlags(flags, flags, false, false, false))
        assertTrue(StatusBarManager.shouldDispatchFlags(flags, flags, false, true, false))
    }

    @Test fun noActiveRequestsDoNotWriteAnEmptyGlobalMaskOnWake() {
        assertFalse(StatusBarManager.shouldDispatchFlags(emptySet(), null, false, true, true))
        assertFalse(StatusBarManager.shouldDispatchFlags(emptySet(), emptySet(), false, true, false))
        assertTrue(StatusBarManager.shouldDispatchFlags(emptySet(), setOf(StatusBarManager.FLAG_CLOCK), false, true, false))
        assertTrue(StatusBarManager.shouldDispatchFlags(emptySet(), null, true, true, false))
    }

    @Test fun lockedOnlySystemIconsAreNotHiddenAfterUnlock() {
        assertTrue(StatusBarManager.shouldHidePersistentSystemIcons(true, true, true))
        assertFalse(StatusBarManager.shouldHidePersistentSystemIcons(true, true, false))
        assertTrue(StatusBarManager.shouldHidePersistentSystemIcons(true, false, false))
        assertFalse(StatusBarManager.shouldHidePersistentSystemIcons(false, false, true))
    }
}
