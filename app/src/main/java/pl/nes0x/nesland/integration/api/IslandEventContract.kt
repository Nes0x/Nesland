package pl.nes0x.nesland.integration.api

import pl.nes0x.islandkit.cards.configuration.CardEventData

/** Public event broadcast and shared automation variable names for every Island item type. */
object IslandEventContract {
    const val ACTION = "pl.nes0x.nesland.action.ISLAND_EVENT"
    const val KIND = CardEventData.KIND
    const val KEY = CardEventData.KEY
    const val GESTURE = CardEventData.GESTURE
    const val ID = CardEventData.ID
    const val VALUE = CardEventData.VALUE
    const val DATA = CardEventData.DATA

    val fields: List<String> = CardEventData.names
}
