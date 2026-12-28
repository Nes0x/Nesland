package pl.nes0x.nesland.integration.host

import pl.nes0x.islandkit.cards.configuration.CardEvent
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.nesland.integration.api.IslandApiAccess

import android.content.Context
import pl.nes0x.nesland.compatibility.CompatibilityRuntime
import android.os.Handler
import android.os.Looper
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.CardActionKind
import pl.nes0x.islandkit.cards.configuration.CardGesture
import pl.nes0x.islandkit.cards.configuration.CardKinds
import pl.nes0x.islandkit.cards.configuration.EntryLifetime
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.booleanValue
import pl.nes0x.islandkit.cards.configuration.isDisabled
import pl.nes0x.islandkit.cards.configuration.flagValue
import pl.nes0x.islandkit.cards.configuration.stringValue
import pl.nes0x.islandkit.cards.configuration.validation.validateKey
import pl.nes0x.nesland.integration.cards.CardEntries
import pl.nes0x.nesland.integration.cards.CardRegistry
import pl.nes0x.nesland.integration.cards.CardStore
import pl.nes0x.nesland.integration.tasker.NeslandTaskerProtocol
import pl.nes0x.taskerislandintegration.tasker.TaskerBlock

/**
 * Nesland's in-process host adapter. Commands update the private card store and republish
 * straight into the Island plugin pipeline; no Binder IPC is involved.
 */
object NeslandInProcessHostAdapter {
    private val main = Handler(Looper.getMainLooper())
    @Volatile
    private var pendingContext: Context? = null
    private val expiryTask = Runnable {
        pendingContext?.let { app -> refreshExpiry(app) }
    }

    /** Run any validated Island command: entry set, clear, remove, batch, or a host request. */
    @Synchronized
    fun handle(context: Context, input: IslandConfiguration): IslandCommandResult {
        val app = context.applicationContext
        if (CompatibilityRuntime.isPaused(app)) return IslandCommandResult(IslandDelivery.BLOCKED)
        if (NativeIslandActions.action(input) != null) return NativeIslandActions.execute(app, input)
        val command = IslandCommand.parse(app, input)
        if (command.action != IslandCommand.Action.REPUBLISH) {
            val now = System.currentTimeMillis()
            if (CardEntries.kinds.any { kind -> CardStore.load(app, kind).any { !CardEntries.isLive(it, now) } }) publish(app)
        }
        return execute(app, command)
    }

    @Synchronized
    internal fun refreshExpiry(context: Context) {
        if (CompatibilityRuntime.isPaused(context)) return
        pendingContext = context.applicationContext
        val deadline = EntryLifetime.earliest { CardStore.load(context, it) }
        if (deadline != null && deadline <= System.currentTimeMillis()) publish(context)
        else scheduleExpiry(deadline)
    }

    private fun scheduleExpiry(deadline: Long?) {
        main.removeCallbacks(expiryTask)
        if (deadline != null) main.postDelayed(expiryTask, EntryLifetime.delayUntil(deadline, System.currentTimeMillis()))
    }

    /** Re-read saved entries, drop expired cards, persist removals and republish to the Island. */
    fun publish(context: Context): IslandCommandResult = publish(context, refreshActiveState = false)

    @Synchronized
    internal fun publish(context: Context, refreshActiveState: Boolean): IslandCommandResult {
        val app = context.applicationContext
        if (CompatibilityRuntime.isPaused(app)) return IslandCommandResult(IslandDelivery.BLOCKED)
        pendingContext = app
        val previousKeys = liveEntryKeys(CardRegistry::live)
        val publication = CardRegistry.publish(app)
        val publishedKeys = liveEntryKeys { publication.live.getValue(it) }
        if (!CompatibilityRuntime.isPaused(app) && (refreshActiveState || previousKeys != publishedKeys)) {
            NeslandTaskerProtocol.notifyStateChanged(app, TaskerBlock.ActiveState)
        }
        scheduleExpiry(publication.nextExpiry)
        publication.expired.forEach { (kind, config) ->
            val key = config.stringValue("key")
            IslandEvents.log("expired $kind:$key")
            val actions = config.stringValue("on_expire")
            if (actions.isNotBlank() && CompatibilityRuntime.mayReportExpiry(CardEntries.expiry(config))) {
                performGesture(app, key, kind, CardEvent.EXPIRE.wire, actions, "", "", config.stringValue("data"))
            }
        }
        return IslandCommandResult(if (IslandApiRuntime.connected) IslandDelivery.SENT else IslandDelivery.STAGED)
    }

    private fun liveEntryKeys(entries: (String) -> List<IslandConfiguration>): Set<Pair<String, String>> =
        CardEntries.kinds.flatMap { kind -> entries(kind).map { kind to it.stringValue("key") } }.toSet()

    private fun execute(app: Context, command: IslandCommand): IslandCommandResult = when (command.action) {
        IslandCommand.Action.CLEAR -> clearEntries(app, command)
        IslandCommand.Action.REMOVE -> removeEntries(app, command.target, command.key)
        IslandCommand.Action.BATCH -> {
            val updates = CardEntries.batch(command.input, System.currentTimeMillis()) { CardStore.load(app, it) }
            CardStore.save(app, updates)
            publish(app).copy(saved = true)
        }
        IslandCommand.Action.SET -> setEntry(app, command)
        IslandCommand.Action.EXPAND, IslandCommand.Action.PEEK ->
            IslandCommandResult(displayEntry(app, command, expand = command.action == IslandCommand.Action.EXPAND))
        IslandCommand.Action.COLLAPSE -> withHostEntry(app, command.target, command.key) { host ->
            host.collapse(command.target, command.key)
        }
        IslandCommand.Action.KEEP_ALIVE -> withHostEntry(app, command.target, command.key) { host ->
            host.keepAlive(islandEntryHostTarget(command.target, command.key))
        }
        IslandCommand.Action.REPUBLISH -> publish(app)
        IslandCommand.Action.OPEN_APP -> openAppEntry(app, command)
    }

    private fun setEntry(app: Context, command: IslandCommand): IslandCommandResult {
        val kind = command.target
        validateKey(app, kind, command.key)
        val entries = CardEntries.upsert(CardStore.load(app, kind), kind, command.key, command.input, System.currentTimeMillis())
        CardStore.save(app, kind, entries)
        val result = publish(app).copy(saved = true)
        if (kind != CardKinds.ITEM || result.delivery != IslandDelivery.SENT) return result
        val expand = command.input.booleanValue("expand")
        if (!expand && !command.input.booleanValue("peek")) return result
        // Expiry actions during publication may already have removed this entry.
        val followUp = if (liveEntry(app, kind, command.key) !== entries.first()) IslandDelivery.MISSING
            else displayEntry(app, command, expand)
        return result.copy(followUp = followUp)
    }

    private fun displayEntry(app: Context, command: IslandCommand, expand: Boolean): IslandDelivery {
        val entry = liveEntry(app, command.target, command.key)
        displayIssue(command.target, entry, expand)?.let { return it }
        val host = IslandApiRuntime.host ?: return IslandDelivery.STAGED
        val itemKey = cardItemKey(command.key)
        if (expand) host.expand(itemKey)
        else host.peek(itemKey, command.peekMs.takeIf { it > 0 } ?: nativePeekMs(entry?.get("peek_ms")))
        return IslandDelivery.SENT
    }

    private fun openAppEntry(app: Context, command: IslandCommand): IslandCommandResult {
        if (liveEntry(app, command.target, command.key) == null) return IslandCommandResult(IslandDelivery.MISSING)
        val host = IslandApiRuntime.host ?: return IslandCommandResult(IslandDelivery.STAGED)
        if (!IslandApiAccess.allowOpen(app)) return IslandCommandResult(IslandDelivery.BLOCKED)
        host.openApp(command.target, command.key)
        return IslandCommandResult(IslandDelivery.SENT)
    }

    private fun clearEntries(app: Context, command: IslandCommand): IslandCommandResult {
        val changed = linkedMapOf<String, List<IslandConfiguration>>()
        var removed = 0
        val explicitKey = command.input.stringValue("key").isNotBlank()
        command.clearTargets.forEach { kind ->
            val current = CardStore.load(app, kind)
            val kept = retainedAfterClear(current, command.key.takeIf { explicitKey })
            if (kept.size != current.size || (!explicitKey && CardStore.unreadable(kind))) {
                removed += current.size - kept.size
                changed[kind] = kept
            }
        }
        if (changed.isNotEmpty()) CardStore.save(app, changed)
        return publish(app).copy(saved = changed.isNotEmpty(), removed = removed)
    }

    private fun removeEntries(app: Context, kind: String, key: String): IslandCommandResult {
        val current = CardStore.load(app, kind)
        val kept = current.filterNot { it["key"] == key }
        if (kept.size == current.size) return IslandCommandResult(IslandDelivery.MISSING)
        CardStore.save(app, kind, kept)
        return publish(app).copy(saved = true, removed = current.size - kept.size)
    }

    private fun liveEntry(app: Context, kind: String, key: String): IslandConfiguration? =
        CardStore.load(app, kind).firstOrNull { it["key"] == key }
            ?.takeIf { CardEntries.isLive(it, System.currentTimeMillis()) }

    private fun withHostEntry(
        app: Context,
        kind: String,
        key: String,
        block: (IslandApiHost) -> Unit,
    ): IslandCommandResult {
        if (liveEntry(app, kind, key) == null) return IslandCommandResult(IslandDelivery.MISSING)
        val host = IslandApiRuntime.host ?: return IslandCommandResult(IslandDelivery.STAGED)
        block(host)
        return IslandCommandResult(IslandDelivery.SENT)
    }

    /** Check and execute under the same lock as replacement and expiry. Two immediate
     * taps can use the same rendered switch until Compose receives the new snapshot. */
    internal fun handlerFor(app: Context, owner: IslandApiHost, entry: IslandConfiguration): IslandEntryActionHandler {
        var rendered = entry
        return IslandEntryActionHandler { kind, key, gesture, actions, identifier, value ->
            synchronized(this) {
                if (owner !== IslandApiRuntime.host || liveEntry(app, kind, key) !== rendered) return@synchronized
                if (kind == CardKinds.OPTION && gesture == OPTION_TOGGLE_GESTURE) {
                    updateOption(app, key, null)?.let { rendered = it }
                } else {
                    performGesture(app, key, kind, gesture, actions, identifier, value)
                }
            }
        }
    }

    /** Invoke every token of an Island element action list for a gesture coming from the Island UI. */
    @Synchronized
    fun performGesture(
        context: Context,
        key: String,
        kind: String,
        gesture: String,
        actionList: String,
        identifier: String,
        value: String,
        data: String? = null,
    ) {
        val app = context.applicationContext
        if (CompatibilityRuntime.isPaused(app)) return
        // Option rows own the stored checked state. Tapping one toggles it, republishes
        // and reports the change through the regular callback gesture.
        if (kind == CardKinds.OPTION && gesture == OPTION_TOGGLE_GESTURE) {
            val requested = if (value.isBlank()) null else value.flagValue() ?: return
            toggleOption(app, key, requested)
            return
        }
        val stored = CardStore.load(app, kind).firstOrNull { it["key"] == key }
        val echo = data ?: stored?.stringValue("data").orEmpty()
        val allowOpen = IslandApiAccess.allowOpen(app)
        // One plan translates the action list into ordered steps; "dismiss" is the legacy
        // alias of "collapse" and both close the same view. Card presentation (opening a page)
        // is decided by the mapper before this runs, so steps never open a page implicitly.
        val plan = CardGesture.plan(kind, gesture, actionList, allowOpen)
        for (step in plan.steps) {
            if (CompatibilityRuntime.isPaused(app)) return
            when (step.kind) {
                CardActionKind.CALLBACK -> IslandEvents.callback(app, kind, key, gesture, identifier, value, echo, echo)
                CardActionKind.COLLAPSE -> IslandApiRuntime.host?.collapse(kind, key)
                CardActionKind.EXPAND -> if (kind == CardKind.ITEM.wire) IslandApiRuntime.host?.expand(cardItemKey(key))
                CardActionKind.EXPAND_TARGET -> IslandApiRuntime.host?.expand(islandEntryExpandTarget(step.value))
                CardActionKind.PEEK -> if (kind == CardKinds.ITEM && stored != null && !stored.isDisabled("line_visible")) {
                    IslandApiRuntime.host?.peek(cardItemKey(key), nativePeekMs(stored["peek_ms"]))
                }
                CardActionKind.KEEP_ALIVE -> IslandApiRuntime.host?.keepAlive(islandEntryHostTarget(kind, key))
                CardActionKind.REMOVE -> {
                    if (kind == CardKind.ITEM.wire || kind == CardKind.BRIEF.wire) IslandApiRuntime.host?.collapse(kind, key)
                    removeEntries(app, kind, key)
                }
                CardActionKind.CLEAR -> {
                    if (kind == CardKind.ITEM.wire || kind == CardKind.BRIEF.wire) IslandApiRuntime.host?.collapse(kind, key)
                    handle(app, mapOf(CardCommand.FIELD to CardCommand.CLEAR.wire))
                }
                CardActionKind.OPEN_APP -> IslandApiRuntime.host?.openApp(kind, key)
                CardActionKind.IGNORE, CardActionKind.DEFAULT -> Unit
            }
        }
    }

    /** Update a saved switch entry and report the change to subscribed automations. */
    @Synchronized
    fun toggleOption(context: Context, key: String, checked: Boolean? = null) {
        updateOption(context.applicationContext, key, checked)
    }

    private fun updateOption(app: Context, key: String, checked: Boolean?): IslandConfiguration? {
        if (CompatibilityRuntime.isPaused(app)) return null
        val current = CardStore.load(app, CardKind.OPTION.wire)
        val entry = current.firstOrNull { it["key"] == key && CardEntries.isLive(it, System.currentTimeMillis()) } ?: return null
        val value = checked ?: !entry.booleanValue("checked")
        if (value == entry.booleanValue("checked")) return null
        val replacement = entry + ("checked" to value.toString())
        val updated = current.map { if (it === entry) replacement else it }
        CardStore.save(app, CardKind.OPTION.wire, updated)
        publish(app)
        dispatchOptionChange(key, value) { kind, eventKey, gesture, actions, identifier, eventValue ->
            performGesture(app, eventKey, kind, gesture, actions, identifier, eventValue)
        }
        return replacement
    }

    /** Open the Nesland app for an open action. The card controller checks the allow-open switch first. */
    fun openOwnApp(context: Context) {
        val app = context.applicationContext
        val intent = app.packageManager.getLaunchIntentForPackage(app.packageName) ?: return
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { app.startActivity(intent) }
    }

}

/** Emit the same switch event that automation apps offer in their Island event filter. */
internal fun dispatchOptionChange(key: String, checked: Boolean, handler: IslandEntryActionHandler) {
    handler.onGesture(
        CardKind.OPTION.wire, key, CardEvent.OPTION.wire,
        CardActionKind.CALLBACK.token, key, checked.toString(),
    )
}
