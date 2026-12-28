package pl.nes0x.nesland.integration.host

import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.island.state.CameraGeometry
import com.sameerasw.essentials.island.ui.IslandLayoutSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class NativeCardCameraClearanceTest {
    @Test
    fun fullWidthNativeContentStartsBelowCamera() {
        assertEquals(48.dp, nativeCardCameraInset(IslandLayoutSpec()))
    }

    @Test
    fun actualCutoutStillReservedWhenOptionalCameraGapIsDisabled() {
        val spec = IslandLayoutSpec(cameraPresence = 0f, cameraContentHeight = 70.dp)
        assertEquals(78.dp, nativeCardCameraInset(spec))
    }

    @Test
    fun configuredOffsetAndExpandedInsetsAreRespected() {
        val spec = IslandLayoutSpec(expandedTopPadding = 4.dp, expandedOutset = 10.dp, expandedOffsetY = 20.dp)
        assertEquals(42.dp, nativeCardCameraInset(spec))
        assertEquals(0.dp, nativeCardCameraInset(spec.copy(expandedOffsetY = 100.dp)))
    }

    @Test
    fun detachedAndNoCameraSurfacesKeepNormalPadding() {
        assertEquals(0.dp, nativeCardCameraInset(null))
        assertEquals(0.dp, nativeCardCameraInset(IslandLayoutSpec(cameraPresence = 0f)))
        assertEquals(0.dp, nativeCardCameraInset(IslandLayoutSpec(cameraContentHeight = 0.dp)))
    }

    @Test
    fun physicalCameraBoundsCanExceedTheConfiguredRadius() {
        val geometry = CameraGeometry(
            centerX = 500f, centerY = 40f, radius = 8f, gap = 4f,
            screenWidth = 1000, screenHeight = 2000, verticalGap = 6f,
            slotEnabled = false, physicalCutoutBottom = 65f,
        )
        assertEquals(39f, geometry.cameraContentHeight, 0.001f)
        assertEquals(0f, geometry.copy(hasCamera = false).cameraContentHeight, 0.001f)
    }
}
