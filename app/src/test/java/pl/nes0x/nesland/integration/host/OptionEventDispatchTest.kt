package pl.nes0x.nesland.integration.host

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.CardEvent
import pl.nes0x.islandkit.cards.configuration.CardEventFilter

class OptionEventDispatchTest {
    @Test
    fun emittedSwitchEventMatchesAutomationFilter() {
        var calls = 0
        dispatchOptionChange("quiet", true) { kind, key, gesture, actions, identifier, value ->
            calls++
            assertTrue(
                CardEventFilter(event = CardEvent.OPTION.wire, key = "quiet", identifier = "quiet")
                    .matches(kind, key, gesture, identifier),
            )
            assertEquals("callback", actions)
            assertEquals("true", value)
        }
        assertEquals(1, calls)
    }
}
