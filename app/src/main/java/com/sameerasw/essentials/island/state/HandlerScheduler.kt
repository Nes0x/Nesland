package com.sameerasw.essentials.island.state

import android.os.Handler

internal fun Handler.delayScheduler() = DelayScheduler { delayMs, action ->
    val runnable = Runnable(action)
    postDelayed(runnable, delayMs)
    Cancellable { removeCallbacks(runnable) }
}
