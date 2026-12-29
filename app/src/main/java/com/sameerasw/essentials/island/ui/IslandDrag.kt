package com.sameerasw.essentials.island.ui

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.job
import kotlin.math.pow

/**
 * Pointer samples write directly to the value read by layout or drawing. Only the
 * release needs a frame clock. A new grab cancels the previous settle, including
 * any action waiting for that settle to finish, without cancelling the UI scope.
 */
internal class IslandDrag {
    var value by mutableFloatStateOf(0f)
        private set
    var targetValue = 0f
        private set
    private var velocity = 0f
    private var settling: Job? = null

    fun stop() = snapTo(value)

    fun snapTo(position: Float, speed: Float = 0f) {
        settling?.cancel()
        settling = null
        velocity = speed
        targetValue = position
        value = position
    }

    suspend fun animateTo(target: Float, spec: AnimationSpec<Float>, initialVelocity: Float = velocity) {
        settling?.cancel()
        targetValue = target
        if (value == target && initialVelocity == 0f) return
        coroutineScope {
            val owner = coroutineContext.job
            settling = owner
            try {
                animate(value, target, initialVelocity, spec) { position, speed ->
                    if (settling === owner) {
                        value = position
                        velocity = speed
                    }
                }
            } finally {
                if (settling === owner) {
                    velocity = 0f
                    settling = null
                }
            }
        }
    }
}

internal const val COLLAPSE_COMMIT = 0.2f

internal fun collapseEased(p: Float): Float = 1f - (1f - p.coerceIn(0f, 1f)).pow(3f)

internal fun collapseUneased(s: Float): Float = 1f - (1f - s.coerceIn(0f, 1f)).pow(1f / 3f)

/** Convert finger speed to the slope of the cubic pull. Limit momentum near either endpoint. */
internal fun collapseVelocity(position: Float, pullVelocity: Float): Float {
    val remaining = (1f - position).coerceIn(0f, 1f)
    val speed = pullVelocity * 3f * remaining.pow(2f / 3f)
    val limit = 10f * IslandMotion.speed
    return speed.coerceIn(-(1f - remaining) * limit, remaining * limit)
}

internal suspend fun IslandDrag.settleCollapse(commit: Boolean, pullVelocity: Float) {
    val velocity = collapseVelocity(value, pullVelocity)
    if (commit) animateTo(1f, IslandMotion.collapseCommit(), velocity)
    else animateTo(0f, IslandMotion.release(), velocity)
}
