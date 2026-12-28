package pl.nes0x.nesland.integration.tasker

import androidx.compose.material3.MaterialTheme
import android.view.KeyEvent
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import pl.nes0x.nesland.R
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskerCatalogPickerInteractionTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun selectedCategoryOpensItsOptionsAndReturnsOriginalWireId() {
        var selected: String? = null
        compose.setContent {
            MaterialTheme {
                TaskerCatalogPicker(
                    title = "Picker",
                    categories = listOf(
                        TaskerPickerCategory("first", "Visual settings", listOf(
                            TaskerPickerItem("appearance:one", "First visual option"),
                            TaskerPickerItem("appearance:two", "Second visual option"),
                        )),
                        TaskerPickerCategory("second", "Notifications", listOf(
                            TaskerPickerItem("notifications:one", "Notification option"),
                        )),
                    ),
                    selected = "appearance:one",
                    onSelect = { selected = it },
                    onClose = {},
                )
            }
        }
        compose.onNodeWithText("Visual settings").assertIsSelected().performClick()
        compose.onNodeWithText("First visual option").assertIsSelected()
        compose.onNodeWithText("Second visual option").performClick()
        compose.runOnIdle { assertEquals("appearance:two", selected) }
    }

    @Test
    fun singleCategoryShowsOptionRowsImmediately() {
        var selected: String? = null
        compose.setContent {
            MaterialTheme {
                TaskerCatalogPicker(
                    title = "Choose value",
                    categories = listOf(TaskerPickerCategory("values", "Choose value", listOf(
                        TaskerPickerItem("keep", "Keep current"),
                        TaskerPickerItem("off", "Turn off"),
                    ))),
                    selected = null,
                    onSelect = { selected = it },
                    onClose = {},
                )
            }
        }
        compose.onNodeWithText("Turn off").performClick()
        compose.runOnIdle { assertEquals("off", selected) }
    }

    @Test
    fun systemBackReturnsToCategoriesBeforeClosingSheet() {
        var closed = false
        compose.setContent {
            MaterialTheme {
                TaskerCatalogPicker(
                    title = "Picker",
                    categories = listOf(
                        TaskerPickerCategory("first", "Visual settings", listOf(
                            TaskerPickerItem("a", "First visual option"),
                            TaskerPickerItem("b", "Second visual option"),
                        )),
                        TaskerPickerCategory("second", "Notifications", listOf(
                            TaskerPickerItem("n", "Notification option"),
                        )),
                    ),
                    selected = null,
                    onSelect = {},
                    onClose = { closed = true },
                )
            }
        }
        compose.onNodeWithText("Visual settings").performClick()
        compose.onNodeWithText("First visual option").assertIsDisplayed()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.onNodeWithText("Notifications").assertIsDisplayed()
        compose.onNodeWithText("First visual option").assertDoesNotExist()
        compose.runOnIdle { assertEquals(false, closed) }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.waitUntil(5_000) { closed }
    }

    @Test
    fun nativeAndCustomCategoriesHaveSeparateHeadingsInThatOrder() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            MaterialTheme {
                TaskerCatalogPicker(
                    title = "Picker",
                    categories = listOf(
                        TaskerPickerCategory("builtin", "Built-in action", listOf(TaskerPickerItem("b", "Built-in action")),
                            sectionTitleRes = R.string.tasker_picker_builtin_elements_section),
                        TaskerPickerCategory("custom", "Custom action", listOf(TaskerPickerItem("c", "Custom action")),
                            sectionTitleRes = R.string.tasker_picker_custom_elements_section),
                    ),
                    selected = null,
                    onSelect = {},
                    onClose = {},
                )
            }
        }
        val custom = compose.onNodeWithText(context.getString(R.string.tasker_picker_custom_elements_section)).assertIsDisplayed()
        val builtin = compose.onNodeWithText(context.getString(R.string.tasker_picker_builtin_elements_section)).assertIsDisplayed()
        assertTrue(custom.getUnclippedBoundsInRoot().top < builtin.getUnclippedBoundsInRoot().top)
    }
    @Test
    fun nestedCategoriesUseTheSameCardsAndBackReturnsOneLevel() {
        var selected: String? = null
        var closed = false
        compose.setContent {
            MaterialTheme {
                TaskerCatalogPicker(
                    title = "Picker",
                    categories = listOf(
                        TaskerPickerCategory("visual", "Visual settings", emptyList(), children = listOf(
                            TaskerPickerCategory("size", "Dimensions", listOf(
                                TaskerPickerItem("x", "Horizontal position"),
                                TaskerPickerItem("y", "Vertical position"),
                            )),
                        )),
                        TaskerPickerCategory("sound", "Sound", listOf(
                            TaskerPickerItem("volume", "Volume"),
                        )),
                    ),
                    selected = "x",
                    onSelect = { selected = it },
                    onClose = { closed = true },
                )
            }
        }
        compose.onNodeWithText("Visual settings").assertIsSelected().performClick()
        compose.onNodeWithText("Dimensions").assertIsSelected().performClick()
        compose.onNodeWithText("Horizontal position").assertIsDisplayed()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.onNodeWithText("Dimensions").assertIsDisplayed()
        compose.runOnIdle { assertEquals(false, closed) }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.onNodeWithText("Sound").assertIsDisplayed()
        compose.onNodeWithText("Visual settings").performClick()
        compose.onNodeWithText("Dimensions").performClick()
        compose.onNodeWithText("Vertical position").performClick()
        compose.runOnIdle {
            assertEquals("y", selected)
            assertEquals(false, closed)
        }
    }
}
