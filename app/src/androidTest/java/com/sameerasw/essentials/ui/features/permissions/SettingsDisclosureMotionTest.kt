package com.sameerasw.essentials.ui.features.permissions

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.ui.design.NeslandDisclosure
import pl.nes0x.nesland.ui.design.NeslandSectionGroup

@RunWith(AndroidJUnit4::class)
class SettingsDisclosureMotionTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun sectionGapIsIncludedInCollapseAndReversal() {
        compose.setContent {
            EssentialsTheme(darkTheme = false) {
                var expanded by remember { mutableStateOf(false) }
                Column {
                    NeslandSectionGroup(spacing = 0.dp) {
                        Button(onClick = { expanded = !expanded }) { Text("Toggle section") }
                        NeslandDisclosure(expanded, topGap = 8.dp) {
                            Spacer(Modifier.fillMaxWidth().height(100.dp))
                        }
                    }
                    Spacer(Modifier.height(1.dp).testTag("after_section"))
                }
            }
        }
        val toggle = compose.onNodeWithText("Toggle section")
        val following = compose.onNodeWithTag("after_section")
        fun top() = following.getUnclippedBoundsInRoot().top.value
        val initial = top()
        compose.mainClock.autoAdvance = false
        toggle.performClick()
        compose.mainClock.advanceTimeBy(120)
        compose.waitForIdle()
        assertTrue(top() > initial)
        toggle.performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        assertTrue(top() > initial)
        compose.mainClock.advanceTimeBy(2000)
        compose.waitForIdle()
        assertEquals(initial, top(), 0.5f)

        toggle.performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.waitForIdle()
        assertEquals(initial + 108f, top(), 1f)
        toggle.performClick()
        var sawPartialGap = false
        repeat(60) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            val remaining = top() - initial
            if (remaining > 0.5f && remaining < 8f) sawPartialGap = true
        }
        assertTrue("The spacer must shrink with the disclosure, not disappear at disposal", sawPartialGap)
        compose.mainClock.advanceTimeBy(2000)
        compose.waitForIdle()
        assertEquals(initial, top(), 0.5f)
    }
}
