package com.sameerasw.essentials.ui.navigation

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CancellationException

/**
 * One back layer for screens, steps, menus and dialogs that live inside a route.
 *
 * It handles the system Back button and the predictive back gesture together. A cancelled
 * gesture resets progress and does not navigate. Inner layers are composed later, so the
 * deepest enabled layer receives Back first.
 */
@Composable
fun PredictiveBackAction(
    enabled: Boolean,
    onProgress: (Float) -> Unit = {},
    onBack: () -> Unit,
) {
    val currentBack by rememberUpdatedState(onBack)
    val currentProgress by rememberUpdatedState(onProgress)
    PredictiveBackHandler(enabled = enabled) { events ->
        try {
            events.collect { event -> currentProgress(event.progress) }
            currentProgress(0f)
            currentBack()
        } catch (_: CancellationException) {
            currentProgress(0f)
        }
    }
}
