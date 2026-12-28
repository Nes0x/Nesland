package pl.nes0x.nesland.integration.cards

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration

/** Observable snapshot of the live cards that Nesland Island can display. */
object CardRegistry {
    private val _items = MutableStateFlow<List<IslandConfiguration>>(emptyList())
    private val _briefs = MutableStateFlow<List<IslandConfiguration>>(emptyList())
    private val _options = MutableStateFlow<List<IslandConfiguration>>(emptyList())
    private val _attachments = MutableStateFlow<List<IslandConfiguration>>(emptyList())
    private val _version = MutableStateFlow(0)

    val items: StateFlow<List<IslandConfiguration>> = _items.asStateFlow()
    val briefs: StateFlow<List<IslandConfiguration>> = _briefs.asStateFlow()
    val options: StateFlow<List<IslandConfiguration>> = _options.asStateFlow()
    val attachments: StateFlow<List<IslandConfiguration>> = _attachments.asStateFlow()
    val version: StateFlow<Int> = _version.asStateFlow()

    // StateFlow retains the previous instance when two lists compare equal. Render all
    // kinds from one publication, with the exact identities used by delayed actions.
    internal class Snapshot(val version: Int, val live: Map<String, List<IslandConfiguration>>) {
        operator fun get(kind: CardKind) = live[kind.wire].orEmpty()
    }

    @Volatile
    internal var current = Snapshot(0, emptyMap())
        private set
    val loaded: Boolean get() = current.live.isNotEmpty()

    private fun flowFor(kind: CardKind) = when (kind) {
        CardKind.ITEM -> _items
        CardKind.BRIEF -> _briefs
        CardKind.OPTION -> _options
        CardKind.ATTACH -> _attachments
    }

    fun live(kind: String): List<IslandConfiguration> = current.live[kind].orEmpty()

    @Synchronized
    fun load(context: Context) {
        val now = System.currentTimeMillis()
        update(CardEntries.kinds.associateWith { kind ->
            CardStore.load(context, kind).filter { CardEntries.isLive(it, now) }
        })
    }

    /** Drop expired cards, persist the removals and refresh every observer. */
    @Synchronized
    fun publish(context: Context): CardEntries.Publication {
        val now = System.currentTimeMillis()
        val publication = CardEntries.publication(now) { CardStore.load(context, it) }
        if (publication.changes.isNotEmpty()) CardStore.save(context, publication.changes)
        update(publication.live)
        return publication
    }

    private fun update(live: Map<String, List<IslandConfiguration>>) {
        val next = Snapshot(current.version + 1, live)
        current = next
        for (kind in CardKind.entries) flowFor(kind).value = next[kind]
        _version.value = next.version
    }
}
