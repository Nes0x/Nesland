package com.sameerasw.essentials.services

import android.app.Notification
import android.os.Handler
import android.service.notification.StatusBarNotification

/** Only Android progress signals or an active transfer channel can claim an ordinary alert. */
internal data class NotificationProgress(val percent: Float, val indeterminate: Boolean) {
    companion object {
        private val playTransfers = setOf("download", "downloads", "install", "installation", "installations")

        fun read(sbn: StatusBarNotification): NotificationProgress? {
            val notification = sbn.notification
            if (notification.visibility == Notification.VISIBILITY_SECRET ||
                notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
            ) return null
            val extras = notification.extras ?: return null
            val max = extras.getInt(Notification.EXTRA_PROGRESS_MAX)
            if (extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)) return NotificationProgress(0f, true)
            if (max > 0) {
                val value = extras.getInt(Notification.EXTRA_PROGRESS).coerceIn(0, max)
                return NotificationProgress(value.toFloat() / max * 100f, false)
            }
            // Some download and installation phases have no numeric range. Never infer one from text.
            if (!sbn.isOngoing) return null
            val channel = notification.channelId.orEmpty().substringAfterLast('.').lowercase()
            val active = notification.category == Notification.CATEGORY_PROGRESS ||
                (sbn.packageName == "com.android.providers.downloads" && channel == "active") ||
                (sbn.packageName == "com.android.vending" && channel in playTransfers)
            return if (active) NotificationProgress(0f, true) else null
        }
    }
}

/** Coalesce rapid updates at the first event's deadline. A continuous stream must still render. */
internal class ProgressRefresh(private val handler: Handler, private val refresh: Runnable) : Runnable {
    private var queued = false

    @Synchronized fun request() {
        if (!queued) queued = handler.postDelayed(this, 250L)
    }

    @Synchronized fun cancel() {
        handler.removeCallbacks(this)
        queued = false
    }

    override fun run() {
        synchronized(this) { queued = false }
        refresh.run()
    }
}
