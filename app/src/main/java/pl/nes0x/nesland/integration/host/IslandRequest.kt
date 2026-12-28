package pl.nes0x.nesland.integration.host

import android.content.Context
import com.sameerasw.essentials.island.model.IslandPresentationCommand
import pl.nes0x.nesland.compatibility.CompatibilityRuntime
import pl.nes0x.nesland.integration.api.IslandEventContract
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.CardEventData
import pl.nes0x.islandkit.cards.configuration.CardKinds
import pl.nes0x.islandkit.cards.configuration.hasExpanded
import pl.nes0x.islandkit.cards.configuration.isDisabled
import pl.nes0x.nesland.R
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.stringValue
import pl.nes0x.islandkit.cards.configuration.targetKey
import pl.nes0x.islandkit.cards.configuration.validation.targetKind
import pl.nes0x.islandkit.cards.configuration.validation.validateInput
import pl.nes0x.nesland.integration.cards.CardEntries

internal fun nativePeekMs(raw: String?, fallback: Long = IslandPresentationCommand.DEFAULT_PEEK_MS): Long =
    raw?.trim()?.toLongOrNull()?.takeIf { it > 0 }?.coerceIn(IslandPresentationCommand.peekRangeMs) ?: fallback

/** The command has already narrowed the list to a kind. Preserve an explicit legacy key. */
internal fun retainedAfterClear(entries: List<IslandConfiguration>, explicitKey: String?): List<IslandConfiguration> =
    if (explicitKey == null) emptyList() else entries.filterNot { it["key"] == explicitKey }

enum class IslandDelivery { SENT, STAGED, REJECTED, BLOCKED, NO_VIEW, NO_LINE, MISSING, WRONG_TYPE, BRIEF_INACTIVE }

internal fun IslandDelivery.message(context: Context): String = context.getString(
    when (this) {
        IslandDelivery.SENT -> R.string.card_studio_test_sent
        IslandDelivery.STAGED -> R.string.card_studio_test_staged
        IslandDelivery.BLOCKED -> R.string.card_studio_test_blocked
        IslandDelivery.NO_VIEW -> R.string.card_studio_test_no_view
        IslandDelivery.MISSING -> R.string.card_studio_test_missing
        IslandDelivery.NO_LINE -> R.string.studio_no_line
        IslandDelivery.WRONG_TYPE -> R.string.studio_wrong_type
        IslandDelivery.BRIEF_INACTIVE -> R.string.studio_inactive_page
        IslandDelivery.REJECTED -> R.string.card_studio_test_rejected
    },
)

/** Check the merged entry, including previously saved visibility flags. */
internal fun displayIssue(kind: String, entry: IslandConfiguration?, expand: Boolean): IslandDelivery? = when {
    kind != CardKinds.ITEM -> IslandDelivery.WRONG_TYPE
    entry == null -> IslandDelivery.MISSING
    expand && !entry.hasExpanded() -> IslandDelivery.NO_VIEW
    !expand && entry.isDisabled("line_visible") -> IslandDelivery.NO_LINE
    else -> null
}

data class IslandCommandResult(
    val delivery: IslandDelivery,
    val saved: Boolean = false,
    val removed: Int? = null,
    val audioSkipped: Boolean = false,
    val extensionsSkipped: Boolean = false,
    val followUp: IslandDelivery? = null,
) {
    fun message(context: Context): String = listOfNotNull(
        delivery.message(context), followUp?.takeIf { it != IslandDelivery.SENT }?.message(context),
    ).joinToString(" ")

    /** Compact value for automation output variables and exported diagnostics. */
    fun deliveryCode(): String = when {
        delivery != IslandDelivery.SENT -> delivery.name.lowercase()
        audioSkipped || extensionsSkipped -> "partial"
        else -> "sent"
    }
}

/** One validated Island command, for any supported element or host action. */
class IslandCommand private constructor(context: Context, val input: IslandConfiguration) {
    enum class Action(val wire: String) {
        SET(CardCommand.SET.wire),
        CLEAR(CardCommand.CLEAR.wire),
        REMOVE(CardCommand.REMOVE.wire),
        EXPAND(CardCommand.EXPAND.wire),
        COLLAPSE(CardCommand.COLLAPSE.wire),
        OPEN_APP(CardCommand.OPEN_APP.wire),
        KEEP_ALIVE(CardCommand.KEEP_ALIVE.wire),
        PEEK(CardCommand.PEEK.wire),
        REPUBLISH(CardCommand.REPUBLISH.wire),
        BATCH(CardCommand.BATCH.wire),
    }

    val action: Action = actions[input.stringValue(CardCommand.FIELD).trim().lowercase()]
        ?: throw IllegalArgumentException(context.getString(pl.nes0x.nesland.R.string.island_tasker_err_action))
    val target: String = targetKind(context, input)
    val key: String = targetKey(input)
    val clearTargets: Set<String>
        get() = if (input.stringValue("kind").isBlank()) CardEntries.kinds else setOf(target)
    val peekMs: Long = nativePeekMs(input["peek_ms"], fallback = 0L)

    companion object {
        private val actions = Action.entries.associateBy(Action::wire) +
            // Retired command alias: "dismiss" and "collapse" close the same view.
            (CardCommand.DISMISS.wire to Action.COLLAPSE)

        fun parse(context: Context, input: IslandConfiguration): IslandCommand {
            val validated = validateInput(context, input, nativePresentationEnabled = true).toMutableMap()
            if (validated.stringValue("kind").isBlank()) validated.remove("kind")
            return IslandCommand(context, validated)
        }
    }
}

/** Callback channel for gestures and lifecycle events. Tasker and diagnostics subscribe to it. */
object IslandEvents {
    const val ACTION = IslandEventContract.ACTION

    fun interface Listener {
        fun onIslandEvent(
            kind: String,
            key: String,
            gesture: String,
            identifier: String,
            value: String,
            data: String,
            echo: String,
        )
    }

    @Volatile
    var listener: Listener? = null

    private val recent = ArrayDeque<String>()

    fun callback(
        appContext: Context,
        kind: String,
        key: String,
        gesture: String,
        identifier: String,
        value: String,
        data: String,
        echo: String,
    ) {
        if (CompatibilityRuntime.isPaused(appContext)) return
        log("event $kind:$key $gesture${if (identifier.isNotEmpty()) " [$identifier=$value]" else ""}")
        val current = listener ?: return
        runCatching { current.onIslandEvent(kind, key, gesture, identifier, value, data, echo) }
    }

    @Synchronized
    fun log(line: String) {
        val stamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
        recent.addLast("$stamp $line")
        while (recent.size > 40) recent.removeFirst()
    }

    @Synchronized
    fun recentLines(): List<String> = recent.reversed()

    /**
     * Emits the same event as a broadcast for automation hosts that do not run Locale plugin events.
     * Receivers can listen for [ACTION] and read kind, key, gesture, id, value and data extras.
     */
    fun broadcast(context: Context, kind: String, key: String, gesture: String, identifier: String, value: String, data: String) =
        broadcast(context, CardEventData(kind, key, gesture, identifier, value, data))

    fun broadcast(context: Context, event: CardEventData) {
        if (CompatibilityRuntime.isPaused(context)) return
        val intent = android.content.Intent(ACTION).addFlags(android.content.Intent.FLAG_RECEIVER_FOREGROUND)
        event.fields().forEach { (name, value) -> intent.putExtra(name, value) }
        runCatching { context.sendBroadcast(intent) }
    }
}
