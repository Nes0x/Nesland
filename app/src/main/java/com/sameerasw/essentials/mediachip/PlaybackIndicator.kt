package com.sameerasw.essentials.mediachip

import android.media.session.PlaybackState

internal data class TrackIdentity(val packageName: String, val title: String, val artist: String)

// An artist may arrive after the title or disappear during buffering.
internal fun TrackIdentity.sameSong(other: TrackIdentity): Boolean =
    packageName == other.packageName && title == other.title &&
        (artist == other.artist || artist.isBlank() || other.artist.isBlank())

internal data class IndicatorOptions(
    val newTrack: Boolean,
    val resume: Boolean,
    val durationMs: Long,
    val pauseButton: Boolean,
)

/** Session callbacks can repeat or arrive before metadata. Only real playback edges start a timer. */
internal class PlaybackIndicator {
    private var initialized = false
    private var last: TrackIdentity? = null
    private var playing = false

    enum class Change { SHOW, UPDATE, HIDE }

    fun observe(track: TrackIdentity?, options: IndicatorOptions): Change {
        val first = !initialized
        initialized = true
        if (track == null) {
            playing = false
            return Change.HIDE
        }
        val changed = last?.sameSong(track) != true
        val resumed = !playing && !changed
        if (changed || track.artist.isNotBlank()) last = track
        playing = true
        return when {
            first -> Change.HIDE
            changed -> if (options.newTrack) Change.SHOW else Change.HIDE
            resumed -> if (options.resume) Change.SHOW else Change.HIDE
            else -> Change.UPDATE
        }
    }
}

internal fun guardedNext(supported: Boolean, stillAvailable: () -> Boolean, next: () -> Unit): (() -> Unit)? =
    if (!supported) null else ({
        if (stillAvailable()) next()
    })

internal fun isIndicatorTransitioning(state: Int?): Boolean = when (state) {
    PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING,
    PlaybackState.STATE_SKIPPING_TO_NEXT, PlaybackState.STATE_SKIPPING_TO_PREVIOUS,
    PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM -> true
    else -> false
}

internal fun retainIndicatorArtwork(previous: IndicatorArtworkQuality, candidate: IndicatorArtworkQuality): Boolean =
    previous.ordinal > candidate.ordinal