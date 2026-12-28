package com.sameerasw.essentials.island.plugins.notifications

import com.sameerasw.essentials.data.repository.ForkNotificationSettings
import com.sameerasw.essentials.island.state.Cancellable
import com.sameerasw.essentials.island.state.DelayScheduler

/** Monotonic time only. A replacement message during a hold gets its full duration on release. */
internal class PopupCountdown {
    private var deadline: Long? = null
    private var remaining: Long? = null
    var held = false
        private set

    fun start(now: Long, duration: Long): Long? {
        remaining = if (held) duration else null
        deadline = if (held) null else now + duration
        return if (held) null else duration
    }

    fun pause(now: Long) {
        if (held) return
        held = true
        remaining = deadline?.let { (it - now).coerceAtLeast(0L) }
        deadline = null
    }

    fun resume(now: Long): Long? {
        if (!held) return null
        held = false
        return remaining?.let { start(now, it) }
    }

    fun cancel() {
        deadline = null
        remaining = null
    }
}

internal fun popupDuration(defaultMs: Long, appMs: Long?, otpMs: Long?): Long =
    otpMs ?: appMs?.takeIf { it in ForkNotificationSettings.durationMs } ?: defaultMs

internal fun hideInFullscreen(fullscreen: Boolean, keepVisible: Boolean, holdingNotification: Boolean) =
    fullscreen && !keepVisible && !holdingNotification

internal enum class PopupMode { PREVIEW, AUTOMATIC_CARD, MANUAL_CARD }

/** The preview owns automatic popups. Explicit expansion replaces it with a fresh card deadline. */
internal data class NotificationDurations(
    val previewMs: Long,
    val appMs: Long?,
    val expandedMs: Long,
    val otpMs: Long?,
) {
    fun forMode(mode: PopupMode): Long = when (mode) {
        PopupMode.MANUAL_CARD -> otpMs ?: expandedMs
        PopupMode.PREVIEW, PopupMode.AUTOMATIC_CARD -> popupDuration(previewMs, appMs, otpMs)
    }
}

/** One main-loop task for the visible alert, even when both a touch and quick reply hold it. */
internal class PopupTimer(
    private val scheduler: DelayScheduler,
    private val uptime: () -> Long,
    private val onTimeout: () -> Unit,
) {
    private val countdown = PopupCountdown()
    private var task: Cancellable? = null
    val held get() = countdown.held

    fun restart(durationMs: Long) {
        cancel()
        if (durationMs > 0) countdown.start(uptime(), durationMs)?.let(::schedule)
    }

    fun hold(paused: Boolean) {
        if (held == paused) return
        if (paused) {
            countdown.pause(uptime())
            task?.cancel()
            task = null
        } else {
            countdown.resume(uptime())?.let(::schedule)
        }
    }

    fun cancel() {
        task?.cancel()
        task = null
        countdown.cancel()
    }

    private fun schedule(delayMs: Long) {
        task = scheduler.schedule(delayMs) {
            task = null
            countdown.cancel()
            onTimeout()
        }
    }
}
