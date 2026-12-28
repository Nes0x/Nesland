package com.sameerasw.essentials.island.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import pl.nes0x.nesland.R
import com.sameerasw.essentials.domain.model.ActiveNotificationAlert
import com.sameerasw.essentials.island.model.IslandExpandedScope
import com.sameerasw.essentials.island.model.ShadeEntry
import com.sameerasw.essentials.island.plugins.notifications.NotificationPanel
import com.sameerasw.essentials.island.plugins.notifications.NotificationSlot
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuickNotificationPanelTest {
    @get:Rule val compose = createComposeRule()

    private val scope = object : IslandExpandedScope {
        override val spec = IslandLayoutSpec()
        override val accent = Color.White
        override fun collapse() = error("Unexpected collapse")
        override fun dismiss() = error("Unexpected dismissal")
        override fun openApp() = error("Unexpected launch")
        override fun setTextInput(active: Boolean) = Unit
        override fun keepAlive() = Unit
    }

    @Test fun collapsedGroupShowsConfiguredPreviewsAndExpandedGroupKeepsItsChildren() {
        val first = ActiveNotificationAlert("a", "mail", "One", "Short", null, null, appName = "Mail")
        val rows = listOf(first, first.copy(key = "b", title = "Two", text = "Second detail"), first.copy(key = "c", title = "Three"))
        val previewCount = mutableStateOf(2)
        val launches = mutableListOf<String>()
        val cleared = mutableListOf<List<ActiveNotificationAlert>>()
        compose.setContent {
            NotificationPanel(scope, listOf(NotificationSlot(rows)), { cleared.add(it) }, { row ->
                ShadeEntry(row.key, "Mail", row.title, row.text, row.text, row.timestamp, null, null,
                    emptyList(), true, false, false, null, null, {}, {})
            }, { launches.add(it.key) }, groupPreviewCount = previewCount.value) {}
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val group = compose.onNodeWithText(context.getString(R.string.island_rule_group_count, "Mail", 3))
        compose.onNodeWithText("One: Short").assertIsDisplayed()
        compose.onNodeWithText("Two: Second detail").assertIsDisplayed()
        compose.onNodeWithText("Three: Short").assertDoesNotExist()
        compose.runOnIdle { previewCount.value = 0 }
        compose.onNodeWithText("One: Short").assertDoesNotExist()
        compose.runOnIdle { previewCount.value = 1 }
        compose.onNodeWithText("One: Short").assertIsDisplayed()
        compose.onNodeWithText("Two: Second detail").assertDoesNotExist()
        compose.onNodeWithText("One").assertDoesNotExist()
        group.performTouchInput { click() }
        compose.onNodeWithText("One").assertIsDisplayed()
        compose.onNodeWithText("Two").assertIsDisplayed()
        compose.onNodeWithText("One: Short").assertDoesNotExist()
        compose.runOnIdle { assertEquals(emptyList<String>(), launches) }
        compose.onNodeWithText("Two").performTouchInput { click() }
        compose.runOnIdle { assertEquals(emptyList<String>(), launches) }
        compose.onNodeWithText("Second detail").performTouchInput { click() }
        compose.runOnIdle { assertEquals(listOf("b"), launches) }
        group.performTouchInput { click() }
        compose.onNodeWithText("Two").assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.label_clear_all)).performTouchInput { click() }
        compose.runOnIdle { assertEquals(listOf(rows), cleared) }
    }

    @Test fun expandedGroupHeaderSwipesOnlyItsClearableMembers() {
        val first = ActiveNotificationAlert("a", "mail", "One", "First body", null, null, appName = "Mail")
        val second = first.copy(key = "b", title = "Two", text = "Second body")
        val protected = first.copy(key = "p", title = "Protected", clearable = false)
        val other = first.copy(key = "other", packageName = "other", appName = "Other", title = "Other app")
        val rows = mutableStateOf(listOf(first, second, protected, other))
        val cleared = mutableListOf<List<String>>()
        compose.setContent {
            val groups = rows.value.groupBy { it.packageName }.values.map(::NotificationSlot)
            NotificationPanel(scope, groups, { requested ->
                val keys = requested.map { it.key }
                cleared.add(keys)
                rows.value = rows.value.filterNot { it.key in keys }
            }, { row ->
                ShadeEntry(row.key, row.appName.orEmpty(), row.title, row.text, row.text, row.timestamp, null, null,
                    emptyList(), row.clearable, false, false, null, null, {}, {})
            }, { error("Unexpected open") }) {}
        }
        val header = compose.onNodeWithTag("notification_panel_group_group:mail")
        header.performTouchInput { click() }
        compose.onNodeWithText("One").assertIsDisplayed()
        compose.onNodeWithText("Two").assertIsDisplayed()
        header.performTouchInput { swipeLeft() }
        compose.onNodeWithText("One").assertDoesNotExist()
        compose.onNodeWithText("Two").assertDoesNotExist()
        compose.onNodeWithText("Protected").assertIsDisplayed()
        compose.onNodeWithText("Other app").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(listOf("a", "b")), cleared) }
    }

    @Test fun collapsedGroupHeaderSwipesAllMembersInOneRequestWithoutAndroidCallback() {
        val first = ActiveNotificationAlert("a", "mail", "One", "First body", null, null, appName = "Mail")
        val second = first.copy(key = "b", title = "Two", text = "Second body")
        val cleared = mutableListOf<List<String>>()
        compose.setContent {
            NotificationPanel(scope, listOf(NotificationSlot(listOf(first, second))), { requested ->
                // Simulate Android rejecting the batch; no removal callback.
                cleared.add(requested.map { it.key })
            }, { row ->
                ShadeEntry(row.key, row.appName.orEmpty(), row.title, row.text, row.text, row.timestamp, null, null,
                    emptyList(), true, false, false, null, null, {}, {})
            }, { error("Unexpected open") }) {}
        }
        val header = compose.onNodeWithTag("notification_panel_group_group:mail")
        header.performTouchInput { swipeRight() }
        compose.runOnIdle { assertEquals(listOf(listOf("a", "b")), cleared) }
        // The rejected group becomes interactive again, instead of disappearing.
        compose.waitUntil(5_000) {
            runCatching {
                header.fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions)?.isNotEmpty() == true
            }.getOrDefault(false)
        }
        compose.onNodeWithText("One: First body").assertIsDisplayed()
        compose.onNodeWithText("Two: Second body").assertIsDisplayed()
        header.performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(listOf(listOf("a", "b"), listOf("a", "b")), cleared) }
    }

    @Test fun expandedDetailsAndHeaderOpenTheSameLatestNotificationWhileArrowStillCollapses() {
        val alert = ActiveNotificationAlert("a", "mail", "Inbox", "Short", null, null, expandedText = "Full message")
        val rows = mutableStateOf(listOf(alert))
        val launches = mutableListOf<ActiveNotificationAlert>()
        val cleared = mutableListOf<List<ActiveNotificationAlert>>()
        compose.setContent {
            NotificationPanel(scope, rows.value.map { NotificationSlot(listOf(it)) }, { cleared.add(it) }, { row ->
                ShadeEntry(row.key, "Mail", row.title, row.text, row.expandedText ?: row.text, row.timestamp, null, null,
                    emptyList(), true, false, false, null, null, {}, {})
            }, { launches.add(it) }) {}
        }
        compose.onNodeWithText("Inbox").performTouchInput { click() }
        compose.onNodeWithText("Full message").assertIsDisplayed()
        compose.runOnIdle { rows.value = listOf(alert.copy(expandedText = "Updated message")) }
        compose.onNodeWithText("Updated message").assertIsDisplayed()
        compose.runOnIdle { assertEquals(emptyList<ActiveNotificationAlert>(), launches) }
        compose.onNodeWithText("Updated message").performTouchInput { click() }
        compose.onNodeWithText("Inbox").performTouchInput { click() }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.onAllNodesWithContentDescription(context.getString(R.string.action_collapse))[1].performTouchInput { click() }
        compose.onNodeWithText("Short").assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.panel_open_notification)).performTouchInput { click() }
        compose.onNodeWithText(context.getString(R.string.label_clear_all)).performTouchInput { click() }
        compose.runOnIdle {
            assertEquals(List(3) { rows.value.single() }, launches)
            assertEquals(listOf(rows.value), cleared)
        }
    }
    @Test fun dismissDispatchesImmediatelyAndRemovedPreviewIsNotRetainedByPlacementAnimation() {
        val first = ActiveNotificationAlert("a", "mail", "Private first", "Private body", null, null)
        val second = first.copy(key = "b", title = "Remaining", text = "Remaining body")
        val rows = mutableStateOf(listOf(first, second))
        val cleared = mutableListOf<String>()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            NotificationPanel(scope, rows.value.map { NotificationSlot(listOf(it)) }, { requested ->
                cleared.addAll(requested.map { it.key })
                rows.value = rows.value.filter { it.key !in cleared }
            }, { row ->
                ShadeEntry(row.key, "Mail", row.title, row.text, row.text, row.timestamp, null, null,
                    emptyList(), true, false, false, null, null, {}, {})
            }, {}) {}
        }
        compose.mainClock.autoAdvance = false
        try {
            compose.onNodeWithContentDescription(context.getString(R.string.island_notif_hub_panel_clear, first.title))
                .performTouchInput { click() }
            compose.runOnIdle { assertEquals(listOf("a"), cleared) }
            compose.mainClock.advanceTimeByFrame()
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithText(first.title).assertDoesNotExist()
            compose.onNodeWithText(first.text).assertDoesNotExist()
            compose.mainClock.autoAdvance = true
            compose.onNodeWithText(second.title).assertIsDisplayed()
            compose.onNodeWithContentDescription(context.getString(R.string.island_notif_hub_panel_clear, second.title))
                .assertIsDisplayed()
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun upwardSwipeFromNotificationBodyCollapsesPanelWithoutClearingOrOpening() {
        var collapsed = 0
        val panelScope = object : IslandExpandedScope by scope {
            override fun collapse() { collapsed++ }
        }
        val alert = ActiveNotificationAlert("a", "mail", "Body", "Preview", null, null)
        compose.setContent {
            NotificationPanel(panelScope, listOf(NotificationSlot(listOf(alert))), { error("Unexpected clear") }, { row ->
                ShadeEntry(row.key, "Mail", row.title, row.text, row.text, row.timestamp, null, null,
                    emptyList(), true, false, false, null, null, {}, {})
            }, { error("Unexpected open") }) {}
        }
        val list = compose.onNodeWithTag("notification_panel_list")
        list.performTouchInput { swipeDown() }
        compose.runOnIdle { assertEquals(0, collapsed) }
        list.performTouchInput { swipeUp() }
        compose.runOnIdle { assertEquals(1, collapsed) }
    }

    @Test fun scrollableListRetainsUpwardScrollUntilItsEnd() {
        var collapsed = 0
        val panelScope = object : IslandExpandedScope by scope {
            override fun collapse() { collapsed++ }
        }
        val rows = List(12) { index -> ActiveNotificationAlert("row$index", "mail", "Title $index", "Preview", null, null) }
        compose.setContent {
            NotificationPanel(panelScope, rows.map { NotificationSlot(listOf(it)) }, { error("Unexpected clear") }, { row ->
                ShadeEntry(row.key, "Mail", row.title, row.text, row.text, row.timestamp, null, null,
                    emptyList(), true, false, false, null, null, {}, {})
            }, { error("Unexpected open") }) {}
        }
        val list = compose.onNodeWithTag("notification_panel_list")
        list.performTouchInput { swipeUp() }
        compose.runOnIdle { assertEquals(0, collapsed) }
        list.performScrollToIndex(rows.lastIndex)
        compose.onNodeWithText("Title 11").assertIsDisplayed()
        list.performTouchInput { swipeUp() }
        compose.runOnIdle { assertEquals(1, collapsed) }
    }
}
