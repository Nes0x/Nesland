package com.sameerasw.essentials.island.model

import org.junit.Assert.*
import org.junit.Test

class IslandHardwareSupportTest {
    @Test fun nfcOnlyBlocksConfirmedAbsence() {
        val absent = IslandHardwareSupport(false, true, true, nfcAvailable = false)
        assertEquals(IslandHardwareBlock.NoNfc, absent.block("nfc"))
        assertFalse(absent.effectiveEnabled("nfc", true))
        assertTrue(absent.copy(nfcAvailable = null).effectiveEnabled("nfc", true))
        assertTrue(absent.copy(nfcAvailable = true).effectiveEnabled("nfc", true))
    }

    @Test fun restrictedFlashlightCannotBeEnabledEvenWithFlash() {
        val support = IslandHardwareSupport(true, true, true)
        assertEquals(IslandHardwareBlock.FlashlightSafetyRestriction, support.block("flashlight"))
        assertFalse(support.effectiveEnabled("flashlight", true))
    }
    @Test fun restrictedFlashlightCanOnlyExposeAReadOnlySourceWithAuthorizedFallback() {
        val support = IslandHardwareSupport(true, true, true, flashlightReadOnlyAvailable = true)
        assertTrue(support.flashlightRestricted)
        assertNull(support.block("flashlight"))
        assertTrue(support.effectiveEnabled("flashlight", true))
        assertFalse(support.effectiveEnabled("flashlight", false))
        assertEquals(IslandHardwareBlock.NoFlash, support.copy(flashAvailable = false).block("flashlight"))
        assertEquals(IslandHardwareBlock.FlashlightSafetyRestriction,
            support.copy(flashlightReadOnlyAvailable = false).block("flashlight"))
    }

    @Test fun missingSupportedHardwareIsBlocked() {
        val support = IslandHardwareSupport(false, false, false)
        assertEquals(IslandHardwareBlock.NoFlash, support.block("flashlight"))
        assertEquals(IslandHardwareBlock.NoBluetooth, support.block("devices"))
        assertFalse(support.effectiveEnabled("devices", true))
    }
    @Test fun unknownOrSupportedHardwareDoesNotBlockActivation() {
        for (supported in listOf(true, null)) {
            val support = IslandHardwareSupport(false, supported, supported)
            assertTrue(support.effectiveEnabled("flashlight", true))
            assertTrue(support.effectiveEnabled("devices", true))
            assertFalse(support.effectiveEnabled("devices", false))
            assertTrue(support.effectiveEnabled("timer", true))
        }
    }
}
