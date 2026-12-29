package com.sameerasw.essentials.island

import androidx.compose.ui.unit.IntSize
import com.sameerasw.essentials.island.ui.collapseEased
import com.sameerasw.essentials.island.ui.collapseUneased
import com.sameerasw.essentials.island.ui.collapseVelocity
import com.sameerasw.essentials.island.ui.IslandMotion
import org.junit.Assert.assertTrue
import com.sameerasw.essentials.island.ui.islandContentFit
import com.sameerasw.essentials.island.ui.islandCollapsedSurfaceSize
import com.sameerasw.essentials.island.ui.islandExpandedContentGrowGate
import com.sameerasw.essentials.island.ui.islandExpandedContentCollapseAlpha
import com.sameerasw.essentials.island.ui.islandSurfaceGrowth
import org.junit.Assert.assertEquals
import org.junit.Test

class IslandSurfaceMotionTest {
    @Test fun pullHasAReversibleCurveAndBoundedReleaseMomentum() {
        var previous = 0f
        for (sample in 0..100) {
            val position = sample / 100f
            val progress = collapseEased(position)
            assertTrue(progress in previous..1f)
            assertEquals(position, collapseUneased(progress), 0.0001f)
            val limit = 10f * IslandMotion.speed
            assertTrue(collapseVelocity(progress, 500f) <= (1f - progress) * limit)
            assertTrue(collapseVelocity(progress, -500f) >= -progress * limit - 0.0001f)
            previous = progress
        }
        assertEquals(0f, collapseVelocity(1f, 20f), 0f)
        assertEquals(0f, collapseVelocity(0f, -20f), 0f)
    }

    @Test fun contentFitsBothAxesAndDoesNotZoomOnOvershoot() {
        val full = IntSize(320, 240)
        assertEquals(1f, islandContentFit(IntSize.Zero, full), 0f)
        assertEquals(1f, islandContentFit(full, IntSize(340, 250)), 0f)
        assertEquals(0.5f, islandContentFit(full, IntSize(160, 200)), 0f)
        assertEquals(0.5f, islandContentFit(full, IntSize(300, 120)), 0f)
    }

    @Test fun collapseScrubsTheMeasuredSurfaceToItsActualCompactSize() {
        val expanded = IntSize(280, 180)
        val compact = IntSize(72, 36)
        val minimum = IntSize(36, 36)

        assertEquals(expanded, islandCollapsedSurfaceSize(expanded, compact, 0f, minimum))
        assertEquals(IntSize(176, 108), islandCollapsedSurfaceSize(expanded, compact, 0.5f, minimum))
        assertEquals(compact, islandCollapsedSurfaceSize(expanded, compact, 1f, minimum))
        assertEquals(minimum, islandCollapsedSurfaceSize(expanded, IntSize.Zero, 1f, minimum))
    }

    @Test fun contentFollowsTheSlowerMeasuredAxisAndFadesBeforeCompactHandover() {
        val compact = IntSize(72, 36)
        val expanded = IntSize(280, 180)
        val live = IntSize(176, 72)
        val growing = islandSurfaceGrowth(compact, expanded, live)
        assertEquals(0.25f, growing, 0.0001f)
        assertEquals(0f, islandExpandedContentGrowGate(growing), 0.0001f)
        assertEquals(1f, islandExpandedContentGrowGate(1f), 0.0001f)
        assertEquals(1f, islandExpandedContentCollapseAlpha(0f), 0.0001f)
        assertEquals(0f, islandExpandedContentCollapseAlpha(0.625f), 0.0001f)
    }
}
