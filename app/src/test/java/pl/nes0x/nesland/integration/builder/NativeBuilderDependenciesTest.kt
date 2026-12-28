package pl.nes0x.nesland.integration.builder

import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules

class NativeBuilderDependenciesTest {
    private val compact = mapOf("line_visible" to "false", "expanded" to "false")
    private val base = NativeBuilderCapabilities(line = false, brief = false, globalHold = false, haptics = true)

    @Test
    fun customHoldRemainsUsableWithoutGlobalInterception() {
        assertFalse(base.compactHoldConflict(BuilderRules("item", compact)))
    }

    @Test
    fun compactOnlyHoldIsInterceptedByBriefOrCustomGlobalAction() {
        assertTrue(base.copy(brief = true).compactHoldConflict(BuilderRules("item", compact)))
        assertTrue(base.copy(globalHold = true).compactHoldConflict(BuilderRules("item", compact)))
    }

    @Test
    fun otherPossiblePresentationsOrPartialUpdatesKeepHoldEditable() {
        val blocked = base.copy(brief = true)
        assertFalse(blocked.compactHoldConflict(BuilderRules("item", compact + ("expanded" to "true"))))
        assertFalse(blocked.copy(line = true).compactHoldConflict(BuilderRules("item", compact + ("line_visible" to "true"))))
        assertFalse(blocked.compactHoldConflict(BuilderRules("item", compact + ("line_visible" to "true"))))
        assertFalse(blocked.compactHoldConflict(BuilderRules("item", compact + ("merge" to "true"))))
        assertFalse(blocked.compactHoldConflict(BuilderRules("item", compact + ("expanded" to "%expanded"))))
        assertFalse(blocked.compactHoldConflict(BuilderRules("brief", emptyMap())))
    }

    @Test
    fun disabledLineChangesOnlyEffectivePreview() {
        val draft = mapOf("line_visible" to "true", "line_start" to "hello", "peek" to "true", "text" to "pill")
        val preview = nativeBuilderPreviewConfiguration("item", draft, false)
        assertEquals("false", preview["line_visible"])
        assertEquals("false", preview["peek"])
        assertEquals("hello", preview["line_start"])
        assertEquals("true", draft["line_visible"])
        assertEquals("true", draft["peek"])
        assertSame(draft, nativeBuilderPreviewConfiguration("item", draft, true))
        assertSame(draft, nativeBuilderPreviewConfiguration("brief", draft, false))
    }
}
