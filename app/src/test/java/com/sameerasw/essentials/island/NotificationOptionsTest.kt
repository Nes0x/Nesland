package com.sameerasw.essentials.island

import com.sameerasw.essentials.domain.model.ActiveNotificationAlert
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.plugins.notifications.notificationBadgeText
import com.sameerasw.essentials.island.model.*
import com.sameerasw.essentials.island.plugins.notifications.isNewArrival
import com.sameerasw.essentials.island.plugins.notifications.notificationSlots
import com.sameerasw.essentials.island.plugins.notifications.remainingGroupMember
import com.sameerasw.essentials.island.plugins.notifications.NotificationSlot
import com.sameerasw.essentials.island.plugins.notifications.quickPanelRows
import com.sameerasw.essentials.island.plugins.notifications.quickPanelPreview
import com.sameerasw.essentials.island.plugins.notifications.panelClearKeys
import org.junit.Assert.*
import org.junit.Test

class NotificationOptionsTest {
    private val first = ActiveNotificationAlert("a", "mail", "Inbox", "Hello", null, null, timestamp = 10)
    private val second = first.copy(key = "b", text = "News")
    private val other = first.copy(key = "c", packageName = "chat")
    private val defaults = DisplayRule(
        RuleTarget(ScreenMode.ALWAYS, group = "notifications", source = "mail"),
        Presentation.COMPACT,
        grouping = NotificationGrouping.GROUP,
        options = NotificationOptions(GroupIcon.APP, ArrivalPulse.ALL, NotificationLayout.GROUPED, NotificationLayout.INDIVIDUAL),
    )

    @Test fun quickPanelLabelsTheQuietSectionOnlyWhenItHasRows() {
        val quiet = second.copy(isSilent = true)
        val rows = quickPanelRows(listOf(quiet, other, first).map { NotificationSlot(listOf(it)) }) { false }
        assertEquals(listOf(other, first, quiet), rows.map { it.slot.lead })
        assertEquals(listOf(quiet), rows.filter { it.silentHeading }.map { it.slot.lead })
        assertFalse(quickPanelRows(listOf(NotificationSlot(listOf(first)))) { false }.single().silentHeading)
    }

    @Test fun mixedQuickPanelGroupKeepsItsMembersAndLabelsOnlyTheExpandedSilentRows() {
        val quiet = second.copy(isSilent = true)
        val mixed = NotificationSlot(listOf(quiet, first))
        assertEquals(mixed, quickPanelRows(listOf(mixed)) { false }.single().slot)
        val open = quickPanelRows(listOf(mixed)) { true }
        assertEquals(listOf(mixed.lead, first, quiet), open.map { it.slot.lead })
        assertEquals(listOf(quiet), open.filter { it.silentHeading }.map { it.slot.lead })
    }

    @Test fun collapsedQuickPanelGroupPreviewsFollowTheVisibleChildOrderAndRespectCount() {
        val quiet = second.copy(isSilent = true)
        val third = first.copy(key = "third")
        val fourth = first.copy(key = "fourth")
        val fifth = first.copy(key = "fifth")
        val sixth = first.copy(key = "sixth")
        val group = NotificationSlot(listOf(quiet, first, third, fourth, fifth, sixth))
        val ranked = listOf(first, third, fourth, fifth, sixth, quiet)
        assertEquals(ranked.take(2), quickPanelRows(listOf(group)) { false }.single().previewMembers)
        assertTrue(quickPanelRows(listOf(group), 0) { false }.single().previewMembers.isEmpty())
        assertTrue(quickPanelRows(listOf(group), -10) { false }.single().previewMembers.isEmpty())
        assertEquals(ranked.take(1), quickPanelRows(listOf(group), 1) { false }.single().previewMembers)
        assertEquals(ranked.take(5), quickPanelRows(listOf(group), 99) { false }.single().previewMembers)
        val expanded = quickPanelRows(listOf(group), 5) { true }
        assertEquals(ranked, expanded.drop(1).map { it.slot.lead })
        assertTrue(expanded.all { it.previewMembers.isEmpty() })
        assertTrue(quickPanelRows(listOf(NotificationSlot(listOf(first)))) { false }.single().previewMembers.isEmpty())
    }

    @Test fun groupPreviewUsesOnlyProjectedTextAndDoesNotRepeatIdenticalValues() {
        assertEquals("Mail: Message", quickPanelPreview("Mail", "Message"))
        assertEquals("Mail", quickPanelPreview("Mail", ""))
        assertEquals("Message", quickPanelPreview("", "Message"))
        assertEquals("Mail", quickPanelPreview("Mail", "Mail"))
        assertEquals("", quickPanelPreview("Mail", "", "Mail"))
        assertEquals("Mail: One two", quickPanelPreview("Mail", "One\ntwo"))
    }

    @Test fun optionsUseAnOptionalStrictFlagAndLeaveLegacyEncodingIntact() {
        val old = "ALWAYS|notifications|mail||COMPACT|GROUP_NOTIFICATIONS"
        assertEquals(old, DisplayRule.read(old).single().encode())
        assertEquals(defaults, DisplayRule.read(defaults.encode()).single())
        val flag = defaults.options.encode()
        for (invalid in listOf("$old|VIEW:APP", "$old|$flag|$flag", "$old|VIEW:APP:UNKNOWN:DEFAULT:DEFAULT", "ALWAYS|media|||NORMAL|$flag")) {
            assertTrue(DisplayRule.read(invalid).isEmpty())
        }
    }

    @Test fun titleOverrideChangesOnlyPulseAndRespectsForegroundModePauseAndHide() {
        val urgent = defaults.copy(
            target = defaults.target.copy(
                mode = ScreenMode.FULLSCREEN, foreground = "video",
                notificationText = NotificationTextCondition(NotificationTextField.TITLE, NotificationTextMatch.EXACT, "Urgent"),
            ),
            options = NotificationOptions(pulse = ArrivalPulse.OFF),
        )
        fun resolve(rule: DisplayRule, fullscreen: Boolean = true, foreground: String = "video", title: String = "urgent") =
            IslandDisplayPolicy(listOf(defaults, rule)).notificationOptions(
                "mail", foreground, true, fullscreen, NotificationContent(title, "Urgent"),
            )
        assertEquals(defaults.options.copy(pulse = ArrivalPulse.OFF), resolve(urgent))
        assertEquals(defaults.options, resolve(urgent, fullscreen = false))
        assertEquals(defaults.options, resolve(urgent, foreground = "reader"))
        assertEquals(defaults.options, resolve(urgent, title = "Other"))
        assertEquals(defaults.options, resolve(urgent.copy(enabled = false)))
        assertEquals(defaults.options, resolve(urgent.copy(presentation = Presentation.HIDDEN)))
    }

    @Test fun groupUsesDisplayOrderAndOnlyTheChosenSurfaceCollapsesRows() {
        val rows = listOf(first, other, second)
        fun slots(mode: NotificationLayout) = notificationSlots(rows, { NotificationGrouping.DEFAULT }) { mode }
        val panel = slots(defaults.options.panel)
        assertEquals(listOf(first, second), panel.first().members)
        assertEquals("a", panel.first().lead.key)
        val displayed = panel.first().members.map { it.key }
        assertEquals("b", remainingGroupMember(displayed, "a", setOf("b", "c")))
        assertEquals("a", remainingGroupMember(displayed, "b", setOf("a", "c")))
        assertEquals(null, remainingGroupMember(displayed, "a", setOf("c")))
        assertEquals(listOf(other), panel.last().members)
        assertEquals(rows, slots(defaults.options.carousel).map { it.lead })
        assertEquals(rows, slots(NotificationLayout.DEFAULT).map { it.lead })
        val shown = slots(NotificationLayout.GROUPS_ONLY).flatMap { it.members }
        assertEquals(listOf("a", "b"), shown.panelClearKeys(rows))
        assertEquals(listOf("b"), shown.panelClearKeys(listOf(first.copy(text = "Edited"), second, other)))
    }

    @Test fun separateAndOngoingAlertsCannotMakeAGroupOrDisappearFromOtherLayouts() {
        val rows = listOf(first, second, first.copy(key = "service", ongoing = true))
        fun slots(mode: NotificationLayout) = notificationSlots(rows, {
            if (it === second) NotificationGrouping.SEPARATE else NotificationGrouping.GROUP
        }) { mode }
        assertTrue(slots(NotificationLayout.GROUPS_ONLY).isEmpty())
        assertEquals(rows, slots(NotificationLayout.GROUPED).map { it.lead })
        assertTrue(notificationSlots(listOf(first), { NotificationGrouping.GROUP }) { NotificationLayout.GROUPS_ONLY }.isEmpty())
    }

    @Test fun readsLegacyThresholdAndRoundTripsCustomPositiveCounts() {
        val old = "VIEW:APP:ALL:GROUPED:INDIVIDUAL"
        assertEquals(old, defaults.options.encode())
        assertEquals(2, NotificationOptions.read(old)?.appIconMinCount)
        for (min in listOf(1, 2, 4, Int.MAX_VALUE)) {
            val rule = defaults.copy(options = defaults.options.copy(appIconMinCount = min))
            assertEquals(rule, DisplayRule.read(rule.encode()).single())
        }
        for (invalid in listOf("0", "-1", "+1", "1.5", "2147483648", "", "N")) {
            assertNull(NotificationOptions.read("$old:$invalid"))
        }
        assertNull(NotificationOptions.read("VIEW:DEFAULT:ALL:GROUPED:INDIVIDUAL:3"))
    }

    @Test fun inheritsThresholdWithTheAppIconButNotFromAnUnselectedRule() {
        val broader = defaults.options.copy(appIconMinCount = 5)
        val inherited = NotificationOptions(pulse = ArrivalPulse.OFF).withFallback(broader)
        assertEquals(broader.copy(pulse = ArrivalPulse.OFF), inherited)
        val override = NotificationOptions(icon = GroupIcon.APP, appIconMinCount = 1).withFallback(broader)
        assertEquals(broader.copy(appIconMinCount = 1), override)
        val original = NotificationOptions(icon = GroupIcon.NOTIFICATION).withFallback(broader)
        assertEquals(GroupIcon.NOTIFICATION, original.iconForDisplayedCount(2))
        assertEquals(GroupIcon.DEFAULT, original.iconForDisplayedCount(1))
    }

    @Test fun thresholdUsesDisplayedSlotSizeAndDropsAfterDismissal() {
        val third = first.copy(key = "d")
        val separate = other.copy(packageName = first.packageName)
        fun slots(rows: List<ActiveNotificationAlert>) = notificationSlots(rows, {
            if (it == separate) NotificationGrouping.SEPARATE else NotificationGrouping.GROUP
        }) { NotificationLayout.GROUPED }
        val grouped = slots(listOf(first, second, third, separate)).first()
        val afterDismissal = slots(listOf(first, second, separate)).first()
        val individual = slots(listOf(first, separate)).first()
        val threshold1 = defaults.options.copy(appIconMinCount = 1)
        val threshold2 = defaults.options
        val threshold3 = defaults.options.copy(appIconMinCount = 3)
        assertEquals(GroupIcon.APP, threshold1.iconForDisplayedCount(individual.members.size))
        assertEquals(GroupIcon.DEFAULT, threshold2.iconForDisplayedCount(individual.members.size))
        assertEquals(GroupIcon.APP, threshold2.iconForDisplayedCount(afterDismissal.members.size))
        assertEquals(GroupIcon.APP, threshold3.iconForDisplayedCount(grouped.members.size))
        assertEquals(GroupIcon.DEFAULT, threshold3.iconForDisplayedCount(afterDismissal.members.size))
        val separateSlot = slots(listOf(first, second, separate)).last()
        assertEquals(listOf(separate), separateSlot.members)
        assertEquals(GroupIcon.DEFAULT, threshold2.iconForDisplayedCount(separateSlot.members.size))
    }

    @Test fun badgeUsesOnlyTheDisplayedGroupAndNeverShowsOnHiddenOrIndividualIcons() {
        val style = SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_CONTRAST
        val separate = other.copy(packageName = first.packageName)
        fun slots(rows: List<ActiveNotificationAlert>) = notificationSlots(rows, {
            if (it == separate) NotificationGrouping.SEPARATE else NotificationGrouping.GROUP
        }) { NotificationLayout.GROUPED }
        val grouped = slots(listOf(first, second, separate))
        assertEquals("2", notificationBadgeText(grouped.first().members.size, style, true))
        assertNull(notificationBadgeText(grouped.last().members.size, style, true))
        assertNull(notificationBadgeText(slots(listOf(first)).single().members.size, style, true))
        assertNull(notificationBadgeText(2, style, false))
        assertNull(notificationBadgeText(3, SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_OFF, true))
        assertEquals("3", notificationBadgeText(3, SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_ACCENT, true))
        assertEquals("99+", notificationBadgeText(130, style, true))
    }

    @Test fun pulseModesAreIndependentAndEditsAndRepostsStayQuiet() {
        assertTrue(first.isNewArrival(null))
        assertTrue(first.copy(text = "New message").isNewArrival(first))
        assertFalse(first.copy(editOnly = true, text = "Correction").isNewArrival(first))
        assertFalse(first.copy(timestamp = 20).isNewArrival(first))
        for (grouped in listOf(false, true)) {
            assertTrue(ArrivalPulse.ALL.matches(grouped))
            assertFalse(ArrivalPulse.OFF.matches(grouped))
            assertFalse(ArrivalPulse.DEFAULT.matches(grouped))
            assertEquals(grouped, ArrivalPulse.GROUPS.matches(grouped))
            assertEquals(!grouped, ArrivalPulse.INDIVIDUAL.matches(grouped))
        }
    }
}
