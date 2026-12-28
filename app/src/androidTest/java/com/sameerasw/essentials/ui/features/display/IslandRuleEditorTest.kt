package com.sameerasw.essentials.ui.features.display

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.DisplayRule
import com.sameerasw.essentials.island.model.OwnerAppCondition
import com.sameerasw.essentials.island.model.Presentation
import com.sameerasw.essentials.island.model.PROVIDER_RULE_GROUP
import com.sameerasw.essentials.island.model.ProviderSurface
import com.sameerasw.essentials.island.model.RuleTarget
import com.sameerasw.essentials.island.model.ScreenMode
import com.sameerasw.essentials.island.model.VisibilityException
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IslandRuleEditorTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun fullscreenEditorReplacesListAndOnlyPersistsOnSave() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val context = object : ContextWrapper(app) {
            override fun getSharedPreferences(name: String, mode: Int) =
                super.getSharedPreferences("rule_editor_test_$name", Context.MODE_PRIVATE)
        }
        val settings = SettingsRepository(context)
        val key = SettingsRepository.KEY_ISLAND_DISPLAY_RULES_V1
        val original = DisplayRule(RuleTarget(ScreenMode.ALWAYS), Presentation.COMPACT)
        settings.putString(key, original.encode())
        settings.setAppNavigationSwipeEnabled(true)
        fun click(label: Int, scroll: Boolean = false) {
            val node = compose.onNode(hasText(app.getString(label)) and hasClickAction())
            if (scroll) node.performScrollTo()
            node.performClick()
        }
        try {
            compose.setContent {
                MaterialTheme {
                    var editorOpen by remember { mutableStateOf(false) }
                    var serializedRule by remember { mutableStateOf<String?>(null) }
                    if (editorOpen) {
                        IslandRuleScreen(serializedRule, onClose = { editorOpen = false }, settings = settings)
                    } else {
                        IslandRuleList(settings = settings, onBack = {}, onCheck = {}, onOpenRule = {
                            serializedRule = it
                            editorOpen = true
                        })
                    }
                }
            }
            compose.onNodeWithText(app.getString(R.string.island_rule_defaults_title)).assertDoesNotExist()
            val editButton = compose.onNode(hasContentDescription(app.getString(R.string.island_rule_edit)))
            editButton.performClick()
            compose.onNode(isDialog()).assertDoesNotExist()
            compose.onNodeWithText(app.getString(R.string.island_rule_title)).assertDoesNotExist()
            compose.onNodeWithText(app.getString(R.string.island_rule_save)).assertDoesNotExist()
            compose.onNodeWithText(app.getString(R.string.island_rule_step_next)).assertExists()
            compose.onNodeWithText(app.getString(R.string.island_rule_group)).assertExists()
            compose.onNodeWithTag("rule_editor_step_body").performTouchInput { swipeLeft() }
            compose.onNodeWithText(app.getString(R.string.island_rule_group)).assertDoesNotExist()
            compose.onNodeWithText(app.getString(R.string.island_rule_mode)).assertExists()
            click(R.string.island_rule_step_next)
            compose.onNodeWithText(app.getString(R.string.island_rule_mode)).assertDoesNotExist()
            compose.onNodeWithText(app.getString(R.string.island_rule_save)).assertExists()
            compose.onNodeWithTag("rule_editor_step_body").performTouchInput { swipeLeft() }
            compose.onNodeWithText(app.getString(R.string.island_rule_save)).assertExists()
            compose.onNodeWithTag("rule_editor_step_body").performTouchInput { swipeRight() }
            compose.onNodeWithText(app.getString(R.string.island_rule_mode)).assertExists()
            compose.onNodeWithTag("rule_editor_step_body").performTouchInput { swipeLeft() }
            compose.onNodeWithText(app.getString(R.string.island_rule_save)).assertExists()
            click(R.string.island_rule_outer_presentation, scroll = true)
            click(R.string.island_rule_expanded)
            click(R.string.island_rule_exception_short, scroll = true)
            click(R.string.island_rule_exception_fullscreen, scroll = true)
            compose.runOnIdle { assertEquals(listOf(original), DisplayRule.read(settings.getString(key))) }
            compose.onNodeWithTag("rule_editor_priority").performScrollTo().performClick()
            compose.onNodeWithText(app.getString(R.string.island_rule_options_inheritance)).assertExists()
            val inherited = listOf(
                R.string.island_rule_grouping, R.string.island_rule_group_icon, R.string.island_rule_pulse,
                R.string.island_rule_panel_layout, R.string.island_rule_carousel_layout,
            ).joinToString(", ") { app.getString(it) }
            compose.onNodeWithText(app.getString(R.string.island_rule_review_inherited, inherited)).assertExists()
            compose.onNodeWithText(app.getString(R.string.island_rule_name)).performScrollTo().performTextInput("Travel alerts")
            compose.runOnIdle { assertEquals(listOf(original), DisplayRule.read(settings.getString(key))) }
            click(R.string.island_rule_save)
            compose.runOnIdle {
                assertEquals(
                    listOf(original.copy(presentation = Presentation.EXPANDED, exceptions = setOf(VisibilityException.FULLSCREEN), name = "Travel alerts")),
                    DisplayRule.read(settings.getString(key)),
                )
            }
            compose.onNodeWithText(app.getString(R.string.island_rule_title)).assertExists()
            compose.onNodeWithText("Travel alerts").assertExists()
            compose.onNodeWithText(app.getString(R.string.island_rule_step_content_tab)).assertExists()
            compose.onNodeWithText(app.getString(R.string.island_rule_step_when_tab)).assertExists()
            compose.onNodeWithText(app.getString(R.string.island_rule_step_how_tab)).assertExists()
            click(R.string.island_rule_add)
            compose.onNode(isDialog()).assertDoesNotExist()
            compose.onNodeWithTag("rule_editor_how").performClick()
            compose.onNodeWithText(app.getString(R.string.island_rule_name)).performScrollTo().performTextInput("Unsaved rule")
            click(android.R.string.cancel)
            click(R.string.island_discard_action)
            compose.onNodeWithText(app.getString(R.string.island_rule_title)).assertExists()
            compose.onNodeWithText("Unsaved rule").assertDoesNotExist()
            click(R.string.island_rule_add)
            click(R.string.island_rule_step_next)
            compose.onNodeWithText(app.getString(R.string.island_rule_mode)).assertExists()
            compose.onNode(hasContentDescription(app.getString(R.string.content_desc_back))).performClick()
            compose.onNodeWithText(app.getString(R.string.island_rule_group)).assertExists()
            compose.onNodeWithText(app.getString(R.string.island_rule_title)).assertDoesNotExist()
            compose.onNode(hasContentDescription(app.getString(R.string.content_desc_back))).performClick()
            compose.onNodeWithText(app.getString(R.string.island_rule_title)).assertExists()
        } finally {
            settings.remove(key)
            settings.remove(SettingsRepository.KEY_SWIPE_TABS)
        }
    }
    @Test
    fun newOwnerExceptionInheritsTheViewAndPersistsOnlyOnSave() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val settings = SettingsRepository(object : ContextWrapper(app) {
            override fun getSharedPreferences(name: String, mode: Int) =
                super.getSharedPreferences("owner_rule_review_$name", Context.MODE_PRIVATE)
        })
        val key = SettingsRepository.KEY_ISLAND_DISPLAY_RULES_V1
        settings.remove(key)
        try {
            compose.setContent {
                MaterialTheme { IslandRuleScreen(null, onClose = {}, settings = settings) }
            }
            compose.onNodeWithTag("rule_editor_how").performClick()
            compose.onNodeWithTag("rule_editor_owner_details").performScrollTo().performClick()
            compose.onNode(hasText(app.getString(R.string.island_rule_exception_owner)) and hasClickAction())
                .performScrollTo().performClick()
            compose.onNode(hasText(app.getString(R.string.island_rule_owner_show)) and hasClickAction()).performClick()
            compose.runOnIdle { assertEquals(emptyList<DisplayRule>(), DisplayRule.read(settings.getString(key))) }
            compose.onNode(hasText(app.getString(R.string.island_rule_save)) and hasClickAction()).performClick()
            compose.runOnIdle {
                assertEquals(listOf(DisplayRule(RuleTarget(ScreenMode.ALWAYS), Presentation.NORMAL,
                    exceptions = setOf(VisibilityException.OWNER), inheritPresentation = true)),
                    DisplayRule.read(settings.getString(key)))
            }
        } finally {
            settings.remove(key)
        }
    }

    @Test
    fun combinedRulePersistsAnIndependentOwnerViewWithoutCreatingASecondRule() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val settings = SettingsRepository(object : ContextWrapper(app) {
            override fun getSharedPreferences(name: String, mode: Int) =
                super.getSharedPreferences("combined_owner_rule_$name", Context.MODE_PRIVATE)
        })
        val key = SettingsRepository.KEY_ISLAND_DISPLAY_RULES_V1
        val original = DisplayRule(RuleTarget(ScreenMode.ALWAYS, group = "notifications", source = "chat"), Presentation.LINE)
        settings.putString(key, original.encode())
        try {
            compose.setContent {
                MaterialTheme { IslandRuleScreen(original.encode(), onClose = {}, settings = settings) }
            }
            compose.onNodeWithTag("rule_editor_how").performClick()
            compose.onNodeWithTag("rule_editor_owner_details").performScrollTo().performClick()
            compose.onNode(hasText(app.getString(R.string.island_rule_exception_owner)) and hasClickAction())
                .performScrollTo().performClick()
            val inline = IslandRuleLabels(app.resources).styleLabel(Presentation.COMPACT_INLINE, true)
            compose.onNode(hasText(inline) and hasClickAction()).performClick()
            compose.runOnIdle { assertEquals(listOf(original), DisplayRule.read(settings.getString(key))) }
            compose.onNode(hasText(app.getString(R.string.island_rule_save)) and hasClickAction()).performClick()
            compose.runOnIdle {
                assertEquals(listOf(original.copy(ownerPresentation = Presentation.COMPACT_INLINE)), DisplayRule.read(settings.getString(key)))
            }
        } finally {
            settings.remove(key)
        }
    }

    @Test
    fun checkerShowsOneResultWithoutEditingRules() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val settings = SettingsRepository(object : ContextWrapper(app) {
            override fun getSharedPreferences(name: String, mode: Int) =
                super.getSharedPreferences("rule_check_$name", Context.MODE_PRIVATE)
        })
        val key = SettingsRepository.KEY_ISLAND_DISPLAY_RULES_V1
        val rule = DisplayRule(RuleTarget(ScreenMode.BOTH), Presentation.HIDDEN, name = "Landscape test")
        settings.putString(key, rule.encode())
        try {
            compose.setContent {
                MaterialTheme { IslandRuleCheckScreen(onBack = {}, settings = settings) }
            }
            compose.onNode(isDialog()).assertDoesNotExist()
            compose.onNodeWithTag("rule_preview_result").assertExists()
            compose.onNodeWithText("Landscape test").assertDoesNotExist()
            compose.onNodeWithText(app.getString(R.string.island_rule_landscape)).performScrollTo().performClick()
            compose.onNodeWithText(app.getString(R.string.island_rule_fullscreen)).performScrollTo().performClick()
            compose.onNodeWithText("Landscape test").assertExists()
            compose.runOnIdle { assertEquals(rule.encode(), settings.getString(key)) }
        } finally {
            settings.remove(key)
        }
    }

    @Test
    fun providerEditorKeepsSpecificIdScopedToOneApp() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val settings = SettingsRepository(object : ContextWrapper(app) {
            override fun getSharedPreferences(name: String, mode: Int) =
                super.getSharedPreferences("provider_rule_review_$name", Context.MODE_PRIVATE)
        })
        val key = SettingsRepository.KEY_ISLAND_DISPLAY_RULES_V1
        val providerPackage = "pl.nes0x.taskerislandintergration"
        val rule = DisplayRule(
            RuleTarget(
                ScreenMode.ALWAYS,
                group = PROVIDER_RULE_GROUP,
                source = providerPackage,
                providerItemId = "weather",
                providerSurface = ProviderSurface.PILL,
            ),
            Presentation.EXPANDED,
            name = "Weather pill",
        )
        settings.putString(key, rule.encode())
        try {
            compose.setContent {
                MaterialTheme { IslandRuleScreen(rule.encode(), onClose = {}, settings = settings) }
            }
            compose.onNodeWithText("Weather pill").assertDoesNotExist()
            compose.onNodeWithText("weather").assertDoesNotExist()
            compose.onNodeWithTag("rule_editor_filters").performScrollTo().performClick()
            compose.onNodeWithText("weather").assertExists()
            compose.onNodeWithText(app.getString(R.string.island_rule_provider_pill)).assertExists()
            compose.onNodeWithText(app.getString(R.string.island_rule_provider_action_help)).assertDoesNotExist()

            compose.onNodeWithTag("rule_editor_how").performClick()
            compose.onNodeWithText("weather").assertDoesNotExist()
            compose.onNodeWithText("Weather pill").assertExists()
            compose.onNode(hasText(app.getString(R.string.island_rule_view_help_title)) and hasClickAction()).performScrollTo().performClick()
            compose.onNodeWithText(app.getString(R.string.island_rule_provider_action_help)).assertExists()

            compose.onNodeWithTag("rule_editor_priority").performScrollTo().performClick()
            compose.onNodeWithText(app.getString(R.string.island_rule_priority_help)).assertExists()
            compose.runOnIdle { assertEquals(listOf(rule), DisplayRule.read(settings.getString(key))) }
        } finally {
            settings.remove(key)
        }
    }


    @Test
    fun conditionalSourceViewCanBeSavedWithoutChangingTheGeneralRule() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val settings = SettingsRepository(object : ContextWrapper(app) {
            override fun getSharedPreferences(name: String, mode: Int) =
                super.getSharedPreferences("source_context_rule_$name", Context.MODE_PRIVATE)
        })
        val key = SettingsRepository.KEY_ISLAND_DISPLAY_RULES_V1
        val baseline = DisplayRule(RuleTarget(ScreenMode.ALWAYS), Presentation.EXPANDED)
        settings.putString(key, baseline.encode())
        try {
            compose.setContent {
                MaterialTheme { IslandRuleScreen(null, onClose = {}, settings = settings) }
            }
            fun click(label: Int, scroll: Boolean = false) {
                val node = compose.onNode(hasText(app.getString(label)) and hasClickAction())
                if (scroll) node.performScrollTo()
                node.performClick()
            }
            compose.onNodeWithTag("rule_editor_when").performClick()
            click(R.string.island_rule_when_owner, scroll = true)
            click(R.string.island_rule_when_owner_inside)
            compose.onNodeWithTag("rule_editor_how").performClick()
            click(R.string.island_rule_editor_presentation, scroll = true)
            click(R.string.island_rule_line)
            compose.onNodeWithTag("rule_editor_owner_details").performScrollTo().performClick()
            click(R.string.island_rule_exception_owner, scroll = true)
            click(R.string.island_rule_owner_show)
            compose.runOnIdle { assertEquals(listOf(baseline), DisplayRule.read(settings.getString(key))) }
            click(R.string.island_rule_save)
            compose.runOnIdle {
                assertEquals(listOf(baseline, DisplayRule(RuleTarget(ScreenMode.ALWAYS,
                    ownerAppCondition = OwnerAppCondition.INSIDE), Presentation.LINE,
                    exceptions = setOf(VisibilityException.OWNER))), DisplayRule.read(settings.getString(key)))
            }
        } finally {
            settings.remove(key)
        }
    }

    @Test
    fun ruleSourcesShowActiveFirstAndAllowInactiveDraftWithoutChangingSettings() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val context = object : ContextWrapper(app) {
            override fun getSharedPreferences(name: String, mode: Int) =
                super.getSharedPreferences("rule_source_sections_test_" + name, Context.MODE_PRIVATE)
        }
        val settings = SettingsRepository(context)
        val key = SettingsRepository.KEY_ISLAND_DISPLAY_RULES_V1
        val battery = app.getString(R.string.island_show_battery_title)
        val clock = app.getString(R.string.island_show_time_title)
        val activeHeading = app.getString(R.string.island_sources_active)
        val inactiveHeading = app.getString(R.string.island_sources_inactive)
        val inSheet = hasAnyAncestor(hasTestTag("nesland_selection_sheet"))
        settings.remove(key)
        settings.setIslandShowBatteryEnabled(true)
        settings.setIslandShowTimeBatteryEnabled(false)
        try {
            compose.setContent {
                MaterialTheme { IslandRuleScreen(null, onClose = {}, settings = settings) }
            }
            compose.onNode(hasText(app.getString(R.string.island_rule_group)) and hasClickAction()).performClick()
            val list = compose.onNode(hasScrollAction() and inSheet)
            list.performScrollToNode(hasText(activeHeading))
            compose.onNode(hasText(activeHeading) and inSheet).assertExists()
            list.performScrollToNode(hasText(battery))
            compose.onNode(hasText(battery) and inSheet and hasClickAction()).assertIsEnabled()
            list.performScrollToNode(hasText(inactiveHeading))
            compose.onNode(hasText(inactiveHeading) and inSheet).assertExists()
            list.performScrollToNode(hasText(clock))
            compose.onNode(hasText(clock) and inSheet and hasClickAction()).assertIsEnabled().performClick()
            compose.runOnIdle {
                assertEquals(false, settings.isIslandShowTimeBatteryEnabled())
                assertEquals(emptyList<DisplayRule>(), DisplayRule.read(settings.getString(key)))
            }
            compose.onNode(hasText(app.getString(R.string.island_rule_selection_done)) and hasClickAction()).performClick()
            compose.onNode(hasText(clock) and hasClickAction()).assertExists()
            compose.onNodeWithTag("rule_editor_how").performClick()
            compose.onNode(hasText(app.getString(R.string.island_rule_save)) and hasClickAction()).performClick()
            compose.runOnIdle {
                assertEquals(setOf("time"), DisplayRule.read(settings.getString(key)).single().target.groups)
                assertEquals(false, settings.isIslandShowTimeBatteryEnabled())
            }
        } finally {
            settings.remove(key)
            settings.remove(SettingsRepository.KEY_ISLAND_SHOW_BATTERY)
            settings.remove(SettingsRepository.KEY_ISLAND_SHOW_TIME_BATTERY)
        }
    }
}
