package pl.nes0x.nesland.compatibility

import org.junit.Assert.*
import org.junit.Test

class WindowScanQueueTest {
    @Test fun packageAndWindowCallbacksShareOneFrameAndOneReadInEitherOrder() {
        for (firstInvalidates in listOf(true, false)) {
            val queue = WindowScanQueue()
            assertTrue(queue.request(firstInvalidates))
            repeat(500) { assertFalse(queue.request(!firstInvalidates)) }
            val ticket = requireNotNull(queue.begin())
            assertTrue(queue.current(ticket))
            assertFalse(queue.finish())
        }
    }

    @Test fun burstCoalescesWithoutCommittingTheOldBinderReply() {
        val queue = WindowScanQueue()
        assertTrue(queue.request())
        val first = requireNotNull(queue.begin())
        repeat(500) { assertFalse(queue.request()) }
        assertFalse(queue.current(first))
        assertTrue(queue.finish())
        val next = requireNotNull(queue.begin())
        assertTrue(queue.current(next))
        assertFalse(queue.finish())
    }

    @Test fun geometryCannotInvalidateTheIdentityReadOrStarveItsReply() {
        val queue = WindowScanQueue()
        queue.request()
        val first = requireNotNull(queue.begin())
        repeat(500) { assertFalse(queue.request(invalidate = false)) }
        assertTrue(queue.current(first))
        assertTrue(queue.finish())
        assertNotNull(queue.begin())
        assertFalse(queue.finish())
    }

    @Test fun unbindRejectsLateReplyAndRebindRunsOnce() {
        val queue = WindowScanQueue()
        assertTrue(queue.request())
        val first = requireNotNull(queue.begin())
        queue.request()
        queue.reset()
        assertFalse(queue.current(first))
        assertFalse(queue.request())
        assertTrue(queue.finish())
        val next = requireNotNull(queue.begin())
        queue.request(invalidate = false)
        assertTrue(queue.current(next))
        queue.reset()
        assertFalse(queue.finish())
    }

    @Test fun screenOffCancelsQueuedFrameAndReconnectCanReusePendingCallback() {
        val queue = WindowScanQueue()
        assertTrue(queue.request())
        queue.reset()
        assertNull(queue.begin())
        assertTrue(queue.request())
        queue.reset()
        assertFalse(queue.request())
        assertTrue(queue.current(requireNotNull(queue.begin())))
        assertFalse(queue.finish())
    }
}
