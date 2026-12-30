/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Utilities
 * File: AppIconUtil.kt
 * Description: Utility to safely switch app launcher icon aliases.
 */

package com.sameerasw.essentials.utils

import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.content.pm.PackageManager
import android.os.Build
import com.sameerasw.essentials.data.repository.SettingsRepository

object AppIconUtil {
    fun mainIntent(context: Context): android.content.Intent =
        context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: android.content.Intent(context, com.sameerasw.essentials.MainActivity::class.java)

    private const val ICON_CACHE_BYTES = 2 * 1024 * 1024
    private const val MAX_ICON_PX = 192
    private data class IconKey(val packageName: String, val installPath: String, val density: Int, val uiMode: Int, val themed: Boolean)
    private class IconCache : android.util.LruCache<IconKey, Bitmap>(ICON_CACHE_BYTES) {
        override fun sizeOf(key: IconKey, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1)
    }
    private val iconCache = IconCache()
    private val monochromeCache = IconCache()

    private fun iconKey(context: Context, packageName: String, themed: Boolean): IconKey {
        val info = context.packageManager.getApplicationInfo(packageName, 0)
        return IconKey(packageName, info.sourceDir, context.resources.configuration.densityDpi, context.resources.configuration.uiMode, themed)
    }

    /** Reuse bounded app icons, while retaining the monochrome/duotone metadata used by the Island. */
    fun islandAppIconBitmap(context: Context, packageName: String, forceOriginal: Boolean = false): Bitmap {
        val themed = !forceOriginal && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            SettingsRepository(context).getBoolean(SettingsRepository.KEY_ISLAND_THEMED_APP_ICONS, false)
        val key = iconKey(context, packageName, themed)
        iconCache.get(key)?.let { if (!it.isRecycled) return it }
        val icon = islandAppIcon(context, packageName, themed)
        val bitmap = AppUtil.drawableToBitmap(icon, maxSize = MAX_ICON_PX)
        if (icon is BitmapDrawable) themedMode(icon.bitmap)?.let { themedModes[bitmap] = it }
        iconCache.put(key, bitmap)
        return bitmap
    }

    private fun islandAppIcon(context: Context, packageName: String, themedEnabled: Boolean): Drawable {
        val pm = context.packageManager
        val icon = pm.getApplicationIcon(packageName)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return icon
        if (!themedEnabled) return icon
        return themed(context, monochromeCandidate(pm, packageName, icon) ?: icon) ?: icon
    }

    fun monochromeAppIcon(context: Context, packageName: String): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val key = runCatching { iconKey(context, packageName, true) }.getOrNull() ?: return null
        monochromeCache.get(key)?.let { if (!it.isRecycled) return it }
        val pm = context.packageManager
        val icon = runCatching { pm.getApplicationIcon(packageName) }.getOrNull() ?: return null
        val adaptive = monochromeCandidate(pm, packageName, icon) ?: return null
        val drawable = themed(context, adaptive) as? BitmapDrawable ?: return null
        val bitmap = AppUtil.drawableToBitmap(drawable, maxSize = MAX_ICON_PX)
        themedMode(drawable.bitmap)?.let { themedModes[bitmap] = it }
        monochromeCache.put(key, bitmap)
        return bitmap
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun monochromeCandidate(pm: PackageManager, packageName: String, icon: Drawable): Drawable? {
        val launcher = android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER).setPackage(packageName)
        val candidates = listOf(icon) + (
            try {
                pm.queryIntentActivities(launcher, 0).mapNotNull { runCatching { it.loadIcon(pm) }.getOrNull() }
            } catch (_: Exception) {
                emptyList()
            }
            )
        return candidates.firstOrNull { (it as? AdaptiveIconDrawable)?.monochrome != null }
    }

    enum class ThemedMode { MONO, DUO }

    private val themedModes = java.util.Collections.synchronizedMap(java.util.WeakHashMap<Bitmap, ThemedMode>())

    fun themedMode(bitmap: Bitmap): ThemedMode? = themedModes[bitmap]

    private fun themed(context: Context, icon: Drawable): Drawable? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val adaptive = icon as? AdaptiveIconDrawable
        val monochrome = (adaptive?.monochrome ?: adaptive?.foreground)?.mutate() ?: return duotone(context, icon)
        monochrome.setTint(android.graphics.Color.WHITE)
        val canvasSize = 432
        val full = Bitmap.createBitmap(canvasSize, canvasSize, Bitmap.Config.ARGB_8888)
        monochrome.setBounds(0, 0, canvasSize, canvasSize)
        monochrome.draw(Canvas(full))
        val start = canvasSize * SAFE_ZONE_START / ADAPTIVE_SIZE
        val side = canvasSize * (SAFE_ZONE_END - SAFE_ZONE_START) / ADAPTIVE_SIZE
        val bitmap = Bitmap.createBitmap(full, start, start, side, side)
        themedModes[bitmap] = ThemedMode.MONO
        return BitmapDrawable(context.resources, bitmap)
    }

    private fun duotone(context: Context, icon: Drawable): Drawable {
        val gray =
            ColorMatrix(
                floatArrayOf(
                    0.213f, 0.715f, 0.072f, 0f, 0f,
                    0.213f, 0.715f, 0.072f, 0f, 0f,
                    0.213f, 0.715f, 0.072f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
        val size = 216
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val drawable = icon.constantState?.newDrawable()?.mutate() ?: icon.mutate()
        drawable.colorFilter = ColorMatrixColorFilter(gray)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(Canvas(bitmap))
        themedModes[bitmap] = ThemedMode.DUO
        return BitmapDrawable(context.resources, bitmap)
    }

    private const val ADAPTIVE_SIZE = 108
    private const val SAFE_ZONE_START = 21
    private const val SAFE_ZONE_END = 87
}
