package com.sameerasw.essentials.mediachip

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.swipeDown
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PlaybackBannerTest {
    @get:Rule val compose = createComposeRule()

    // With autoAdvance disabled, publish state writes before stepping the animation clock.
    private fun updateWhilePaused(update: () -> Unit) {
        compose.runOnIdle { Snapshot.withMutableSnapshot(update) }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
    }

    @Test fun aTrackChangeReplacesContentAndUsesOnlyTheCurrentAction() {
        var oldClicks = 0
        var newClicks = 0
        val first = IndicatorContent(TrackIdentity("player", "First song", "First artist"), IndicatorArt(null, Color.Cyan), { oldClicks++ }, null)
        val model = mutableStateOf(first)
        compose.setContent { MaterialTheme { PlaybackBanner(model.value) } }
        compose.onNodeWithText("First song").assertExists()
        compose.runOnIdle {
            model.value = first.copy(track = first.track.copy(title = "Second song", artist = "Second artist"), next = { newClicks++ })
        }
        compose.waitForIdle()
        compose.onNodeWithText("First song").assertDoesNotExist()
        compose.onNodeWithText("Second song").assertExists()
        compose.onAllNodes(hasClickAction()).assertCountEquals(1)
        compose.onNode(hasClickAction()).performClick()
        compose.runOnIdle { assertEquals(0, oldClicks); assertEquals(1, newClicks) }
    }

    @Test fun entryTrackChangeAndReversedExitKeepArtworkTextAndPauseFixed() {
        val first = IndicatorContent(
            TrackIdentity("player", "First", "Artist"), IndicatorArt(null, Color.Cyan), {}, {},
        )
        val model = mutableStateOf(first)
        val visible = mutableStateOf(true)
        var exits = 0
        fun bounds() = listOf(
            compose.onNodeWithTag("playbackCover", useUnmergedTree = true).getUnclippedBoundsInRoot(),
            compose.onNodeWithTag("playbackPause", useUnmergedTree = true).getUnclippedBoundsInRoot(),
            compose.onNodeWithText(model.value.track.title, useUnmergedTree = true).getUnclippedBoundsInRoot(),
        )
        compose.mainClock.autoAdvance = false
        try {
            compose.setContent { MaterialTheme { PlaybackBannerTransition(model.value, visible.value) { exits++ } } }
            compose.mainClock.advanceTimeBy(64)
            val initial = bounds()
            compose.mainClock.advanceTimeBy(1000)
            assertEquals(initial, bounds())
            updateWhilePaused { model.value = first.copy(track = first.track.copy(title = "Next song", artist = "")) }
            compose.mainClock.advanceTimeBy(64)
            assertEquals(initial, bounds())
            updateWhilePaused { visible.value = false }
            compose.mainClock.advanceTimeBy(48)
            assertEquals(initial, bounds())
            updateWhilePaused { visible.value = true }
            compose.mainClock.advanceTimeBy(1000)
            assertEquals(initial, bounds())
            assertEquals(0, exits)
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun normalExitSignalsCompletionAfterTheSurfaceDisappears() {
        val visible = mutableStateOf(true)
        val model = IndicatorContent(TrackIdentity("player", "Track", "Artist"), IndicatorArt(null, Color.Cyan), null, null)
        var exits = 0
        compose.setContent { MaterialTheme { PlaybackBannerTransition(model, visible.value) { exits++ } } }
        compose.onNodeWithText("Track").assertExists()
        compose.runOnIdle { visible.value = false }
        compose.waitForIdle()
        compose.onNodeWithText("Track").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, exits) }
    }

    @Test fun bannerShowsOnlyTrackMetadataAndReactsToCapabilityChanges() {
        val model = mutableStateOf(IndicatorContent(
            TrackIdentity("example.player", "Overture", "Quartet"), IndicatorArt(null, Color.Cyan), null, null,
        ))
        var count = 0
        compose.setContent { MaterialTheme { PlaybackBanner(model.value) } }
        compose.onNodeWithText("Overture").assertExists()
        compose.onNodeWithText("Quartet").assertExists()
        compose.onNodeWithText("example.player", substring = true).assertDoesNotExist()
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
        compose.runOnIdle { model.value = model.value.copy(next = { count++ }) }
        compose.onNode(hasClickAction()).performClick()
        compose.runOnIdle { assertEquals(1, count) }
    }

    @Test fun swipeUpDismissesWithoutSkippingOrPausingAndWorksWithoutPlaybackControls() {
        val visible = mutableStateOf(true)
        val track = TrackIdentity("player", "Track", "Artist")
        val model = mutableStateOf(IndicatorContent(track, IndicatorArt(null, Color.Cyan), null, null))
        var dismisses = 0
        var next = 0
        var pause = 0
        compose.setContent {
            MaterialTheme {
                PlaybackBannerTransition(model.value, visible.value, onSwipeDismiss = {
                    dismisses++
                    visible.value = false
                }) {}
            }
        }
        compose.onNodeWithTag("playbackBanner").performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.onNodeWithText("Track").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(1, dismisses)
            model.value = model.value.copy(track = track.copy(artist = "Next artist"), next = { next++ }, pause = { pause++ })
            visible.value = true
        }
        compose.onNodeWithTag("playbackBanner").performTouchInput { swipeDown() }
        compose.onNodeWithText("Track").assertExists()
        compose.onNodeWithTag("playbackBanner").performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.runOnIdle {
            assertEquals(2, dismisses)
            assertEquals(0, next)
            assertEquals(0, pause)
        }
    }

    @Test fun artistMetadataDoesNotCancelAnOngoingDismissGesture() {
        val visible = mutableStateOf(true)
        val track = TrackIdentity("player", "Track", "")
        val model = mutableStateOf(IndicatorContent(track, IndicatorArt(null, Color.Cyan), null, null))
        var dismisses = 0
        compose.setContent {
            MaterialTheme {
                PlaybackBannerTransition(model.value, visible.value, onSwipeDismiss = {
                    dismisses++
                    visible.value = false
                }) {}
            }
        }
        compose.onNodeWithTag("playbackBanner").performTouchInput {
            down(Offset(center.x, center.y * 1.8f))
            moveBy(Offset(0f, -center.y * 0.7f))
        }
        compose.runOnIdle {
            model.value = model.value.copy(track = track.copy(artist = "Late artist"))
        }
        compose.onNodeWithTag("playbackBanner").performTouchInput {
            moveBy(Offset(0f, -center.y * 0.7f))
            up()
        }
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(1, dismisses) }
    }

    @Test fun changingTracksAndMissingArtistNeverShiftTheTitleSlot() {
        val first = IndicatorContent(
            TrackIdentity("player", "Short title", "Artist"),
            IndicatorArt(null, Color.Cyan), null, null,
        )
        val model = mutableStateOf(first)
        compose.setContent { MaterialTheme { PlaybackBanner(model.value) } }
        fun bounds(title: String) = compose.onNodeWithText(title, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val initial = bounds(first.track.title)
        fun assertStable(title: String) {
            val current = bounds(title)
            assertEquals(initial.left.value, current.left.value, 0.5f)
            assertEquals(initial.top.value, current.top.value, 0.5f)
            assertEquals((initial.right - initial.left).value, (current.right - current.left).value, 0.5f)
        }

        compose.mainClock.autoAdvance = false
        try {
            val nextTitle = "A much longer title for the next track"
            updateWhilePaused {
                model.value = first.copy(track = first.track.copy(title = nextTitle, artist = ""))
            }
            compose.mainClock.advanceTimeBy(80)
            compose.waitForIdle()
            assertStable(nextTitle)
            compose.mainClock.advanceTimeBy(1000)
            compose.waitForIdle()
            assertStable(nextTitle)

            // Late artist metadata and accent updates must not move or restart the title.
            updateWhilePaused {
                model.value = model.value.copy(
                    track = model.value.track.copy(artist = "Another artist"),
                    art = IndicatorArt(null, Color.Magenta),
                )
            }
            compose.mainClock.advanceTimeBy(80)
            compose.waitForIdle()
            assertStable(nextTitle)
            compose.mainClock.advanceTimeBy(1000)
            compose.waitForIdle()
            assertStable(nextTitle)
            compose.onNodeWithText("Another artist").assertExists()
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

}
