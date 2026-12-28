package pl.nes0x.nesland.integration.tasker

import pl.nes0x.taskerislandintegration.tasker.TaskerEventBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.CardEventFilter
import pl.nes0x.taskerislandintegration.tasker.TaskerBlockType

class NeslandTaskerProtocolTest {
    @Test
    fun eventCanBeQueriedByMultipleProfilesEvenWhenFirstFilterDoesNotMatch() {
        val pending = TaskerEventBuffer(32, { 0L }) { _, _ -> }
        val nonce = pending.add(mapOf("kind" to "item", "key" to "timer", "gesture" to "button", "id" to "start"))
        val firstFilter = CardEventFilter(event = "button", key = "unrelated")
        val matchingFilter = CardEventFilter(event = "button", key = "timer")

        fun query(filter: CardEventFilter): Map<String, String>? = pending[nonce]?.takeIf {
            filter.matches(
                actualKind = it.getValue("kind"),
                actualKey = it.getValue("key"),
                gesture = it.getValue("gesture"),
                actualIdentifier = it.getValue("id"),
            )
        }

        assertNull(query(firstFilter))
        assertEquals("start", query(matchingFilter)?.get("id"))
        assertEquals("start", query(matchingFilter)?.get("id"))
    }

    @Test
    fun pendingEventsRemainBounded() {
        val pending = TaskerEventBuffer(32, { 0L }) { _, _ -> }
        val first = pending.add(mapOf("key" to "first"))
        repeat(32) { pending.add(mapOf("key" to it.toString())) }
        assertNull(pending[first])
    }

    @Test
    fun migratedOutputPrefixDoesNotChangeNewNativeBlocks() {
        assertEquals("ti_", NeslandTaskerProtocol.outputPrefix(true))
        assertEquals("nesland_", NeslandTaskerProtocol.outputPrefix(false))
    }

    @Test
    fun falseStateIsUnsatisfiedButFalseQueryIsStillReturned() {
        assertNull(taskerQueryValue(TaskerBlockType.STATE, "false"))
        assertEquals("true", taskerQueryValue(TaskerBlockType.STATE, "true"))
        assertEquals("false", taskerQueryValue(TaskerBlockType.QUERY, "false"))
    }
}
