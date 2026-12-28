package pl.nes0x.nesland.migration

import com.sameerasw.essentials.domain.configshare.ConfigParseError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EssentialsMigrationTest {
    @Test
    fun fullBackupImportsOnlyCompatiblePrimaryPreferences() {
        val backup = """
            {
              "essentials_prefs": {
                "island_chips":{"type":"Boolean","value":true},
                "island_camera_size@1080x2400":{"type":"Float","value":0.8},
                "duo_use_material_you":{"type":"Boolean","value":false},
                "icon_wifi_visible":{"type":"Boolean","value":false},
                "island_enabled":{"type":"Boolean","value":true},
                "island_display_rules_v1":{"type":"String","value":"private"},
                "external_control_token":{"type":"String","value":"secret"},
                "island_not_a_real_pref":{"type":"Boolean","value":true},
                "icon_unknown_visible":{"type":"Boolean","value":true},
                "island_max_items":{"type":"String","value":6},
                "island_notif_durations":{"type":"String","value":"{}"}
              },
              "diy_automations_prefs":{
                "island_chips":{"type":"Boolean","value":false}
              }
            }
        """.trimIndent()
        val plan = (EssentialsMigration.parse(backup, emptyMap<String, Any>()) as MigrationReadResult.Success).plan
        assertTrue(plan.isFullBackup)
        assertEquals(4, plan.sections.sumOf { it.count })
        assertEquals(8, plan.ignoredCount)
        assertEquals(setOf("Island", "Duo", "Statusbar icons"), plan.sections.map { it.featureId }.toSet())
        val device = plan.sections.single { it.id == "Island:device" }
        assertFalse(device.defaultSelected)
        assertFalse(device.id in plan.defaultSectionIds)
        val all = EssentialsMigration.validatedSelection(plan, plan.sections.mapTo(mutableSetOf()) { it.id }, emptyMap<String, Any>())
            .entriesBySection.values.flatMap { it.entries }.associate { it.key to it.value }
        assertEquals(true, all["island_chips"])
        assertEquals(false, all["duo_use_material_you"])
        assertEquals(false, all["icon_wifi_visible"])
        assertEquals(0.8f, all["island_camera_size@1080x2400"])
        assertEquals(4, all.size)
    }

    @Test
    fun featureExportUsesSameValidationAndDoesNotMutateLocalSettings() {
        val local = mutableMapOf<String, Any>("island_chips" to false, "local_token" to "preserve")
        val backup = """
            {"format":"essentials-config","schema":1,"feature":"Island",
             "data":{
               "island_chips":{"type":"Boolean","value":true},
               "island_max_items":{"type":"Int","value":12},
               "island_display_rules_v1":{"type":"String","value":"private"}
             }}
        """.trimIndent()
        val result = EssentialsMigration.parse(backup, local) as MigrationReadResult.Success
        val plan = result.plan
        assertFalse(plan.isFullBackup)
        assertEquals(1, plan.ignoredCount)
        assertEquals(false, local["island_chips"])
        val selected = EssentialsMigration.validatedSelection(plan, plan.defaultSectionIds, local)
        val values = selected.entriesBySection.values.flatMap { it.entries }.associate { it.key to it.value }
        assertEquals(true, values["island_chips"])
        assertEquals(6, values["island_max_items"])
        assertFalse(values.containsKey("local_token"))
        assertTrue(EssentialsMigration.validatedSelection(plan, emptySet(), local).entriesBySection.isEmpty())
        assertEquals("preserve", local["local_token"])
    }

    @Test
    fun applyPlanRechecksPreferenceTypesAndSelectedSections() {
        val backup = """
            {"format":"essentials-config","schema":1,"feature":"Island",
             "data":{
               "island_chips":{"type":"Boolean","value":true},
               "island_camera_size@1080x2400":{"type":"Float","value":0.8}
             }}
        """.trimIndent()
        val plan = (EssentialsMigration.parse(backup, emptyMap<String, Any>()) as MigrationReadResult.Success).plan
        val local = mapOf<String, Any>("island_chips" to "wrong local type")
        assertTrue(EssentialsMigration.validatedSelection(plan, plan.defaultSectionIds, local).entriesBySection.isEmpty())
        val selected = EssentialsMigration.validatedSelection(plan, setOf("Island:device", "unrecognized:section"), local)
        assertEquals(setOf("Island:device"), selected.sectionIds)
        assertEquals(0.8f, selected.entriesBySection.getValue("Island:device")["island_camera_size@1080x2400"])
    }

    @Test
    fun rejectsInvalidUnknownAndNewerDocuments() {
        fun error(text: String) = (EssentialsMigration.parse(text, emptyMap<String, Any>()) as MigrationReadResult.Failure).error
        assertEquals(ConfigParseError.INVALID, error("[]"))
        assertEquals(ConfigParseError.INVALID, error("""{"format":"nesland-config","schema":1,"feature":"Island","data":{}}"""))
        assertEquals(ConfigParseError.NEWER_SCHEMA, error("""{"format":"essentials-config","schema":2,"feature":"Island","data":{}}"""))
        assertEquals(ConfigParseError.INVALID, error("[".repeat(65) + "0" + "]".repeat(65)))
        assertEquals(ConfigParseError.EMPTY, error("""{"essentials_prefs":{"island_enabled":{"type":"Boolean","value":true}}}"""))
    }
}
