package pl.nes0x.nesland.integration.host

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.CardHaptics
import pl.nes0x.islandkit.cards.configuration.SurfaceButton
import pl.nes0x.nesland.haptics.IslandHapticOverride
import pl.nes0x.nesland.haptics.IslandHapticOverrideMode
import pl.nes0x.nesland.haptics.IslandHapticType

class CardHapticsMappingTest {
    @Test
    fun `missing card fields inherit the global settings`() {
        val overrides = mapOf("key" to "note", "text" to "hi").cardHapticOverrides()
        assertEquals(null, overrides.pill)
        assertEquals(null, overrides.line)
        assertEquals(null, overrides.card)
        assertEquals(null, overrides.longPress)
        assertEquals(null, overrides.background)
        assertEquals(null, overrides.button)
        assertEquals(null, overrides.switch)
    }

    @Test
    fun `default, disabled and custom wire values map to override layers`() {
        val overrides = mapOf(
            CardHaptics.PILL to "default",
            CardHaptics.LINE to "off",
            CardHaptics.CARD to "strong:35",
            CardHaptics.LONG to "subtle:80",
            CardHaptics.BACKGROUND to "off",
            CardHaptics.BUTTON to "click:100",
            CardHaptics.SWITCH to "default:50",
        ).cardHapticOverrides()
        assertNull(overrides.pill)
        assertEquals(IslandHapticOverride(IslandHapticOverrideMode.DISABLED), overrides.line)
        assertEquals(
            IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.STRONG, 0.35f),
            overrides.card,
        )
        assertEquals(
            IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.SUBTLE, 0.8f),
            overrides.longPress,
        )
        assertEquals(IslandHapticOverride(IslandHapticOverrideMode.DISABLED), overrides.background)
        assertEquals(
            IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.CLICK, 1f),
            overrides.button,
        )
        assertEquals(
            IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.DEFAULT, 0.5f),
            overrides.switch,
        )
    }

    @Test
    fun `button override falls back to card profile and can override it`() {
        val card = IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.TICK, 0.5f)
        assertEquals(card, buttonHapticOverride(SurfaceButton(label = "OK"), card))
        assertEquals(card, buttonHapticOverride(SurfaceButton(label = "OK", haptic = "default"), card))
        assertEquals(
            IslandHapticOverride(IslandHapticOverrideMode.DISABLED),
            buttonHapticOverride(SurfaceButton(label = "OK", haptic = "off"), card),
        )
        assertEquals(
            IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.RUMBLE, 0.7f),
            buttonHapticOverride(SurfaceButton(label = "OK", haptic = "rumble:70"), null),
        )
    }

    @Test
    fun `out of range custom intensity is clamped by the shared parser`() {
        val parsed = CardHaptics.parse("strong:999")
        assertEquals("custom", parsed.mode)
        assertEquals("strong", parsed.type)
        assertEquals(100, parsed.intensity)
        assertEquals(IslandHapticOverride(IslandHapticOverrideMode.CUSTOM, IslandHapticType.STRONG, 1f), parsed.toIslandOverride())
    }
}
