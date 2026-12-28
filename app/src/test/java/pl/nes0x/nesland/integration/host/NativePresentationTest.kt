package pl.nes0x.nesland.integration.host

import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.state.Cancellable
import com.sameerasw.essentials.island.state.IslandController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules

class NativePresentationTest {
    @Test
    fun explicitValuesOverrideSourceDefaultsButNeverGlobalGates() {
        val explicit = NativePresentation.fromConfiguration(mapOf("nesland_capsule" to "off", "nesland_bubble" to "on"))
        assertEquals(NativePresentation.Resolved(false, true), explicit.resolve(true, false, true, true))
        assertEquals(NativePresentation.Resolved(false, false), explicit.resolve(true, true, false, false))
        val inherit = NativePresentation.fromConfiguration(mapOf("nesland_capsule" to "inherit"))
        assertNull(inherit.capsuleOverride)
        assertNull(inherit.bubbleOverride)
        assertEquals(NativePresentation.Resolved(true, false), inherit.resolve(true, false, true, true))
    }

    @Test
    fun nativeFieldsSurvivePayloadIncludingExplicitResetWithoutChangingSharedSchemas() {
        val input = mapOf("key" to "sample", "text" to "Sample", "nesland_capsule" to "inherit", "nesland_bubble" to "off")
        listOf("item", "option").forEach { mode ->
            val native = BuilderRules(mode, input, nativePresentationEnabled = true).payload()
            assertEquals("inherit", native["nesland_capsule"])
            assertEquals("off", native["nesland_bubble"])
            assertFalse(BuilderRules(mode, input).payload().containsKey("nesland_capsule"))
        }
        assertFalse(BuilderRules("brief", input, nativePresentationEnabled = true).payload().containsKey("nesland_bubble"))
    }

    @Test
    fun resolvedAutomationValuesAndUnresolvedPreviewFollowSamePolicy() {
        for ((value, expected) in listOf("true" to true, "1" to true, "false" to false, "0" to false)) {
            val result = NativePresentation.fromConfiguration(mapOf("nesland_capsule" to value, "nesland_bubble" to value))
            assertEquals(expected, result.capsuleOverride)
            assertEquals(expected, result.bubbleOverride)
        }
        val unresolved = mapOf("nesland_capsule" to "%CAPSULE", "nesland_bubble" to "%BUBBLE")
        val payload = BuilderRules("item", unresolved, true).payload()
        assertEquals("%CAPSULE", payload["nesland_capsule"])
        assertEquals("%BUBBLE", payload["nesland_bubble"])
        assertEquals(NativePresentation.Resolved(true, false),
            NativePresentation.fromConfiguration(payload).resolve(true, false, true, true))
    }

    @Test
    fun controllerHonorsPerElementChoicesAndSourceFallback() {
        val controller = IslandController({ _, _ -> Cancellable {} })
        controller.chipsEnabled = true
        controller.secondaryBubbleEnabled = true
        fun item(key: String, chip: Boolean?, bubble: Boolean?) = IslandItem(
            key = key,
            priority = 30,
            placement = CompactPlacement.Dynamic,
            compact = listOf(CompactCell("$key.icon") {}),
            priorityGroup = CARD_PLUGIN_ID,
            chipOverride = chip,
            bubbleOverride = bubble,
        )
        controller.setVisibilityRules(true, false, emptyMap(), emptyMap(), mapOf(CARD_PLUGIN_ID to true))
        controller.setBubbledSources(setOf(CARD_PLUGIN_ID))
        controller.setItems("source", listOf(item("off", false, false), item("inherit", null, null), item("on", true, true)))
        val state = controller.state.value
        assertFalse(state.items.getValue("off").chip)
        assertTrue(state.items.getValue("inherit").chip)
        assertTrue(state.items.getValue("on").chip)
        assertTrue(state.sideBubble?.icons?.any { it.key == "inherit" } == true)
        assertFalse(state.sideBubble?.icons?.any { it.key == "off" } == true)
    }
}
