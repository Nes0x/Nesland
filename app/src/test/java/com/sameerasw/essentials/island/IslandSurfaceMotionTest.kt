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
import com.sameerasw.essentials.island.ui.islandCompactContentCollapseAlpha
import com.sameerasw.essentials.island.ui.islandOpeningContentAlpha
import com.sameerasw.essentials.island.ui.islandOutgoingContentGate
import com.sameerasw.essentials.island.ui.NO_SURFACE_GROWTH
import androidx.compose.animation.core.TweenSpec
import com.sameerasw.essentials.island.ui.islandSurfaceGrowth
import org.junit.Assert.assertEquals
import org.junit.Test

class IslandSurfaceMotionTest {
    @Test fun pullHasAReversibleCurveAndBoundedReleaseMomentum() {
        // A 24 dp pull on the 120 dp range closes only 24% of the surface.
        assertEquals(0.24f, collapseEased(0.2f), 0.0001f)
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
        assertEquals(0f, islandExpandedContentCollapseAlpha(0.75f), 0.0001f)
    }

    @Test fun openingObservesMeasuredGrowthAndDoesNotStackFades() {
        assertEquals(0.6f, islandOpeningContentAlpha(0.6f, NO_SURFACE_GROWTH), 0.0001f)
        assertEquals(1f, islandOutgoingContentGate(NO_SURFACE_GROWTH, 0.5f), 0.0001f)
        assertEquals(0f, islandOpeningContentAlpha(1f, 0f), 0.0001f)
        assertTrue(islandOpeningContentAlpha(0.7f, 0.4f) > 0.2f)
        assertEquals(0.7f, islandOpeningContentAlpha(0.7f, 1f), 0.0001f)
        assertEquals(0f, islandOutgoingContentGate(1f, 0.5f), 0.0001f)
        var previous = 0f
        for (frame in 0..100) {
            val p = frame / 100f
            val alpha = islandOpeningContentAlpha(p, p)
            assertTrue(alpha in previous..1f)
            previous = alpha
        }
        assertEquals(IslandMotion.scaled(460), (IslandMotion.openingSize as TweenSpec<IntSize>).durationMillis)
    }

    @Test fun collapseUsesAContinuousComplementaryCrossfadeAndFullDuration() {
        var previous = 1f
        for (frame in 0..100) {
            val progress = frame / 100f
            val outgoing = islandExpandedContentCollapseAlpha(progress)
            val incoming = islandCompactContentCollapseAlpha(progress)
            assertTrue(outgoing in 0f..previous)
            assertEquals(1f, outgoing + incoming, 0.0001f)
            previous = outgoing
        }
        assertEquals(1f, islandExpandedContentCollapseAlpha(0.2f), 0.0001f)
        assertEquals(0.5f, islandExpandedContentCollapseAlpha(0.475f), 0.0001f)
        val spec = IslandMotion.collapseProgress() as TweenSpec<Float>
        assertEquals(IslandMotion.scaled(480), spec.durationMillis)
    }
}
