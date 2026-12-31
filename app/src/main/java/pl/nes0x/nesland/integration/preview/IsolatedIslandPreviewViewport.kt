package pl.nes0x.nesland.integration.preview

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.sameerasw.essentials.island.state.CameraGeometry
import com.sameerasw.essentials.island.state.IslandCollapseAnimator
import com.sameerasw.essentials.island.state.IslandUiState
import com.sameerasw.essentials.island.ui.IslandActions
import com.sameerasw.essentials.island.ui.IslandLayoutSpec
import com.sameerasw.essentials.island.ui.IslandMotion
import com.sameerasw.essentials.island.ui.IslandMotionProfile
import com.sameerasw.essentials.island.ui.IslandRoot

internal data class IslandPreviewViewportFrame(
    val state: IslandUiState,
    val spec: IslandLayoutSpec,
    val geometry: CameraGeometry,
    val height: Dp,
)

/** Full live-renderer preview for synthetic sessions, including preset and tutorial examples. */
@Composable
internal fun IsolatedIslandPreviewViewport(
    frame: IslandPreviewViewportFrame,
    actions: IslandActions,
    registerCollapseAnimator: (IslandCollapseAnimator?) -> Unit,
    modifier: Modifier = Modifier,
    motion: IslandMotionProfile = IslandMotion,
) {
    require(actions.isolatedPreview)
    val height by animateDpAsState(frame.height, motion.sizeFloat(), label = "preview height")
    Box(modifier.fillMaxWidth().height(height)) {
        IslandRoot(
            state = frame.state,
            targetSpec = frame.spec,
            actions = actions,
            onTargetBoundsChanged = {},
            registerCollapseAnimator = registerCollapseAnimator,
            cameraGeometry = frame.geometry.copy(centerX = frame.geometry.screenWidth / 2f),
            motion = motion,
        )
    }
}
