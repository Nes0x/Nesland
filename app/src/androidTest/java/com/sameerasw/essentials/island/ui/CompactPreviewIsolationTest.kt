package com.sameerasw.essentials.island.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import com.sameerasw.essentials.island.model.*
import com.sameerasw.essentials.island.state.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CompactPreviewIsolationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun previewReportsLocalMeasurementWithoutOverwritingLiveGeometry() {
        val key = "isolated-tutorial-measurement"
        val preview = IslandController(DelayScheduler { _, _ -> Cancellable {} }, publishGlobalItems = false)
        preview.setItems("tutorial", listOf(IslandItem(key, IslandPriority.DEFAULT, CompactPlacement.Dynamic,
            compact = listOf(CompactCell(key) { Text("Sample") }))))
        val originalWidth = CompactCellWidths.get(key)
        val originalNear = CompactCellWidths.nearSide
        val originalBubble = CompactCellWidths.bubbleExtent
        val originalSplit = CompactCellWidths.splitBubbleExtent
        var measured = -1
        try {
            compose.runOnIdle {
                CompactCellWidths.nearSide = 321
                CompactCellWidths.bubbleExtent = 123
                CompactCellWidths.splitBubbleExtent = 234
            }
            compose.setContent {
                MaterialTheme {
                    CompactTemplate(preview.state.value, IslandLayoutSpec(), {}, {}, preview = true,
                        onNearSide = { measured = it })
                }
            }
            compose.runOnIdle {
                assertTrue(measured >= 0)
                assertEquals(321, CompactCellWidths.nearSide)
                assertEquals(123, CompactCellWidths.bubbleExtent)
                assertEquals(234, CompactCellWidths.splitBubbleExtent)
                assertEquals(originalWidth, CompactCellWidths.get(key))
            }
        } finally {
            compose.runOnIdle {
                CompactCellWidths.nearSide = originalNear
                CompactCellWidths.bubbleExtent = originalBubble
                CompactCellWidths.splitBubbleExtent = originalSplit
            }
        }
    }
}
