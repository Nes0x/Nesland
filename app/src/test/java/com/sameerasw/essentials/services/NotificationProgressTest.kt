package com.sameerasw.essentials.services

import android.app.Application
import android.app.Notification
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.service.notification.StatusBarNotification
import com.sameerasw.essentials.domain.model.ProgressNotificationData
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@LooperMode(LooperMode.Mode.PAUSED)
class NotificationProgressTest {
    private fun post(pkg: String = "browser", channel: String = "general", ongoing: Boolean = true,
        configure: Notification.Builder.() -> Unit = {}): StatusBarNotification {
        val n = Notification.Builder(RuntimeEnvironment.getApplication(), channel)
            .setOngoing(ongoing).apply(configure).build()
        return StatusBarNotification(pkg, pkg, 1, null, 1000, 0, 0, n, Process.myUserHandle(), 10L)
    }

    @Test fun downloadAndInstallationPhasesUseOnlyPublishedProgress() {
        val download = post { setProgress(400, 100, false) }
        assertEquals(NotificationProgress(25f, false), NotificationProgress.read(download))
        assertEquals(NotificationProgress(100f, false), NotificationProgress.read(post { setProgress(10, 11, false) }))
        val waiting = NotificationProgress(0f, true)
        assertEquals(waiting, NotificationProgress.read(post { setProgress(100, 50, true) }))
        assertEquals(waiting, NotificationProgress.read(post { setCategory(Notification.CATEGORY_PROGRESS) }))
        assertEquals(waiting, NotificationProgress.read(post("com.android.providers.downloads", "active")))
        assertEquals(waiting, NotificationProgress.read(post("com.android.vending", "com.android.vending.installation")))
        assertNull(NotificationProgress.read(post("com.android.vending", "installation", ongoing = false)))
        assertNull(NotificationProgress.read(post("com.android.vending", "security")))
        assertNull(NotificationProgress.read(post(channel = "downloads") { setContentText("Installing 30%") }))
        assertNull(NotificationProgress.read(post { setProgress(0, 0, false) }))
        assertNull(NotificationProgress.read(post { setProgress(10, 2, false).setVisibility(Notification.VISIBILITY_SECRET) }))
        assertNull(NotificationProgress.read(post { setGroup("downloads").setGroupSummary(true).setCategory(Notification.CATEGORY_PROGRESS) }))
        assertNull(NotificationProgress.read(post { setGroup("downloads").setGroupSummary(true).setProgress(100, 25, false) }))
    }

    @Test fun silentOngoingTransferSurvivesTheSwitchFromPercentToSpinner() {
        val transfer = ProgressNotificationData("k", "app", 50f, false, null, 1L, isSilent = true, isOngoing = true)
        assertTrue(transfer.visibleWithSilentFilter(true))
        val installing = transfer.copy(isIndeterminate = true)
        assertTrue(installing.visibleWithSilentFilter(true))
        assertFalse(installing.copy(isOngoing = false).visibleWithSilentFilter(true))
        assertTrue(installing.copy(isOngoing = false).visibleWithSilentFilter(false))
    }

    @Test fun continuousRepostsCannotPostponeFirstRefreshAndDisconnectCancelsPendingWork() {
        val looper = Looper.getMainLooper()
        val clock = shadowOf(looper)
        var calls = 0
        val refresh = ProgressRefresh(Handler(looper)) { calls++ }
        repeat(5) {
            refresh.request()
            clock.idleFor(Duration.ofMillis(50))
        }
        assertEquals(1, calls)
        refresh.request()
        refresh.cancel()
        clock.idleFor(Duration.ofSeconds(1))
        assertEquals(1, calls)
        refresh.request()
        clock.idleFor(Duration.ofMillis(250))
        assertEquals(2, calls)
    }
}
