package com.sameerasw.essentials.island.ui

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.island.model.IslandWallpaperTone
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

internal data class WallpaperColorSample(val primary: Int, val secondary: Int?, val tertiary: Int?)

internal data class IslandWallpaperPalette(
    val automatic: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val neutral: Color,
) {
    fun color(tone: IslandWallpaperTone): Color = when (tone) {
        IslandWallpaperTone.Automatic -> automatic
        IslandWallpaperTone.Primary -> primary
        IslandWallpaperTone.Secondary -> secondary
        IslandWallpaperTone.Tertiary -> tertiary
        IslandWallpaperTone.Neutral -> neutral
    }
}

/** Retain the former automatic wallpaper accent and offer the dark system theme's actual roles. */
internal fun islandWallpaperPalette(
    sample: WallpaperColorSample?,
    theme: ColorScheme,
    hasDynamicTheme: Boolean,
): IslandWallpaperPalette = IslandWallpaperPalette(
    automatic = sample?.let { Color(it.primary) } ?: theme.primary,
    primary = if (hasDynamicTheme) theme.primary else sample?.let { Color(it.primary) } ?: theme.primary,
    secondary = if (hasDynamicTheme) theme.secondary else sample?.secondary?.let { Color(it) } ?: theme.secondary,
    tertiary = if (hasDynamicTheme) theme.tertiary else sample?.tertiary?.let { Color(it) } ?: theme.tertiary,
    neutral = theme.onSurfaceVariant,
)

/** A single wallpaper-colors listener, active only while a live or preview surface needs it. */
private object IslandWallpaperAccent {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var state: StateFlow<WallpaperColorSample?>? = null

    @Synchronized
    fun observe(context: Context): StateFlow<WallpaperColorSample?> =
        state ?: wallpaperColors(context.applicationContext ?: context)
            .distinctUntilChanged()
            .flowOn(Dispatchers.IO)
            .stateIn(scope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), null)
            .also { state = it }

    private fun wallpaperColors(context: Context) = callbackFlow<WallpaperColorSample?> {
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
            if (which and WallpaperManager.FLAG_SYSTEM != 0) trySend(colors?.sample())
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
    private fun WallpaperColors.sample() = WallpaperColorSample(
        primaryColor.toArgb(), secondaryColor?.toArgb(), tertiaryColor?.toArgb(),
    )

    @RequiresApi(Build.VERSION_CODES.O_MR1)
    private fun readWallpaperColor(wallpaper: WallpaperManager): WallpaperColorSample? =
        runCatching { wallpaper.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)?.sample() }.getOrNull()
}

/** Use the dark color scheme regardless of app theme: the Island has a dark surface. */
@Composable
internal fun rememberIslandWallpaperPalette(): IslandWallpaperPalette {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val activeTheme = MaterialTheme.colorScheme
    val colors = remember(context.applicationContext ?: context) { IslandWallpaperAccent.observe(context) }
    val wallpaper by colors.collectAsState()
    return remember(context, configuration, activeTheme, wallpaper) {
        val hasDynamicTheme = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val theme = if (hasDynamicTheme) dynamicDarkColorScheme(context) else darkColorScheme()
        islandWallpaperPalette(wallpaper, theme, hasDynamicTheme)
    }
}

@Composable
internal fun rememberIslandWallpaperAccent(
    enabled: Boolean,
    tone: IslandWallpaperTone = IslandWallpaperTone.Automatic,
): Color = if (enabled) rememberIslandWallpaperPalette().color(tone) else Color.White

/** Fixed palettes take precedence over content colors; dynamic mode still has its saved fallback. */
internal fun resolveIslandIconColor(spec: IslandLayoutSpec, wallpaperAccent: Color, contentAccent: Color?): Color {
    val base = if (spec.iconMaterialYou) wallpaperAccent else Color.White
    return readableOnDark(
        if (spec.iconDynamic) contentAccent ?: base else spec.iconColorCustom ?: base,
    )
}

internal fun resolveIslandSourceAccent(contentColors: Boolean, contentAccent: Color?, base: Color): Color =
    if (contentColors) contentAccent ?: base else base
