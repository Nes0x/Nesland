package pl.nes0x.nesland.integration.host

import com.sameerasw.essentials.island.model.IslandPresentationAction
import com.sameerasw.essentials.island.model.IslandPresentationCommand
import com.sameerasw.essentials.island.model.IslandPresentationSources
import pl.nes0x.islandkit.cards.configuration.CardCommand
import org.junit.Assert.*
import org.junit.Test

class NativeIslandActionsTest {
    @Test fun oldCommandsNeverMatchNativeCatalog() {
        CardCommand.entries.forEach { action ->
            assertNull(NativeIslandActions.action(mapOf(CardCommand.FIELD to action.wire)))
        }
    }

    @Test fun nativeCommandRequiresAnExplicitValidTarget() {
        val fields = mapOf(CardCommand.FIELD to IslandPresentationAction.HIDE.wire)
        assertNull(NativeIslandActions.parse(fields))
        assertNull(NativeIslandActions.parse(fields + (NativeIslandActions.SOURCE_FIELD to "")))
        assertNull(NativeIslandActions.parse(fields + (NativeIslandActions.SOURCE_FIELD to "*")))
        assertNull(NativeIslandActions.parse(fields + (NativeIslandActions.SOURCE_FIELD to "provider:external")))
        val command = IslandPresentationCommand(IslandPresentationAction.HIDE, IslandPresentationSources.ALL_ELEMENTS)
        assertEquals(command, NativeIslandActions.parse(NativeIslandActions.configuration(command)))
        assertNull(NativeIslandActions.parse(NativeIslandActions.configuration(command) + ("kind" to "item")))
    }

    @Test fun specificSourceAndDurationRoundTripAndCannotBeBroadened() {
        val command = IslandPresentationCommand(IslandPresentationAction.PEEK, "media", 2_500)
        val fields = NativeIslandActions.configuration(command)
        assertEquals(command, NativeIslandActions.parse(fields))
        assertNull(NativeIslandActions.parse(fields + (NativeIslandActions.PEEK_FIELD to "100000")))
        assertNull(NativeIslandActions.parse(fields + (NativeIslandActions.SOURCE_FIELD to IslandPresentationSources.ALL_BUILT_IN)))
    }
}