/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Utilities - General
 * File: AppResetHelper.kt
 * Description: Resets app data after clearing removed privileged state.
 */

package com.sameerasw.essentials.utils

import android.app.ActivityManager
import android.content.Context

object AppResetHelper {
    fun resetAll(context: Context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        am.clearApplicationUserData()
    }
}
