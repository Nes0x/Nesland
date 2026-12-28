package pl.nes0x.nesland.integration.cards

import android.content.Context
import pl.nes0x.islandkit.cards.configuration.CardEntryStore
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration

/** Private storage for saved Island entries. */
object CardStore {
    private const val CARDS_PREFS = "nesland_cards"
    private val entries = CardEntryStore { it.getSharedPreferences(CARDS_PREFS, Context.MODE_PRIVATE) }

    internal fun unreadable(kind: String) = entries.unreadable(kind)

    fun load(context: Context, kind: String) = entries.load(context, kind)

    fun save(context: Context, kind: String, list: List<IslandConfiguration>) = save(context, mapOf(kind to list))

    fun save(context: Context, lists: Map<String, List<IslandConfiguration>>) = entries.save(context, lists)
}
