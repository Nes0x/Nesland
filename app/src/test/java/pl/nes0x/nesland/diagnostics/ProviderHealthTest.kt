package pl.nes0x.nesland.diagnostics

import org.junit.Assert.*
import org.junit.Test

class ProviderHealthTest {
    @Test fun onlyActualVisibleAndSupportedSavedConnectionsAreChecked() {
        val saved = mapOf(
            "pl.nes0x.taskerislandintegration" to "a",
            "pl.nes0x.taskerislandintergration" to "b",
            "example.hidden" to "c",
            "example.paired" to "d",
        )
        assertEquals(mapOf("example.paired" to "d"), ProviderHealth.activePairs(saved, setOf("example.hidden")))
        assertTrue(ProviderHealth.activePairs(emptyMap(), emptySet()).isEmpty())
    }

    @Test fun discoveryFailureDoesNotInventMissingServices() {
        assertNull(ProviderHealth.reason("example.paired", null, verified = true))
        assertEquals(ProviderProblemReason.IdentityUnverified,
            ProviderHealth.reason("example.paired", null, verified = false))
    }

    @Test fun distinguishesMissingServiceFromIdentityMismatch() {
        assertEquals(ProviderProblemReason.Unavailable,
            ProviderHealth.reason("example.paired", emptySet(), verified = true))
        assertEquals(ProviderProblemReason.IdentityUnverified,
            ProviderHealth.reason("example.paired", setOf("example.paired"), verified = false))
        assertNull(ProviderHealth.reason("example.paired", setOf("example.paired"), verified = true))
    }
}
