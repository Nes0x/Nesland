package pl.nes0x.nesland.integration.host

import androidx.compose.ui.graphics.Color
import com.sameerasw.essentials.island.model.IslandExpandedScope
import com.sameerasw.essentials.island.remote.activate
import com.sameerasw.essentials.island.remote.withShape
import com.sameerasw.essentials.island.ui.IslandLayoutSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardGestureRegressionTest {
    private data class Gesture(
        val kind: String,
        val key: String,
        val gesture: String,
        val actions: String,
        val identifier: String,
        val value: String,
    )

    private class Capture {
        val gestures = mutableListOf<Gesture>()
        val handler = IslandEntryActionHandler { kind, key, gesture, actions, identifier, value ->
            gestures += Gesture(kind, key, gesture, actions, identifier, value)
        }
    }

    private class FakeScope : IslandExpandedScope {
        override val spec: IslandLayoutSpec = IslandLayoutSpec()
        override val accent: Color = Color.White
        var collapsed = 0
        var dismissed = 0
        var opened = 0
        override fun collapse() { collapsed++ }
        override fun dismiss() { dismissed++ }
        override fun openApp() { opened++ }
        override fun setTextInput(active: Boolean) {}
        override fun keepAlive() {}
    }

    @Test
    fun configuredBriefTapRunsExactlyItsActionAndDoesNotOpenThePage() {
        val capture = Capture()
        val card = CardBriefMapper.remoteCard(
            mapOf("kind" to "brief", "key" to "desk", "title" to "Desk", "brief_tap" to "callback+collapse"),
            capture.handler,
            allowOpen = false,
        )
        assertEquals("brief_tap:desk", card.payload.onTap?.target)
        assertFalse(card.collapseAfterTap)
        assertFalse(card.openPageAfterTap)
        var opened = false
        card.activate(FakeScope()) { opened = true }
        assertFalse(opened)
        val gesture = capture.gestures.single()
        assertEquals("brief", gesture.kind)
        assertEquals("desk", gesture.key)
        assertEquals("tap", gesture.gesture)
        assertEquals("callback+collapse", gesture.actions)
    }

    @Test
    fun sendAndShowBriefTapRunsItsActionAndThenOpensThePage() {
        val capture = Capture()
        val card = CardBriefMapper.remoteCard(
            mapOf("kind" to "brief", "key" to "desk", "title" to "Desk", "brief_tap" to "callback"),
            capture.handler,
            allowOpen = false,
        )
        assertTrue(card.openPageAfterTap)
        assertFalse(card.collapseAfterTap)
        val scope = FakeScope()
        var opened = false
        card.activate(scope) { opened = true }
        assertEquals("tap", capture.gestures.single().gesture)
        assertTrue(opened)
        assertEquals(0, scope.collapsed)
    }

    @Test
    fun pageLessBriefStillKeepsBriefTapConfiguration() {
        val capture = Capture()
        val card = CardBriefMapper.remoteCard(
            mapOf(
                "kind" to "brief",
                "key" to "desk",
                "title" to "Desk",
                "page" to "false",
                "brief_tap" to "callback+collapse",
            ),
            capture.handler,
            allowOpen = false,
        )
        assertNull(card.pageContent)
        assertEquals("brief_tap:desk", card.payload.onTap?.target)
        assertTrue(card.handler.invoke(card.payload.onTap!!, card.payload.key, emptySet()))
        assertEquals("callback+collapse", capture.gestures.single().actions)
    }

    @Test
    fun cardTapCallbackCollapsesTheBriefPanelAndReplacesPageOpening() {
        val capture = Capture()
        val card = CardBriefMapper.remoteCard(
            mapOf(
                "kind" to "brief",
                "key" to "desk",
                "title" to "Desk",
                "brief_tap" to "callback",
                "card_tap" to "callback",
            ),
            capture.handler,
            allowOpen = false,
        )
        assertTrue(card.collapseAfterTap)
        assertFalse(card.openPageAfterTap)
        val scope = FakeScope()
        var opened = false
        card.activate(scope) { opened = true }
        assertEquals("card_tap", capture.gestures.single().gesture)
        assertEquals(1, scope.collapsed)
        assertFalse(opened)
    }

    @Test
    fun drawsContentIsMappedToSdkFlagAndCardComposable() {
        val card = CardBriefMapper.remoteCard(
            mapOf(
                "kind" to "brief",
                "key" to "desk",
                "title" to "Desk",
                "page" to "false",
                "draws_content" to "true",
                "exp_title" to "Now",
            ),
            Capture().handler,
            allowOpen = false,
        )
        assertTrue(card.payload.drawsContent)
        assertTrue(card.cardContent != null)
        assertNull(card.pageContent)
    }

    @Test
    fun hostTargetsUseTheBriefPanelKeyForBriefActivities() {
        assertEquals("brief", islandEntryHostTarget("brief", "desk"))
        assertEquals("pl.nes0x.nesland:desk", islandEntryHostTarget("item", "desk"))
        assertEquals("brief", islandEntryExpandTarget("brief"))
        assertEquals("pl.nes0x.nesland:desk", islandEntryExpandTarget("desk"))
    }

    @Test
    fun absentOrDisabledTimeoutDoesNotInstallAnEmptyTimeoutCallback() {
        val noTimeout = CardItemMapper.item(
            mapOf("kind" to "item", "key" to "timer", "text" to "Timer", "expanded" to "true"),
            Capture().handler,
            allowOpen = false,
        )!!
        assertNull(noTimeout.expandedTimeoutMs)
        assertNull(noTimeout.onExpandedTimeout)

        val blankAction = CardItemMapper.item(
            mapOf(
                "kind" to "item", "key" to "timer", "text" to "Timer",
                "expanded" to "true", "expanded_timeout_s" to "5", "on_timeout" to "",
            ),
            Capture().handler,
            allowOpen = false,
        )!!
        assertEquals(5000L, blankAction.expandedTimeoutMs)
        assertNull(blankAction.onExpandedTimeout)

        val disabled = CardItemMapper.item(
            mapOf(
                "kind" to "item", "key" to "timer", "text" to "Timer",
                "expanded" to "true", "expanded_timeout_s" to "0", "on_timeout" to "callback",
            ),
            Capture().handler,
            allowOpen = false,
        )!!
        assertEquals(0L, disabled.expandedTimeoutMs)
        assertNull(disabled.onExpandedTimeout)
    }

    @Test
    fun dismissibleItemWithoutActionFallsBackToCallbackDismiss() {
        val capture = Capture()
        val item = CardItemMapper.item(
            mapOf("kind" to "item", "key" to "timer", "text" to "Timer", "expanded" to "true", "dismissible" to "true"),
            capture.handler,
            allowOpen = false,
        )!!
        assertTrue(item.dismissible)
        item.onDismiss!!.invoke()
        assertEquals("dismiss", capture.gestures.single().gesture)
        assertEquals("callback", capture.gestures.single().actions)
    }

    @Test
    fun optionTapTogglesStoredValueForTheAdapter() {
        val capture = Capture()
        val option = CardItemMapper.option(
            mapOf("kind" to "option", "key" to "wifi", "title" to "Wi-Fi", "checked" to "true"),
            capture.handler,
            allowOpen = false,
        )!!
        assertTrue(option.interactions.onTap!!.invoke())
        val gesture = capture.gestures.single()
        assertEquals("option", gesture.kind)
        assertEquals("toggle", gesture.gesture)
        assertEquals("wifi", gesture.identifier)
        assertEquals("false", gesture.value)
    }

    @Test
    fun defaultBriefTapOpensTheCardPage() {
        val card = CardBriefMapper.remoteCard(
            mapOf("kind" to "brief", "key" to "desk", "title" to "Desk"),
            Capture().handler,
            allowOpen = false,
        )
        assertNull(card.payload.onTap)
        var opened = false
        card.activate(FakeScope()) { opened = true }
        assertTrue(opened)
    }

    @Test
    fun ignoredBriefTapSwallowsTheTapWithoutOpeningOrClosing() {
        val capture = Capture()
        val card = CardBriefMapper.remoteCard(
            mapOf("kind" to "brief", "key" to "desk", "title" to "Desk", "brief_tap" to "ignore"),
            capture.handler,
            allowOpen = false,
        )
        val scope = FakeScope()
        var opened = false
        card.activate(scope) { opened = true }
        assertFalse(opened)
        assertEquals(0, scope.collapsed)
        assertTrue(capture.gestures.isEmpty())
    }

    @Test
    fun cardTapStillTakesPriorityAndUsesTheCardTapGesture() {
        val capture = Capture()
        val card = CardBriefMapper.remoteCard(
            mapOf(
                "kind" to "brief",
                "key" to "desk",
                "title" to "Desk",
                "brief_tap" to "callback+collapse",
                "card_tap" to "callback",
            ),
            capture.handler,
            allowOpen = false,
        )
        assertEquals("card_tap:desk", card.payload.onTap?.target)
        val action = card.payload.onTap!!
        assertTrue(card.handler.invoke(action, card.payload.key, emptySet()))
        assertEquals("card_tap", capture.gestures.single().gesture)
        assertEquals("callback", capture.gestures.single().actions)
    }

    @Test
    fun shapeOverrideKeepsTheInProcessPageAndTapBehavior() {
        val card = CardBriefMapper.remoteCard(
            mapOf("kind" to "brief", "key" to "desk", "title" to "Desk", "shape" to "square", "brief_tap" to "callback"),
            Capture().handler,
            allowOpen = false,
        )
        val wide = card.withShape("wide")
        assertEquals("wide", wide.payload.shape)
        assertTrue(wide.pageContent != null)
        assertFalse(wide.collapseAfterTap)
    }

    @Test
    fun ignoredLongPressDoesNotFallThroughToOnOpen() {
        val capture = Capture()
        val item = CardItemMapper.item(
            mapOf(
                "kind" to "item",
                "key" to "timer",
                "text" to "Timer",
                "expanded" to "true",
                "long_press" to "ignore",
                "on_open" to "callback",
            ),
            capture.handler,
            allowOpen = false,
        )!!
        assertTrue(item.interactions.onLongPress != null)
        item.interactions.onLongPress!!.invoke()
        assertTrue(capture.gestures.isEmpty())
    }

    @Test
    fun defaultExpandedTapSwallowsWithoutFiringOnOpen() {
        val capture = Capture()
        val item = CardItemMapper.item(
            mapOf(
                "kind" to "item",
                "key" to "timer",
                "text" to "Timer",
                "expanded" to "true",
                "expanded_tap" to "default",
                "on_open" to "callback",
            ),
            capture.handler,
            allowOpen = false,
        )!!
        assertTrue(item.interactions.onExpandedTap?.invoke() == true)
        assertTrue(capture.gestures.isEmpty())
    }

    @Test
    fun defaultTapKeepsExpandingAndIgnoreTapSwallows() {
        val capture = Capture()
        val expandable = CardItemMapper.item(
            mapOf("kind" to "item", "key" to "timer", "text" to "Timer", "expanded" to "true", "tap" to "default"),
            capture.handler,
            allowOpen = false,
        )!!
        assertFalse(expandable.interactions.onTap?.invoke() == true)

        val ignored = CardItemMapper.item(
            mapOf("kind" to "item", "key" to "timer", "text" to "Timer", "expanded" to "true", "tap" to "ignore"),
            capture.handler,
            allowOpen = false,
        )!!
        assertTrue(ignored.interactions.onTap?.invoke() == true)
        assertTrue(capture.gestures.isEmpty())
    }

    @Test
    fun defaultLongPressStillSendsTheTaskerEvent() {
        val capture = Capture()
        val item = CardItemMapper.item(
            mapOf("kind" to "item", "key" to "timer", "text" to "Timer"),
            capture.handler,
            allowOpen = false,
        )!!
        item.interactions.onLongPress!!.invoke()
        assertEquals("long", capture.gestures.single().gesture)
        assertEquals("callback", capture.gestures.single().actions)
    }
}
