package pl.nes0x.nesland.ui.shell

import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.domain.model.SearchableItem
import com.sameerasw.essentials.domain.registry.AppSettingsRegistry
import com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NeslandSettingsSearchTest {
    private fun entry(title: String, description: String = "", category: String = "", key: String = title) =
        SearchableItem(
            title = title,
            description = description,
            category = category,
            featureKey = AppSettingsRegistry.FEATURE_KEY,
            targetSettingHighlightKey = key,
        ).let { SettingSearchEntry(it, it.searchTarget()) }

    @Test
    fun polishQueryMatchesWithoutAccentsAndIgnoresCase() {
        val settings = listOf(
            entry("Łącz wiadomości w rozmowy", key = "a"),
            entry("Podgląd powiadomień", key = "b"),
        )
        assertEquals(listOf(settings[0]), searchSettings(settings, "  LACZ wiadomosci  "))
        assertEquals(listOf(settings[1]), searchSettings(settings, "podglad powiadomien"))
        assertTrue(searchSettings(settings, "   ").isEmpty())
    }

    @Test
    fun exactAndPrefixTitlesRankBeforeDescriptionMatches() {
        val exact = entry("Gesty")
        val prefix = entry("Gesty wyspy")
        val context = entry("Wyświetlanie", category = "Gesty")
        val description = entry("Obsługa", description = "Dostosuj gesty do swoich potrzeb")
        assertEquals(
            listOf(exact, prefix, context, description),
            searchSettings(listOf(description, context, prefix, exact), "gesty"),
        )
    }

    @Test
    fun searchPreservesSpecificDestinationAndHighlight() {
        assertEquals(DeepLinkTarget.Settings("language"), entry("Language", key = "language").target)
        val source = SearchableItem(
            title = "Show notifications",
            description = "",
            category = "Island",
            featureKey = "Island",
            targetSettingHighlightKey = "island_show_notifications",
        )
        assertEquals(
            DeepLinkTarget.Feature(ISLAND_ELEMENTS_FEATURE_ID, "island_show_notifications"),
            source.searchTarget(),
        )
        assertEquals(
            DeepLinkTarget.Feature("Island", "island_max_items"),
            source.copy(targetSettingHighlightKey = "island_max_items").searchTarget(),
        )
        assertEquals(
            DeepLinkTarget.Shell(NeslandTab.ISLAND),
            source.copy(targetSettingHighlightKey = null).searchTarget(),
        )
    }
}
