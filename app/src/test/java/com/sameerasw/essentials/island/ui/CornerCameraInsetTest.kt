package com.sameerasw.essentials.island.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.island.model.IslandExpandedScope
import com.sameerasw.essentials.island.state.CameraAnchor
import com.sameerasw.essentials.island.ui.components.cornerCameraInset
import org.junit.Assert.assertEquals
import org.junit.Test

class CornerCameraInsetTest {
    private fun scope(anchor: CameraAnchor, presence: Float = 1f) = object : IslandExpandedScope {
        override val spec = IslandLayoutSpec(cameraDiameter = 28.dp, cameraGap = 6.dp, cameraAnchor = anchor, cameraPresence = presence)
        override val accent = Color.White
        override fun collapse() = Unit
        override fun dismiss() = Unit
        override fun openApp() = Unit
        override fun setTextInput(active: Boolean) = Unit
        override fun keepAlive() = Unit
    }

    @Test fun existingSidePaddingCountsTowardEdgeCameraSlot() {
        assertEquals(16.dp, scope(CameraAnchor.Start).cornerCameraInset(24.dp))
        assertEquals(16.dp, scope(CameraAnchor.End).cornerCameraInset(24.dp))
        assertEquals(0.dp, scope(CameraAnchor.End).cornerCameraInset(48.dp))
    }

    @Test fun centeredCameraKeepsWholeSlotAndDisabledSlotAddsNothing() {
        assertEquals(40.dp, scope(CameraAnchor.Center).cornerCameraInset(24.dp))
        assertEquals(0.dp, scope(CameraAnchor.Start, 0f).cornerCameraInset(24.dp))
    }
}
