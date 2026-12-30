package com.sameerasw.essentials.island

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.VectorConverter
import com.sameerasw.essentials.island.ui.UnfoldSizeSpec
import com.sameerasw.essentials.island.ui.islandCollapsedSurfaceSize
import com.sameerasw.essentials.island.ui.islandRevealFraction
import com.sameerasw.essentials.island.ui.islandFusionProgress
import com.sameerasw.essentials.island.ui.islandRetainStagedCollapse
import androidx.compose.ui.unit.IntSize
import com.google.gson.JsonPrimitive
import com.sameerasw.essentials.domain.configshare.SharedSettingSchema
import com.sameerasw.essentials.island.model.IslandAnimationStyle
import com.sameerasw.essentials.island.model.IslandAnimationPhase
import com.sameerasw.essentials.island.ui.islandTransitionPhase
import com.sameerasw.essentials.island.ui.islandContentStyle
import com.sameerasw.essentials.island.ui.islandClosingAxis
import com.sameerasw.essentials.island.model.IslandStage
import com.sameerasw.essentials.island.ui.IslandMotion
import com.sameerasw.essentials.island.ui.motionSpring
import com.sameerasw.essentials.island.ui.islandOpeningContentAlpha
import com.sameerasw.essentials.island.ui.islandContentTranslation
import com.sameerasw.essentials.island.ui.islandContentScaleForMotion
import com.sameerasw.essentials.island.ui.islandBubbleAppearanceAlpha
import com.sameerasw.essentials.island.ui.islandBubbleAppearanceScale
import com.sameerasw.essentials.island.ui.islandCompactContentCollapseAlpha
import com.sameerasw.essentials.island.ui.islandExpandedContentCollapseAlpha
import org.junit.Assert.*
import org.junit.Test

class IslandAnimationStyleTest {
    @Test fun stableKeysAndDefault() {
        assertEquals(IslandAnimationStyle.Smooth, IslandAnimationStyle.fromKey(null))
        assertEquals(IslandAnimationStyle.Smooth, IslandAnimationStyle.fromKey("unknown"))
        for (style in IslandAnimationStyle.entries) {
            assertEquals(style, IslandAnimationStyle.fromKey(style.key))
            assertEquals(style.key, SharedSettingSchema.clean("island_animation_style", JsonPrimitive(style.key)))
        }
        assertEquals(listOf(IslandAnimationStyle.Smooth, IslandAnimationStyle.Spring, IslandAnimationStyle.Quick,
            IslandAnimationStyle.Glide, IslandAnimationStyle.Minimal), IslandAnimationStyle.smoothVariants)
        assertEquals(5, IslandAnimationStyle.entries.count { it.isSmoothVariant })
        assertNull(SharedSettingSchema.clean("island_animation_style", JsonPrimitive("unknown")))
    }

    @Test fun choreographyIsVisiblyDistinctButEveryStyleSettlesAtTheSameGeometry() {
        val styles = IslandAnimationStyle.entries
        val signatures = styles.map { style ->
            // Fixed normalized progress: distinguish the actual shape and movement, not duration.
            Triple(
                islandContentScaleForMotion(IslandStage.Expanded, false, -0.5f, shrinkOnly = true, style = style),
                islandContentTranslation(10f, -0.5f, style),
                islandOpeningContentAlpha(1f, 0.4f, style),
            )
        }
        assertEquals(styles.size, signatures.toSet().size)
        assertEquals(0.97f, signatures[0].first, 0.0001f)
        assertEquals(-5f, signatures[0].second, 0.0001f)
        assertEquals(0.92f, signatures[1].first, 0.0001f)
        assertEquals(0.90f, signatures[2].first, 0.0001f)
        assertEquals(0f, signatures[2].second, 0.0001f)
        assertEquals(1f, signatures[3].first, 0.0001f)
        assertEquals(16f, signatures[3].second, 0.0001f)
        assertEquals(0f, signatures[4].second, 0.0001f)
        assertEquals(1f, signatures[4].first, 0.0001f)
        assertTrue(islandContentScaleForMotion(IslandStage.Expanded, false, 0.14f,
            shrinkOnly = true, elastic = true, style = IslandAnimationStyle.Spring) > 1f)
        assertEquals(1f, islandContentScaleForMotion(IslandStage.Expanded, false, 0.14f,
            shrinkOnly = true, elastic = false, style = IslandAnimationStyle.Spring), 0.0001f)
        for (style in styles) {
            for (stage in IslandStage.entries) {
                assertEquals(1f, islandContentScaleForMotion(stage, false, 0f, style = style), 0f)
            }
            assertEquals(1f, islandContentScaleForMotion(IslandStage.Expanded, true, -1f, style = style), 0f)
            assertEquals(0f, islandContentTranslation(10f, 0f, style), 0f)
            assertEquals(1f, islandBubbleAppearanceScale(1f, 1f, true, false, style), 0f)
            assertEquals(0f, islandCompactContentCollapseAlpha(0f, style), 0f)
            assertEquals(1f, islandCompactContentCollapseAlpha(1f, style), 0f)
            var previous = 0f
            for (frame in 0..100) {
                val progress = frame / 100f
                val compact = islandCompactContentCollapseAlpha(progress, style)
                assertTrue(compact in previous..1f)
                assertEquals(1f, compact + islandExpandedContentCollapseAlpha(progress, style), 0.0001f)
                previous = compact
            }
        }
        assertEquals(0.8f, islandBubbleAppearanceScale(0.5f, 0.5f, true, false, IslandAnimationStyle.Smooth), 0.0001f)
        assertEquals(1.1f, islandBubbleAppearanceScale(1f, 4f, false, true, IslandAnimationStyle.Spring), 0.0001f)
        assertEquals(1f, islandBubbleAppearanceScale(0.5f, 0.5f, true, true, IslandAnimationStyle.Glide), 0f)
        assertEquals(0.75f, islandBubbleAppearanceAlpha(0.5f, IslandAnimationStyle.Quick), 0.0001f)
    }

    @Test fun expressiveStylesUseDifferentSafeChoreography() {
        val compact = IntSize(120, 40)
        val expanded = IntSize(340, 240)
        val converter = IntSize.VectorConverter
        val unfold = UnfoldSizeSpec(600).vectorize(converter)
        val from = converter.convertToVector(compact)
        val to = converter.convertToVector(expanded)
        val zero = converter.convertToVector(IntSize.Zero)
        fun at(ms: Long) = converter.convertFromVector(unfold.getValueFromNanos(ms * 1_000_000L, from, to, zero))
        assertEquals(compact, at(0))
        assertTrue(at(180).width > compact.width)
        assertEquals(compact.height, at(180).height)
        assertEquals(expanded.width, at(430).width)
        assertTrue(at(430).height < expanded.height)
        assertEquals(expanded, at(600))
        val earlyCollapse = islandCollapsedSurfaceSize(expanded, compact, 0.25f, compact, staged = true)
        assertEquals(expanded.width, earlyCollapse.width)
        assertTrue(earlyCollapse.height < expanded.height)
        assertEquals(expanded, islandCollapsedSurfaceSize(expanded, compact, 0f, compact, staged = true))
        assertEquals(compact, islandCollapsedSurfaceSize(expanded, compact, 1f, compact, staged = true))
        assertTrue(islandRetainStagedCollapse(true, 0.25f, 0.25f))
        assertTrue(islandRetainStagedCollapse(true, 0.25f, 0.3f))
        assertFalse(islandRetainStagedCollapse(true, 0.25f, 0f))
        assertFalse(islandRetainStagedCollapse(true, 0.25f, 1f))
        assertFalse(islandRetainStagedCollapse(false, 0.25f, 0.3f))
        assertFalse(islandRetainStagedCollapse(true, 0f, 0.25f))
        val drag = islandCollapsedSurfaceSize(expanded, compact, 0.25f, compact)
        assertEquals(285, drag.width)
        assertEquals(190, drag.height)
        val bloom = IslandAnimationStyle.Bloom
        assertTrue(islandContentScaleForMotion(IslandStage.Expanded, false, -0.75f, style = bloom) < 0.6f)
        assertTrue(islandContentScaleForMotion(IslandStage.Expanded, false, 0.13f, elastic = true, style = bloom) > 1f)
        assertTrue(islandContentTranslation(10f, -0.75f, bloom) > 0f)
        assertEquals(0f, islandRevealFraction(-1f), 0f)
        assertEquals(0.5f, islandRevealFraction(-0.5f), 0f)
        assertEquals(1f, islandRevealFraction(0f), 0f)
        assertEquals(0f, islandRevealFraction(1f), 0f)
        val fusion = IslandAnimationStyle.Fusion
        assertEquals(0f, islandFusionProgress(0f, fusion), 0f)
        assertEquals(1f, islandFusionProgress(1f, fusion), 0f)
        assertTrue(islandFusionProgress(0.25f, fusion) < 0.25f)
        assertTrue(islandFusionProgress(0.75f, fusion) > 0.75f)
        assertTrue(islandBubbleAppearanceScale(0.25f, 0.25f, true, false, fusion) < 0.6f)
    }

    @Test fun eachDirectionResolvesItsOwnOverrideAndLeavesFallbackUntouched() {
        val oldStyle = IslandMotion.style
        val oldPhases = IslandMotion.phaseStyles
        val oldSpeed = IslandMotion.speed
        try {
            IslandMotion.style = IslandAnimationStyle.Smooth
            IslandMotion.speed = 1f
            IslandMotion.phaseStyles = mapOf(
                IslandAnimationPhase.Expand to IslandAnimationStyle.Unfold,
                IslandAnimationPhase.Collapse to IslandAnimationStyle.Reveal,
                IslandAnimationPhase.Appear to IslandAnimationStyle.Bloom,
                IslandAnimationPhase.Disappear to IslandAnimationStyle.Fusion,
            )
            assertEquals(IslandAnimationPhase.Appear, islandTransitionPhase(IslandStage.Hidden, IslandStage.Compact))
            assertEquals(IslandAnimationPhase.Expand, islandTransitionPhase(IslandStage.Compact, IslandStage.Expanded))
            assertEquals(IslandAnimationPhase.Collapse, islandTransitionPhase(IslandStage.Expanded, IslandStage.Line))
            assertEquals(IslandAnimationPhase.Disappear, islandTransitionPhase(IslandStage.Expanded, IslandStage.Hidden))
            assertNull(islandTransitionPhase(IslandStage.Compact, IslandStage.Compact))
            assertTrue(IslandMotion.openingSize is UnfoldSizeSpec)
            val opening = IslandMotion.styleFor(IslandAnimationPhase.Expand)
            assertEquals(IslandAnimationStyle.Unfold, islandContentStyle(opening, collapsing = false))
            assertEquals(IslandAnimationStyle.Reveal, islandContentStyle(opening, collapsing = true))
            assertEquals((480 * IslandAnimationStyle.Reveal.durationScale).toInt(),
                (IslandMotion.collapseProgress() as TweenSpec<Float>).durationMillis)
            assertEquals(IslandAnimationStyle.Bloom, IslandMotion.styleFor(IslandAnimationPhase.Appear))
            assertEquals(IslandAnimationStyle.Fusion, IslandMotion.styleFor(IslandAnimationPhase.Disappear))
            assertEquals(IslandAnimationStyle.Smooth, IslandMotion.style)
            IslandMotion.phaseStyles = mapOf(IslandAnimationPhase.Collapse to IslandAnimationStyle.Quick)
            assertEquals(IslandAnimationStyle.Smooth, IslandMotion.styleFor(IslandAnimationPhase.Appear))
        } finally {
            IslandMotion.phaseStyles = oldPhases
            IslandMotion.style = oldStyle
            IslandMotion.speed = oldSpeed
        }
    }

    @Test fun closingShapesHaveDistinctSafePathsAndFingerTracksStayDirect() {
        val compact = IntSize(120, 40)
        val expanded = IntSize(340, 240)
        val shapes = IslandAnimationStyle.entries.map { style ->
            (1..9).map { frame -> islandCollapsedSurfaceSize(expanded, compact, frame / 10f, compact, style = style) }
        }
        // Smooth and Minimal intentionally share undecorated linear shell geometry; their fades differ.
        assertEquals(IslandAnimationStyle.entries.size - 1, shapes.toSet().size)
        for (style in IslandAnimationStyle.entries) {
            assertEquals(expanded, islandCollapsedSurfaceSize(expanded, compact, 0f, compact, style = style))
            assertEquals(compact, islandCollapsedSurfaceSize(expanded, compact, 1f, compact, style = style))
            for (horizontal in listOf(false, true)) {
                var last = 0f
                for (frame in 0..100) {
                    val value = islandClosingAxis(frame / 100f, horizontal, style)
                    assertTrue(value in last..1f)
                    last = value
                }
            }
        }
        assertEquals(IntSize(230, 140), islandCollapsedSurfaceSize(expanded, compact, 0.5f, compact))
    }

    @Test fun smoothPreservesTimingAndOtherProfilesRemainIndependentOfSpeed() {
        val oldStyle = IslandMotion.style
        val oldSpeed = IslandMotion.speed
        val oldSystem = IslandMotion.systemScale
        try {
            IslandMotion.speed = 1f
            IslandMotion.systemScale = 1f
            IslandMotion.style = IslandAnimationStyle.Smooth
            assertEquals(460, (IslandMotion.openingSize as TweenSpec<IntSize>).durationMillis)
            assertEquals(480, (IslandMotion.collapseProgress() as TweenSpec<Float>).durationMillis)
            assertEquals(400f, motionSpring<Float>(0.8f, 400f).stiffness, 0.001f)
            assertEquals(0.8f, motionSpring<Float>(0.8f, 400f).dampingRatio, 0.001f)
            for (style in IslandAnimationStyle.entries) {
                IslandMotion.style = style
                IslandMotion.speed = 1.25f
                val collapse = IslandMotion.collapseProgress() as TweenSpec<Float>
                assertEquals(IslandMotion.COLLAPSE_MS, collapse.durationMillis)
                assertEquals((480 * style.durationScale / 1.25f).toInt(), collapse.durationMillis)
                assertTrue(motionSpring<Float>(1f, 400f).dampingRatio >= 1f)
            }
            IslandMotion.style = IslandAnimationStyle.Spring
            assertTrue(IslandMotion.openingSize is SpringSpec<*>)
            assertTrue(IslandMotion.contentEntranceMotion(true, true) is SpringSpec<*>)
            IslandMotion.style = IslandAnimationStyle.Minimal
            assertEquals(0f, IslandMotion.style.contentMovement, 0f)
            assertTrue(motionSpring<Float>(0.5f, 400f).dampingRatio >= 1f)
        } finally {
            IslandMotion.style = oldStyle
            IslandMotion.speed = oldSpeed
            IslandMotion.systemScale = oldSystem
        }
    }
}
