package com.sameerasw.essentials.ui.features.display

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import com.sameerasw.essentials.island.model.PROVIDER_RULE_GROUP
import pl.nes0x.nesland.R
import org.junit.Test

class IslandSourceAvailabilityTest {
    private val ready = IslandSourcePrerequisites(
        callAccess = true,
        calendarAccess = true,
        bluetoothAccess = true,
        notificationAccess = true,
        travelEnabled = true,
        consciousGateEnabled = true,
        caffeinateRunning = true,
    )

    @Test fun onlyConfiguredSourcesBecomeActive() {
        assertEquals(setOf("battery", "media"), IslandSourceAvailability.active(setOf("battery", "media"), ready))
    }

    @Test fun unavailablePermissionsDoNotMakeSourcesActive() {
        val configured = setOf("calls", "calendar", "devices", "notifications", "live_updates", "timer", "navigation", "battery", "media")
        val missing = ready.copy(callAccess = false, calendarAccess = false, bluetoothAccess = false, notificationAccess = false)
        assertEquals(setOf("battery", "media"), IslandSourceAvailability.active(configured, missing))
    }

    @Test fun unavailableToolsDoNotMakeTheirSourcesActive() {
        val configured = setOf("travel", "conscious_gate", "caffeinate", "media", "notifications")
        val idle = ready.copy(travelEnabled = false, consciousGateEnabled = false, caffeinateRunning = false)
        assertEquals(setOf("media", "notifications"), IslandSourceAvailability.active(configured, idle))
        assertEquals(configured, IslandSourceAvailability.active(configured, ready))
        assertEquals(setOf("travel", "caffeinate", "conscious_gate"), idle.disabledTools)
        assertTrue(ready.disabledTools.isEmpty())
    }

    @Test fun providerRuleGroupReflectsActualVisibleVerifiedProviders() {
        val providers = listOf(
            RuleSourceProvider("provider:one", "One", false),
            RuleSourceProvider("provider:two", "Two", true),
        )
        val selection = IslandSourceSelection(setOf("battery"), providers)
        assertEquals(setOf("battery", "provider:two"), selection.activeIds)
        assertEquals(setOf("battery", PROVIDER_RULE_GROUP), selection.activeRuleGroups)
        assertEquals(setOf("battery"), selection.copy(providers = providers.take(1)).activeRuleGroups)
        assertEquals(setOf("battery"), selection.copy(providers = null).activeRuleGroups)
    }

    @Test fun sourceOptionsKeepAllFirstAndInactiveUnknownRowsSelectable() {
        val options = sourceSelectionOptions(
            linkedMapOf(
                "" to "All",
                "battery" to "Battery",
                "time" to "Clock",
                "unknown" to "Archived source",
                PROVIDER_RULE_GROUP to "Providers",
            ),
            activeIds = setOf("time", PROVIDER_RULE_GROUP),
        )
        assertEquals(listOf("", "time", PROVIDER_RULE_GROUP, "unknown", "battery"), options.map { it.value })
        assertNull(options.first().section)
        assertEquals(R.drawable.rounded_checklist_24, options.first().iconRes)
        assertEquals(R.string.island_sources_active, options[1].section?.titleRes)
        assertEquals(R.string.island_sources_inactive, options[3].section?.titleRes)
        assertTrue(options[3].section?.subdued == true)
        assertTrue(options.all { it.enabled && it.iconRes != null })
    }
}