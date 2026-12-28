package pl.nes0x.nesland.compatibility

import org.junit.Assert.*
import org.junit.Test

class CompatibilityServiceListTest {
    private val own = "pl.example.island/pl.example.island.Accessibility"
    private val short = "pl.example.island/.Accessibility"
    private val first = "com.example.reader/.Reader"
    private val second = "com.example.controls/com.example.controls.Service"
    private fun list(raw: String?) = checkNotNull(CompatibilityServiceList.parse(raw))

    @Test fun suspensionRequiresOwnAndExplicitSharedOptIn() {
        assertFalse(list(first).canSuspend(own, short, true))
        assertFalse(list("$first:$short").canSuspend(own, short, false))
        assertTrue(list("$first:$short").canSuspend(own, short, true))
        assertTrue(list(own).canSuspend(own, short, false))
    }

    @Test fun appendPreservesCurrentEntriesExactly() {
        val current = "$second:$first:"
        assertNull(list(current).appendOwn(own, short, false))
        assertEquals(current + own, list(current).appendOwn(own, short, true))
        assertEquals("$first:$own", list(first).appendOwn(own, short, true))
        assertEquals(own, list(null).appendOwn(own, short, false))
    }

    @Test fun alreadyEnabledOrUnrecognizedListsNeverProduceAWrite() {
        assertNull(list("$first:$own").appendOwn(own, short, true))
        assertNull(list("$first:$short").appendOwn(own, short, true))
        assertNull(CompatibilityServiceList.parse("$first:invalid"))
        assertNull(CompatibilityServiceList.parse("$first:com.example/.Bad Name"))
    }

    @Test fun waitForActualRemovalAndAbortOnForeignChanges() {
        val initial = list("$first:$short:$second")
        assertTrue(list("$second:$first").confirmsRemoval(initial, own, short))
        assertFalse(initial.confirmsRemoval(initial, own, short))
        assertFalse(list(first).confirmsRemoval(initial, own, short))
        assertFalse(list("$first:$second:$second").confirmsRemoval(initial, own, short))
        assertFalse(list(null).confirmsRemoval(list(own), own, short))
        assertTrue(list("").confirmsRemoval(list(own), own, short))
    }

    @Test fun acknowledgementRequiresBothSignalsAndRejectsChangeBackToTheSameList() {
        val initial = list("$first:$own")
        fun evaluate(changes: Long, connected: Boolean, current: CompatibilityServiceList? = list(first)) =
            initial.observedRemoval(current, own, short, changes, connected)
        assertEquals(CompatibilityServiceList.Removal.Waiting, evaluate(0, false))
        assertEquals(CompatibilityServiceList.Removal.Waiting, evaluate(1, true))
        assertEquals(CompatibilityServiceList.Removal.Confirmed, evaluate(1, false))
        assertEquals(CompatibilityServiceList.Removal.Conflict, evaluate(2, false))
        assertEquals(CompatibilityServiceList.Removal.Conflict, evaluate(1, false, null))
        assertEquals(CompatibilityServiceList.Removal.Conflict, evaluate(1, false, list(second)))
    }

    @Test fun snapshotsDetectEvenAnOrderingOrFormattingChange() {
        assertEquals(list("$first:$second"), list("$first:$second"))
        assertNotEquals(list("$first:$second"), list("$second:$first"))
        assertNotEquals(list("$first:$second"), list("$first:$second:"))
        assertNotEquals(list(null), list(""))
    }
}
