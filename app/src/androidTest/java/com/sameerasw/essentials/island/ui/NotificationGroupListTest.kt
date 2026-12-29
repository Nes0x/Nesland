package com.sameerasw.essentials.island.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.plugins.notifications.NotificationGroupedIcon
import pl.nes0x.nesland.R
import com.sameerasw.essentials.island.model.IslandExpandedScope
import com.sameerasw.essentials.island.model.StackIcon
import com.sameerasw.essentials.island.plugins.notifications.GroupNotificationRow
import com.sameerasw.essentials.island.plugins.notifications.NotificationGroupList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationGroupListTest {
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

    @Test fun tappingCarouselCountOpensTheListWithoutCycling() {
        val browsing = mutableStateOf(false)
        val rows = listOf(
            GroupNotificationRow("first", "Alert", "First offer", true),
            GroupNotificationRow("second", "Alert", "Second offer", true),
        )
        val selected = mutableListOf<String>()
        compose.setContent {
            Column {
                IslandStackPill(
                    icons = listOf(StackIcon(
                        "group:pepper",
                        current = true,
                        onSelect = { error("A badge tap must not cycle") },
                        groupSize = 2,
                        onGroupTap = { browsing.value = true },
                    ) { size ->
                        NotificationGroupedIcon(
                            size, rows.size, SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_CONTRAST,
                            SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_BOTTOM,
                        ) {}
                    }),
                    iconSize = 34.dp,
                    interactive = true,
                )
                if (browsing.value) NotificationGroupList(scope, "Pepper", rows, onSelect = { selected.add(it) }, onDismiss = {},
                    onDismissGroup = { error("Unexpected group dismissal") })
            }
        }

        compose.onNodeWithText("Second offer").assertDoesNotExist()
        val description = InstrumentationRegistry.getInstrumentation().targetContext.resources
            .getQuantityString(R.plurals.island_notif_group_badge_count, rows.size, rows.size)
        compose.onNodeWithContentDescription(description).performTouchInput { click() }
        compose.onNodeWithText("First offer").assertIsDisplayed()
        compose.onNodeWithText("Second offer").assertIsDisplayed().performTouchInput { click() }
        compose.runOnIdle { assertEquals(listOf("second"), selected) }
    }

    @Test fun horizontalSwipeDismissesOnlyItsMemberAndLeavesOthers() {
        val first = GroupNotificationRow("first", "Alert", "First offer", true)
        val second = GroupNotificationRow("second", "Alert", "Second offer", true)
        val rows = mutableStateOf(listOf(first, second))
        val dismissed = mutableListOf<String>()
        compose.setContent {
            NotificationGroupList(scope, "Pepper", rows.value, onSelect = { error("Unexpected open") },
                onDismiss = { key ->
                    dismissed.add(key)
                    rows.value = rows.value.filterNot { it.key == key }
                }, onDismissGroup = { error("Member swipe must not clear group") })
        }
        compose.onNodeWithTag("notification_group_row_second").performTouchInput { swipeLeft() }
        compose.onNodeWithText("Second offer").assertDoesNotExist()
        compose.onNodeWithText("First offer").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf("second"), dismissed) }
    }

    @Test fun protectedMemberDoesNotDispatchDismissal() {
        val pinned = GroupNotificationRow("protected", "Alert", "Protected", false)
        compose.setContent {
            NotificationGroupList(scope, "Pepper", listOf(pinned), onSelect = { error("Unexpected open") },
                onDismiss = { error("Protected rows cannot be dismissed") },
                onDismissGroup = { error("Protected group cannot be dismissed") })
        }
        compose.onNodeWithTag("notification_group_row_protected").performTouchInput { swipeLeft() }
        compose.onNodeWithText("Protected").assertIsDisplayed()
    }

    @Test fun groupHeaderSwipeDispatchesOneBatchAndLeavesProtectedMember() {
        val first = GroupNotificationRow("first", "Alert", "First offer", true)
        val protected = GroupNotificationRow("protected", "Alert", "Protected", false)
        val second = GroupNotificationRow("second", "Alert", "Second offer", true)
        val rows = mutableStateOf(listOf(first, protected, second))
        val dismissed = mutableListOf<List<String>>()
        compose.setContent {
            NotificationGroupList(
                scope, "Pepper", rows.value,
                onSelect = { error("Unexpected open") },
                onDismiss = { error("Group swipe must not dispatch individual requests") },
                onDismissGroup = { keys ->
                    dismissed.add(keys)
                    rows.value = rows.value.filterNot { it.key in keys }
                },
            )
        }
        compose.onNodeWithTag("notification_group_header").performTouchInput { swipeRight() }
        compose.onNodeWithText("First offer").assertDoesNotExist()
        compose.onNodeWithText("Second offer").assertDoesNotExist()
        compose.onNodeWithText("Protected").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(listOf("first", "second")), dismissed) }
        compose.onNodeWithTag("notification_group_header").performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(1, dismissed.size) }
    }

    @Test fun matchingTitlesStillOpenTheChosenMemberAndRemovedRowsDisappear() {
        val first = GroupNotificationRow("first", "Alert", "First offer", true)
        val second = GroupNotificationRow("second", "Alert", "Second offer", true)
        val rows = mutableStateOf(listOf(first, second))
        val selected = mutableListOf<String>()
        compose.setContent {
            NotificationGroupList(scope, "Pepper", rows.value, onSelect = { selected.add(it) }, onDismiss = {},
                    onDismissGroup = { error("Unexpected group dismissal") })
        }

        compose.onNodeWithText("First offer").assertIsDisplayed()
        compose.onNodeWithText("Second offer").assertIsDisplayed().performTouchInput { click() }
        compose.runOnIdle {
            assertEquals(listOf("second"), selected)
            rows.value = listOf(first)
        }
        compose.onNodeWithText("Second offer").assertDoesNotExist()
        compose.onNodeWithText("First offer").assertIsDisplayed()
    }
}
