package com.sameerasw.essentials.island.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import com.sameerasw.essentials.island.service.EdgeDrag
import com.sameerasw.essentials.island.service.notificationEdgeDrag
import com.sameerasw.essentials.island.service.notificationEdgeOpenDistance

internal class NotificationIconPull(
    val accepts: (Offset) -> Boolean,
    val open: (Float) -> Unit,
    val requiresLongPull: () -> Boolean,
)

internal val LocalNotificationIconPull = staticCompositionLocalOf<NotificationIconPull?> { null }

/** The real bubble handles its touch; a second window would steal icon taps. */
@Composable
internal fun Modifier.notificationIconPull(enabled: Boolean): Modifier {
    val action = LocalNotificationIconPull.current ?: return this
    if (!enabled) return this
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return onGloballyPositioned { coordinates[0] = it }.pointerInput(action) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val layout = coordinates[0]?.takeIf { it.isAttached } ?: return@awaitEachGesture
            val start = layout.localToScreen(down.position)
            if (!start.isSpecified || !action.accepts(start)) return@awaitEachGesture
            val distance = notificationEdgeOpenDistance(density, viewConfiguration.touchSlop, action.requiresLongPull())
            var dragged = false
            var cancelled = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.singleOrNull { it.id == down.id } ?: break
                if (event.changes.any { it.id != down.id && it.pressed } || change.isConsumed || !layout.isAttached) break
                if (!change.pressed) {
                    // A rejected pull may end inside the icon. Do not turn it into a tap.
                    if (dragged) change.consume()
                    break
                }
                val position = layout.localToScreen(change.position)
                if (!position.isSpecified) break
                val delta = position - start
                if (delta.getDistance() > viewConfiguration.touchSlop) dragged = true
                when (if (cancelled) EdgeDrag.WAIT else notificationEdgeDrag(delta.x, delta.y, distance)) {
                    EdgeDrag.OPEN -> {
                        if (action.accepts(start)) {
                            change.consume()
                            action.open(start.y)
                        }
                        break
                    }
                    EdgeDrag.CANCEL -> cancelled = true
                    EdgeDrag.WAIT -> Unit
                }
                // Yield completely if a child or the horizontal recognizer claims this drag.
                val final = awaitPointerEvent(PointerEventPass.Final)
                if (final.changes.any { it.id == down.id && it.isConsumed }) break
            }
        }
    }
}
