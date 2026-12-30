package com.sameerasw.essentials.island.remote

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

class ProviderCallsTest {
    @Test fun refusalsAndTransportErrorsNeverCreateALocalGrant() = runBlocking {
        var saves = 0
        suspend fun call(name: String, reply: () -> Boolean) =
            ProviderCalls.request(name, { false }, reply, { error("unexpected revoke") }) { saves++; true }
        assertEquals(PairingResult.Refused, call("refusal") { false })
        assertEquals(PairingResult.Unreachable, call("exception") { error("unavailable") })
        assertEquals(0, saves)
        assertEquals(PairingResult.Granted, call("grant") { true })
        assertEquals(1, saves)
    }

    @Test fun failedPinRollsBackOnlyANewGrant() = runBlocking {
        for (prior in listOf(false, true)) {
            var revoked = false
            val key = "verify-$prior"
            val result = ProviderCalls.request(key, { prior }, { true }, { revoked = true }) { false }
            assertEquals(PairingResult.Unverified, result)
            // A subsequent explicit revoke is ordered behind the first request and any cleanup.
            ProviderCalls.revoke(key) {}
            assertEquals(!prior, revoked)
        }
    }

    @Test fun cancellationReleasesCallerEvenIfTheRemoteIsBlockedAndRollsBackALateGrant() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val released = CountDownLatch(1)
        val revoked = CompletableDeferred<Unit>()
        var saved = false
        val attempt = async {
            ProviderCalls.request("late", { false }, {
                started.complete(Unit)
                released.await(10, TimeUnit.SECONDS)
            }, { revoked.complete(Unit) }) { saved = true; true }
        }
        try {
            withTimeout(3_000) { started.await() }
            withTimeout(1_000) { attempt.cancelAndJoin() }
            assertEquals(PairingResult.Unreachable, ProviderCalls.request("late", { false }, { true }, {}) { true })
        } finally {
            released.countDown()
        }
        withTimeout(3_000) { revoked.await() }
        assertFalse(saved)
    }
}
