package com.sameerasw.essentials.island.ui

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sameerasw.essentials.island.model.IslandAnimationStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.job
import kotlin.math.sqrt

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
    var surfaceCollapseStyle by mutableStateOf<IslandAnimationStyle?>(null)
        private set
    val stagedCollapse get() = surfaceCollapseStyle == IslandAnimationStyle.Unfold
    private var velocity = 0f
    private var settling: Job? = null

    fun stop() = snapTo(value)

    fun snapTo(position: Float, speed: Float = 0f) {
        settling?.cancel()
        settling = null
        if (!islandRetainStagedCollapse(surfaceCollapseStyle != null, value, position)) surfaceCollapseStyle = null
        velocity = speed
        targetValue = position
        value = position
    }

    suspend fun animateTo(target: Float, spec: AnimationSpec<Float>, initialVelocity: Float = velocity, surfaceStyle: IslandAnimationStyle? = surfaceCollapseStyle.takeIf { value > 0f && value < 1f }) {
        settling?.cancel()
        targetValue = target
        surfaceCollapseStyle = if (value <= 0f) surfaceStyle else surfaceCollapseStyle.takeIf { value < 1f }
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

/** Keep the same axis mapping during an interrupted close until reaching an endpoint. */
internal fun islandRetainStagedCollapse(staged: Boolean, current: Float, next: Float): Boolean =
    staged && current > 0f && current < 1f && next > 0f && next < 1f

internal const val COLLAPSE_COMMIT = 0.2f

// Near-linear tracking: a short finger movement must not consume half the visible collapse.
private const val PULL_EASE = 0.25f
internal fun collapseEased(p: Float): Float {
    val pull = p.coerceIn(0f, 1f)
    return pull + PULL_EASE * pull * (1f - pull)
}

internal fun collapseUneased(s: Float): Float {
    val progress = s.coerceIn(0f, 1f)
    val a = 1f + PULL_EASE
    return 2f * progress / (a + sqrt((a * a - 4f * PULL_EASE * progress).coerceAtLeast(0f)))
}

/** Convert finger speed to the slope of the pull. Limit momentum near either endpoint. */
internal fun collapseVelocity(position: Float, pullVelocity: Float): Float {
    val remaining = (1f - position).coerceIn(0f, 1f)
    val speed = pullVelocity * (1f + PULL_EASE - 2f * PULL_EASE * collapseUneased(position))
    val limit = 10f * IslandMotion.effectiveSpeed
    return speed.coerceIn(-(1f - remaining) * limit, remaining * limit)
}

internal suspend fun IslandDrag.settleCollapse(commit: Boolean, pullVelocity: Float) {
    val velocity = collapseVelocity(value, pullVelocity)
    if (commit) animateTo(1f, IslandMotion.collapseCommit(), velocity)
    else animateTo(0f, IslandMotion.release(), velocity)
}
