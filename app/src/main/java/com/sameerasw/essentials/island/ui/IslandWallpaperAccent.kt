package com.sameerasw.essentials.island.ui

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/** A single wallpaper-colors listener, active only while a live or preview surface needs it. */
private object IslandWallpaperAccent {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var state: StateFlow<Int?>? = null

    @Synchronized
    fun observe(context: Context): StateFlow<Int?> =
        state ?: wallpaperColors(context.applicationContext ?: context)
            .distinctUntilChanged()
            .flowOn(Dispatchers.IO)
            .stateIn(scope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), null)
            .also { state = it }

    private fun wallpaperColors(context: Context) = callbackFlow<Int?> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val wallpaper = runCatching { WallpaperManager.getInstance(context) }.getOrNull()
        if (wallpaper == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
            if (which and WallpaperManager.FLAG_SYSTEM != 0) trySend(colors?.primaryColor?.toArgb())
        }
        val registered = runCatching {
            wallpaper.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
        }.isSuccess
        trySend(readWallpaperColor(wallpaper))
        awaitClose {
            if (registered) runCatching { wallpaper.removeOnColorsChangedListener(listener) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O_MR1)
    private fun readWallpaperColor(wallpaper: WallpaperManager): Int? =
        runCatching { wallpaper.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)?.primaryColor?.toArgb() }.getOrNull()
}

@Composable
internal fun rememberIslandWallpaperAccent(enabled: Boolean): Color {
    if (!enabled) return Color.White
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val colors = remember(context.applicationContext ?: context) { IslandWallpaperAccent.observe(context) }
    val wallpaper by colors.collectAsState()
    val fallback = remember(context, configuration) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamicDarkColorScheme(context).primary
        else darkColorScheme().primary
    }
    return wallpaper?.let { Color(it) } ?: fallback
}

/** Fixed palettes take precedence over content colors; dynamic mode still has its saved fallback. */
internal fun resolveIslandIconColor(spec: IslandLayoutSpec, wallpaperAccent: Color, contentAccent: Color?): Color {
    val base = if (spec.iconMaterialYou) wallpaperAccent else Color.White
    return readableOnDark(
        if (spec.iconDynamic) contentAccent ?: base else spec.iconColorCustom ?: base,
    )
}

internal fun resolveIslandSourceAccent(contentColors: Boolean, contentAccent: Color?, base: Color): Color =
    if (contentColors) contentAccent ?: base else base
