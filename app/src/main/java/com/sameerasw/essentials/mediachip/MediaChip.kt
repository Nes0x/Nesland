/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 * Modified for Nesland.
 */

package com.sameerasw.essentials.mediachip

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.view.Display
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.service.CameraGeometryResolver
import com.sameerasw.essentials.island.service.OverlayLifecycleOwner
import com.sameerasw.essentials.island.ui.IslandColorBridge
import com.sameerasw.essentials.island.ui.IslandMotion
import com.sameerasw.essentials.island.ui.components.NotificationBitmap
import com.sameerasw.essentials.island.ui.components.islandSectionBackground
import kotlin.math.roundToInt

internal enum class IndicatorArtworkQuality { NONE, APP_ICON, DISPLAY_ICON, ISLAND, TRACK }
internal data class IndicatorArt(
    val image: Bitmap?,
    val accent: Color?,
    val quality: IndicatorArtworkQuality = IndicatorArtworkQuality.NONE,
)
internal data class IndicatorContent(
    val track: TrackIdentity,
    val art: IndicatorArt,
    val next: (() -> Unit)?,
    val pause: (() -> Unit)?,
)

internal class MediaChip(
    service: Context,
    private val settings: SettingsRepository,
    private val onSwipeDismiss: () -> Unit,
) {
    private val context by lazy {
        val display = service.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
        if (display == null) service
        else service.createDisplayContext(display).createWindowContext(LayoutParams.TYPE_APPLICATION_OVERLAY, null)
    }
    private val manager by lazy { context.getSystemService(WindowManager::class.java) }
    private var window: ComposeView? = null
    private var owner: OverlayLifecycleOwner? = null
    private var content by mutableStateOf<IndicatorContent?>(null)
    private var shown by mutableStateOf(false)

    fun show(model: IndicatorContent) {
        try {
            val wm = manager ?: return
            content = model
            shown = true
            val params = layout(wm, passive = false)
            val attached = window
            if (attached != null) {
                val old = attached.layoutParams as? LayoutParams
                if (old == null || old.width != params.width || old.y != params.y || old.flags != params.flags) {
                    wm.updateViewLayout(attached, params)
                }
                return
            }
            val lifecycle = OverlayLifecycleOwner().also { owner = it; it.onCreate() }
            val view = ComposeView(context).apply {
                setViewTreeLifecycleOwner(lifecycle)
                setViewTreeSavedStateRegistryOwner(lifecycle)
                setViewTreeViewModelStoreOwner(lifecycle)
                setContent {
                    content?.let { model ->
                        PlaybackBannerTransition(model, shown, onSwipeDismiss) {
                            if (!shown) dismiss()
                        }
                    }
                }
            }
            window = view
            wm.addView(view, params)
        } catch (error: RuntimeException) {
            dismiss()
            Log.w("MediaChip", "Could not display playback indicator", error)
        }
    }

    private fun layout(wm: WindowManager, passive: Boolean): LayoutParams {
        val camera = CameraGeometryResolver.resolve(context, wm, settings)
        val density = context.resources.displayMetrics.density
        val width = minOf(camera.screenWidth - 32 * density, 380 * density).roundToInt()
        return LayoutParams(
            width, LayoutParams.WRAP_CONTENT, LayoutParams.TYPE_APPLICATION_OVERLAY,
            LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            if (passive) flags = flags or LayoutParams.FLAG_NOT_TOUCHABLE
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            setFitInsetsTypes(0)
            layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            y = (camera.surfaceTop + camera.compactHeight + 8 * density).roundToInt()
        }
    }

    /** On ordinary timeout or user dismissal, retain the visual surface until its exit finishes. */
    fun dismissAnimated() {
        val attached = window ?: return
        val wm = manager ?: return dismiss()
        shown = false
        try {
            // An exiting banner never receives touches.
            wm.updateViewLayout(attached, layout(wm, passive = true))
        } catch (_: RuntimeException) {
            dismiss()
        }
    }

    /** Security, permission and service changes must remove the window immediately. */
    fun dismiss() {
        shown = false
        window?.let {
            runCatching { manager?.removeViewImmediate(it) }
            it.disposeComposition()
        }
        owner?.onDestroy()
        owner = null
        window = null
        content = null
    }
}

/** The outline unfolds from the Island without changing the row's measured bounds. */
internal fun playbackBounds(width: Float, height: Float, reveal: Float): Rect {
    val progress = reveal.coerceIn(0f, 1f)
    val compact = minOf(width, height)
    val inset = (width - compact) * (1f - progress) / 2f
    return Rect(inset, -compact * (1f - progress), width - inset, height * progress)
}

/** A song change only softens the surface corners, never the artwork or text. */
internal fun playbackCorner(bounds: Rect, change: Float): Float =
    minOf(bounds.width, bounds.height) * (0.5f - 0.125f * change.coerceIn(0f, 1f))

/** Fade the fixed row as a unit only when the unfolding outline is nearly full size. */
internal fun playbackContentAlpha(reveal: Float): Float {
    val progress = ((reveal - 0.84f) / 0.16f).coerceIn(0f, 1f)
    return progress * progress * (3f - 2f * progress)
}

@Composable
internal fun PlaybackBannerTransition(
    model: IndicatorContent,
    visible: Boolean,
    onSwipeDismiss: () -> Unit = {},
    onExited: () -> Unit,
) {
    var targetVisible by remember { mutableStateOf(false) }
    var mounted by remember { mutableStateOf(visible) }
    val currentVisible by rememberUpdatedState(visible)
    val exit by rememberUpdatedState(onExited)
    val dismiss by rememberUpdatedState(onSwipeDismiss)
    val reveal by animateFloatAsState(
        targetValue = if (targetVisible) 1f else 0f,
        animationSpec = if (targetVisible) IslandMotion.sizeFloat() else IslandMotion.collapseFloat(),
        label = "playbackOutline",
        finishedListener = { progress ->
            if (progress == 0f && !currentVisible && mounted) {
                mounted = false
                exit()
            }
        },
    )
    val change = remember { Animatable(0f) }
    var previous by remember { mutableStateOf(model.track) }
    var songRevision by remember { mutableIntStateOf(0) }
    var animatedRevision by remember { mutableIntStateOf(0) }
    var heightPx by remember { mutableIntStateOf(0) }
    var pull by remember { mutableFloatStateOf(0f) }
    var settling by remember { mutableStateOf(false) }
    val tint by IslandColorBridge.providerAccent.collectAsState()
    val accent = model.art.accent ?: tint?.let { Color(it) } ?: Color.White
    val background by animateColorAsState(islandSectionBackground(accent), IslandMotion.expressiveDefaultEffects(), label = "playbackAccent")
    val ink by animateColorAsState(accent, IslandMotion.expressiveDefaultEffects(), label = "playbackInk")

    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
            if (pull > 0f) settling = true
        } else {
            settling = false
            // A dismissal before the first frame must also release the window.
            if (reveal == 0f) {
                mounted = false
                exit()
            }
        }
        targetVisible = visible
    }
    LaunchedEffect(model.track) {
        val newSong = !previous.sameSong(model.track)
        if (newSong || model.track.artist.isNotBlank()) previous = model.track
        if (newSong && currentVisible) songRevision++
    }
    LaunchedEffect(songRevision, visible) {
        if (!visible) {
            animatedRevision = songRevision
            change.animateTo(0f, IslandMotion.compactFloat())
        } else if (songRevision != animatedRevision) {
            animatedRevision = songRevision
            change.animateTo(1f, IslandMotion.expressiveDefaultSpatial())
            change.animateTo(0f, IslandMotion.compactFloat())
        }
    }
    LaunchedEffect(settling, visible) {
        if (settling && visible) {
            animate(pull, 0f, animationSpec = IslandMotion.release()) { value, _ -> pull = value }
            settling = false
        }
    }
    if (!mounted) return
    fun progress(height: Float): Float =
        reveal * (1f - pull / height.coerceAtLeast(1f))
    Box(
        Modifier.fillMaxWidth()
            .testTag("playbackBanner")
            .onSizeChanged { heightPx = it.height }
            .pointerInput(visible) {
                if (!visible) return@pointerInput
                val velocity = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = {
                        settling = false
                        velocity.resetTracking()
                    },
                    onDragEnd = {
                        if (shouldDismissPlaybackSwipe(pull, heightPx, velocity.calculateVelocity().y)) {
                            dismiss()
                        } else settling = true
                    },
                    onDragCancel = { settling = true },
                ) { event, amount ->
                    event.consume()
                    velocity.addPosition(event.uptimeMillis, event.position)
                    pull = (pull - amount).coerceIn(0f, heightPx.toFloat())
                }
            }
            .drawBehind {
                val bounds = playbackBounds(size.width, size.height, progress(size.height))
                if (bounds.bottom > 0f && !bounds.isEmpty) {
                    drawRoundRect(
                        color = background,
                        topLeft = bounds.topLeft,
                        size = bounds.size,
                        cornerRadius = CornerRadius(playbackCorner(bounds, change.value)),
                    )
                }
            },
    ) {
        PlaybackBanner(
            model = model,
            interactive = visible,
            modifier = Modifier.graphicsLayer {
                alpha = playbackContentAlpha(progress(size.height))
            },
            ink = ink,
        )
    }
}

/** A clear upward drag, or an upward fling after a real drag, dismisses only this banner. */
internal fun shouldDismissPlaybackSwipe(pull: Float, heightPx: Int, velocityY: Float): Boolean =
    heightPx > 0 && pull > 0f &&
        (pull >= heightPx * IslandMotion.DISMISS_THRESHOLD || velocityY < -heightPx * 6f)

@Composable
internal fun PlaybackBanner(
    model: IndicatorContent,
    interactive: Boolean = true,
    modifier: Modifier = Modifier,
    ink: Color = Color.White,
) {
    val tap = model.next?.takeIf { interactive }?.let {
        Modifier.clickable(role = Role.Button, onClickLabel = stringResource(R.string.media_chip_next), onClick = it)
    } ?: Modifier
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Row(
            modifier.fillMaxWidth().then(tap).padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(40.dp).testTag("playbackCover")) {
                NotificationBitmap(model.art.image, 40.dp, circle = true, fallbackRes = R.drawable.rounded_music_note_24)
            }
            Column(Modifier.weight(1f)) {
                PlaybackMetadataLine(model.track.title, MaterialTheme.typography.titleSmall)
                PlaybackMetadataLine(model.track.artist, MaterialTheme.typography.bodyMedium, ink)
            }
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                model.pause?.let { pause ->
                    IconButton(onClick = pause, enabled = interactive, modifier = Modifier.testTag("playbackPause")) {
                        Icon(painterResource(R.drawable.rounded_pause_24), stringResource(R.string.media_chip_pause), tint = ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackMetadataLine(text: String, style: TextStyle, color: Color = Color.Unspecified) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().height(with(LocalDensity.current) { style.lineHeight.toDp() }),
        style = style,
        color = color,
        minLines = 1,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}
