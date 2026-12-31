package com.sameerasw.essentials.island.plugins.media

import org.junit.Assert.*
import org.junit.Test

class MediaPlayerStylePickerTest {
    @Test fun allExistingStyleKeysAndDefaultStayCompatible() {
        assertEquals(listOf("default", "art_controls", "tall", "square"), MediaPlayerStyle.entries.map { it.key })
        assertEquals(MediaPlayerStyle.Default, MediaPlayerStyle.from(null))
        assertEquals(MediaPlayerStyle.Default, MediaPlayerStyle.from("unknown"))
        MediaPlayerStyle.entries.forEach { assertEquals(it, MediaPlayerStyle.from(it.key)) }
    }

    @Test fun allStylesHaveDistinctLocalizedLabelsAndDescriptions() {
        val styles = MediaPlayerStyle.entries
        assertEquals(styles.size, styles.map { it.titleRes }.distinct().size)
        assertEquals(styles.size, styles.map { it.descriptionRes }.distinct().size)
        assertEquals(MediaPlayerStyle.Default, styles.first())
    }
}
