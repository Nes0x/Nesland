package com.sameerasw.essentials.island.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import com.sameerasw.essentials.island.service.EdgeDrag
import com.sameerasw.essentials.island.service.notificationEdgeDrag
import com.sameerasw.essentials.island.service.notificationEdgeOpenDistance
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Layout coordinates change independently of the notification data and active touch. */
internal class QuickPanelTouchArea {
    var panel: LayoutCoordinates? = null
    var list: LayoutCoordinates? = null

    // A scaling surface moves underneath the pointer. Measure the drag in window coordinates.
    fun rootPosition(point: Offset): Offset = panel?.takeIf { it.isAttached }?.localToRoot(point) ?: point

    fun insideList(point: Offset): Boolean? {
        val outer = panel?.takeIf { it.isAttached } ?: return null
        val inner = list?.takeIf { it.isAttached } ?: return null
        val local = inner.localPositionOf(outer, point)
        if (!local.isSpecified) return null
        return local.x >= 0f && local.x < inner.size.width && local.y >= 0f && local.y < inner.size.height
    }
}

/**
 * The whole panel accepts an upward pull. A drag that starts on a list able to
 * scroll forward belongs to the list for its entire lifetime, even at the end.
 * Only take an unmistakably vertical, upward drag before LazyColumn's scroll
 * detector could consume it at an otherwise non-scrollable boundary.
 */
@Composable
internal fun Modifier.quickPanelCollapseSwipe(
    list: LazyListState,
    area: QuickPanelTouchArea,
    enabled: Boolean,
    onCollapse: () -> Unit,
): Modifier {
    val pull = LocalQuickPanelPull.current
    val currentPull by rememberUpdatedState(pull)
    val scope = rememberCoroutineScope()
    val collapse by rememberUpdatedState(onCollapse)
    return onGloballyPositioned { area.panel = it }.pointerInput(list, area, enabled, pull) {
        if (!enabled) return@pointerInput
        val slop = viewConfiguration.touchSlop
        val threshold = notificationEdgeOpenDistance(density, slop, longPull = false)
        // The Island commits at one fifth of its full pull distance.
        val range = threshold / COLLAPSE_COMMIT
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            // If geometry is not available, prefer the existing list interaction.
            val startedInList = area.insideList(down.position) != false
            if (startedInList && list.canScrollForward) return@awaitEachGesture
            val start = area.rootPosition(down.position)
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, start)
            var captured = false
            var committed = false
            var base = 0f
            var velocity = 0f
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed || event.changes.any { it.id != down.id && it.pressed }) break
                    val position = area.rootPosition(change.position)
                    tracker.addPosition(change.uptimeMillis, position)
                    val delta = position - start
                    if (!change.pressed) {
                        if (captured) {
                            change.consume()
                            velocity = -tracker.calculateVelocity().y / range
                            committed = notificationEdgeDrag(delta.x, -delta.y, threshold) == EdgeDrag.OPEN
                            if (committed) {
                                pull?.snapTo(pull.value, collapseVelocity(pull.value, velocity))
                                collapse()
                            }
                        }
                        break
                    }
                    if (!captured && delta.getDistance() >= slop) {
                        if (-delta.y <= abs(delta.x) || startedInList && list.canScrollForward) break
                        captured = true
                        base = collapseUneased(pull?.value ?: 0f)
                    }
                    if (captured) {
                        change.consume()
                        pull?.snapTo(collapseEased(base + (-delta.y - slop) / range))
                    } else {
                        // A descendant can still own the gesture (e.g. a text action).
                        val final = awaitPointerEvent(PointerEventPass.Final)
                        if (final.changes.any { it.id == down.id && it.isConsumed }) break
                    }
                }
            } finally {
                if (captured && !committed && pull != null && currentPull === pull) {
                    scope.launch { pull.settleCollapse(false, velocity) }
                }
            }
        }
    }
}
