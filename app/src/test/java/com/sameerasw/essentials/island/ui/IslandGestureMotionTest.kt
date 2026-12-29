package com.sameerasw.essentials.island.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.domain.model.NotificationActionItem
import com.sameerasw.essentials.island.model.IslandShade
import com.sameerasw.essentials.island.model.IslandShadeHost
import com.sameerasw.essentials.island.model.ShadeEntry
import com.sameerasw.essentials.island.model.ShadeGroup
import com.sameerasw.essentials.island.model.ShadeSection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IslandGestureMotionTest {
    @get:Rule val compose = createComposeRule()

    private val host = IslandShade.host
    private var exits = 0
    private var slop = 0f
    private lateinit var opacity: () -> Float

    @After fun resetPanel() {
        IslandShade.close()
        IslandShade.backGesture = null
        IslandShade.host = host
    }

    private fun installHost(dismissed: MutableList<String> = mutableListOf()) {
        IslandShade.host = object : IslandShadeHost {
            override fun onShadeOpened() = Unit
            override fun onShadeClosed() = Unit
            override fun open(key: String) = Unit
            override fun dismiss(key: String) { dismissed.add(key) }
            override fun dismissGroup(keys: List<String>) = Unit
            override fun snooze(key: String) = Unit
            override fun undo() = Unit
            override fun reply(key: String, action: NotificationActionItem, text: String) = Unit
            override fun runAction(key: String, action: NotificationActionItem) = Unit
            override fun clearAll() = Unit
        }
    }

    private fun showPanel() {
        installHost()
        IslandShade.open(0f, quick = true)
        compose.setContent {
            QuickPanelMotion(
                IslandShade.isOpen, IslandLayoutSpec(), compactWidthPx = 0,
                onExited = { exits++ }, scrim = { SideEffect { opacity = it } },
            ) {
                slop = LocalViewConfiguration.current.touchSlop
                val area = remember { QuickPanelTouchArea() }
                Box(
                    Modifier.size(260.dp, 220.dp)
                        .quickPanelCollapseSwipe(rememberLazyListState(), area, true, IslandShade::close)
                        .testTag("panel"),
                )
            }
        }
        compose.runOnIdle { assertEquals(1f, opacity(), 0.001f) }
    }

    @Test fun panelTracksFingerBeforeUpAndCanReverseOrCancel() {
        showPanel()
        val panel = compose.onNodeWithTag("panel")
        panel.performTouchInput {
            down(center)
            moveBy(Offset(0f, -slop - 24.dp.toPx()))
        }
        val pulled = compose.runOnIdle { opacity() }
        assertTrue(pulled in 0.05f..0.9f)
        // Stay above touch slop but below the close threshold, even on high-slop devices.
        panel.performTouchInput { moveBy(Offset(0f, 24.dp.toPx() - slop * 0.5f)) }
        compose.runOnIdle { assertTrue(opacity() > pulled && opacity() < 1f) }
        panel.performTouchInput { up() }
        compose.runOnIdle {
            assertTrue(IslandShade.isOpen)
            assertEquals(1f, opacity(), 0.001f)
        }
        panel.performTouchInput {
            down(center)
            moveBy(Offset(0f, -48.dp.toPx()))
            cancel()
        }
        compose.runOnIdle {
            assertEquals(1f, opacity(), 0.001f)
            assertEquals(0, exits)
        }
    }

    @Test fun committedPullContinuesFromLastPreviewAndExitsOnce() {
        showPanel()
        val panel = compose.onNodeWithTag("panel")
        panel.performTouchInput {
            down(center)
            moveBy(Offset(0f, -40.dp.toPx()))
        }
        val pulled = compose.runOnIdle { opacity() }
        compose.mainClock.autoAdvance = false
        panel.performTouchInput { up() }
        compose.mainClock.advanceTimeBy(48)
        compose.runOnIdle {
            assertFalse(IslandShade.isOpen)
            assertTrue(opacity() <= pulled + 0.001f)
            assertEquals(0, exits)
        }
        compose.mainClock.autoAdvance = true
        compose.runOnIdle { assertEquals(1, exits) }
    }

    @Test fun backCanCancelAndCommitWithoutRestoringFullOpacityOnCommit() {
        showPanel()
        compose.runOnIdle { IslandShade.backGesture = 0.7f }
        compose.runOnIdle { assertTrue(opacity() in 0.6f..0.9f) }
        compose.runOnIdle { IslandShade.backGesture = null }
        compose.runOnIdle { assertEquals(1f, opacity(), 0.001f) }
        compose.runOnIdle { IslandShade.backGesture = 0.7f }
        val pulled = compose.runOnIdle { opacity() }
        compose.mainClock.autoAdvance = false
        compose.runOnIdle {
            IslandShade.close()
            IslandShade.backGesture = null
        }
        compose.mainClock.advanceTimeBy(48)
        compose.runOnIdle { assertTrue(opacity() <= pulled) }
        compose.mainClock.autoAdvance = true
        compose.runOnIdle { assertEquals(1, exits) }
    }

    @Test fun grabbingAnAnimatingIslandAbortsOnlyThePreviousCommit() {
        val drag = IslandDrag()
        var commits = 0
        lateinit var scope: CoroutineScope
        compose.setContent { scope = rememberCoroutineScope() }
        compose.mainClock.autoAdvance = false
        compose.runOnIdle {
            drag.snapTo(0.35f)
            scope.launch {
                drag.settleCollapse(true, 4f)
                commits++
            }
        }
        compose.mainClock.advanceTimeBy(64)
        compose.runOnIdle {
            assertTrue(drag.value > 0.35f && drag.value < 1f)
            drag.snapTo(0.2f)
        }
        compose.mainClock.advanceTimeBy(900)
        compose.runOnIdle {
            assertEquals(0.2f, drag.value, 0f)
            assertEquals(0, commits)
            scope.launch {
                drag.settleCollapse(false, -2f)
                commits++
            }
        }
        compose.mainClock.autoAdvance = true
        compose.runOnIdle {
            assertEquals(0f, drag.value, 0f)
            assertEquals(1, commits)
        }
    }

    @Test fun returningShadeRowCannotClearANewerSwipe() {
        val context = RuntimeEnvironment.getApplication()
        lateinit var swipe: ShadeSwipe
        compose.setContent {
            val scope = rememberCoroutineScope()
            swipe = remember { ShadeSwipe(scope) }
        }
        compose.mainClock.autoAdvance = false
        compose.runOnIdle {
            swipe.start("one", true, 100f, 100f)
            swipe.drag(context, 50f)
            swipe.release()
        }
        compose.mainClock.advanceTimeBy(64)
        compose.runOnIdle {
            val shift = swipe.offset()
            assertTrue(shift > 0f)
            swipe.start("one", true, 100f, 100f)
            assertEquals(shift, swipe.offset(), 0f)
            assertEquals(0f, swipe.raw, 0f)
            swipe.start("two", true, 100f, 100f)
            swipe.drag(context, -30f)
        }
        compose.mainClock.advanceTimeBy(900)
        compose.runOnIdle {
            assertEquals("two", swipe.activeKey)
            assertEquals(-30f, swipe.raw, 0f)
        }
    }

    @Test fun consecutiveSwipesFinishIndependentlyAndRestoreUnremovedRows() {
        val dismissed = mutableListOf<String>()
        installHost(dismissed)

        compose.setContent {
            val scope = rememberCoroutineScope()
            val swipe = remember { ShadeSwipe(scope) }
            CompositionLocalProvider(LocalShadeSwipe provides swipe) {
                Column {
                    listOf("one", "two", "protected").forEach { key ->
                        val entry = ShadeEntry(key, "Mail", key, "Detail", "Detail", 0L, null, null,
                            emptyList(), key != "protected", false, false, null, null, {}, {})
                        val group = ShadeGroup(key, listOf(entry), false, ShadeSection.Normal)
                        Box(Modifier.testTag(key)) {
                            ShadeGroupCards(group, true, true, false, false) {}
                        }
                    }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("one").performTouchInput { swipeLeft() }
        compose.mainClock.advanceTimeBy(80)
        compose.onNodeWithTag("two").performTouchInput { swipeRight() }
        compose.mainClock.advanceTimeBy(80)
        compose.onNodeWithTag("protected").performTouchInput { swipeLeft() }
        compose.mainClock.advanceTimeBy(2000)
        compose.runOnIdle { assertEquals(listOf("one", "two"), dismissed) }
        compose.onNodeWithTag("protected").assertIsDisplayed()
        compose.onNodeWithTag("one").assertIsDisplayed()
    }
}
