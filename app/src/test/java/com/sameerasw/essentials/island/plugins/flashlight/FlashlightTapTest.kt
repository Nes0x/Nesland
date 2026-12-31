package com.sameerasw.essentials.island.plugins.flashlight

import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.model.FlashlightTap
import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.nesland.integration.automation.app.AppAutomationCatalog

class FlashlightTapTest {
    @Test fun defaultAndUnknownPreferencesPreserveExpansion() {
        assertEquals(FlashlightTap.EXPAND, FlashlightTap.fromWire(null))
        assertEquals(FlashlightTap.EXPAND, FlashlightTap.fromWire("unknown"))
        FlashlightTap.entries.forEach { assertEquals(it, FlashlightTap.fromWire(it.wire)) }
    }

    @Test fun directTurnOffNeverBecomesEffectiveWithoutNativeControl() {
        assertEquals(FlashlightTap.TURN_OFF, FlashlightTap.TURN_OFF.effective(true))
        assertEquals(FlashlightTap.EXPAND, FlashlightTap.TURN_OFF.effective(false))
        assertEquals(FlashlightTap.QUICK_SETTINGS, FlashlightTap.QUICK_SETTINGS.effective(false))
    }

    @Test fun privilegedOffIsASeparateExplicitPreference() {
        assertEquals(FlashlightTap.EXPAND, FlashlightTap.TURN_OFF.effective(false, true))
        assertEquals(FlashlightTap.PRIVILEGED_TURN_OFF, FlashlightTap.PRIVILEGED_TURN_OFF.effective(false, true))
        assertEquals(FlashlightTap.EXPAND, FlashlightTap.PRIVILEGED_TURN_OFF.effective(false, false))
        assertEquals(FlashlightTap.TURN_OFF, FlashlightTap.PRIVILEGED_TURN_OFF.effective(true, true))
    }

    @Test fun sensitiveTapOptInStaysDeviceLocal() {
        assertFalse(SettingsRepository.isBackupKey(FlashlightTap.KEY))
        assertNull(AppAutomationCatalog.find(FlashlightTap.KEY))
    }
}
