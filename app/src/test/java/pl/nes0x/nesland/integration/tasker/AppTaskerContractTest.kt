package pl.nes0x.nesland.integration.tasker

import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.taskerislandintegration.tasker.TaskerEventBuffer

class AppTaskerContractTest {
    @Test
    fun appBlocksUseSeparateStableActivityAndOperationNames() {
        assertEquals("nesland_app_block", AppTaskerFields.BLOCK)
        assertEquals(AppTaskerBlock.ACTION, AppTaskerBlock.fromWire("action"))
        assertEquals(AppTaskerBlock.STATE, AppTaskerBlock.fromWire("state"))
        assertEquals(AppTaskerBlock.EVENT, AppTaskerBlock.fromWire("event"))
        assertNull(AppTaskerBlock.fromWire("IslandAction"))
        assertEquals("pl.nes0x.nesland.integration.tasker.EditAppAction", AppTaskerBlock.ACTION.activity)
        assertTrue(AppTaskerOperation.READ.supports(AppTaskerBlock.ACTION))
        assertTrue(AppTaskerOperation.TOGGLE.supports(AppTaskerBlock.ACTION))
        assertFalse(AppTaskerOperation.TOGGLE.supports(AppTaskerBlock.STATE))
        assertFalse(AppTaskerOperation.SET.supports(AppTaskerBlock.EVENT))
        assertFalse(AppTaskerOperation.ANY.supports(AppTaskerBlock.STATE))
    }

    @Test
    fun settingsStateAndEventFiltersAreExactAndInterpretFalseAsAValue() {
        val change = AppSettingChange("island.visible", "true", "false")
        val restored = AppSettingChange.fromFields(change.fields())
        assertEquals(change, restored)
        assertTrue(change.matches("", AppTaskerOperation.ANY, null))
        assertTrue(change.matches("island.visible", AppTaskerOperation.EQUALS, "false"))
        assertFalse(change.matches("island.visible", AppTaskerOperation.EQUALS, "true"))
        assertFalse(change.matches("unrelated", AppTaskerOperation.ANY, null))
        assertTrue(AppTaskerOperation.NOT_EQUALS.matches("false", "true"))
        assertNull(AppSettingChange.fromFields(mapOf(AppTaskerFields.SETTING to "island.visible")))
    }

    @Test
    fun nonMatchingProfileDoesNotConsumeAnAppEventAndOldEventsExpire() {
        var now = 0L
        val pending = TaskerEventBuffer(2, { now }) { _, _ -> }
        val change = AppSettingChange("appearance.theme", "light", "dark")
        val nonce = pending.add(change.fields())
        fun query(setting: String): AppSettingChange? = pending[nonce]
            ?.let { AppSettingChange.fromFields(it) }
            ?.takeIf { it.matches(setting, AppTaskerOperation.ANY, null) }

        assertNull(query("another.setting"))
        assertEquals(change, query("appearance.theme"))
        assertEquals(change, query("appearance.theme"))
        now = 60_001L
        assertNull(query("appearance.theme"))
    }

    @Test
    fun appCredentialComparisonRejectsMissingDifferentAndOversizedCredentials() {
        assertTrue(AppAutomationAccess.tokensMatch("app-scope-key", "app-scope-key"))
        assertFalse(AppAutomationAccess.tokensMatch("app-scope-key", "island-scope-key"))
        assertFalse(AppAutomationAccess.tokensMatch("app-scope-key", null))
        assertFalse(AppAutomationAccess.tokensMatch("app-scope-key", "x".repeat(257)))
    }
}
