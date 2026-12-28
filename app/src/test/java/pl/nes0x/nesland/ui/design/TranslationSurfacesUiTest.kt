package pl.nes0x.nesland.ui.design

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import pl.nes0x.taskerislandintegration.design.HostDropdownMenuItem
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.sameerasw.essentials.ui.core.cards.MessageDialog
import com.sameerasw.essentials.ui.components.CategoryExpandableSection
import pl.nes0x.nesland.config.PresetCatalogDialog
import com.sameerasw.essentials.ui.core.cards.PermissionCard
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pl.nes0x.islandkit.cards.ui.R as KitR
import pl.nes0x.nesland.R
import pl.nes0x.taskerislandintegration.translation.TranslationEditorRequests
import pl.nes0x.taskerislandintegration.translation.TranslationStore

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TranslationSurfacesUiTest {
    @get:Rule val ui = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()

    @Before fun enable() { TranslationStore.get(app).setEditingEnabled(true) }
    @After fun disable() {
        ui.runOnIdle {
            TranslationStore.get(app).setEditingEnabled(false)
            TranslationEditorRequests.clear()
        }
    }

    private fun hold(node: SemanticsNodeInteraction, horizontal: Float = 0.5f) {
        node.performTouchInput { longClick(position = Offset(width * horizontal, center.y), durationMillis = 900) }
    }

    @Test fun backupChoiceBlankAreaOffersLabelAndDescriptionWithoutChoosing() {
        var choices = 0
        ui.setContent { EssentialsTheme {
            NeslandChoiceSheet(
                title = app.getString(R.string.backup_load_title), titleRes = R.string.backup_load_title,
                options = listOf(resourceSelectionOption(1, R.string.backup_source_nesland, R.string.backup_source_nesland_desc)),
                selected = emptySet(), style = SelectionStyle.ACTION, onDismissRequest = {},
                onChoose = { choices++ },
            )
        } }
        hold(ui.onNode(hasText(app.getString(R.string.backup_source_nesland)) and hasClickAction()), 0.9f)
        ui.onNodeWithText(app.getString(KitR.string.translation_row_edit_description)).assertExists()
        ui.runOnIdle { assertEquals(0, choices) }
    }

    @Test fun presetChooserBlankAreaOffersLabelAndDescriptionWithoutChoosing() {
        var applied = 0
        ui.setContent { EssentialsTheme {
            PresetCatalogDialog(onDismiss = {}, onApplied = { applied++ })
        } }
        hold(ui.onNode(hasText(app.getString(R.string.preset_daily_title)) and hasClickAction()), 0.9f)
        ui.onNodeWithText(app.getString(KitR.string.translation_row_edit_description)).assertExists()
        ui.onNodeWithText(app.getString(R.string.preset_apply)).assertDoesNotExist()
        ui.runOnIdle { assertEquals(0, applied) }
    }

    @Test fun confirmationHoldKeepsTheActionAndThePackageNameSeparate() {
        var granted = 0
        ui.setContent { EssentialsTheme {
            pl.nes0x.taskerislandintegration.design.ConfirmationDialog(
                title = R.string.action_help_guide, message = R.string.action_cancel,
                confirmLabel = R.string.action_done, messagePrefix = "example.owner\n",
                onDismiss = {}, onConfirm = { granted++ },
            )
        } }
        hold(ui.onNode(hasText(app.getString(R.string.action_done)) and hasClickAction()), 0.9f)
        ui.onNodeWithText(app.getString(KitR.string.local_translation_edit)).assertExists()
        ui.onNodeWithText("example.owner", substring = true).assertExists()
        ui.runOnIdle { assertEquals(0, granted) }
    }

    @Test fun dockActionHoldAtTheEdgeDoesNotOpenHelp() {
        var opened = 0
        ui.setContent { EssentialsTheme {
            pl.nes0x.nesland.ui.shell.NeslandDetailDockAction(
                R.drawable.rounded_help_24, R.string.action_help_guide,
            ) { opened++ }
        } }
        hold(ui.onNodeWithContentDescription(app.getString(R.string.action_help_guide)), 0.88f)
        ui.onNodeWithText(app.getString(KitR.string.local_translation_edit)).assertExists()
        ui.runOnIdle { assertEquals(0, opened) }
    }

    @Test fun categoryHeaderBlankAreaOpensTranslationWithoutExpanding() {
        var toggles = 0
        ui.setContent { EssentialsTheme {
            CategoryExpandableSection(
                titleRes = R.string.island_expanded_shape,
                itemCount = 4,
                isExpanded = false,
                onToggleExpand = { toggles++ },
            ) {}
        } }
        hold(ui.onNode(hasText(app.getString(R.string.island_expanded_shape)) and hasClickAction()), 0.9f)
        ui.onNodeWithText(app.getString(KitR.string.local_translation_english)).assertExists()
        ui.runOnIdle { assertEquals(0, toggles) }
    }

    @Test fun dropdownOptionBlankAreaEditsExactResourceAndClosesPicker() {
        val open = mutableStateOf(true)
        var choices = 0
        ui.setContent { EssentialsTheme {
            Box {
                DropdownMenu(expanded = open.value, onDismissRequest = { open.value = false }) {
                    HostDropdownMenuItem(
                        labelRes = R.string.action_done,
                        onClick = { choices++; open.value = false },
                        onDismiss = { open.value = false },
                    )
                }
            }
        } }
        hold(ui.onNode(hasText(app.getString(R.string.action_done)) and hasClickAction()), 0.9f)
        ui.onNodeWithText(app.getString(KitR.string.local_translation_edit)).performClick()
        ui.onNodeWithText(app.getString(KitR.string.local_translation_english)).assertExists()
        ui.runOnIdle {
            assertEquals(false, open.value)
            assertEquals(0, choices)
        }
    }

    @Test fun dropdownOrdinaryTapStillSelectsWithoutTranslation() {
        val open = mutableStateOf(true)
        var choices = 0
        ui.setContent { EssentialsTheme {
            Box {
                DropdownMenu(expanded = open.value, onDismissRequest = { open.value = false }) {
                    HostDropdownMenuItem(
                        labelRes = R.string.action_done,
                        onClick = { choices++; open.value = false },
                        onDismiss = { open.value = false },
                    )
                }
            }
        } }
        ui.onNode(hasText(app.getString(R.string.action_done)) and hasClickAction()).performClick()
        ui.runOnIdle {
            assertEquals(false, open.value)
            assertEquals(1, choices)
        }
        ui.onNodeWithText(app.getString(KitR.string.local_translation_english)).assertDoesNotExist()
    }

    @Test fun expandedPermissionFeatureTakesPriorityOverParentMenu() {
        var actions = 0
        ui.setContent { EssentialsTheme {
            Column {
                PermissionCard(
                    iconRes = R.drawable.rounded_shield_24,
                    title = R.string.settings_section_permissions,
                    description = R.string.perm_accessibility_desc_common,
                    dependentFeatures = listOf(R.string.island_brief_sections_title),
                    isGranted = false, onActionClick = { actions++ },
                )
            }
        } }
        ui.onNodeWithText(app.getString(R.string.permission_what_for)).performClick()
        hold(ui.onNodeWithText(app.getString(R.string.island_brief_sections_title), useUnmergedTree = true))
        ui.onNodeWithText(app.getString(KitR.string.local_translation_english)).assertExists()
        ui.runOnIdle { assertEquals(0, actions) }
    }

    @Test fun helpDialogBodyOpensTranslationEditor() {
        val closed = mutableStateOf(false)
        ui.setContent { EssentialsTheme {
            if (!closed.value) MessageDialog(app.getString(R.string.desc_reduced_visual_cost), messageRes = R.string.desc_reduced_visual_cost) { closed.value = true }
        } }
        hold(ui.onNodeWithText(app.getString(R.string.desc_reduced_visual_cost)))
        ui.onNodeWithText(app.getString(KitR.string.local_translation_english)).assertExists()
    }
}
