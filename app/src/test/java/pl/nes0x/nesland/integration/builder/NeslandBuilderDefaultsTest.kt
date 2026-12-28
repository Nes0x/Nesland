package pl.nes0x.nesland.integration.builder

import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules

class NeslandBuilderDefaultsTest {
    @Test fun lineHintsUseFlagAliasesAndRealActionsOnly() {
        val fresh = NeslandBuilderDefaults.freshFields("item")
        assertEquals(fresh, NeslandBuilderDefaults.missingTemplateFields("item", mapOf("peek" to "0", "text" to "peek")))
        assertEquals(fresh, NeslandBuilderDefaults.missingTemplateFields("item", mapOf("peek" to "Nie", "data" to "a+peek")))
        assertTrue(NeslandBuilderDefaults.missingTemplateFields("item", mapOf("long_press" to "callback,PEEK")).isEmpty())
        assertTrue(NeslandBuilderDefaults.missingTemplateFields("item", mapOf("exp_buttons" to "Show=@peek")).isEmpty())
        assertTrue(NeslandBuilderDefaults.missingTemplateFields("item", mapOf("peek" to "%flag")).isEmpty())
    }

    @Test fun freshItemsExplicitlyDisableLineInPayload() {
        val fields = NeslandBuilderDefaults.freshFields("item")
        assertEquals("false", fields["line_visible"])
        val rules = BuilderRules("item", fields, true)
        assertFalse(rules.line)
        assertEquals("false", rules.payload()["line_visible"])
    }

    @Test fun otherElementKindsDoNotReceiveUnrelatedField() {
        for (mode in listOf("brief", "option", "attach", "action")) {
            assertTrue(NeslandBuilderDefaults.freshFields(mode).isEmpty())
        }
    }

    @Test fun templatesWithoutLineUseNativeDefaultButIntentionalLinesRemain() {
        assertEquals(mapOf("line_visible" to "false"), NeslandBuilderDefaults.missingTemplateFields("item", mapOf("text" to "Note")))
        assertTrue(NeslandBuilderDefaults.missingTemplateFields("item", mapOf("line_start" to "Battery")).isEmpty())
        assertTrue(NeslandBuilderDefaults.missingTemplateFields("item", mapOf("peek" to "true")).isEmpty())
        assertTrue(NeslandBuilderDefaults.missingTemplateFields("item", mapOf("line_visible" to "true")).isEmpty())
        // Imported and saved drafts continue to use their existing explicit or omitted field.
        assertTrue(BuilderRules("item", emptyMap(), true).line)
    }
}
