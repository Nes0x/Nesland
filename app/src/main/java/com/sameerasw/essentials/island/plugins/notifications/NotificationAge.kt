package com.sameerasw.essentials.island.plugins.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import kotlinx.coroutines.delay
import pl.nes0x.nesland.R

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS
private const val DAY_MS = 24 * HOUR_MS
private const val DAY_LABEL_AFTER_HOURS = 30

internal data class NotificationAge(val label: Int, val count: Long)

internal fun notificationAge(elapsedMs: Long): NotificationAge = when {
    elapsedMs < MINUTE_MS -> NotificationAge(R.string.island_time_ago_now, 0)
    elapsedMs < HOUR_MS -> NotificationAge(R.string.island_time_ago_min, elapsedMs / MINUTE_MS)
    elapsedMs / HOUR_MS <= DAY_LABEL_AFTER_HOURS -> NotificationAge(R.string.island_time_ago_hr, elapsedMs / HOUR_MS)
    else -> NotificationAge(R.string.island_time_ago_day, elapsedMs / DAY_MS)
}

// Recheck the wall clock at minute boundaries. A clock adjustment must never produce a negative delay.
internal fun nextAgeTick(elapsedMs: Long): Long = MINUTE_MS - elapsedMs.coerceAtLeast(0) % MINUTE_MS

@Composable
internal fun rememberTimeAgo(timestamp: Long): String {
    var age by remember(timestamp) { mutableStateOf(notificationAge(System.currentTimeMillis() - timestamp)) }
    LaunchedEffect(timestamp) {
        while (true) {
            val elapsed = System.currentTimeMillis() - timestamp
            age = notificationAge(elapsed)
            delay(nextAgeTick(elapsed))
        }
    }
    return if (age.count == 0L) stringResource(age.label) else stringResource(age.label, age.count)
}
