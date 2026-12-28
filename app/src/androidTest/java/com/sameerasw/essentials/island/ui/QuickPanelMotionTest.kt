package com.sameerasw.essentials.island.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuickPanelMotionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun panelContentsStayMountedUntilExitSettles() {
        val open = mutableStateOf(true)
        var exits = 0
        compose.setContent {
            QuickPanelMotion(open.value, IslandLayoutSpec(), compactWidthPx = 0, onExited = { exits++ }, scrim = {}) {
                Text("Notification")
            }
        }
        compose.onNodeWithText("Notification").assertExists()

        compose.mainClock.autoAdvance = false
        compose.runOnIdle { open.value = false }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Notification").assertExists()
        compose.runOnIdle { assertEquals(0, exits) }

        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Notification").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, exits) }
    }

    @Test fun changingPanelHeightDoesNotReplayEntranceFade() {
        val height = mutableStateOf(130.dp)
        compose.setContent {
            QuickPanelMotion(true, IslandLayoutSpec(), compactWidthPx = 0, onExited = {}, scrim = {}) {
                Box(Modifier.size(200.dp, height.value).padding(top = 40.dp), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.size(36.dp).testTag("visible_marker").background(Color.Red))
                }
            }
        }
        fun markerColor(): Color {
            val pixels = compose.onNodeWithTag("visible_marker").captureToImage().toPixelMap()
            return pixels[pixels.width / 2, pixels.height / 2]
        }
        assertEquals(Color.Red, markerColor())
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { height.value = 300.dp }
        compose.mainClock.advanceTimeBy(32)
        assertEquals(Color.Red, markerColor())
        compose.mainClock.autoAdvance = true
        assertEquals(Color.Red, markerColor())
    }
}
