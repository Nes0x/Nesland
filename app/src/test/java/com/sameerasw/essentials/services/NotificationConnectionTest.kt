package com.sameerasw.essentials.services

import android.app.Application
import android.app.Notification
import android.os.Process
import android.service.notification.StatusBarNotification
import com.sameerasw.essentials.utils.notification.NotificationRepostFilter
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class NotificationConnectionTest {
    private fun notification(text: String, channel: String = "messages") =
        Notification.Builder(RuntimeEnvironment.getApplication(), channel).setContentText(text).build()

    @After fun reset() = NotificationRepostFilter.clear()

    @Test fun matchingKeyCannotAuthorizeAnOlderBodyOrNewlyPrivatePost() {
        val first = notification("First")
        assertTrue(NotificationRepostFilter.canDeliver(first, notification("First")))
        assertFalse(NotificationRepostFilter.canDeliver(first, notification("Second")))
        assertFalse(NotificationRepostFilter.canDeliver(first, notification("First", "other")))
        assertFalse(NotificationRepostFilter.canDeliver(first, notification("First").apply {
            visibility = Notification.VISIBILITY_SECRET
        }))
    }

    @Test fun disconnectedSessionCannotSuppressIdenticalNewText() {
        val post = StatusBarNotification("app", "app", 1, null, 1000, 0, 0,
            notification("Hello"), Process.myUserHandle(), 10L)
        val filter = NotificationRepostFilter
        assertEquals(NotificationRepostFilter.Update.NEW, filter.classify(post))
        assertEquals(NotificationRepostFilter.Update.REPOST, filter.classify(post))
        filter.clear()
        assertEquals(NotificationRepostFilter.Update.NEW, filter.classify(post))
    }
}
