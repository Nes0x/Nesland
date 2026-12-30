package com.sameerasw.essentials.domain

import android.app.Application
import android.app.Notification
import android.os.Process
import android.os.UserHandle
import android.service.notification.StatusBarNotification
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.model.GoogleSports
import com.sameerasw.essentials.services.NotificationListener
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class GoogleSportsTest {
    private fun post(
        title: String = "Paris 2 - 1 London",
        text: String = "Live • 68'",
        channel: String = "sports_live_scores",
        pkg: String = GoogleSports.PACKAGE,
        id: Int = 1,
        time: Long = 1L,
        user: UserHandle = Process.myUserHandle(),
        configure: Notification.Builder.() -> Unit = {},
    ): StatusBarNotification {
        val n = Notification.Builder(RuntimeEnvironment.getApplication(), channel)
            .setContentTitle(title).setContentText(text).apply(configure).build()
        return StatusBarNotification(pkg, pkg, id, null, 1000, 0, 0, n, user, time)
    }

    private fun active(vararg posts: StatusBarNotification, locked: Boolean = false) =
        GoogleSports.active(posts.toList(), locked)

    @Test fun followsRepostsAndRemovalWithoutDuplicatingSnoozedCopies() {
        val old = post()
        val second = post("Boston 108\u201398 Chicago", "NBA • Q4", id = 2, time = 2)
        val newer = post("Paris 2\u00a0\u2013\u00a02 London", "90+2'", time = 3)
        assertEquals(listOf("108-98", "2-1"), active(old, second).map { it.score })
        val updated = active(newer, second, old)
        assertEquals(listOf("2-2", "108-98"), updated.map { it.score })
        assertEquals("Paris · London", updated.first().teams)
        assertEquals("90+2'", updated.first().status)
        assertEquals(listOf("108-98"), active(second).map { it.score })
        assertTrue(active().isEmpty())
    }

    @Test fun readsMatchTextFromBigTextCriticalTextAndInboxRows() {
        val big = post("Lech vs. Legia", "Na żywo", "updates")
        big.notification.extras.putCharSequence(Notification.EXTRA_BIG_TEXT, "1:0 • 52'")
        assertEquals("1-0", active(big).single().score)
        val short = post("City vs United", "Premier League") { setOngoing(true) }
        short.notification.extras.putCharSequence("android.shortCriticalText", "0-0")
        assertEquals("0-0", active(short).single().score)
        val rows = post("Basketball", "Q3")
        rows.notification.extras.putCharSequenceArray(Notification.EXTRA_TEXT_LINES, arrayOf("Boston 81", "Chicago 79"))
        assertEquals("81-79", active(rows).single().score)
        assertEquals("Boston · Chicago", active(rows).single().teams)
    }

    @Test fun aScoreInTheFixtureTitleDoesNotRepeatInTheTeamLabel() {
        val inline = post("City vs United 3-2 • 72'", "Premier League") { setProgress(90, 72, false) }
        val match = requireNotNull(GoogleSports.match(inline, locked = false))
        assertEquals("3-2", match.score)
        assertEquals("City vs United", match.teams)
    }

    @Test fun scoreWithGameTimeUsesOnlyTheDedicatedElementWhenEnabled() {
        val service = Robolectric.buildService(NotificationListener::class.java).create()
        val settings = SettingsRepository(RuntimeEnvironment.getApplication())
        val score = post { setProgress(90, 68, false) }
        val download = post("Downloading", "68%", "downloads") { setProgress(100, 68, false) }
        try {
            assertNotNull(service.get().extractProgressNotification(score))
            settings.setIslandShowGoogleSportsEnabled(true)
            assertNull(service.get().extractProgressNotification(score))
            assertNotNull(service.get().extractProgressNotification(download))
            settings.setIslandShowGoogleSportsEnabled(false)
            assertNotNull(service.get().extractProgressNotification(score))
        } finally {
            service.destroy()
        }
    }

    @Test fun ignoresFixturesOtherGoogleUpdatesAndFinishedMatches() {
        listOf(
            post("City vs United", "Today 19:45"),
            post("City vs United", "Today 7-9 PM") { setOngoing(true) },
            post("News", "Election 10-20 live results", "news") { setOngoing(true) },
            post(text = "Final • Premier League"),
            post("City vs United", "2026-12-30"),
            post("Local weather 12-14 C", "Partly cloudy", "weather") { setOngoing(true) },
            post("Route 20-30 minutes", "Heavy traffic", "navigation") { setOngoing(true) },
            post("Offer: 10-20% off", "Live", "deals"),
            post(text = "Full time"),
            post(text = "FT"),
            post(text = "Koniec meczu"),
            post(text = "Final"),
            post { setCategory(Notification.CATEGORY_PROMO) },
            post { setGroup("group").setGroupSummary(true) },
            post("Google Sports", "Check the match"),
        ).forEach { assertTrue(it.notification.channelId, active(it).isEmpty()) }
    }

    @Test fun requiresGoogleAndRespectsProfileAndVisibility() {
        assertTrue(active(post(pkg = "another.app")).isEmpty())
        assertTrue(active(post(user = UserHandle.getUserHandleForUid(1_000_001))).isEmpty())
        assertTrue(active(post { setVisibility(Notification.VISIBILITY_SECRET) }).isEmpty())
        assertTrue(active(post { setVisibility(Notification.VISIBILITY_PRIVATE) }, locked = true).isEmpty())
        assertEquals("2-1", active(post { setVisibility(Notification.VISIBILITY_PUBLIC) }, locked = true).single().score)
    }
}
