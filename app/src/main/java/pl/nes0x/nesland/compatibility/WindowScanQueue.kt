package pl.nes0x.nesland.compatibility

/**
 * Main-thread ownership. Batch a burst before dispatch, then allow one replaceable follow-up.
 * A late Binder reply cannot commit an obsolete snapshot, even after unbind/rebind.
 */
internal class WindowScanQueue {
    @Volatile private var generation = 0L
    private var scheduled = false
    private var running = false
    private var pending = false

    val idle: Boolean get() = !running && !scheduled

    /** Invalidate an in-flight reply immediately, even when dispatch waits for a frame. */
    fun request(invalidate: Boolean = true): Boolean {
        if (invalidate) generation++
        pending = true
        return scheduleIfIdle()
    }

    private fun scheduleIfIdle(): Boolean {
        if (scheduled || running || !pending) return false
        scheduled = true
        return true
    }

    fun begin(): Long? {
        scheduled = false
        if (!pending) return null
        pending = false
        running = true
        return generation
    }

    fun current(ticket: Long) = generation == ticket

    fun finish(): Boolean {
        running = false
        return scheduleIfIdle()
    }

    fun reset() {
        generation++
        pending = false
    }
}
