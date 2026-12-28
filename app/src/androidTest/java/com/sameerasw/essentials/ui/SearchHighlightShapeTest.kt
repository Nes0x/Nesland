package com.sameerasw.essentials.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sameerasw.essentials.ui.modifiers.highlight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchHighlightShapeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun legacySearchAliasHighlightsWholeCardIncludingTopPaddingAndActualCorners() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme(colorScheme = lightColorScheme(primaryContainer = Color.Green)) {
                Column(Modifier.background(Color.Black)) {
                    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                    val row = Modifier.size(160.dp, 80.dp)
                    Box(
                        row.testTag("alias")
                            .highlight("setting", "old_picker", aliases = setOf("old_picker"))
                            .clip(shape).background(Color.White).padding(top = 12.dp),
                    )
                    Box(
                        row.testTag("other")
                            .highlight("other_setting", "old_picker")
                            .clip(shape).background(Color.White).padding(top = 12.dp),
                    )
                }
            }
        }

        compose.mainClock.advanceTimeBy(950)
        val marked = compose.onNodeWithTag("alias").captureToImage().toPixelMap()
        val plain = compose.onNodeWithTag("other").captureToImage().toPixelMap()
        val centerX = plain.width / 2
        val topY = plain.height / 20
        val centerY = plain.height / 2
        assertEquals(Color.White, plain[centerX, topY])
        assertNotEquals(plain[centerX, topY], marked[centerX, topY])
        assertNotEquals(plain[centerX, centerY], marked[centerX, centerY])
        assertEquals(Color.Black, marked[plain.width / 40, topY])
        assertEquals(plain[centerX, topY], plain[centerX, centerY])

        compose.mainClock.advanceTimeBy(5_000)
        val settled = compose.onNodeWithTag("alias").captureToImage().toPixelMap()
        assertEquals(plain[centerX, topY], settled[centerX, topY])
        assertEquals(plain[centerX, centerY], settled[centerX, centerY])
    }
}
