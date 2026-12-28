package com.sameerasw.essentials.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class BitmapRenderSizeTest {
    @Test
    fun fitsLargeDrawableWithoutChangingAspectRatio() {
        assertEquals(BitmapRenderSize(192, 96), BitmapRenderSize.fit(4096, 2048))
        assertEquals(BitmapRenderSize(96, 192), BitmapRenderSize.fit(2048, 4096))
        assertEquals(BitmapRenderSize(64, 32), BitmapRenderSize.fit(64, 32))
    }

    @Test
    fun allowsExplicitContentImageResolutionWithoutUnboundedAllocation() {
        assertEquals(BitmapRenderSize(1080, 540), BitmapRenderSize.fit(4096, 2048, maxSize = 1080))
        assertEquals(BitmapRenderSize(1080, 540), BitmapRenderSize.fit(4096, 2048, maxSize = Int.MAX_VALUE))
        assertEquals(BitmapRenderSize(1080, 1), BitmapRenderSize.fit(Int.MAX_VALUE, 1, maxSize = Int.MAX_VALUE))
    }

    @Test
    fun clampsSquareRequestsAndMissingIntrinsicDimensions() {
        assertEquals(BitmapRenderSize(64, 64), BitmapRenderSize.fit(4096, 2048, requestedSize = 64))
        assertEquals(BitmapRenderSize(192, 192), BitmapRenderSize.fit(4096, 2048, requestedSize = Int.MAX_VALUE))
        assertEquals(BitmapRenderSize(1, 1), BitmapRenderSize.fit(-1, -1))
        assertEquals(BitmapRenderSize(1, 1), BitmapRenderSize.fit(0, 0, requestedSize = -1, maxSize = -1))
    }
}
