package com.sameerasw.essentials.ui.theme

/** Throttle decorative drawing only, never layout, gestures or navigation. */
internal class VisualFrameGate(maxFps: Int) {
    private val interval = if (maxFps > 0) 1_000_000_000L / maxFps else 0L
    private var last = Long.MIN_VALUE
    private var next = 0L

    fun accept(now: Long): Boolean {
        if (interval == 0L) return true
        // Advance the deadline, not the last delivered frame. Otherwise a 30 Hz
        // effect on a 144 Hz display loses a little time at every accepted frame.
        val reset = last == Long.MIN_VALUE || now < last || now - next >= interval
        last = now
        if (!reset && now < next - 500_000L) return false
        next = (if (reset) now else next) + interval
        return true
    }
}
