/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Input
 * File: InputEventReader.kt
 * Description: Component file for InputEventReader.kt.
 */

package com.sameerasw.essentials.input

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class InputEventReader internal constructor(private val startProcess: () -> Process?) {
    constructor(devicePath: String) : this({
        com.sameerasw.essentials.utils.ShellUtils.newProcess(
            com.sameerasw.essentials.EssentialsApp.context,
            arrayOf("cat", devicePath),
        )
    })

    companion object {
        const val INPUT_EVENT_SIZE = 24
        const val EV_KEY = 1
        const val KEY_VOLUMEUP = 115
        const val KEY_VOLUMEDOWN = 114
        const val KEY_POWER = 116
    }

    // Each detector owns one reader. Closing while Shizuku is opening must also dispose the late reply.
    private class Connection(val process: Process, val stream: InputStream) {
        fun release() {
            runCatching { process.destroy() }
            runCatching { stream.close() }
        }
    }

    private var closed = false
    @Volatile private var connection: Connection? = null
    private val buffer = ByteArray(INPUT_EVENT_SIZE)

    fun open(): Boolean {
        if (synchronized(this) { closed || connection != null }) return false
        val process = runCatching(startProcess).getOrNull() ?: return false
        val stream = runCatching { process.inputStream }.getOrNull()
        if (stream == null) {
            runCatching { process.destroy() }
            return false
        }
        val opened = Connection(process, stream)
        synchronized(this) {
            if (!closed && connection == null) {
                connection = opened
                return true
            }
        }
        opened.release()
        return false
    }

    fun readEvent(): InputEvent? {
        return try {
            // Read loop to ensure full buffer is filled
            var bytesRead = 0
            while (bytesRead < INPUT_EVENT_SIZE) {
                val result =
                    connection?.stream?.read(buffer, bytesRead, INPUT_EVENT_SIZE - bytesRead) ?: -1
                if (result == -1) return null
                bytesRead += result
            }

            val bb = ByteBuffer.wrap(buffer).apply { order(ByteOrder.LITTLE_ENDIAN) }
            InputEvent(
                timeSecond = bb.long,
                timeMicro = bb.long,
                type = bb.short.toInt() and 0xFFFF,
                code = bb.short.toInt() and 0xFFFF,
                value = bb.int,
            )
        } catch (e: Exception) {
            null
        }
    }

    fun close() {
        val active = synchronized(this) {
            closed = true
            connection.also { connection = null }
        } ?: return
        // Process.destroy can call remote Binder. Stream.close may wait for a blocked read.
        // Cleanup must survive cancellation of the detector and its parent service.
        Dispatchers.IO.asExecutor().execute(active::release)
    }
}
