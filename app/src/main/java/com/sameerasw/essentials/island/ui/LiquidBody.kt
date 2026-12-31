package com.sameerasw.essentials.island.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.sameerasw.essentials.island.model.IslandAnimationStyle
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.channels.Channel
import androidx.compose.runtime.withFrameNanos
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tanh

@Immutable
data class LiquidSpec(
    val stiffness: Float = 420f,
    val damping: Float = 0.38f,
    val sizeGain: Float = 0.025f,
    val travelGain: Float = 0.03f,
    val maxStretch: Float = 0.16f,
    val volume: Float = 0.85f,
) {
    companion object {
        val Surface = LiquidSpec()
        val Droplet = LiquidSpec(stiffness = 520f, damping = 0.34f, sizeGain = 0.035f, travelGain = 0.05f, maxStretch = 0.22f)
    }
}

// Reads how fast a node resizes or travels and lets a damped spring wobble the stretch, so any pill turns liquid without per-animation code
@Stable
class LiquidBody(
    private val spec: LiquidSpec,
    private val field: LiquidField? = null,
    private val bond: LiquidBond? = null,
    private val motion: IslandMotionProfile = IslandMotion,
    private val style: () -> IslandAnimationStyle = { motion.style },
) {
    private var stretchX by mutableFloatStateOf(0f)
    private var stretchY by mutableFloatStateOf(0f)
    private var velocityX = 0f
    private var velocityY = 0f
    private var targetX = 0f
    private var targetY = 0f
    private var lastWidth = 0f
    private var lastHeight = 0f
    private var lastPosition = Offset.Zero
    private var lastSample = 0L
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private val damping = 2f * spec.damping * sqrt(spec.stiffness)
    private var running = false

    fun observe(size: IntSize, position: Offset) {
        if (!position.x.isFinite() || !position.y.isFinite()) return
        if (field != null && bond != null) field.report(Rect(position, size.toSize()), bond)
        // Even styles with no stretch still need the exact bounds for bubble bridges.
        if (style().contentMovement == 0f) {
            if (lastSample != 0L) resetMotion()
            return
        }
        val now = System.nanoTime()
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        if (lastSample == 0L || lastWidth <= 0f || lastHeight <= 0f) {
            store(w, h, position, now)
            return
        }
        val dt = (now - lastSample) / NANOS
        if (dt < MIN_SAMPLE_S) return
        if (w == lastWidth && h == lastHeight && position == lastPosition) {
            targetX = 0f
            targetY = 0f
            lastSample = now
            return
        }
        val growX = (w - lastWidth) / lastWidth / dt
        val growY = (h - lastHeight) / lastHeight / dt
        val travelX = abs(position.x - lastPosition.x) / lastWidth / dt
        val travelY = abs(position.y - lastPosition.y) / lastHeight / dt
        targetX = soft(spec.sizeGain * growX + spec.travelGain * travelX)
        targetY = soft(spec.sizeGain * growY + spec.travelGain * travelY)
        store(w, h, position, now)
        if (!running && (targetX != 0f || targetY != 0f)) wake.trySend(Unit)
    }

    private fun soft(raw: Float, max: Float = spec.maxStretch) = max * tanh(raw / max)

    fun release() {
        if (field != null && bond != null) field.remove(bond)
        resetMotion()
    }

    private fun resetMotion() {
        lastSample = 0L
        targetX = 0f
        targetY = 0f
        velocityX = 0f
        velocityY = 0f
        stretchX = 0f
        stretchY = 0f
    }

    private fun store(w: Float, h: Float, position: Offset, now: Long) {
        lastWidth = w
        lastHeight = h
        lastPosition = position
        lastSample = now
    }

    suspend fun run() {
        for (signal in wake) {
            running = true
            var last = 0L
            try {
                do {
                    val frame = withFrameNanos { it }
                    val dt = if (last == 0L) FALLBACK_DT else ((frame - last) / NANOS).coerceAtMost(MAX_DT)
                    last = frame
                } while (step(dt * motion.liquidSpeed(style())))
            } finally {
                running = false
            }
        }
    }

    private fun step(dt: Float): Boolean {
        val idle = System.nanoTime() - lastSample > IDLE_NS
        if (idle) {
            targetX = 0f
            targetY = 0f
        }
        val limit = spec.maxStretch * OVERSHOOT
        // Integrate substeps locally so drawing observes just the final sample.
        var x = stretchX
        var y = stretchY
        var remaining = dt
        while (remaining > 0f) {
            val h = minOf(remaining, SUBSTEP)
            velocityX += (spec.stiffness * (targetX - x) - damping * velocityX) * h
            velocityY += (spec.stiffness * (targetY - y) - damping * velocityY) * h
            x = soft(x + velocityX * h, limit)
            y = soft(y + velocityY * h, limit)
            remaining -= h
        }
        val settled = targetX == 0f && targetY == 0f && abs(x) < EPSILON && abs(y) < EPSILON &&
            abs(velocityX) < EPSILON && abs(velocityY) < EPSILON
        if (settled) {
            x = 0f
            y = 0f
            velocityX = 0f
            velocityY = 0f
        }
        stretchX = x
        stretchY = y
        return !settled
    }

    internal fun applyTo(scope: GraphicsLayerScope, origin: TransformOrigin) {
        val movement = style().contentMovement
        if ((stretchX == 0f && stretchY == 0f) || movement == 0f) return
        var sx = 1f + stretchX * movement
        var sy = 1f + stretchY * movement
        val volume = (sx * sy).pow(0.5f * spec.volume)
        sx /= volume
        sy /= volume
        scope.scaleX = sx
        scope.scaleY = sy
        scope.transformOrigin = origin
    }

    private companion object {
        const val NANOS = 1_000_000_000f
        const val IDLE_NS = 60_000_000L
        const val MIN_SAMPLE_S = 0.006f
        const val FALLBACK_DT = 1f / 60f
        const val MAX_DT = 1f / 30f
        const val SUBSTEP = 1f / 120f
        const val OVERSHOOT = 1.5f
        const val EPSILON = 0.0008f
    }
}

@Composable
fun rememberLiquidBody(
    spec: LiquidSpec = LiquidSpec.Surface,
    bond: LiquidBond? = null,
    field: LiquidField? = LocalLiquidField.current,
    motion: IslandMotionProfile = IslandMotion,
    style: () -> IslandAnimationStyle = { motion.style },
): LiquidBody {
    val currentStyle by rememberUpdatedState(style)
    val body = remember(spec, field, bond, motion) { LiquidBody(spec, field, bond, motion) { currentStyle() } }
    LaunchedEffect(body) { body.run() }
    return body
}

fun Modifier.liquid(
    body: LiquidBody,
    origin: TransformOrigin = TransformOrigin.Center,
    stretches: () -> Boolean = { true },
): Modifier =
    this.then(LiquidTrackElement(body)).graphicsLayer { if (stretches()) body.applyTo(this, origin) }

private class LiquidTrackElement(val body: LiquidBody) : ModifierNodeElement<LiquidTrackNode>() {
    override fun create() = LiquidTrackNode(body)
    override fun update(node: LiquidTrackNode) {
        if (node.body !== body) node.body.release()
        node.body = body
    }
    override fun equals(other: Any?) = other is LiquidTrackElement && other.body === body
    override fun hashCode() = body.hashCode()
}

private class LiquidTrackNode(var body: LiquidBody) : Modifier.Node(), GlobalPositionAwareModifierNode {
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        body.observe(coordinates.size, coordinates.positionInRoot())
    }

    override fun onDetach() {
        body.release()
    }
}
