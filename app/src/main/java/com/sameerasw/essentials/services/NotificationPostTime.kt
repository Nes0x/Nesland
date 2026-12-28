package com.sameerasw.essentials.services

/** Live extraction and later hub snapshots must agree even if the worker was delayed. */
internal fun notificationPostTime(posted: Long, event: Long, now: Long): Long =
    posted.takeIf { it in 1..now } ?: event.takeIf { it in 1..now } ?: now
