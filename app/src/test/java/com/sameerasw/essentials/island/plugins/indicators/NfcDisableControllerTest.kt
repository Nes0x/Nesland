package com.sameerasw.essentials.island.plugins.indicators

import android.nfc.NfcAdapter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class NfcDisableControllerTest {
    @Test fun losingAuthorizationDuringInitialReadCannotReportSuccess() = runBlocking {
        var authorized = true
        val result = NfcDisableController.disable(
            state = { authorized = false; NfcAdapter.STATE_OFF },
            mayContinue = { authorized },
            requests = listOf({ error("No request should be sent") }),
        )
        assertEquals(NfcDisableResult.Cancelled, result)
    }

    @Test fun delayedTransitionMustReachActualOffState() = runBlocking {
        var adapterState = NfcAdapter.STATE_ON
        var waits = 0
        var fallbackCalls = 0
        val result = NfcDisableController.disable(
            state = { adapterState },
            mayContinue = { true },
            requests = listOf(
                { adapterState = NfcAdapter.STATE_TURNING_OFF; NfcDisableRequest.Accepted },
                { fallbackCalls++; NfcDisableRequest.Accepted },
            ),
            pause = { if (++waits == 12) adapterState = NfcAdapter.STATE_OFF },
        )
        assertEquals(NfcDisableResult.Disabled, result)
        assertEquals(12, waits)
        assertEquals(0, fallbackCalls)
    }

    @Test fun unavailableBinderCanUseOneAuthorizedFallback() = runBlocking {
        var adapterState = NfcAdapter.STATE_ON
        var fallbackCalls = 0
        val result = NfcDisableController.disable(
            state = { adapterState },
            mayContinue = { true },
            requests = listOf(
                { NfcDisableRequest.Unavailable },
                { fallbackCalls++; adapterState = NfcAdapter.STATE_OFF; NfcDisableRequest.Accepted },
            ),
            pause = {},
        )
        assertEquals(NfcDisableResult.Disabled, result)
        assertEquals(1, fallbackCalls)
    }

    @Test fun denialOrUncertainRequestNeverRetriesThroughAnotherPath() = runBlocking {
        for (request in listOf(NfcDisableRequest.Rejected, NfcDisableRequest.Accepted, NfcDisableRequest.Uncertain)) {
            var fallbackCalls = 0
            assertEquals(
                NfcDisableResult.Failed,
                NfcDisableController.disable(
                    state = { NfcAdapter.STATE_ON },
                    mayContinue = { true },
                    requests = listOf(
                        { request },
                        { fallbackCalls++; NfcDisableRequest.Accepted },
                    ),
                    pause = {},
                ),
            )
            assertEquals(0, fallbackCalls)
        }
    }

    @Test fun accessRevocationAndExistingTransitionStopBeforeFallback() = runBlocking {
        var mayContinue = true
        var calls = 0
        assertEquals(
            NfcDisableResult.Cancelled,
            NfcDisableController.disable(
                state = { NfcAdapter.STATE_ON },
                mayContinue = { mayContinue },
                requests = listOf(
                    { mayContinue = false; NfcDisableRequest.Unavailable },
                    { calls++; NfcDisableRequest.Accepted },
                ),
                pause = {},
            ),
        )
        assertEquals(
            NfcDisableResult.Failed,
            NfcDisableController.disable(
                state = { NfcAdapter.STATE_TURNING_OFF },
                mayContinue = { true },
                requests = listOf({ calls++; NfcDisableRequest.Accepted }),
                pause = {},
            ),
        )
        assertEquals(0, calls)
    }

    @Test fun lossOfAccessDuringLastUnknownReadIsCancellation() = runBlocking {
        var authorized = true
        var elapsed = 0L
        val result = NfcDisableController.disable(
            state = {
                if (elapsed >= 6_000L) authorized = false
                if (authorized) NfcAdapter.STATE_ON else null
            },
            mayContinue = { authorized },
            requests = listOf({ NfcDisableRequest.Accepted }),
            pause = { elapsed += it },
        )
        assertEquals(NfcDisableResult.Cancelled, result)
    }

    @Test fun alreadyOffDoesNotSendAnyRequest() = runBlocking {
        var calls = 0
        assertEquals(
            NfcDisableResult.Disabled,
            NfcDisableController.disable(
                state = { NfcAdapter.STATE_OFF },
                mayContinue = { true },
                requests = listOf({ calls++; NfcDisableRequest.Accepted }),
                pause = {},
            ),
        )
        assertEquals(0, calls)
    }

    @Test fun losingAccessDuringConfirmationInvalidatesTheResult() = runBlocking {
        var allowed = true
        var sent = 0
        val result = NfcDisableController.disable(
            state = {
                if (sent == 0) NfcAdapter.STATE_ON else {
                    allowed = false
                    NfcAdapter.STATE_OFF
                }
            },
            mayContinue = { allowed },
            requests = listOf({ sent++; NfcDisableRequest.Accepted }, { sent++; NfcDisableRequest.Accepted }),
            pause = {},
        )
        assertEquals(NfcDisableResult.Cancelled, result)
        assertEquals(1, sent)
    }
}
