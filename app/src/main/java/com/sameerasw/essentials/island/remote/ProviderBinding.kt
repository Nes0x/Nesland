package com.sameerasw.essentials.island.remote

/**
 * Android can retain a ServiceConnection dispatcher even when bindService returns false.
 * Attempt release for both false and a denied bind before the caller schedules a retry.
 */
internal fun bindProviderWithCleanup(bind: () -> Boolean, release: () -> Unit): Boolean {
    val bound = try {
        bind()
    } catch (_: SecurityException) {
        false
    }
    if (!bound) release()
    return bound
}
