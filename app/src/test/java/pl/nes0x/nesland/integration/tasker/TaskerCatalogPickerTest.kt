package pl.nes0x.nesland.integration.tasker

import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.CardEvent
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.automation.app.AppAutomationCatalog
import pl.nes0x.nesland.integration.island.IslandLifecycleGesture
import pl.nes0x.taskerislandintegration.design.HostChoiceOption
import pl.nes0x.taskerislandintegration.design.HostChoiceScope
import pl.nes0x.taskerislandintegration.tasker.IslandQueryType

class TaskerCatalogPickerTest {
    private val categories = listOf(
        TaskerPickerCategory("appearance", "Wygląd", listOf(TaskerPickerItem("blur", "Rozmycie"))),
        TaskerPickerCategory("touch", "Dotyk", listOf(TaskerPickerItem("haptic", "Wibracje"))),
    )

    @Test
    fun globalSearchMatchesPolishWithoutAccentsAndPreservesWireIds() {
        assertEquals("blur", searchTaskerCatalog(categories, "wyglad rozmycie").single().item.id)
        assertEquals("haptic", searchTaskerCatalog(categories, "wibracje").single().item.id)
        assertTrue(searchTaskerCatalog(categories, "unrelated").isEmpty())
        assertTrue(searchTaskerCatalog(categories, " ").isEmpty())
    }

    @Test
    fun knownNativeChoicesHaveCategoriesAndUnknownChoicesRemainAvailable() {
        CardCommand.choices.forEach {
            assertNotEquals(R.string.tasker_picker_other, nativeChoiceCategory(HostChoiceScope.BUILDER_COMMAND, it))
        }
        CardEvent.entries.forEach {
            assertNotEquals(R.string.tasker_picker_other, nativeChoiceCategory(HostChoiceScope.ISLAND_EVENT, it.wire))
        }
        IslandLifecycleGesture.entries.forEach {
            assertEquals(nativeLifecycleCategory(it.group), nativeChoiceCategory(HostChoiceScope.ISLAND_EVENT, it.wire))
        }
        IslandQueryType.entries.forEach {
            assertNotEquals(R.string.tasker_picker_other, nativeChoiceCategory(HostChoiceScope.ISLAND_QUERY, it.name))
        }
        assertEquals(R.string.tasker_picker_other, nativeChoiceCategory(HostChoiceScope.ISLAND_EVENT, "future_event"))
    }

    @Test
    fun categoriesUseTwoColumnsOnPhonesAndOneWhenLabelsNeedMoreSpace() {
        assertEquals(2, taskerCategoryColumnCount(328f, 1f))
        assertEquals(2, taskerCategoryColumnCount(288f, 1f))
        assertEquals(1, taskerCategoryColumnCount(260f, 1f))
        assertEquals(1, taskerCategoryColumnCount(328f, 1.5f))
        assertEquals(2, taskerCategoryColumnCount(600f, 1.5f))
    }

    @Test
    fun categoryIconsAreSemanticAndUnknownGroupsHaveSafeFallback() {
        assertEquals(R.drawable.rounded_bolt_24, taskerCategoryIcon(R.string.tasker_picker_commands))
        assertEquals(R.drawable.rounded_notifications_24, taskerCategoryIcon(R.string.island_notification_source_title))
        assertEquals(R.drawable.rounded_palette_24, taskerCategoryIcon(R.string.island_section_visuals))
        assertEquals(R.drawable.rounded_grid_view_24, taskerCategoryIcon(-1))
    }

    @Test
    fun nativeChoicesHaveMeaningfulIconsWithoutDependingOnLabels() {
        assertEquals(R.drawable.rounded_touch_app_24, nativeChoiceIcon(HostChoiceScope.ISLAND_EVENT, CardEvent.TAP.wire))
        assertEquals(R.drawable.rounded_view_headline_24, nativeChoiceIcon(HostChoiceScope.ISLAND_EVENT, CardEvent.CARD_TAP.wire))
        assertEquals(R.drawable.rounded_timer_off_24, nativeChoiceIcon(HostChoiceScope.ISLAND_EVENT, CardEvent.EXPIRE.wire))
        assertEquals(R.drawable.rounded_event_24, nativeChoiceIcon(HostChoiceScope.ISLAND_EVENT, "future_event"))
        CardCommand.choices.forEach { assertNotEquals(0, nativeChoiceIcon(HostChoiceScope.BUILDER_COMMAND, it)) }
        IslandQueryType.entries.forEach { assertNotEquals(0, nativeChoiceIcon(HostChoiceScope.ISLAND_QUERY, it.name)) }
    }

    @Test
    fun builtInAndCustomSectionsKeepStableOrderAndSearchAcrossBoth() {
        val custom = TaskerPickerCategory("custom", "Interaction", listOf(TaskerPickerItem("tap", "Tapped")),
            sectionTitleRes = R.string.tasker_picker_custom_elements_section)
        val builtIn = TaskerPickerCategory("built-in", "Interaction", listOf(TaskerPickerItem("native-tap", "Tapped")),
            sectionTitleRes = R.string.tasker_picker_builtin_elements_section)
        assertEquals(listOf(custom, builtIn),
            taskerPickerSections(listOf(builtIn, custom)) { it.sectionTitleRes }.flatMap { it.second })
        val titles = mapOf(R.string.tasker_picker_custom_elements_section to "Własne elementy",
            R.string.tasker_picker_builtin_elements_section to "Elementy wbudowane")
        assertEquals("native-tap", searchTaskerCatalog(listOf(custom, builtIn), "wbudowane", titles).single().item.id)
        assertEquals(R.string.tasker_picker_custom_elements_section, nativeChoiceSection(HostChoiceScope.ISLAND_EVENT, CardEvent.TAP.wire))
        IslandLifecycleGesture.entries.forEach {
            assertEquals(R.string.tasker_picker_builtin_elements_section, nativeChoiceSection(HostChoiceScope.ISLAND_EVENT, it.wire))
        }
    }
    @Test
    fun wildcardLeadsEachEventSectionWithoutReorderingOtherEvents() {
        val scope = HostChoiceScope.ISLAND_EVENT
        val choices = (CardEvent.entries.map { it.wire } + IslandLifecycleGesture.entries.map { it.wire })
            .map { HostChoiceOption(it, it) }
        val ordered = orderNativeChoices(scope, choices)
        val sections = taskerPickerSections(ordered) { nativeChoiceSection(scope, it.value) }
        assertEquals(CardEvent.ANY.wire, sections.first().second.first().value)
        assertEquals(IslandLifecycleGesture.BUILTIN_ANY.wire, sections.last().second.first().value)
        val wildcards = setOf(CardEvent.ANY.wire, IslandLifecycleGesture.BUILTIN_ANY.wire)
        assertEquals(choices.filterNot { it.value in wildcards }, ordered.filterNot { it.value in wildcards })
        assertEquals(choices.toSet(), ordered.toSet())
        assertEquals(choices, orderNativeChoices(HostChoiceScope.ISLAND_QUERY, choices))
    }

    @Test
    fun hierarchicalSearchMatchesAncestorsAndReturnsOnlyLeaves() {
        val camera = TaskerPickerCategory("camera", "Aparat i położenie", listOf(
            TaskerPickerItem("offset-x", "Poziomo"),
        ))
        val placement = TaskerPickerCategory("placement", "Rozmiar", emptyList(), children = listOf(camera))
        val root = listOf(placement, categories.last())

        assertEquals(1, placement.optionCount)
        assertTrue(placement.containsSelection("offset-x"))
        assertFalse(placement.containsSelection("other"))
        assertNull(placement.directItem())
        assertEquals(listOf(placement, camera), taskerPickerPath(root, listOf("placement", "camera")))
        assertEquals(listOf(placement), taskerPickerPath(root, listOf("placement", "missing")))
        assertEquals(listOf(placement), taskerPickerPath(listOf(placement), emptyList()))
        val result = searchTaskerCatalog(root, "rozmiar polozenie poziomo").single()
        assertEquals("offset-x", result.item.id)
        assertEquals("Rozmiar / Aparat i położenie", result.breadcrumb)
        assertEquals(2, taskerPickerOptions(root).size)
    }

    @Test
    fun appPickerHierarchyExposesEveryCatalogIdExactlyOnce() {
        val entries = AppAutomationCatalog.entries
        val tree = appTaskerPickerCategories(entries) { it.toString() }
        val leaves = taskerPickerOptions(tree)

        assertEquals(entries.map { it.id }.sorted(), leaves.map { it.item.id }.sorted())
        for (setting in entries) {
            val path = appTaskerCategoryPath(setting)
            assertFalse("Unexpected fallback for " + setting.id, R.string.tasker_picker_other in path)
            assertEquals(path.map { it.toString() }, leaves.single { it.item.id == setting.id }.path.map { it.key })
        }
        assertEquals(
            listOf(R.string.island_section_visuals, R.string.tasker_picker_layout_text),
            appTaskerCategoryPath(requireNotNull(AppAutomationCatalog.find("island_wallpaper_tone"))),
        )
        val broadGroups = listOf(
            R.string.island_section_placement, R.string.island_section_visuals,
            R.string.island_tab_section_elements, R.string.island_section_notifications,
            R.string.island_brief_title, R.string.island_section_interactions,
            R.string.island_haptics_title, R.string.island_sources_title,
        )
        broadGroups.forEach { resource ->
            val category = tree.single { it.key == resource.toString() }
            assertTrue("Missing subdivisions for $resource", category.children.size > 1)
            assertTrue(category.items.isEmpty())
        }
        val smallGroup = tree.single { it.key == R.string.island_section_duration.toString() }
        assertTrue(smallGroup.items.isNotEmpty())
        assertTrue(smallGroup.children.isEmpty())
        assertEquals(
            listOf(R.string.island_sources_title, R.string.duo_show_media_title),
            appTaskerCategoryPath(AppAutomationCatalog.find("island_launcher_mode_media")!!),
        )
    }
}
