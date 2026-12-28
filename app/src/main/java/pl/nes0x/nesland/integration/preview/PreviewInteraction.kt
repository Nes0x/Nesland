package pl.nes0x.nesland.integration.preview

import pl.nes0x.nesland.integration.host.nativePeekMs
import pl.nes0x.islandkit.cards.configuration.CardEventData
import pl.nes0x.islandkit.cards.configuration.CardActionKind
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.EntryLifetime
import pl.nes0x.islandkit.cards.configuration.CardEvent
import pl.nes0x.islandkit.cards.configuration.CardGesture
import pl.nes0x.islandkit.cards.configuration.Gesture
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.booleanValue
import pl.nes0x.islandkit.cards.configuration.briefTap
import pl.nes0x.islandkit.cards.configuration.stringValue
import pl.nes0x.islandkit.cards.configuration.targetKey
import pl.nes0x.islandkit.cards.model.BriefCard
import pl.nes0x.islandkit.cards.model.Pill

internal enum class PreviewStage { PILL, LINE, EXPANDED, BRIEF, ATTACH, REMOVED }
internal enum class PreviewTarget { PILL, LINE, BRIEF, ATTACH, SURFACE }

internal typealias PreviewEvent = CardEventData

internal data class PreviewFeedback(
    val gesture: String,
    val actions: List<String> = emptyList(),
    val detail: String = "",
    val checked: Boolean? = null,
)

internal data class PreviewState(
    val stage: PreviewStage,
    val checked: Boolean,
    val revision: Int = 0,
    val feedback: List<PreviewFeedback> = emptyList(),
)

internal data class PreviewResult(val state: PreviewState, val callbacks: List<PreviewEvent> = emptyList())

/**
 * Isolated interaction simulator. It uses the same Pill/Brief models and CardGesture plan as
 * the native host, but cannot publish, remove actual items, start apps or invoke external APIs.
 */
internal class PreviewInteraction(
    val kind: String,
    val configuration: IslandConfiguration,
    private val allowOpen: Boolean,
) {
    private val cardKind = CardKind.fromWire(kind)
    private val key = targetKey(configuration)
    private val pill = Pill.Builder(configuration + ("key" to key)).build()
    private val brief = BriefCard(configuration)
    val hasLine = cardKind == CardKind.ITEM && pill.line != null
    val hasExpanded = when (cardKind) {
        CardKind.ITEM -> pill.expanded != null
        CardKind.BRIEF -> brief.pageHeightDp != null
        CardKind.ATTACH -> true
        else -> false
    }
    val dismissible = cardKind == CardKind.ITEM && pill.dismissible
    val expireMs = configuration["expire_s"]?.trim()?.toLongOrNull()?.takeIf { it > 0 }?.let(EntryLifetime::durationMs)
    val timeoutMs = pill.timeoutMs
    val peekMs = nativePeekMs(configuration["peek_ms"])

    private val home = when (cardKind) {
        CardKind.BRIEF -> PreviewStage.BRIEF
        CardKind.ATTACH -> PreviewStage.ATTACH
        else -> if (pill.compactVisible || cardKind == CardKind.OPTION) PreviewStage.PILL
        else if (hasLine) PreviewStage.LINE else if (hasExpanded) PreviewStage.EXPANDED else PreviewStage.REMOVED
    }

    fun initial(): PreviewState = PreviewState(home, configuration.booleanValue("checked"))

    fun configurationFor(state: PreviewState): IslandConfiguration =
        if (cardKind == CardKind.OPTION) configuration + ("checked" to state.checked.toString())
        else configuration + ("key" to key)

    fun tap(state: PreviewState, target: PreviewTarget, gesture: Gesture = Gesture.TAP): PreviewResult {
        if (cardKind == CardKind.OPTION) {
            if (gesture != Gesture.TAP) return PreviewResult(state.copy(feedback = listOf(PreviewFeedback(gesture.wire))))
            val checked = !state.checked
            return PreviewResult(
                state.copy(checked = checked, revision = state.revision + 1, feedback = listOf(PreviewFeedback(CardEvent.OPTION.wire, checked = checked))),
                listOf(event(CardEvent.OPTION.wire, key, checked.toString())),
            )
        }
        if (target == PreviewTarget.BRIEF) {
            val cardTap = brief.tap
            return execute(state.copy(stage = PreviewStage.BRIEF), if (cardTap != null) "card_tap" else "tap",
                cardTap ?: configuration.briefTap().ifBlank { "default" }, cardTapConfigured = cardTap != null)
        }
        if (target == PreviewTarget.ATTACH) {
            return execute(state.copy(stage = PreviewStage.ATTACH), "shown", configuration["on_shown"])
        }
        val origin = when (target) {
            PreviewTarget.PILL -> PreviewStage.PILL
            PreviewTarget.LINE -> PreviewStage.LINE
            else -> PreviewStage.EXPANDED
        }
        return execute(state.copy(stage = origin), gesture.wire, pill.action(gesture))
    }

    fun control(state: PreviewState, gesture: String, actions: String, identifier: String, value: String): PreviewResult =
        when {
            cardKind == CardKind.BRIEF && (gesture == CardEvent.TAP.wire || gesture == CardEvent.CARD_TAP.wire) -> tap(state, PreviewTarget.BRIEF)
            cardKind == CardKind.ATTACH && gesture == CardEvent.SHOWN.wire -> tap(state, PreviewTarget.ATTACH)
            else -> execute(state, gesture, actions, identifier, value)
        }

    /** Explicit lifecycle controls make normally asynchronous events testable without waiting. */
    fun lifecycle(state: PreviewState, event: CardEvent): PreviewResult {
        val actions = when (event) {
            CardEvent.OPEN -> pill.action(Gesture.OPEN)
            CardEvent.DISMISS -> if (dismissible) pill.action(Gesture.DISMISS) ?: CardActionKind.CALLBACK.token else return PreviewResult(state)
            CardEvent.TIMEOUT -> pill.action(Gesture.TIMEOUT)
            else -> event.field?.let(configuration::get)
        }
        val origin = when (event) {
            CardEvent.SHOWN -> if (cardKind == CardKind.ATTACH) PreviewStage.ATTACH else if (hasExpanded) PreviewStage.EXPANDED else state.stage
            CardEvent.HIDDEN -> home
            CardEvent.DISMISS -> home
            CardEvent.EXPIRE -> PreviewStage.REMOVED
            CardEvent.TIMEOUT -> if (actions.isNullOrBlank()) home else state.stage
            else -> state.stage
        }
        return execute(state.copy(stage = origin), event.wire, actions)
    }

    private fun execute(
        state: PreviewState,
        gesture: String,
        actions: String?,
        identifier: String = "",
        value: String = "",
        cardTapConfigured: Boolean = false,
    ): PreviewResult {
        val plan = CardGesture.plan(kind, gesture, actions, allowOpen, hasExpanded, cardTapConfigured)
        var stage = state.stage
        val callbacks = mutableListOf<PreviewEvent>()
        val trace = mutableListOf<String>()
        for (step in plan.steps) {
            trace += step.token
            when (step.kind) {
                CardActionKind.CALLBACK -> callbacks += event(gesture, identifier, value)
                CardActionKind.COLLAPSE -> if (stage != PreviewStage.REMOVED) stage = home
                CardActionKind.EXPAND -> if (stage != PreviewStage.REMOVED && hasExpanded && cardKind == CardKind.ITEM) stage = PreviewStage.EXPANDED
                CardActionKind.EXPAND_TARGET -> if (stage != PreviewStage.REMOVED && step.value == key && hasExpanded) stage = PreviewStage.EXPANDED
                CardActionKind.PEEK -> if (stage != PreviewStage.REMOVED && hasLine) stage = PreviewStage.LINE
                CardActionKind.KEEP_ALIVE -> Unit
                CardActionKind.REMOVE, CardActionKind.CLEAR -> stage = PreviewStage.REMOVED
                CardActionKind.OPEN_APP -> if (stage != PreviewStage.REMOVED) stage = home // Never open a real app from the miniature.
                CardActionKind.IGNORE, CardActionKind.DEFAULT -> Unit
            }
        }
        if (cardKind == CardKind.ITEM && gesture == CardEvent.TAP.wire && plan.hostDefault && hasExpanded) stage = PreviewStage.EXPANDED
        if (cardKind == CardKind.ITEM && gesture == CardEvent.LONG_PRESS.wire && !actions.isNullOrBlank() && stage != PreviewStage.REMOVED) stage = home
        if (cardKind == CardKind.BRIEF && cardTapConfigured && plan.consume && !plan.swallow && stage != PreviewStage.REMOVED) stage = home
        else if (cardKind == CardKind.BRIEF && plan.openPageAfterTap && hasExpanded && stage != PreviewStage.REMOVED) stage = PreviewStage.EXPANDED
        val detail = listOf(identifier, value).filter(String::isNotBlank).joinToString(" = ")
        val feedback = listOf(PreviewFeedback(gesture, trace.ifEmpty { listOfNotNull(actions?.takeIf(String::isNotBlank)) }, detail))
        return PreviewResult(state.copy(stage = stage, revision = state.revision + 1, feedback = feedback), callbacks)
    }

    /** A stage transition may raise a configured surface lifecycle event once, without recursion. */
    fun withSurfaceLifecycle(before: PreviewState, result: PreviewResult): PreviewResult {
        fun isSurface(stage: PreviewStage) = stage == PreviewStage.EXPANDED || stage == PreviewStage.ATTACH
        val wasSurface = isSurface(before.stage)
        val isSurface = isSurface(result.state.stage)
        if (wasSurface == isSurface) return result
        val event = if (isSurface) CardEvent.SHOWN else CardEvent.HIDDEN
        val actions = event.field?.let(configuration::get)?.takeIf { it.isNotBlank() } ?: return result
        val response = execute(result.state, event.wire, actions)
        return PreviewResult(
            response.state.copy(feedback = result.state.feedback + response.state.feedback),
            result.callbacks + response.callbacks,
        )
    }

    private fun event(gesture: String, identifier: String, value: String) =
        PreviewEvent(kind, key, gesture, identifier, value, configuration.stringValue("data"))
}
