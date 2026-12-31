package com.sameerasw.essentials.domain.controller

import com.sameerasw.essentials.utils.StatusBarManager
import com.sameerasw.essentials.utils.StatusBarWakeTicket
import org.junit.Assert.assertEquals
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

    @Test fun replayOnlyConfirmedRequestedIconsAndPreserveUnrelatedFlags() {
        val requested = linkedSetOf(
            StatusBarManager.FLAG_SYSTEM_ICONS, StatusBarManager.FLAG_CLOCK,
            StatusBarManager.FLAG_HOME, StatusBarManager.FLAG_NOTIFICATION_PEEK,
        )
        val visible = setOf(StatusBarManager.FLAG_CLOCK, StatusBarManager.FLAG_HOME, StatusBarManager.FLAG_NOTIFICATION_ICONS)
        val command = StatusBarManager.commandForWakeReplay(requested, visible)
        assertEquals(
            "${StatusBarManager.commandFor(requested - StatusBarManager.FLAG_CLOCK)}; " +
                StatusBarManager.commandFor(requested),
            command,
        )
        assertEquals(StatusBarManager.commandFor(requested), StatusBarManager.commandForWakeReplay(requested, emptySet()))
        assertEquals(
            StatusBarManager.commandFor(requested),
            StatusBarManager.commandForWakeReplay(requested, setOf(StatusBarManager.FLAG_HOME)),
        )
    }

    @Test fun screenOffOrCompatibilityTransitionInvalidatesPendingRecovery() {
        val ticket = StatusBarWakeTicket(generation = 3, compatibilityEpoch = 5)
        assertTrue(ticket.isCurrent(3, 5, true))
        assertFalse(ticket.isCurrent(3, 5, false))
        assertFalse(ticket.isCurrent(4, 5, true))
        assertFalse(ticket.isCurrent(3, 6, true))
    }

    @Test fun lockedOnlySystemIconsAreNotHiddenAfterUnlock() {
        assertTrue(StatusBarManager.shouldHidePersistentSystemIcons(true, true, true))
        assertFalse(StatusBarManager.shouldHidePersistentSystemIcons(true, true, false))
        assertTrue(StatusBarManager.shouldHidePersistentSystemIcons(true, false, false))
        assertFalse(StatusBarManager.shouldHidePersistentSystemIcons(false, false, true))
    }
}
