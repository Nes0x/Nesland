/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 * Modified for Nesland.
 */

package com.sameerasw.essentials.mediachip

import android.app.KeyguardManager
import android.content.Context
import android.content.SharedPreferences
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.compose.ui.graphics.Color
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.plugins.accentFrom
import com.sameerasw.essentials.island.plugins.media.IslandMediaState
import com.sameerasw.essentials.island.plugins.media.MediaSessionSource
import com.sameerasw.essentials.island.plugins.media.MediaSnapshot
import com.sameerasw.essentials.island.plugins.media.nextTrack
import kotlinx.coroutines.*
import pl.nes0x.nesland.compatibility.CompatibilityRuntime

object MediaChipController {
    private var indicator: IndicatorSession? = null
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            null, SettingsRepository.KEY_MEDIA_CHIP_ENABLED -> indicator?.sync()
            SettingsRepository.KEY_ISLAND_MEDIA_EXCLUDED_APPS,
            SettingsRepository.KEY_ISLAND_MEDIA_USE_ART_COLOR,
            SettingsRepository.KEY_MEDIA_CHIP_UNDO -> indicator?.refresh()
        }
    }

    fun attach(service: Context) {
        if (indicator != null || Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val settings = SettingsRepository(service)
        indicator = IndicatorSession(service, settings)
        settings.registerOnSharedPreferenceChangeListener(listener)
        indicator?.sync()
    }

    fun hide() = indicator?.hide()

    fun detach() {
        indicator?.apply {
            settings.unregisterOnSharedPreferenceChangeListener(listener)
            close()
        }
        indicator = null
    }
}

private class IndicatorSession(private val context: Context, val settings: SettingsRepository) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val sessions = MediaSessionSource(context, Handler(Looper.getMainLooper()), ::evaluate)
    private val banner = MediaChip(context, settings) { hide(animated = true) }
    private var events = PlaybackIndicator()
    private var rendering: Job? = null
    private var timeout: Job? = null
    private var visible: TrackIdentity? = null
    private var lastPlayingToken: MediaSession.Token? = null
    private var renderedArt: IndicatorArt? = null
    private var previousArtist = ""

    private val compatibilityListener: (Boolean) -> Unit = { sync() }

    init { CompatibilityRuntime.addListener(compatibilityListener) }

    fun sync() {
        if (settings.isMediaChipEnabled() && !CompatibilityRuntime.isPaused(context)) {
            sessions.start()
        } else {
            sessions.stop()
            events = PlaybackIndicator()
            lastPlayingToken = null
            hide()
        }
    }

    fun refresh() {
        if (visible != null) evaluate()
    }

    fun close() {
        CompatibilityRuntime.removeListener(compatibilityListener)
        sessions.stop()
        hide()
        scope.cancel()
    }

    fun hide(animated: Boolean = false) {
        visible = null
        previousArtist = ""
        renderedArt = null
        timeout?.cancel()
        timeout = null
        rendering?.cancel()
        rendering = null
        if (animated && canDisplay()) banner.dismissAnimated() else banner.dismiss()
    }

    private fun eligiblePlayers(): List<MediaController> {
        val excluded = settings.loadIslandMediaExcludedApps().filter { it.isEnabled }.mapTo(mutableSetOf()) { it.packageName }
        return sessions.all.filter { it.packageName !in excluded }
    }

    private fun player() = eligiblePlayers().firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }

    private fun canDisplay() = !CompatibilityRuntime.isPaused(context) && settings.isMediaChipEnabled() && Settings.canDrawOverlays(context) &&
        context.getSystemService(PowerManager::class.java)?.isInteractive == true &&
        context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false

    private fun evaluate() {
        if (CompatibilityRuntime.isPaused(context)) { hide(); return }
        val controller = player()
        // Buffering/seeking between tracks is not a pause. Keep one window and one playback edge;
        // every action is still guarded by the current playing controller.
        if (controller == null && canDisplay() && eligiblePlayers().any {
                it.sessionToken == lastPlayingToken && isIndicatorTransitioning(it.playbackState?.state)
            }) return
        val ownerChanged = controller?.sessionToken != lastPlayingToken
        lastPlayingToken = controller?.sessionToken
        val metadata = controller?.metadata
        val track = controller?.let { metadata?.identity(it.packageName) }
        // Some players briefly clear the title between metadata updates. Keep the existing
        // deadline and guarded controls until this session supplies the next valid title.
        if (controller != null && !ownerChanged && track == null && timeout != null && canDisplay()) return
        val options = settings.indicatorOptions()
        val change = events.observe(track, options)
        if (controller == null || track == null || change == PlaybackIndicator.Change.HIDE || !canDisplay()) {
            hide()
            return
        }
        if (ownerChanged && change != PlaybackIndicator.Change.SHOW) {
            hide()
            return
        }
        if (change == PlaybackIndicator.Change.SHOW) {
            // Keep the existing surface for a same-player track transition, not for a new owner.
            // The old action remains guarded by current(controller, track).
            if (visible?.packageName != track.packageName || ownerChanged) banner.dismiss()
            renderedArt = null
            timeout?.cancel()
            timeout = null
            rendering?.cancel()
            rendering = null
            visible = track
        }
        if (visible?.sameSong(track) != true) return
        visible = track
        if (track.artist.isNotBlank() || change == PlaybackIndicator.Change.SHOW) previousArtist = track.artist
        render(controller, track, options)
    }

    private fun render(controller: MediaController, track: TrackIdentity, options: IndicatorOptions) {
        val metadata = controller.metadata
        val earlierArt = renderedArt
        rendering?.cancel()
        rendering = scope.launch {
            val pill = IslandMediaState.current.value?.takeIf {
                it.sessionToken == controller.sessionToken && it.title == track.title && it.artist == track.artist
            }
            val art = withContext(Dispatchers.IO) {
                runCatching { artwork(track, metadata, pill, earlierArt) }.getOrElse {
                    Log.w("MediaChip", "Could not read artwork", it)
                    earlierArt ?: IndicatorArt(null, null)
                }
            }
            if (!current(controller, track)) return@launch
            renderedArt = art
            val next = guardedNext(
                supported = controller.supportsNext(),
                stillAvailable = { current(controller, track) && controller.supportsNext() },
                next = {
                    runCatching(pill?.actions?.next ?: controller::nextTrack)
                        .onFailure { Log.w("MediaChip", "Next failed", it) }
                },
            )
            val pause: (() -> Unit)? = if (!options.pauseButton) null else ({
                if (current(controller, track)) {
                    runCatching { controller.transportControls.pause() }.onFailure { Log.w("MediaChip", "Pause failed", it) }
                    hide()
                }
            })
            val displayTrack = if (track.artist.isBlank() && previousArtist.isNotBlank()) {
                track.copy(artist = previousArtist)
            } else track
            banner.show(IndicatorContent(displayTrack, art, next, pause))
            if (timeout == null) {
                timeout = scope.launch {
                    delay(options.durationMs)
                    hide(animated = true)
                }
            }
        }
    }

    private fun current(controller: MediaController, track: TrackIdentity) =
        visible == track && canDisplay() && player()?.sessionToken == controller.sessionToken &&
            controller.metadata?.identity(controller.packageName) == track

    private fun artwork(
        track: TrackIdentity,
        metadata: MediaMetadata?,
        pill: MediaSnapshot?,
        previous: IndicatorArt?,
    ): IndicatorArt {
        // Unscoped cached last-song images can briefly show another track. Prefer this song's
        // metadata or its matching Island snapshot, then a stable player icon.
        val album = MediaSessionSource.trackArtwork(metadata)
        val display = metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val candidate = when {
            album != null -> IndicatorArt(album, null, IndicatorArtworkQuality.TRACK)
            pill?.artwork != null -> IndicatorArt(pill.artwork, null, IndicatorArtworkQuality.ISLAND)
            display != null -> IndicatorArt(display, null, IndicatorArtworkQuality.DISPLAY_ICON)
            else -> MediaSessionSource.appIcon(context, track.packageName)?.let {
                IndicatorArt(it, null, IndicatorArtworkQuality.APP_ICON)
            } ?: IndicatorArt(null, null)
        }
        // Providers may temporarily omit a cover or allocate identical Bitmaps on every state
        // callback. Keep the highest-quality same-track art and its stable image identity.
        val selected = when {
            previous == null -> candidate
            retainIndicatorArtwork(previous.quality, candidate.quality) -> previous
            previous.image != null && candidate.image != null &&
                (previous.image === candidate.image || previous.image.sameAs(candidate.image)) ->
                candidate.copy(image = previous.image)
            else -> candidate
        }
        val accent = if (settings.isIslandMediaUseArtColorEnabled()) {
            when {
                selected.image === previous?.image && previous?.accent != null -> previous.accent
                selected.image === pill?.artwork && pill?.accent != null -> pill.accent
                else -> accentFrom(selected.image)?.let { Color(it) }
            }
        } else null
        return selected.copy(accent = accent)
    }
}

private fun MediaMetadata.identity(packageName: String): TrackIdentity? {
    val title = getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf(String::isNotBlank)
        ?: getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.takeIf(String::isNotBlank) ?: return null
    val artist = getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf(String::isNotBlank)
        ?: getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
    return TrackIdentity(packageName, title, artist)
}

private fun MediaController.supportsNext() =
    (playbackState?.actions ?: 0L) and PlaybackState.ACTION_SKIP_TO_NEXT != 0L

private fun SettingsRepository.indicatorOptions() = IndicatorOptions(
    newTrack = getBoolean(SettingsRepository.KEY_MEDIA_CHIP_NEW_TRACK, true),
    resume = getBoolean(SettingsRepository.KEY_MEDIA_CHIP_RESUME, true),
    durationMs = getInt(SettingsRepository.KEY_MEDIA_CHIP_DURATION, SettingsRepository.MEDIA_CHIP_DEFAULT_DURATION)
        .coerceIn(2, 15) * 1000L,
    pauseButton = getBoolean(SettingsRepository.KEY_MEDIA_CHIP_UNDO, false),
)
