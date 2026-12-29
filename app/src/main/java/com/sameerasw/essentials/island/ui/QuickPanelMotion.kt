package com.sameerasw.essentials.island.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.island.model.IslandStage
import com.sameerasw.essentials.island.model.IslandAnimationStyle
import com.sameerasw.essentials.island.model.IslandAnimationPhase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal val LocalQuickPanelPull = staticCompositionLocalOf<IslandDrag?> { null }

/** Use the Island's measured surface and collapse scrub without a second controller or camera window. */
@Composable
internal fun QuickPanelMotion(
    open: Boolean,
    spec: IslandLayoutSpec,
    compactWidthPx: Int,
    onExited: () -> Unit,
    scrim: @Composable (() -> Float) -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val compactHeightPx = with(density) { spec.compactHeight.roundToPx() }
    val compactWidth = with(density) { compactWidthPx.coerceAtLeast(compactHeightPx).toDp() }
    val compact = IntSize(compactWidthPx.coerceAtLeast(compactHeightPx), compactHeightPx)
    val minimum = IntSize(compactHeightPx, compactHeightPx)
    val corner = with(density) { spec.expandedCorner.toPx() }
    val surface = remember(compactHeightPx, corner) { seamedSurfaceShape(compactHeightPx.toFloat(), corner, 0f, 0f) }

    var expanded by remember { mutableStateOf(false) }
    var compactMeasured by remember { mutableStateOf(IntSize.Zero) }
    var liveSize by remember { mutableStateOf(IntSize.Zero) }
    var targetSize by remember { mutableStateOf(IntSize.Zero) }
    var entranceComplete by remember { mutableStateOf(false) }
    var exitSize by remember { mutableStateOf<IntSize?>(null) }
    val contentAlpha = remember { Animatable(0f) }
    val contentMotion = remember { Animatable(-1f) }
    val collapse = remember { IslandDrag() }
    val expandStyle = IslandMotion.styleFor(IslandAnimationPhase.Expand)
    val collapseStyle = IslandMotion.styleFor(IslandAnimationPhase.Collapse)
    val scrimAlpha = remember { Animatable(0f) }
    val exit by rememberUpdatedState(onExited)
    PanelBackGesture(open, collapse)
    LaunchedEffect(open) {
        if (open) {
            snapshotFlow { liveSize }.first { it != IntSize.Zero }
            compactMeasured = liveSize
            entranceComplete = expanded
            exitSize = null
            expanded = true
            launch { collapse.animateTo(0f, IslandMotion.phaseTween(expandStyle, 480)) }
            launch {
                // The reveal gate belongs only to the initial entrance. A later list resize
                // must not replay the entrance fade or make already visible rows disappear.
                snapshotFlow { targetSize != compactMeasured && islandSurfaceGrowth(compactMeasured, targetSize, liveSize) >= 0.8f }.first { it }
                entranceComplete = true
            }
            launch { scrimAlpha.animateTo(1f, IslandMotion.phaseTween(expandStyle, 220, 40)) }
            animateIslandContentEntrance(contentAlpha, contentMotion, growing = true, handOver = true, style = expandStyle)
        } else {
            if (expanded) {
                exitSize = liveSize.takeIf { it != IntSize.Zero }
                animateIslandCollapse(collapse)
            }
            expanded = false
            exit()
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        scrim { scrimAlpha.value * (1f - collapse.value.coerceIn(0f, 1f)) }
        Box(
            Modifier.padding(horizontal = 8.dp)
                .graphicsLayer { shape = surface; clip = true }
                .background(Color.Black)
                .layout { measurable, constraints ->
                    val child = measurable.measure(constraints)
                    val dimensions = islandCollapsedSurfaceSize(
                        exitSize ?: IntSize(child.width, child.height), compact, collapse.value.coerceIn(0f, 1f), minimum, style = collapse.surfaceCollapseStyle,
                    )
                    val width = dimensions.width.coerceIn(constraints.minWidth, constraints.maxWidth)
                    val height = dimensions.height.coerceIn(constraints.minHeight, constraints.maxHeight)
                    layout(width, height) { child.place((width - child.width) / 2, 0) }
                }
                .onSizeChanged { liveSize = it }
                .animateIslandSurfaceSize(
                    stage = if (expanded) IslandStage.Expanded else IslandStage.Compact,
                    alignment = Alignment.TopCenter,
                    opening = expanded && !entranceComplete && expandStyle != IslandAnimationStyle.Smooth,
                    transitionStyle = expandStyle,
                )
                .onSizeChanged { targetSize = it },
        ) {
            if (expanded) {
                Box(
                    Modifier.graphicsLayer {
                        val t = collapse.value.coerceIn(0f, 1f)
                        val growth = islandSurfaceGrowth(compactMeasured, targetSize, liveSize)
                        val entranceAlpha = if (expandStyle == IslandAnimationStyle.Smooth) {
                            val reveal = if (entranceComplete) 1f else islandExpandedContentGrowGate(growth)
                            contentAlpha.value * reveal
                        } else islandOpeningContentAlpha(contentAlpha.value, if (entranceComplete) 1f else growth, expandStyle)
                        alpha = entranceAlpha * islandExpandedContentCollapseAlpha(t, collapseStyle)
                        val motionStyle = if (t > 0f) collapseStyle else expandStyle
                        val motion = islandVisibleContentMotion(contentMotion.value, if (entranceComplete) 1f else growth, motionStyle) - t
                        val entryScale = islandContentScaleForMotion(IslandStage.Expanded, spec.bondFlatExpanded, motion,
                            shrinkOnly = true, elastic = t == 0f && open, style = motionStyle)
                        val scale = if (t > 0f && !spec.bondFlatExpanded) {
                            val full = exitSize ?: liveSize
                            val visible = islandCollapsedSurfaceSize(full, compact, t, minimum, style = collapse.surfaceCollapseStyle)
                            minOf(entryScale, islandContentFit(full, visible))
                        } else entryScale
                        scaleX = scale
                        scaleY = scale
                        translationY = islandContentTranslation(ISLAND_CONTENT_SHIFT_DP.dp.toPx(), motion, motionStyle)
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    }.islandRevealMask(style = { if (collapse.value > 0f) collapseStyle else expandStyle }) {
                        islandVisibleContentMotion(contentMotion.value,
                            if (entranceComplete) 1f else islandSurfaceGrowth(compactMeasured, targetSize, liveSize),
                            if (collapse.value > 0f) collapseStyle else expandStyle) -
                            collapse.value.coerceIn(0f, 1f)
                    },
                ) {
                    CompositionLocalProvider(LocalQuickPanelPull provides if (open) collapse else null) { content() }
                }
            } else {
                Spacer(Modifier.size(compactWidth, spec.compactHeight))
            }
        }
    }
}
