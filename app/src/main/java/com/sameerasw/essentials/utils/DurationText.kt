package com.sameerasw.essentials.utils

import android.content.Context
import pl.nes0x.nesland.R

internal fun formatDurationMinutes(context: Context, minutes: Int): String = when {
    minutes < 60 -> context.getString(R.string.island_duration_minutes, minutes)
    minutes % 60 == 0 -> context.getString(R.string.duration_hours_short, minutes / 60)
    else -> context.getString(R.string.location_reached_eta_hr_min, minutes / 60, minutes % 60)
}

internal fun formatDurationDays(context: Context, days: Long, hours: Long): String =
    if (hours == 0L) context.getString(R.string.duration_days_short, days)
    else context.getString(R.string.duration_days_hours_short, days, hours)
