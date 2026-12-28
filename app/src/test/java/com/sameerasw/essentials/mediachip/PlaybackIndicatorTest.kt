package com.sameerasw.essentials.mediachip

import android.media.session.PlaybackState
import com.sameerasw.essentials.mediachip.PlaybackIndicator.Change.*
import org.junit.Assert.*
import org.junit.Test

class PlaybackIndicatorTest {
    private val first = TrackIdentity("player", "First", "Artist")
    private val second = first.copy(title = "Second")
    private val options = IndicatorOptions(true, true, 5000, false)
    private val indicator = PlaybackIndicator()

    @Test fun partialMetadataDoesNotRestartTheTimerOrEraseAKnownArtist() {
        assertEquals(HIDE, indicator.observe(first, options))
        val partial = second.copy(artist = "")
        assertEquals(SHOW, indicator.observe(partial, options))
        assertEquals(UPDATE, indicator.observe(second, options))
        assertEquals(UPDATE, indicator.observe(partial, options))
        assertEquals(SHOW, indicator.observe(second.copy(artist = "Different artist"), options))
    }

    @Test fun onlyOutlineMovesFromAboveAndTrackChangesKeepTheFullBounds() {
        val hidden = playbackBounds(320f, 64f, -0.1f)
        val middle = playbackBounds(320f, 64f, 0.5f)
        val open = playbackBounds(320f, 64f, 1.1f)
        assertEquals(0f, hidden.bottom, 0f)
        assertTrue(hidden.top < middle.top && middle.top < open.top)
        assertTrue(hidden.width < middle.width && middle.width < open.width)
        assertEquals(160f, middle.center.x, 0f)
        assertEquals(320f, open.width, 0f)
        assertEquals(64f, open.height, 0f)
        // A track change morphs only the corner radius, not the content area.
        assertEquals(32f, playbackCorner(open, 0f), 0f)
        assertEquals(24f, playbackCorner(open, 1f), 0f)
        assertEquals(playbackCorner(open, 1f), playbackCorner(open, 1.2f), 0f)
    }

    @Test fun wholeRowRevealFadesWithoutClippingOrTrackDependence() {
        assertEquals(0f, playbackContentAlpha(0f), 0f)
        assertEquals(0f, playbackContentAlpha(0.84f), 0.0001f)
        assertEquals(0.5f, playbackContentAlpha(0.92f), 0.0001f)
        assertEquals(1f, playbackContentAlpha(1f), 0.0001f)
        assertEquals(1f, playbackContentAlpha(1.1f), 0.0001f)
        assertTrue(playbackContentAlpha(0.89f) < playbackContentAlpha(0.95f))
    }

    @Test fun reconnectDoesNotReplayAndRapidSkipsAreNotThrottled() {
        assertEquals(HIDE, indicator.observe(first, options))
        assertEquals(SHOW, indicator.observe(second, options))
        assertEquals(SHOW, indicator.observe(first, options))
        assertEquals(UPDATE, indicator.observe(first, options))
        assertEquals(SHOW, indicator.observe(first.copy(artist = "Another"), options))
    }

    @Test fun newTrackAndResumeStayIndependent() {
        val noResume = options.copy(resume = false)
        assertEquals(HIDE, indicator.observe(null, options))
        assertEquals(SHOW, indicator.observe(first, noResume))
        assertEquals(HIDE, indicator.observe(null, noResume))
        assertEquals(HIDE, indicator.observe(first, noResume))
        val resumeOnly = options.copy(newTrack = false)
        assertEquals(HIDE, indicator.observe(second, resumeOnly))
        assertEquals(HIDE, indicator.observe(null, resumeOnly))
        assertEquals(SHOW, indicator.observe(second, resumeOnly))
    }

    @Test fun unsupportedHasNoActionAndStaleTapNeverTargetsAnotherPlayer() {
        var skips = 0
        var token = 1
        val next = { skips++; Unit }
        assertNull(guardedNext(false, { true }, next))
        val tap = requireNotNull(guardedNext(true, { token == 1 }, next))
        tap()
        token++
        tap()
        assertEquals(1, skips)
    }

    @Test fun onlyTransientPlaybackStatesAvoidAnImmediateHide() {
        assertTrue(isIndicatorTransitioning(PlaybackState.STATE_BUFFERING))
        assertTrue(isIndicatorTransitioning(PlaybackState.STATE_CONNECTING))
        assertTrue(isIndicatorTransitioning(PlaybackState.STATE_SKIPPING_TO_NEXT))
        assertFalse(isIndicatorTransitioning(PlaybackState.STATE_PAUSED))
        assertFalse(isIndicatorTransitioning(PlaybackState.STATE_STOPPED))
        assertFalse(isIndicatorTransitioning(null))
    }

    @Test fun sameTrackArtworkDoesNotFallBackAfterARealCoverArrives() {
        val track = IndicatorArtworkQuality.TRACK
        assertTrue(retainIndicatorArtwork(track, IndicatorArtworkQuality.NONE))
        assertTrue(retainIndicatorArtwork(track, IndicatorArtworkQuality.APP_ICON))
        assertTrue(retainIndicatorArtwork(track, IndicatorArtworkQuality.ISLAND))
        assertFalse(retainIndicatorArtwork(IndicatorArtworkQuality.APP_ICON, track))
        assertFalse(retainIndicatorArtwork(track, track))
    }

    @Test fun upwardDismissRequiresDistanceOrClearUpwardVelocity() {
        assertFalse(shouldDismissPlaybackSwipe(0f, 100, -5000f))
        assertFalse(shouldDismissPlaybackSwipe(10f, 100, 100f))
        assertFalse(shouldDismissPlaybackSwipe(10f, 0, -5000f))
        assertTrue(shouldDismissPlaybackSwipe(40f, 100, 0f))
        assertTrue(shouldDismissPlaybackSwipe(10f, 100, -800f))
    }

}
