package com.sameerasw.essentials.island

import com.sameerasw.essentials.domain.model.ActiveNotificationAlert
import com.sameerasw.essentials.domain.model.ConversationMessage
import com.sameerasw.essentials.domain.model.isOlderMessageThan
import com.sameerasw.essentials.domain.model.isSameConversation
import com.sameerasw.essentials.domain.model.quietReplacement
import com.sameerasw.essentials.domain.model.readableNotificationText
import com.sameerasw.essentials.domain.model.shouldReopenAfter
import com.sameerasw.essentials.domain.model.withConversationHistory
import com.sameerasw.essentials.island.plugins.notifications.ConversationGrouping
import com.sameerasw.essentials.island.plugins.notifications.ManualPanelNotifications
import com.sameerasw.essentials.island.plugins.notifications.NotificationStrip
import com.sameerasw.essentials.island.plugins.notifications.samePanelVersion
import com.sameerasw.essentials.utils.notification.NotificationRepostFilter
import org.junit.Assert.*
import org.junit.Test

class NativeConversationSnapshotTest {
    private val old = ConversationMessage("Read", 100L, "alice")
    private val latest = ConversationMessage("Unread", 200L, "alice")
    private val initial = ActiveNotificationAlert(
        "chat", "com.facebook.orca", "Alice", latest.text, null, null,
        isConversation = true, conversationId = "thread", sourcePostTime = 300L,
        latestMessageTimestamp = latest.timestamp, conversationMessages = listOf(old, latest),
        hubOnly = true, nativeMessageWindow = true,
    )

    @Test fun shorterNativeWindowWithdrawsOldMessagesFromBothViews() {
        val current = initial.copy(sourcePostTime = 400L, conversationMessages = listOf(latest))
        val merged = current.quietReplacement(initial, grouped = true)
        assertEquals(listOf(latest), merged.conversationMessages)
        assertEquals(latest.text, merged.readableNotificationText(merged.text, true))
        val panel = ManualPanelNotifications()
        panel.replace(listOf(current), listOf(initial), ConversationGrouping.All)
        assertEquals(listOf(latest), panel.rows(emptyList()).single().conversationMessages)
        // The same version may also have an amended message window.
        panel.replace(listOf(current.copy(sourcePostTime = initial.sourcePostTime)), listOf(initial), ConversationGrouping.All)
        assertEquals(listOf(latest), panel.rows(emptyList()).single().conversationMessages)
    }

    @Test fun newNativeMessageDoesNotResurrectWithdrawnHistory() {
        val next = ConversationMessage("New reply", 300L, "alice")
        val current = initial.copy(text = next.text, sourcePostTime = 500L,
            latestMessageTimestamp = next.timestamp, conversationMessages = listOf(latest, next))
        assertEquals(current.conversationMessages, current.withConversationHistory(initial, true).conversationMessages)
        assertTrue(current.shouldReopenAfter(initial, wasShown = true, allowRepeat = false))
    }

    @Test fun restampedOlderLiveMessageCannotOverwriteOrReplayNewerMessage() {
        val stale = initial.copy(text = old.text, sourcePostTime = 500L,
            latestMessageTimestamp = old.timestamp, conversationMessages = listOf(old))
        assertTrue(stale.isOlderMessageThan(initial))
        assertEquals(initial, stale.quietReplacement(initial, grouped = true))
        assertFalse(stale.shouldReopenAfter(initial, wasShown = true, allowRepeat = true))
        val snapshot = stale.quietReplacement(initial.copy(hubOnly = false), grouped = true, authoritativeSnapshot = true)
        assertEquals(listOf(old), snapshot.conversationMessages)
        assertTrue(snapshot.hubOnly)
        assertEquals(NotificationRepostFilter.Update.REFRESH, NotificationRepostFilter.classifyNativeMessage(100L, 200L, false))
        assertEquals(NotificationRepostFilter.Update.REPOST, NotificationRepostFilter.classifyNativeMessage(100L, 200L, true))
    }

    @Test fun currentNativeTextWinsOverUnrelatedExpandedSummary() {
        val current = initial.copy(text = old.text, expandedText = "Read: older conversation summary")
        assertEquals(latest.text, current.readableNotificationText(current.text, false))
        val sameTextUpdate = current.copy(conversationMessages = listOf(latest))
        assertFalse(current.samePanelVersion(sameTextUpdate))
    }

    @Test fun missingThreadIdentityCannotMergeKnownThreadAndDistinctKeysKeepTheirOrder() {
        assertFalse(initial.isSameConversation(initial.copy(conversationId = null)))
        val other = initial.copy(key = "independent")
        val strip = NotificationStrip(ConversationGrouping.All)
        assertEquals(listOf(initial, other), strip.update(listOf(initial, other), false))
        assertEquals(listOf(initial, other), strip.update(listOf(other, initial), true))
    }
}
