package com.sameerasw.essentials.island.remote

import org.junit.Assert.*
import org.junit.Test

class ProviderBindingTest {
    @Test fun failedBindReleasesDispatcherBeforeRetry() {
        val events = mutableListOf<String>()
        repeat(2) {
            val bound = bindProviderWithCleanup(
                bind = { events += "bind"; false },
                release = { events += "release" },
            )
            if (!bound) events += "retry"
        }
        assertEquals(listOf("bind", "release", "retry", "bind", "release", "retry"), events)
    }

    @Test fun deniedBindAlsoReleasesDispatcher() {
        var releases = 0
        assertFalse(bindProviderWithCleanup(
            bind = { throw SecurityException("Permission denied") },
            release = { releases++ },
        ))
        assertEquals(1, releases)
    }

    @Test fun successfulRetryKeepsBindingUntilNormalUnbind() {
        var attempts = 0
        var releases = 0
        val bind = { ++attempts == 2 }
        val release: () -> Unit = { releases++ }
        assertFalse(bindProviderWithCleanup(bind, release))
        assertTrue(bindProviderWithCleanup(bind, release))
        assertEquals(2, attempts)
        assertEquals(1, releases)
    }
}
