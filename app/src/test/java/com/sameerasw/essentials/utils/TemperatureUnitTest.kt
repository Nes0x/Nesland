package com.sameerasw.essentials.utils

import android.app.Application
import com.google.gson.JsonPrimitive
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.configshare.SharedSettingSchema
import com.sameerasw.essentials.domain.registry.AppSettingsRegistry
import com.sameerasw.essentials.domain.registry.WhatsNewRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pl.nes0x.nesland.integration.automation.app.AppAutomationCatalog
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class TemperatureUnitTest {
    @Test fun explicitUnitConvertsAllCelsiusReadingsUsingDisplayLocale() {
        val polish = Locale.forLanguageTag("pl-PL")
        val fahrenheit = TemperatureFormatter(TemperatureUnit.Fahrenheit, polish, polish)
        val celsius = TemperatureFormatter(TemperatureUnit.Celsius, Locale.US, polish)
        assertEquals("98,6 °F", fahrenheit.format(37.0))
        assertEquals("32,0 °F", fahrenheit.format(0.0))
        assertEquals("-40,0 °F", fahrenheit.format(-40.0))
        assertEquals("37,0 °C", celsius.format(37.0))
        assertEquals("70 °F", fahrenheit.format(21.0, decimalPlaces = 0))
    }

    @Test fun systemUnitHonorsRegionalOverrideIndependentlyOfAppLanguage() {
        val fahrenheit = Locale.forLanguageTag("pl-PL-u-mu-fahrenhe")
        val celsius = Locale.forLanguageTag("en-US-u-mu-celsius")
        assertEquals("98.6 °F", TemperatureFormatter(TemperatureUnit.System, fahrenheit, Locale.US).format(37.0))
        assertEquals("37.0 °C", TemperatureFormatter(TemperatureUnit.System, celsius, Locale.US).format(37.0))
        assertEquals("37.0 °C", TemperatureFormatter(TemperatureUnit.System, Locale.UK, Locale.US).format(37.0))
        assertEquals("98.6 °F", TemperatureFormatter(TemperatureUnit.System, Locale.US, Locale.US).format(37.0))
    }

    @Test fun preferencePersistsAndIsValidatedForBackupAndAutomation() {
        val context = RuntimeEnvironment.getApplication()
        val settings = SettingsRepository(context)
        assertEquals(TemperatureUnit.System, settings.getTemperatureUnit())
        settings.setTemperatureUnit(TemperatureUnit.Fahrenheit)
        assertEquals(TemperatureUnit.Fahrenheit, SettingsRepository(context).getTemperatureUnit())
        assertTrue(SettingsRepository.isBackupKey(TemperatureUnit.KEY))
        val setting = AppAutomationCatalog.find(TemperatureUnit.KEY)!!
        for (unit in TemperatureUnit.entries) {
            assertEquals(unit.wire, SharedSettingSchema.clean(TemperatureUnit.KEY, JsonPrimitive(unit.wire)))
            assertEquals(unit.wire, setting.normalize(unit.wire))
        }
        assertNull(SharedSettingSchema.clean(TemperatureUnit.KEY, JsonPrimitive("unknown")))
        settings.putString(TemperatureUnit.KEY, "unknown")
        assertEquals(TemperatureUnit.System, settings.getTemperatureUnit())
        assertNotNull(AppSettingsRegistry.find(TemperatureUnit.KEY))
        val highlights = WhatsNewRegistry.highlightsAfter(62)
        assertTrue(WhatsNewRegistry.matchesSetting(highlights, WhatsNewRegistry.SETTINGS, TemperatureUnit.KEY))
    }
}
