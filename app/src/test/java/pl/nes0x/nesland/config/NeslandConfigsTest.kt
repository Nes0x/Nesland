package pl.nes0x.nesland.config

import com.sameerasw.essentials.domain.StatusBarIconRegistry
import com.sameerasw.essentials.domain.configshare.SharedSettingSchema
import org.junit.Assert.*
import org.junit.Test

class NeslandConfigsTest {
    @Test fun minimalUsesOnlyRequestedBuiltInSourcesAndHidesSupportedIcons() {
        val values = NeslandConfigs.presetValues(NeslandPreset.MINIMAL)
        assertEquals(true, values["island_show_time_battery"])
        assertEquals(true, values["island_show_battery"])
        assertEquals(true, values["island_show_notifications"])
        assertEquals(false, values["island_show_media"])
        assertEquals(false, values["island_show_navigation"])
        assertEquals(true, values["island_hide_live_updates"])
        StatusBarIconRegistry.ALL_ICONS.forEach { assertEquals(false, values[it.preferencesKey]) }
        assertTrue(values.keys.all { SharedSettingSchema.specOf(it) != null })
        assertFalse(values.containsKey("island_enabled"))
        assertFalse(values.containsKey("status_bar_icon_control_enabled"))
    }

    @Test fun minimalPreviewKeepsTheActualRequestedConfigurableKeys() {
        val values = NeslandConfigs.presetValues(NeslandPreset.MINIMAL)
        val plan = requireNotNull(NeslandConfigs.snapshot(values))
        val selected = plan.sections.filter { it.id in plan.defaultSectionIds }.flatMap { it.entries.entries }
            .associate { it.key to it.value }
        assertEquals(true, selected["island_show_time_battery"])
        assertEquals(true, selected["island_show_battery"])
        assertEquals(true, selected["island_show_notifications"])
        assertEquals(false, selected["island_show_media"])
        assertEquals(true, selected["hide_system_icons"])
        assertEquals(true, selected["hide_clock"])
        assertEquals(true, selected["hide_notification_icons"])
    }

    @Test fun namedSelectiveConfigRoundTripsWithoutCredentials() {
        val plan = NeslandConfigs.snapshot(mapOf(
            "island_show_time_battery" to true,
            "island_max_items" to 4,
            "external_api_token" to "SECRET",
            "island_enabled" to true,
            "icon_fake_visible" to false,
        ))!!
        val section = plan.sections.single { it.entries.containsKey("island_max_items") }
        val text = NeslandConfigs.export(plan, "My configuration", setOf(section.id))!!
        assertFalse(text.contains("SECRET"))
        assertFalse(text.contains("island_enabled"))
        assertFalse(text.contains("icon_fake_visible"))
        val restored = NeslandConfigs.parse(text, emptyMap<String, Any>())!!
        assertEquals(setOf("island_max_items"), restored.sections.flatMap { it.entries.keys }.toSet())
    }

    @Test fun foreignOrUnknownFormatAndUnknownOnlyKeysAreRejected() {
        assertNull(NeslandConfigs.parse("""{"format":"other","schema":1,"data":{}}""", emptyMap<String, Any>()))
        assertNull(NeslandConfigs.parse("""{"format":"nesland-personal-config","schema":2,"data":{}}""", emptyMap<String, Any>()))
        assertNull(NeslandConfigs.parse("""{"format":"nesland-personal-config","schema":1,"data":{"token":{"type":"String","value":"secret"}}}""", emptyMap<String, Any>()))
    }

    @Test fun presetPreviewUsesTheSameSourceFlagsAndLimitsAsTheAppliedConfiguration() {
        NeslandPreset.entries.forEach { preset ->
            val config = NeslandConfigs.presetValues(preset)
            val example = presetIslandExample(preset)
            assertEquals(config["island_show_time_battery"], example.elements.time)
            assertEquals(config["island_show_battery"], example.elements.battery)
            assertEquals(config["island_show_media"], example.elements.media)
            assertEquals(config["island_brief_enabled"], example.elements.overview)
            assertEquals(config["island_show_notifications"], example.notifications)
            assertEquals(config["island_show_network"], example.network)
            assertEquals(config["island_max_items"], example.maxItems)
            assertEquals(config["island_show_navigation"], example.navigation)
            assertEquals(config["island_show_calendar"], example.calendar)
            assertEquals(config["island_show_alarm"], example.alarm)
            assertEquals(config["island_show_signal"], example.signal)
            assertEquals(config["island_show_sound_mode"], example.sound)
        }
        assertFalse(presetIslandExample(NeslandPreset.MINIMAL).elements.media)
        assertTrue(presetIslandExample(NeslandPreset.ACTIVE).network)
    }
}
