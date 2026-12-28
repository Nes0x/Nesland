package pl.nes0x.nesland.config

import com.sameerasw.essentials.domain.registry.AppSettingsRegistry
import org.junit.Assert.*
import org.junit.Test

class NeslandBackupFilesTest {
    @Test fun fullRestoreKeepsExactLongsAndSkipsLocalStateBeforeAnyWrites() {
        val source = """{"essentials_prefs":{
            "large":{"type":"Long","value":9007199254740993},
            "low":{"type":"Long","value":-9223372036854775808},
            "flags":{"type":"StringSet","value":["","x","x"]},
            "weather_api_key_legacy":{"type":"String","value":"ignored"},
            "external_control_token":{"type":"String","value":"ignored"},
            "mac_battery_level":{"type":"Int","value":88}
        }}"""
        val values = requireNotNull(NeslandBackupFiles.full(source)).getValue("essentials_prefs")
        assertEquals(mapOf("large" to 9007199254740993L, "low" to Long.MIN_VALUE, "flags" to setOf("", "x")), values)
        assertNull(NeslandBackupFiles.full(source.replace("9007199254740993", "9223372036854775808")))
        assertNull(NeslandBackupFiles.full(source.replace("9007199254740993", "1.5")))
        assertNull(NeslandBackupFiles.full(source.replace("\"low\"", "\"large\"")))
        assertNull(NeslandBackupFiles.full("""{"essentials_prefs":{"external_control_token":{"type":"String","value":"x"}}}"""))
    }

    @Test fun boundedReadsRejectCorruptBytesAndAmbiguousKeys() {
        assertTrue(runCatching { PreferenceDocuments.read(byteArrayOf(0xc3.toByte(), 0x28).inputStream(), 2) }.isFailure)
        assertNull(PreferenceDocuments.read("abc".byteInputStream(), 2))
        assertEquals("abc", PreferenceDocuments.read("abc".byteInputStream(), 3))
        assertNull(NeslandBackupFiles.kind("""{"format":"nesland-config","schema":1,"schema":2}"""))
        assertNull(NeslandBackupFiles.kind("""{"essentials_prefs":{"x":{"type":"Int","value":2,"value":3}}}"""))
    }

    @Test fun distinguishesExistingNativeFormatsAndEssentialsFeature() {
        val full = """{"essentials_prefs":{"island_max_items":{"type":"Int","value":4}},"caffeinate_prefs":{}}"""
        assertEquals(BackupFileKind.FULL, NeslandBackupFiles.kind(full))
        val plan = requireNotNull(NeslandConfigs.snapshot(mapOf("island_max_items" to 4)))
        val personal = requireNotNull(NeslandConfigs.export(plan, "My settings", plan.defaultSectionIds))
        assertEquals(BackupFileKind.SELECTIVE, NeslandBackupFiles.kind(personal))
        assertNotNull(NeslandConfigs.parse(personal, emptyMap<String, Any>()))
        assertEquals(BackupFileKind.FEATURE, NeslandBackupFiles.kind("""{"format":"nesland-config","schema":1}"""))
        assertEquals(BackupFileKind.ESSENTIALS_FEATURE, NeslandBackupFiles.kind("""{"format":"essentials-config","schema":1}"""))
        assertEquals(personal, NeslandBackupFiles.readBounded(personal.byteInputStream()))
    }

    @Test fun fullRestoreChecksKnownStorageTypesWithoutRewritingPrivateValues() {
        val source = """{"essentials_prefs":{"island_max_items":{"type":"Boolean","value":false}}}"""
        assertNull(NeslandBackupFiles.full(source))
        val legacy = """{"essentials_prefs":{"island_max_width":{"type":"Int","value":180}}}"""
        assertEquals(180f, NeslandBackupFiles.full(legacy)?.get("essentials_prefs")?.get("island_max_width"))
    }

    @Test fun invalidFullBackupCannotReachDestructiveRestore() {
        listOf("{}", "[]", """{"essentials_prefs":{}}""", """{"essentials_prefs":{"x":{"type":"Int","value":"4"}}}""",
            """{"essentials_prefs":{"x":{"type":"Int","value":4.2}}}""",
            """{"essentials_prefs":{"x":{"type":"Int","value":2147483648}}}""",
            """{"essentials_prefs":{"x":{"type":"StringSet","value":["a",1]}}}""",
            """{"essentials_prefs":{"x":{"type":"Void","value":"a"}}}""",
            """{"other_prefs":{"x":{"type":"Boolean","value":true}}}""",
            """{"format":"unknown","essentials_prefs":{"x":{"type":"Boolean","value":true}}}""").forEach {
            assertNull(it, NeslandBackupFiles.kind(it))
        }
        assertNull(NeslandBackupFiles.kind("[".repeat(65) + "]".repeat(65)))
    }

    @Test fun oldBackupLinksResolveToSingleSaveOrLoadRow() {
        val registry = AppSettingsRegistry
        assertEquals(registry.BACKUP_EXPORT, registry.canonicalBackupKey(registry.BACKUP_PERSONAL_CONFIG))
        assertEquals(registry.BACKUP_IMPORT, registry.canonicalBackupKey(registry.BACKUP_IMPORT_PERSONAL_CONFIG))
        assertEquals(registry.BACKUP_IMPORT, registry.canonicalBackupKey(registry.ESSENTIALS_IMPORT))
        assertEquals(registry.BACKUP_EXPORT, registry.find(registry.BACKUP_PERSONAL_CONFIG)?.key)
        assertEquals(registry.BACKUP_IMPORT, registry.find(registry.ESSENTIALS_IMPORT)?.key)
        assertEquals(2, registry.ALL.count { it.key in setOf(registry.BACKUP_EXPORT, registry.BACKUP_IMPORT) })
        assertTrue(registry.ALL.none { it.key in setOf(registry.BACKUP_PERSONAL_CONFIG, registry.BACKUP_IMPORT_PERSONAL_CONFIG, registry.ESSENTIALS_IMPORT) })
    }
}
