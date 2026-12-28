package com.sameerasw.essentials.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.mutableStateOf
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
import com.sameerasw.essentials.ui.modifiers.whatsNewGlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WhatsNewGlowShapeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun markFollowsActualShapeAndDoesNotStack() {
        val rounded = mutableStateOf(false)
        compose.setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color.Green)) {
                Column(Modifier.background(Color.Black)) {
                    val shape = if (rounded.value) RoundedCornerShape(28.dp) else RoundedCornerShape(4.dp)
                    val row = Modifier.size(120.dp, 80.dp)
                    Box(row.testTag("plain").clip(shape).background(Color.White))
                    Box(row.testTag("new").whatsNewGlow(true).clip(shape).background(Color.White))
                    Box(row.testTag("duplicate").whatsNewGlow(true).whatsNewGlow(true).clip(shape).background(Color.White))
                }
            }
        }

        fun assertPixels(expectRounded: Boolean) {
            val plain = compose.onNodeWithTag("plain").captureToImage().toPixelMap()
            val marked = compose.onNodeWithTag("new").captureToImage().toPixelMap()
            val duplicate = compose.onNodeWithTag("duplicate").captureToImage().toPixelMap()
            val x = plain.width / 20
            val top = plain.height / 20
            val middle = plain.height / 2
            val expectedCorner = if (expectRounded) Color.Black else Color.White
            assertEquals(expectedCorner, plain[x, top])
            if (expectRounded) {
                assertEquals(plain[x, top], marked[x, top])
            } else {
                assertNotEquals(plain[x, top], marked[x, top])
            }
            assertNotEquals(plain[x, middle], marked[x, middle])
            assertEquals(marked[x, top], duplicate[x, top])
            assertEquals(marked[x, middle], duplicate[x, middle])
            assertEquals(plain[plain.width - 1, middle], marked[marked.width - 1, middle])
        }

        assertPixels(expectRounded = false)
        compose.runOnIdle { rounded.value = true }
        assertPixels(expectRounded = true)
    }

    @Test fun separateNestedMarksKeepTheirOwnScope() {
        compose.setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color.Green)) {
                Column(Modifier.whatsNewGlow(true).background(Color.White)) {
                    val row = Modifier.size(120.dp, 80.dp).background(Color.White)
                    Box(row.testTag("parentOnly"))
                    Box(Modifier.size(120.dp, 80.dp).testTag("alsoChild").whatsNewGlow(true).background(Color.White))
                }
            }
        }
        val parent = compose.onNodeWithTag("parentOnly").captureToImage().toPixelMap()
        val child = compose.onNodeWithTag("alsoChild").captureToImage().toPixelMap()
        val x = parent.width / 20
        val y = parent.height / 2
        assertNotEquals(parent[x, y], child[x, y])
        assertEquals(parent[parent.width - 1, y], child[child.width - 1, y])
    }
}
