package pl.nes0x.nesland.integration.island

import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.CardEventData
import pl.nes0x.islandkit.cards.configuration.CardKinds
import pl.nes0x.islandkit.cards.configuration.EntryLifetime
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.nesland.compatibility.CompatibilityRuntime
import pl.nes0x.nesland.integration.cards.CardStore
import pl.nes0x.nesland.integration.api.IslandApiAccess

import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandAttachments
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.PluginRequest
import com.sameerasw.essentials.island.plugins.BaseIslandPlugin
import com.sameerasw.essentials.island.remote.RemoteBriefCards
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import pl.nes0x.nesland.integration.cards.CardRegistry
import pl.nes0x.nesland.integration.host.CARD_PLUGIN_ID
import pl.nes0x.nesland.integration.host.CARD_SOURCE_PACKAGE
import pl.nes0x.nesland.integration.host.CardBriefMapper
import pl.nes0x.nesland.integration.host.CardAttachmentMapper
import pl.nes0x.nesland.integration.host.IslandEvents
import pl.nes0x.nesland.integration.host.IslandApiHost
import pl.nes0x.nesland.integration.host.CardItemMapper
import pl.nes0x.nesland.integration.host.IslandApiRuntime
import pl.nes0x.nesland.integration.host.NeslandInProcessHostAdapter
import pl.nes0x.nesland.integration.host.islandEntryHostTarget
import pl.nes0x.nesland.integration.tasker.NeslandTaskerProtocol
import pl.nes0x.taskerislandintegration.tasker.TaskerBlock

/**
 * Publishes saved Nesland cards into the existing Island item and Brief pipelines.
 * The plugin also installs the in-process card host, so cards expand and collapse without Binder.
 */
class NeslandCardsPlugin : BaseIslandPlugin() {
    override val id: String = CARD_PLUGIN_ID
    override val settingKeys = setOf(
        SettingsRepository.KEY_ISLAND_ATTACHMENTS,
        SettingsRepository.KEY_ISLAND_HIDDEN_ENTRIES,
    )

    private var registryJob: Job? = null
    private var installedHost: IslandApiHost? = null
    private data class RenderInputs(val version: Int, val hidden: Boolean, val attachments: Boolean, val allowOpen: Boolean)
    private var lastRender: RenderInputs? = null

    /** A queued popup belongs to this exact saved item, even if a replacement has equal values. */
    internal fun guardFor(request: PluginRequest): (() -> Boolean)? {
        val itemKey = when (request) {
            is PluginRequest.Peek -> request.itemKey
            is PluginRequest.Expand -> request.itemKey
            else -> return null
        }
        val prefix = "$CARD_SOURCE_PACKAGE:"
        if (!itemKey.startsWith(prefix)) return null
        val key = itemKey.removePrefix(prefix)
        val app = context.applicationContext
        val original = CardStore.load(app, CardKinds.ITEM).firstOrNull { it["key"] == key }
        return {
            original != null && EntryLifetime.isLive(original, System.currentTimeMillis()) &&
                CardStore.load(app, CardKinds.ITEM).any { it === original }
        }
    }

    override fun onStart() {
        val pluginContext = ctx ?: return
        val host = object : IslandApiHost {
            override val connected: Boolean = true
            override fun presentationCommand(command: com.sameerasw.essentials.island.model.IslandPresentationCommand) =
                pluginContext.presentationCommand(command)
            override fun expand(itemKey: String, sticky: Boolean) {
                pluginContext.request(PluginRequest.Expand(itemKey, sticky, manual = true))
            }
            override fun peek(itemKey: String, durationMs: Long) {
                pluginContext.request(PluginRequest.Peek(itemKey, durationMs))
            }
            override fun collapse(kind: String, key: String) {
                pluginContext.request(PluginRequest.Collapse(islandEntryHostTarget(kind, key)))
            }
            override fun keepAlive(itemKey: String) {
                pluginContext.keepAlive()
            }
            override fun openApp(kind: String, key: String) {
                NeslandInProcessHostAdapter.openOwnApp(context)
                pluginContext.request(PluginRequest.Collapse(islandEntryHostTarget(kind, key)))
            }
        }
        installedHost = host
        val wasConnected = IslandApiRuntime.connected
        IslandApiRuntime.install(host)
        if (!wasConnected && IslandApiRuntime.connected) {
            NeslandTaskerProtocol.notifyStateChanged(context, TaskerBlock.ConnectedState)
        }
        val app = context.applicationContext
        IslandEvents.listener = IslandEvents.Listener { kind, key, gesture, identifier, value, data, _ ->
            val event = CardEventData(kind, key, gesture, identifier, value, data)
            IslandEvents.broadcast(app, event)
            NeslandTaskerProtocol.emit(app, event)
        }
        // Re-arm persisted deadlines after process recreation, with callbacks already installed.
        NeslandInProcessHostAdapter.publish(app, refreshActiveState = true)
        registryJob = pluginContext.scope.launch {
            CardRegistry.version.collect { publishCurrent() }
        }
    }

    override fun onStop() {
        lastRender = null
        registryJob?.cancel()
        registryJob = null
        val wasConnected = IslandApiRuntime.connected
        val owner = installedHost ?: return
        installedHost = null
        if (!IslandApiRuntime.removeIfCurrent(owner)) return
        if (wasConnected && !IslandApiRuntime.connected) {
            NeslandTaskerProtocol.notifyStateChanged(context, TaskerBlock.ConnectedState)
        }
        IslandEvents.listener = null
        RemoteBriefCards.set(CARD_SOURCE_PACKAGE, emptyList())
        IslandAttachments.set(CARD_SOURCE_PACKAGE, emptyList())
    }

    override fun onScreenStateChanged() {
        NeslandInProcessHostAdapter.refreshExpiry(context)
        refresh()
    }

    override fun refresh() {
        if (!CardRegistry.loaded) CardRegistry.load(context)
        publishCurrent()
    }

    private fun publishCurrent() {
        val owner = installedHost ?: return
        if (ctx == null || CompatibilityRuntime.isPaused || IslandApiRuntime.host !== owner) return
        val app = context
        val cards = CardRegistry.current
        val allowOpen = IslandApiAccess.allowOpen(app)
        val inputs = RenderInputs(
            cards.version, CARD_PLUGIN_ID in settings.getIslandHiddenEntries(),
            settings.isIslandAttachmentsEnabled(), allowOpen,
        )
        if (lastRender == inputs) return
        fun handler(config: IslandConfiguration) = NeslandInProcessHostAdapter.handlerFor(app, owner, config)
        val items = if (inputs.hidden) emptyList() else buildList<IslandItem> {
            cards[CardKind.ITEM].mapNotNullTo(this) { config ->
                CardItemMapper.item(config, handler(config), allowOpen)
            }
            cards[CardKind.OPTION].mapNotNullTo(this) { config ->
                CardItemMapper.option(config, handler(config), allowOpen)
            }
        }
        publish(items)
        val briefs = cards[CardKind.BRIEF].map { config -> CardBriefMapper.remoteCard(config, handler(config), allowOpen) }
        RemoteBriefCards.set(CARD_SOURCE_PACKAGE, briefs)
        IslandAttachments.set(
            CARD_SOURCE_PACKAGE,
            if (inputs.attachments) {
                cards[CardKind.ATTACH].map { config -> CardAttachmentMapper.map(config, handler(config)) }
            } else {
                emptyList()
            },
        )
        lastRender = inputs
    }
}
