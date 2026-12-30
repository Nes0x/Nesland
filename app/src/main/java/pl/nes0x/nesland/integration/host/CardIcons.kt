package pl.nes0x.nesland.integration.host

import android.graphics.Bitmap
import android.util.LruCache
import pl.nes0x.islandkit.cards.ui.renderEntryIcon

/** Turns an emoji or embedded image into a bitmap that Island cells and brief cards can draw. */
object CardIcons {
    private data class IconKey(val emoji: String, val image: String, val size: Int)
    private data class CachedIcon(val bitmap: Bitmap?)

    // Publication now resolves icons before layout. Reuse unchanged icons across frequent updates.
    private val cache by lazy {
        object : LruCache<IconKey, CachedIcon>(2 * 1024 * 1024) {
            override fun sizeOf(key: IconKey, value: CachedIcon): Int =
                ((key.emoji.length.toLong() + key.image.length) * 2 +
                    (value.bitmap?.allocationByteCount ?: 0)).coerceIn(1, Int.MAX_VALUE.toLong()).toInt()
        }
    }

    fun bitmap(emoji: String, base64Image: String, size: Int = 64): Bitmap? {
        if (emoji.isBlank() && base64Image.isBlank()) return null
        val key = IconKey(emoji, base64Image, size.coerceIn(64, 256))
        cache.get(key)?.let { if (it.bitmap?.isRecycled != true) return it.bitmap }
        val result = renderEntryIcon(emoji, base64Image, key.size)
        cache.put(key, CachedIcon(result))
        return result
    }
}
