package com.sameerasw.essentials.input

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit.SECONDS
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.*
import org.junit.Test

class InputEventReaderTest {
    private class FakeProcess(private val stream: InputStream) : Process() {
        val destroys = AtomicInteger()
        override fun destroy() { destroys.incrementAndGet() }
        override fun getInputStream() = stream
        override fun getErrorStream() = ByteArrayInputStream(byteArrayOf())
        override fun getOutputStream() = ByteArrayOutputStream()
        override fun exitValue() = 0
        override fun waitFor() = 0
    }

    @Test fun stoppingWhileReadIsBlockedDoesNotWaitForStreamClose() {
        val entered = CountDownLatch(1)
        val unblock = CountDownLatch(1)
        val closed = CountDownLatch(1)
        val process = FakeProcess(object : InputStream() {
            @Synchronized override fun read(): Int {
                entered.countDown()
                unblock.await(10, SECONDS)
                return -1
            }
            @Synchronized override fun close() { closed.countDown() }
        })
        val reader = InputEventReader { process }
        assertTrue(reader.open())
        val read = FutureTask { reader.readEvent() }
        Thread(read).start()
        try {
            assertTrue(entered.await(5, SECONDS))
            val stop = FutureTask { reader.close() }
            Thread(stop).start()
            stop.get(3, SECONDS)
            reader.close()
            assertNull(reader.readEvent())
        } finally {
            unblock.countDown()
        }
        assertNull(read.get(5, SECONDS))
        assertTrue(closed.await(5, SECONDS))
        assertEquals(1, process.destroys.get())
    }

    @Test fun stopDuringOpenDisposesTheLateProcess() {
        val process = FakeProcess(ByteArrayInputStream(byteArrayOf()))
        lateinit var reader: InputEventReader
        reader = InputEventReader { reader.close(); process }
        assertFalse(reader.open())
        assertFalse(reader.open())
        assertNull(reader.readEvent())
        assertEquals(1, process.destroys.get())
    }
}
