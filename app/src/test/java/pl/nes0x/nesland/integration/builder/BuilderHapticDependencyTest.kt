package pl.nes0x.nesland.integration.builder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.nes0x.nesland.R
import pl.nes0x.nesland.haptics.IslandHapticCapabilities
import pl.nes0x.nesland.haptics.islandHapticUnavailableReason

class BuilderHapticDependencyTest {
    @Test
    fun hardwareUnavailableTakesPriorityOverDisabledSystemFeedback() {
        assertEquals(
            R.string.island_haptics_no_vibrator,
            islandHapticUnavailableReason(IslandHapticCapabilities(hasVibrator = false, systemHapticsEnabled = false)),
        )
    }

    @Test
    fun disabledSystemFeedbackBlocksEntry() {
        assertEquals(
            R.string.island_haptics_system_disabled_desc,
            islandHapticUnavailableReason(IslandHapticCapabilities(systemHapticsEnabled = false)),
        )
    }

    @Test
    fun enabledFeedbackWithoutAmplitudeControlStillAllowsConfiguration() {
        assertNull(islandHapticUnavailableReason(IslandHapticCapabilities(hasAmplitudeControl = false)))
    }
}