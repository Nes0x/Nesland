package com.sameerasw.essentials.island

import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.island.state.CameraAnchor
import com.sameerasw.essentials.island.ui.IslandLayoutSpec
import com.sameerasw.essentials.island.ui.usesCenteredLineSplit
import org.junit.Assert.*
import org.junit.Test

class LinePreviewGeometryTest {
    @Test
    fun cameraFreeMiniatureDoesNotReserveAnEmptySecondHalfOfTheLine() {
        val miniature = IslandLayoutSpec(
            cameraPresence = 0f,
            cameraAnchor = CameraAnchor.Center,
            lineWidth = 136.dp,
            peekWidth = 136.dp,
        )
        assertEquals(0.dp, miniature.cameraSlotWidth)
        assertFalse(usesCenteredLineSplit(miniature, preview = true))
        assertFalse(usesCenteredLineSplit(miniature.copy(lineWidth = 280.dp, peekWidth = 280.dp), preview = true))
    }

    @Test
    fun realCenteredCameraAndLiveBondTransitionsKeepTheirCameraAlignedLayout() {
        val centered = IslandLayoutSpec(cameraAnchor = CameraAnchor.Center)
        assertTrue(usesCenteredLineSplit(centered, preview = true))
        assertTrue(usesCenteredLineSplit(centered, preview = false))
        assertTrue(usesCenteredLineSplit(centered.copy(cameraPresence = 0f), preview = false))
        assertFalse(usesCenteredLineSplit(centered.copy(cameraAnchor = CameraAnchor.Start), preview = true))
        assertFalse(usesCenteredLineSplit(centered.copy(cameraAnchor = CameraAnchor.End), preview = false))
    }
}
