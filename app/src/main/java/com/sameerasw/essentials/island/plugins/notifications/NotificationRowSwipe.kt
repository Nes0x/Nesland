package com.sameerasw.essentials.island.plugins.notifications

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pl.nes0x.nesland.R
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.island.ui.IslandDrag
import com.sameerasw.essentials.island.ui.IslandMotion
import kotlin.math.abs

/** Keep only short-lived feedback about a requested dismissal, never assume Android accepted it. */
internal class NotificationDismissFeedback<T : Any>(
    private val scope: CoroutineScope,
    private val key: (T) -> String,
    private val sameVersion: (T, T) -> Boolean,
) {
    private class Pending<T>(val item: T, val direction: Float)
    private val pending = mutableStateMapOf<String, Pending<T>>()

    fun direction(item: T): Float? = pending[key(item)]
        ?.takeIf { sameVersion(it.item, item) }?.direction

    /** Do not hide a group header while any protected or new member remains. */
    fun groupDirection(members: List<T>): Float? = members.firstOrNull()
        ?.let(::direction)?.takeIf { members.all { member -> direction(member) != null } }

    fun request(
        members: List<T>,
        swipeDirection: Float,
        clearable: (T) -> Boolean,
        onClear: (List<T>) -> Unit,
    ) {
        val targets = members.filter { clearable(it) && direction(it) == null }
        if (targets.isEmpty()) return
        val requests = targets.map { Pending(it, swipeDirection) }
        requests.forEach { pending[key(it.item)] = it }
        // Dispatch immediately; Android removal callbacks are authoritative.
        onClear(targets)
        scope.launch {
            // Restore any rejected or delayed dismissal instead of hiding it permanently.
            delay(IslandMotion.wall(200).coerceAtLeast(1).toLong())
            requests.forEach { if (pending[key(it.item)] === it) pending.remove(key(it.item)) }
        }
    }
}

/** Swipe the group header without taking over child rows or the surrounding Island. */
@Composable
internal fun Modifier.notificationGroupSwipe(
    identity: Any,
    enabled: Boolean,
    pendingDirection: Float?,
    captureWhenDisabled: Boolean = false,
    onDismiss: (Float) -> Unit,
): Modifier {
    val label = stringResource(R.string.island_notif_clear_group)
    return notificationRowSwipe(identity, enabled, pendingDirection, captureWhenDisabled, onDismiss)
        .semantics {
            if (enabled && pendingDirection == null) {
                customActions = listOf(CustomAccessibilityAction(label) { onDismiss(1f); true })
            }
        }
}

/** Horizontal dismissal belongs to the touched row, not the surrounding Island. */
@Composable
internal fun Modifier.notificationRowSwipe(
    identity: Any,
    enabled: Boolean,
    pendingDirection: Float?,
    captureWhenDisabled: Boolean = false,
    onDismiss: (Float) -> Unit,
): Modifier {
    val offset = remember(identity) { IslandDrag() }
    var dragging by remember(identity) { mutableStateOf(false) }
    var release by remember(identity) { mutableIntStateOf(0) }
    var width by remember { mutableIntStateOf(0) }
    val dismiss by rememberUpdatedState(onDismiss)
    val target = pendingDirection?.let { it * width } ?: 0f
    // Resolve the request and its visual target together, including rejected requests.
    LaunchedEffect(offset, target, release) {
        if (!dragging || pendingDirection != null) offset.animateTo(target, IslandMotion.release())
    }
    return this.onSizeChanged { width = it.width }
        .graphicsLayer {
            translationX = offset.value
            alpha = if (pendingDirection != null && width > 0) {
                (1f - abs(offset.value) / width).coerceIn(0f, 1f)
            } else 1f
        }
        .pointerInput(identity, enabled, pendingDirection != null, captureWhenDisabled) {
            val acceptsDismiss = enabled && pendingDirection == null
            if (!acceptsDismiss && !captureWhenDisabled) return@pointerInput
            var requestedDismiss: ((Float) -> Unit)? = null
            var distance = 0f
            fun finishDrag() {
                dragging = false
                if (requestedDismiss != null) release++
                requestedDismiss = null
            }
            try {
                detectHorizontalDragGestures(
                    onDragStart = {
                        if (acceptsDismiss) {
                            dragging = true
                            offset.stop()
                            distance = 0f
                            // Capture what was touched, not new members delivered mid-gesture.
                            requestedDismiss = dismiss
                        }
                    },
                    onDragCancel = ::finishDrag,
                    onDragEnd = {
                        // A partly returned row must still require a full new dismissal gesture.
                        if (abs(distance) >= minOf(size.width * 0.28f, 80.dp.toPx())) {
                            requestedDismiss?.invoke(if (distance < 0f) -1f else 1f)
                        }
                        finishDrag()
                    },
                ) { change, dx ->
                    change.consume()
                    if (acceptsDismiss) {
                        distance += dx
                        offset.snapTo(offset.value + dx)
                    }
                }
            } finally {
                // Pointer input may restart when a group changes or its view loses focus.
                finishDrag()
            }
        }
}
