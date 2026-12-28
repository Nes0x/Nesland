package pl.nes0x.nesland.integration.host

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.island.model.IslandExpandedScope
import com.sameerasw.essentials.island.ui.IslandLayoutSpec
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NativeCardCameraUiTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun fullExpandedTitleNeverStartsAbovePhysicalCutoutEvenWithGapDisabled() {
        val scope = object : IslandExpandedScope {
            override val spec = IslandLayoutSpec(cameraPresence = 0f, cameraContentHeight = 70.dp)
            override val accent = Color.White
            override fun collapse() = Unit
            override fun dismiss() = Unit
            override fun openApp() = Unit
            override fun setTextInput(active: Boolean) = Unit
            override fun keepAlive() = Unit
        }
        ui.setContent { EssentialsTheme {
            Box(Modifier.width(330.dp).testTag("native-card")) {
                CardSurfaceView(
                    configuration = mapOf("key" to "stream", "exp_title" to "Live stream", "exp_body" to "The stream just started."),
                    kind = "item", onGesture = { _, _, _, _ -> },
                    scope = scope, scrollable = true, reportLifecycleEvents = false,
                )
            }
        } }
        val panel = ui.onNodeWithTag("native-card").getUnclippedBoundsInRoot()
        val title = ui.onNodeWithText("Live stream", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("Header must begin below the reserved camera height", title.top - panel.top >= 77.dp)
    }
}
