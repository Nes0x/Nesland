package pl.nes0x.nesland.integration.island

import com.sameerasw.essentials.island.model.IslandStage
import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.CardEvent
import pl.nes0x.islandkit.cards.configuration.CardEventData
import pl.nes0x.taskerislandintegration.tasker.TaskerEventFilter

class IslandLifecycleEventsTest {
    @Test
    fun realStageTransitionsEmitOnce() {
        val tracker = IslandLifecycleTracker()
        assertNull(tracker.stage(IslandStage.Compact, true))
        assertEquals("island_expanded", tracker.stage(IslandStage.Expanded, true)?.gesture)
        assertNull(tracker.stage(IslandStage.Expanded, true))
        assertEquals("island_collapsed", tracker.stage(IslandStage.Compact, true)?.gesture)
        assertNull(tracker.stage(IslandStage.Line, true))
        assertNull(tracker.stage(IslandStage.Hidden, true))
    }

    @Test
    fun previewsAndLockedTransitionsDoNotProduceLaterFalseCollapses() {
        val tracker = IslandLifecycleTracker()
        tracker.stage(IslandStage.Compact, true)
        assertNull(tracker.stage(IslandStage.Expanded, false))
        assertNull(tracker.stage(IslandStage.Compact, true))
        assertEquals("island_expanded", tracker.stage(IslandStage.Expanded, true)?.gesture)
        assertNull(tracker.stage(IslandStage.Hidden, false))
        assertNull(tracker.stage(IslandStage.Compact, true))
        tracker.reset()
        assertNull(tracker.stage(IslandStage.Expanded, true))
    }

    @Test
    fun activityPresenceIsDeduplicatedAndNoPrivateIdentifiersAreSent() {
        val tracker = IslandLifecycleTracker()
        var expensiveChecks = 0
        val allowed = { expensiveChecks++; true }
        assertNull(tracker.activity("timer", false, allowed))
        assertNull(tracker.activity("timer", false, allowed))
        assertEquals(0, expensiveChecks)
        val start = tracker.activity("timer", true, allowed)!!
        assertEquals("source_started", start.gesture)
        assertEquals("timer", start.key)
        assertEquals(IslandLifecycleEvents.KIND, start.kind)
        assertTrue(listOf(start.identifier, start.value, start.data).all(String::isEmpty))
        assertNull(tracker.activity("timer", true, allowed))
        assertEquals(1, expensiveChecks)
        assertEquals("source_stopped", tracker.activity("timer", false, allowed)?.gesture)
        assertNull(tracker.activity("unknown.provider", true, allowed))
        assertNull(tracker.activity("notifications", true, allowed))
        assertNull(tracker.activity("time_battery", true, allowed))
    }

    @Test
    fun initialItemsAndSuppressedActivitiesAreNotReplayed() {
        val tracker = IslandLifecycleTracker()
        assertNull(tracker.activity("media", true) { true })
        assertNull(tracker.activity("media", false) { false })
        assertNull(tracker.activity("media", false) { true })
        assertEquals("source_started", tracker.activity("media", true) { true }?.gesture)
        tracker.reset()
        assertNull(tracker.activity("media", true) { true })
    }

    @Test
    fun notificationArrivalContainsNoMetadataOrIdentifier() {
        val event = IslandLifecycleEvents.event(IslandLifecycleGesture.NOTIFICATION).fields()
        assertEquals(
            mapOf(
                "kind" to IslandLifecycleEvents.KIND,
                "gesture" to "notification_arrived",
                "key" to "", "id" to "", "value" to "", "data" to "",
            ),
            event,
        )
    }

    @Test
    fun lifecycleFiltersAreExplicitAndLegacyWildcardDoesNotBroaden() {
        val custom = CardEventData("item", "timer", "button", "start").fields()
        val lifecycle = IslandLifecycleEvents.event(IslandLifecycleGesture.SOURCE_STARTED, IslandLifecycleSource.TIMER).fields()
        assertTrue(IslandLifecycleEvents.matches(emptyMap(), custom, "gesture"))
        assertFalse(IslandLifecycleEvents.matches(emptyMap(), lifecycle, "gesture"))
        assertTrue(IslandLifecycleEvents.matches(mapOf("gesture" to "button"), custom, "gesture"))
        assertFalse(IslandLifecycleEvents.matches(mapOf("gesture" to "source_started"), custom, "gesture"))
        assertTrue(IslandLifecycleEvents.matches(mapOf("gesture" to "source_started"), lifecycle, "gesture"))
        assertTrue(IslandLifecycleEvents.matches(mapOf("gesture" to "source_started", "key" to "timer"), lifecycle, "gesture"))
        assertFalse(IslandLifecycleEvents.matches(mapOf("gesture" to "source_started", "key" to "media"), lifecycle, "gesture"))
        assertFalse(IslandLifecycleEvents.matches(mapOf("gesture" to "source_stopped"), lifecycle, "gesture"))
        assertFalse(IslandLifecycleEvents.matches(mapOf("gesture" to "source_started", "kind" to "item"), lifecycle, "gesture"))
    }

    @Test
    fun companionEventChoicesRemainUnchangedAndNewFiltersAreValidated() {
        assertEquals(CardEvent.entries.map { it.wire }.toSet(), TaskerEventFilter.entries.map { it.gesture }.toSet())
        assertTrue(IslandLifecycleEvents.choices.none { choice -> TaskerEventFilter.fromGesture(choice.gesture) != null })
        val activity = IslandLifecycleEvents.choices.first { it.gesture == "source_started" }
        assertFalse(activity.hasIncompatibleFilters(emptyMap()))
        assertFalse(activity.hasIncompatibleFilters(mapOf("key" to "timer")))
        assertTrue(activity.hasIncompatibleFilters(mapOf("key" to "provider:private")))
        assertTrue(activity.hasIncompatibleFilters(mapOf("id" to "old-button")))
        val stage = IslandLifecycleEvents.choices.first { it.gesture == "island_expanded" }
        assertTrue(stage.hasIncompatibleFilters(mapOf("key" to "timer")))
        assertFalse(stage.hasIncompatibleFilters(emptyMap()))
    }

    @Test
    fun builtInWildcardIsExplicitAndCanLimitToASourceWithoutChangingLegacyFilters() {
        val filter = mapOf("gesture" to "builtin_any")
        val mediaTap = IslandLifecycleEvents.event(IslandLifecycleGesture.BUILTIN_TAP, IslandLifecycleSource.MEDIA).fields()
        val news = IslandLifecycleEvents.event(IslandLifecycleGesture.NOTIFICATION).fields()
        val stage = IslandLifecycleEvents.event(IslandLifecycleGesture.ISLAND_SHOWN).fields()
        val custom = CardEventData("item", "media", "tap").fields()
        assertTrue(IslandLifecycleEvents.matches(filter, mediaTap, "gesture"))
        assertTrue(IslandLifecycleEvents.matches(filter, news, "gesture"))
        assertTrue(IslandLifecycleEvents.matches(filter, stage, "gesture"))
        assertTrue(IslandLifecycleEvents.matches(filter + ("key" to "notifications"), news, "gesture"))
        assertFalse(IslandLifecycleEvents.matches(filter + ("key" to "notifications"), mediaTap, "gesture"))
        assertFalse(IslandLifecycleEvents.matches(filter + ("key" to "media"), stage, "gesture"))
        assertFalse(IslandLifecycleEvents.matches(filter, custom, "gesture"))
        assertFalse(IslandLifecycleEvents.matches(emptyMap(), mediaTap, "gesture"))
        assertFalse(IslandLifecycleEvents.matches(mapOf("gesture" to "tap"), mediaTap, "gesture"))
        assertTrue(IslandLifecycleEvents.matches(mapOf("gesture" to "builtin_tap", "key" to "media"), mediaTap, "gesture"))
        assertTrue(listOf(mediaTap["id"], mediaTap["value"], mediaTap["data"]).all { it.isNullOrEmpty() })
    }

    @Test
    fun sourceIdentityReusesNativeClassificationNotProviderLabelsOrPrivateKeys() {
        assertEquals(IslandLifecycleSource.TIME, IslandLifecycleSource.fromItem("time_battery", "time"))
        assertEquals(IslandLifecycleSource.BATTERY, IslandLifecycleSource.fromItem("time_battery", "battery"))
        assertEquals(IslandLifecycleSource.CALL, IslandLifecycleSource.fromItem("call", null))
        assertEquals(IslandLifecycleSource.PROGRESS, IslandLifecycleSource.fromItem("progress", null))
        assertEquals(IslandLifecycleSource.NETWORK, IslandLifecycleSource.fromItem("signal", null))
        assertNull(IslandLifecycleSource.fromItem("provider:any", "media"))
        assertNull(IslandLifecycleSource.fromItem("nesland_cards", "media"))
        assertNull(IslandLifecycleSource.fromItem("preview", "battery"))
        assertNull(IslandLifecycleSource.fromItem("time_battery", "media"))
        val sourceKeys = IslandLifecycleEvents.choices.first { it.gesture == "builtin_tap" }.keyOptions.map { it.key }.toSet()
        assertEquals(IslandLifecycleSource.entries.map { it.pluginId }.toSet(), sourceKeys)
        val activityKeys = IslandLifecycleEvents.choices.first { it.gesture == "source_started" }.keyOptions.map { it.key }.toSet()
        assertEquals(setOf("call", "timer", "progress", "media", "navigation", "travel", "caffeinate", "flashlight", "hotspot"), activityKeys)
    }

    @Test
    fun globalAndSourcePresentationOnlyReportsRealAcceptedStateTransitions() {
        val tracker = IslandLifecycleTracker()
        val timer = IslandLifecycleSource.TIMER
        val media = IslandLifecycleSource.MEDIA
        fun wires(events: List<CardEventData>) = events.map { it.gesture to it.key }.toSet()
        assertTrue(tracker.presentation(false, emptySet(), null, true).isEmpty())
        assertEquals(setOf("island_shown" to "", "builtin_shown" to "timer"),
            wires(tracker.presentation(true, setOf(timer), null, true)))
        assertTrue(tracker.presentation(true, setOf(timer), null, true).isEmpty())
        assertEquals(setOf("builtin_expanded" to "timer"),
            wires(tracker.presentation(true, setOf(timer), timer, true)))
        assertEquals(setOf("builtin_collapsed" to "timer", "builtin_hidden" to "timer",
            "builtin_shown" to "media", "builtin_expanded" to "media"),
            wires(tracker.presentation(true, setOf(media), media, true)))
        assertEquals(setOf("island_hidden" to "", "builtin_collapsed" to "media", "builtin_hidden" to "media"),
            wires(tracker.presentation(false, emptySet(), null, true)))
    }

    @Test
    fun suppressedPresentationIsNotReplayedAfterPreviewOrUnlock() {
        val tracker = IslandLifecycleTracker()
        val media = IslandLifecycleSource.MEDIA
        tracker.presentation(true, setOf(media), media, true)
        assertTrue(tracker.presentation(false, emptySet(), null, false).isEmpty())
        assertTrue(tracker.presentation(true, setOf(media), media, true).isEmpty())
        assertEquals(listOf("builtin_collapsed"), tracker.presentation(true, setOf(media), null, true).map { it.gesture })
        tracker.reset()
        assertTrue(tracker.presentation(false, emptySet(), null, true).isEmpty())
    }

}
