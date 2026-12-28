package com.sameerasw.essentials.ui.features.permissions

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sameerasw.essentials.ui.core.cards.PermissionCard
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.R

@RunWith(AndroidJUnit4::class)
class PermissionDetailsMotionTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun reversingExpansionKeepsIntermediateHeightAndReturnsToOriginalLayout() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            EssentialsTheme(darkTheme = false) {
                Column {
                    PermissionCard(
                        iconRes = R.drawable.rounded_shield_24,
                        title = "Permission",
                        dependentFeatures = List(5) { "Feature ${it + 1}" },
                        isGranted = false,
                        onActionClick = {},
                    )
                    Spacer(Modifier.height(1.dp).testTag("after_permission"))
                }
            }
        }
        val toggle = compose.onNodeWithText(context.getString(R.string.permission_what_for))
        val following = compose.onNodeWithTag("after_permission")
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
    }
}
