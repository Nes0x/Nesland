package com.sameerasw.essentials.utils

/** Resolves bounded pixel dimensions before allocating any drawable raster. */
internal data class BitmapRenderSize(val width: Int, val height: Int) {
    companion object {
        const val DEFAULT_ICON_LIMIT = 192
        // Explicit rich notification pictures may use a larger output than ordinary icons.
        const val MAX_DRAWABLE_LIMIT = 1080

        fun fit(
            intrinsicWidth: Int,
            intrinsicHeight: Int,
            requestedSize: Int? = null,
            maxSize: Int = DEFAULT_ICON_LIMIT,
        ): BitmapRenderSize {
            val limit = maxSize.coerceIn(1, MAX_DRAWABLE_LIMIT)
            if (requestedSize != null) {
                val side = requestedSize.coerceIn(1, limit)
                return BitmapRenderSize(side, side)
            }
            val width = intrinsicWidth.coerceAtLeast(1)
            val height = intrinsicHeight.coerceAtLeast(1)
            val longest = maxOf(width, height)
            if (longest <= limit) return BitmapRenderSize(width, height)
            val scale = limit.toDouble() / longest
            return BitmapRenderSize(
                if (width == longest) limit else (width * scale).toInt().coerceIn(1, limit),
                if (height == longest) limit else (height * scale).toInt().coerceIn(1, limit),
            )
        }
    }
}