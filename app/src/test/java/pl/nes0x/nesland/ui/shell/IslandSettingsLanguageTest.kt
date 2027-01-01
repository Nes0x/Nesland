package pl.nes0x.nesland.ui.shell

import android.app.Application
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pl.nes0x.nesland.R
import pl.nes0x.nesland.learning.LEARN_SETTINGS_LINK
import pl.nes0x.nesland.playground.IslandPlayground

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class IslandSettingsLanguageTest {
    @Test
    @Config(qualifiers = "en")
    fun previousEnglishNamesStillOpenTheSameSettings() {
        checkSearch("Playground mode", "Learned sources and tracking")
    }

    @Test
    @Config(qualifiers = "pl")
    fun previousPolishNamesAlsoWorkWithoutAccents() {
        checkSearch("Tryb placu zabaw", "Wyuczone zrodla i sledzenie")
    }

    private fun checkSearch(previousPlayground: String, previousTracking: String) {
        val app = RuntimeEnvironment.getApplication()
        val entries = settingsIndex(app, emptyList())

        fun checkNames(title: Int, previous: String, target: DeepLinkTarget) {
            val current = app.getString(title)
            for (name in listOf(current, previous)) {
                assertTrue("Missing destination for $name", searchSettings(entries, name).any {
                    it.target == target && it.item.title == current
                })
            }
        }

        checkNames(R.string.playground_mode_title, previousPlayground,
            DeepLinkTarget.Shell(NeslandTab.ISLAND, IslandPlayground.SETTING))
        checkNames(R.string.learn_sources_title, previousTracking,
            DeepLinkTarget.Feature(ISLAND_ELEMENTS_FEATURE_ID, LEARN_SETTINGS_LINK))
    }
}
