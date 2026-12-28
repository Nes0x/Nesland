package pl.nes0x.nesland.integration.tasker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CompatibilityEventNonceTest {
    @Test fun queuedEventsCannotBeReplayedAfterPauseAndResume() {
        val old = compatibilityEventNonce(12, "first")
        assertEquals("first", currentCompatibilityNonce(12, old))
        assertNull(currentCompatibilityNonce(13, old))
        assertNull(currentCompatibilityNonce(14, old))
        assertEquals("next", currentCompatibilityNonce(14, compatibilityEventNonce(14, "next")))
    }

    @Test fun malformedOrUnscopedEventNoncesFailClosed() {
        assertNull(currentCompatibilityNonce(2, "token"))
        assertNull(currentCompatibilityNonce(2, "2:"))
        assertNull(currentCompatibilityNonce(2, "20:token"))
    }
}