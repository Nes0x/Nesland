package pl.nes0x.nesland.integration.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CompactMiniatureTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun scalesEntireCardWithStartAlignmentAtNarrowAndWideWidths() {
        val containers = arrayOfNulls<LayoutCoordinates>(2)
        val cards = arrayOfNulls<LayoutCoordinates>(2)
        compose.setContent {
            MaterialTheme {
                Column {
                    listOf(160.dp, 280.dp).forEachIndexed { index, width ->
                        Box(Modifier.width(width).onGloballyPositioned { containers[index] = it }) {
                            CompactMiniature {
                                Box(Modifier.fillMaxSize().onGloballyPositioned { cards[index] = it })
                            }
                        }
                    }
                }
            }
        }
        compose.runOnIdle {
            containers.indices.forEach { index ->
                val container = checkNotNull(containers[index])
                val card = checkNotNull(cards[index])
                val start = card.localToRoot(Offset.Zero)
                val end = card.localToRoot(Offset(card.size.width.toFloat(), card.size.height.toFloat()))
                val parent = container.localToRoot(Offset.Zero)
                val scale = minOf(1f, container.size.width.toFloat() / card.size.width, container.size.height.toFloat() / card.size.height)
                val expectedWidth = card.size.width * scale
                val expectedHeight = card.size.height * scale
                assertEquals(parent.x, start.x, 2f)
                assertEquals(parent.y + (container.size.height - expectedHeight) / 2f, start.y, 2f)
                assertEquals(expectedWidth, end.x - start.x, 2f)
                assertEquals(expectedHeight, end.y - start.y, 2f)
            }
        }
    }
}
