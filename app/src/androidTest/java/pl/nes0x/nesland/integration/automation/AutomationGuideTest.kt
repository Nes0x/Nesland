package pl.nes0x.nesland.integration.automation

import android.content.res.Configuration
import android.content.res.Resources
import androidx.test.platform.app.InstrumentationRegistry
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.api.IslandEventContract

class AutomationGuideTest {
    private fun resourcesFor(language: String): Resources {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val config = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) }
        return context.createConfigurationContext(config).resources
    }

    private fun guideFor(language: String): List<String> {
        val resources = resourcesFor(language)
        val guide = AutomationTemplates.all.single()
        return (listOf(guide.titleRes, guide.summaryRes) + guide.stepResources).map(resources::getString)
    }

    @Test
    fun guideNamesEverySupportedAutomationAppInBothLanguages() {
        listOf("en", "pl").forEach { language ->
            val text = guideFor(language).joinToString("\n")
            assertTrue(text.contains("Tasker"))
            assertTrue(text.contains("MacroDroid"))
            assertTrue(text.contains("Automate"))
            assertTrue(text.contains("Save") || text.contains("Zapisz"))
        }
    }

    @Test
    fun guideDoesNotUseTaskerOnlySaveLabel() {
        val text = guideFor("pl").joinToString("\n")
        assertFalse(text.contains("Zapisz w Taskerze"))
        assertFalse(text.contains("Save in Tasker"))
    }

    @Test
    fun guideExplainsIslandEventContractForOtherHosts() {
        listOf("en", "pl").forEach { language ->
            // Broadcast details are rendered separately from the numbered setup steps.
            val text = resourcesFor(language).getString(R.string.guide_broadcast, IslandEventContract.fields.joinToString(", "))
            assertEquals("pl.nes0x.nesland.action.ISLAND_EVENT", IslandEventContract.ACTION)
            assertTrue(IslandEventContract.fields.all(text::contains))
            assertTrue(text.contains("kind") && text.contains("gesture") && text.contains("value"))
        }
    }

    @Test
    fun guideDistinguishesNativeAppAccessFromIslandAccessInBothLanguages() {
        val english = guideFor("en").joinToString("\n")
        val polish = guideFor("pl").joinToString("\n")
        assertTrue(listOf("App action", "App state", "App event", "revoke").all(english::contains))
        assertTrue(listOf("Akcja aplikacji", "Stan aplikacji", "Event aplikacji", "cofnąć").all(polish::contains))
    }
}
