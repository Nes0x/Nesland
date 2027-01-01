package com.sameerasw.essentials.island.plugins.flashlight

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PrivilegedTorchOffControllerTest {
    @Test fun onlyConfirmedOffCanCompleteAnAttempt() = runBlocking {
        val states = listOf(TorchSnapshot("0", true), TorchSnapshot("0", true), TorchSnapshot("0", false)).iterator()
        val requested = mutableListOf<String>()
        val result = PrivilegedTorchOffController.disable("0", { states.next() }, { true },
            { requested += it; true }, {})
        assertEquals(TorchOffResult.Disabled, result)
        assertEquals(listOf("0"), requested)
    }

    @Test fun unknownAfterDispatchDoesNotRetryOrGuessOff() = runBlocking {
        var requests = 0
        var reads = 0
        val result = PrivilegedTorchOffController.disable("0", { if (reads++ == 0) TorchSnapshot("0", true) else null },
            { true }, { requests++; true }, {})
        assertEquals(TorchOffResult.Failed, result)
        assertEquals(1, requests)
    }

    @Test fun differentCameraAndCancelledTapNeverDispatch() = runBlocking {
        var requests = 0
        assertEquals(TorchOffResult.Failed, PrivilegedTorchOffController.disable("0",
            { TorchSnapshot("1", true) }, { true }, { requests++; true }, {}))
        assertEquals(TorchOffResult.Cancelled, PrivilegedTorchOffController.disable("0",
            { TorchSnapshot("0", true) }, { false }, { requests++; true }, {}))
        assertEquals(0, requests)
    }

    @Test fun missingBinderMethodFailsClosed() = runBlocking {
        var requests = 0
        assertEquals(TorchOffResult.Failed, PrivilegedTorchOffController.disable("0",
            { TorchSnapshot("0", true) }, { true }, { requests++; false }, {}))
        assertEquals(1, requests)
    }

    @Test fun accessRevokedDuringVerificationCancelsTheResultWithoutRetrying() = runBlocking {
        var allowed = true
        var sent = 0
        val result = PrivilegedTorchOffController.disable("0", read = {
            if (sent > 0) allowed = false
            TorchSnapshot("0", sent == 0)
        }, mayContinue = { allowed }, request = { sent++; true }, pause = {})
        assertEquals(TorchOffResult.Cancelled, result)
        assertEquals(1, sent)
    }
}
