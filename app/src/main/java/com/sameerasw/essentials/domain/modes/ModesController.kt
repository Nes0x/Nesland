/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Island
 * File: ModesController.kt
 * Description: Tracks the active system sound mode for the Island sound mode plugin and live updates.
 */

package com.sameerasw.essentials.domain.modes

import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.annotation.DrawableRes
import com.sameerasw.essentials.domain.controller.ZenModeController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object ModesController {
    private const val TAG = "ModesController"
    private const val WATCH_DEBOUNCE_MS = 400L
    private val WATCHED_SETTINGS = listOf("zen_mode_config_etag", "zen_mode")

    val isSupported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

    data class ActiveMode(
        val name: String?,
        val type: Int,
        @DrawableRes val iconRes: Int?,
    )

    private val _activeModes = MutableStateFlow<List<ActiveMode>>(emptyList())
    val activeModes = _activeModes.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var observer: ContentObserver? = null

    fun startWatching(context: Context) {
        if (observer != null || Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val appContext = context.applicationContext
        val handler = Handler(Looper.getMainLooper())
        val refresh = Runnable { scope.launch { refreshActive(appContext) } }
        val contentObserver =
            object : ContentObserver(handler) {
                override fun onChange(selfChange: Boolean) {
                    handler.removeCallbacks(refresh)
                    handler.postDelayed(refresh, WATCH_DEBOUNCE_MS)
                }
            }
        WATCHED_SETTINGS.forEach { key ->
            runCatching { appContext.contentResolver.registerContentObserver(Settings.Global.getUriFor(key), false, contentObserver) }
                .onFailure { Log.e(TAG, "Failed to watch $key", it) }
        }
        observer = contentObserver
    }

    fun refreshActive(
        context: Context,
        reapply: Boolean = false,
    ): Job? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return null
        val system = systemActiveModes()
        if (system != null) {
            _activeModes.value =
                system.map { zen ->
                    ActiveMode(
                        name = zen.name.takeIf { it.isNotBlank() },
                        type = zen.type,
                        iconRes = null,
                    )
                }
        }
        return null
    }

    private fun systemActiveModes(): List<ZenModeController.Mode>? =
        runCatching { ZenModeController.activeModes() }
            .onFailure { Log.e(TAG, "Failed to read system mode states", it) }
            .getOrNull()
}
