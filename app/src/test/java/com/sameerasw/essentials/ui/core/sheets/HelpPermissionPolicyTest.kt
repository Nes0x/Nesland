package com.sameerasw.essentials.ui.core.sheets

import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.nesland.R

class HelpPermissionPolicyTest {
    @Test
    fun ruleSimulationRequiresNoLivePermissions() {
        val permissions = HelpPermissionPolicy.forRulePage(R.string.island_rule_check)
        assertTrue(permissions.required.isEmpty())
        assertTrue(permissions.optional.isEmpty())
    }

    @Test
    fun dailyOverviewKeepsSectionOnlyPermissionsOptional() {
        val permissions = HelpPermissionPolicy.forRulePage(R.string.island_settings_daily_summary)
        assertEquals(listOf("ACCESSIBILITY"), permissions.required)
        assertTrue("READ_CALENDAR" in permissions.optional)
        assertTrue("LOCATION" in permissions.optional)
        assertTrue("NOTIFICATION_LISTENER" in permissions.optional)
    }

    @Test
    fun sourcePermissionsAreLimitedToActualSource() {
        val native = HelpPermissionPolicy.forSource("nesland_cards")
        assertEquals(listOf("ACCESSIBILITY"), native.required)
        assertTrue(native.optional.isEmpty())
        val notification = HelpPermissionPolicy.forSource("notifications")
        assertEquals(listOf("ACCESSIBILITY", "NOTIFICATION_LISTENER"), notification.required)
        assertTrue("READ_CALENDAR" !in notification.optional)
        val calendar = HelpPermissionPolicy.forSource("calendar")
        assertTrue("READ_CALENDAR" in calendar.required)
        assertTrue("NOTIFICATION_LISTENER" !in calendar.required)
    }

    @Test
    fun optionalAliasesNeverDuplicateRequiredChips() {
        val result = HelpPermissions(
            required = listOf("READ_PHONE_STATE"),
            optional = listOf("ANSWER_PHONE_CALLS", "READ_CONTACTS", "READ_CONTACTS"),
        ).distinct()
        assertEquals(listOf("READ_PHONE_STATE"), result.required)
        assertEquals(listOf("READ_CONTACTS"), result.optional)
    }
}
