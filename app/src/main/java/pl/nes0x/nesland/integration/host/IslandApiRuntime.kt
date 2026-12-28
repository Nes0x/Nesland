package pl.nes0x.nesland.integration.host

import com.sameerasw.essentials.island.plugins.brief.BriefPlugin
import com.sameerasw.essentials.island.model.IslandPresentationCommand
import com.sameerasw.essentials.island.model.IslandPresentationResult
import pl.nes0x.islandkit.cards.configuration.CardKinds

/**
 * In-process bridge between the automation API and the live Island coordinator.
 * No Binder connection is needed: the plugin publishes directly into the Island plugin pipeline.
 */
interface IslandApiHost {
    val connected: Boolean
    fun expand(itemKey: String, sticky: Boolean = false)
    fun peek(itemKey: String, durationMs: Long)
    fun collapse(kind: String, key: String)
    fun keepAlive(itemKey: String)
    fun openApp(kind: String, key: String)
    fun presentationCommand(command: IslandPresentationCommand): IslandPresentationResult = IslandPresentationResult.BLOCKED
}

/** Brief cards live in the single panel owned by BriefPlugin, not in a namespaced item. */
fun islandEntryHostTarget(kind: String, key: String, briefKey: String = BriefPlugin.ITEM_KEY): String =
    when (kind) {
        CardKinds.BRIEF -> briefKey
        CardKinds.OPTION -> cardOptionKey(key)
        else -> cardItemKey(key)
    }

/** An expand target without a namespace refers to a card entry key. */
fun islandEntryExpandTarget(rawKey: String, briefKey: String = BriefPlugin.ITEM_KEY): String =
    if (rawKey == briefKey) briefKey else cardItemKey(rawKey)

object IslandApiRuntime {
    @Volatile
    private var current: IslandApiHost? = null

    val connected: Boolean get() = current?.connected == true
    val host: IslandApiHost? get() = current

    @Synchronized
    fun install(host: IslandApiHost) {
        current = host
    }

    fun remove(host: IslandApiHost) {
        removeIfCurrent(host)
    }

    @Synchronized
    internal fun removeIfCurrent(host: IslandApiHost): Boolean {
        if (current !== host) return false
        current = null
        return true
    }
}
