package com.sameerasw.essentials.island.state

import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.Presentation
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.IslandChips
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.island.model.IslandStage
import com.sameerasw.essentials.island.model.IslandPresentationAction
import com.sameerasw.essentials.island.model.IslandPresentationCommand
import com.sameerasw.essentials.island.model.IslandPresentationResult
import com.sameerasw.essentials.island.model.IslandPresentationSources
import com.sameerasw.essentials.island.model.IslandTapOutcome
import com.sameerasw.essentials.island.model.PluginRequest
import com.sameerasw.essentials.island.model.QueueOverflow
import com.sameerasw.essentials.island.model.QueueRotation
import com.sameerasw.essentials.island.model.SideBubble
import com.sameerasw.essentials.island.model.SideBubblePriority
import com.sameerasw.essentials.island.model.StackIcon
import com.sameerasw.essentials.island.ui.activityBubbleIcons
import com.sameerasw.essentials.island.ui.OVERLAP_MAX
import com.sameerasw.essentials.island.ui.inlineBubbleCell
import com.sameerasw.essentials.island.ui.inlinePeekCells
import com.sameerasw.essentials.island.ui.overlapMinFactor
import com.sameerasw.essentials.island.ui.overlapSlots
import kotlin.math.abs
import kotlin.math.ceil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class IslandUiState(
    val stage: IslandStage = IslandStage.Hidden,
    val items: Map<String, IslandItem> = emptyMap(),
    val arrangement: CompactArrangement = CompactArrangement.Empty,
    val focusedKey: String? = null,
    val sideBubble: SideBubble? = null,
    val sideBubbleKey: String? = null,
    val splitBubble: SideBubble? = null,
    val splitBubbleKey: String? = null,
    val playgroundSession: Long? = null,
) {
    val focused: IslandItem? get() = focusedKey?.let { items[it] }
}

fun interface Cancellable {
    fun cancel()
}

/** A gesture can interrupt the animation without committing a pending close. */
typealias IslandCollapseAnimator = (finish: (completed: Boolean) -> Unit) -> Cancellable

fun interface DelayScheduler {
    fun schedule(delayMs: Long, action: () -> Unit): Cancellable
}

class IslandController(
    private val scheduler: DelayScheduler,
    private val publishGlobalItems: Boolean = true,
    private val anchorProvider: () -> CameraAnchor = { CameraAnchor.Center },
) {
    private val _state = MutableStateFlow(IslandUiState())
    val state: StateFlow<IslandUiState> = _state.asStateFlow()

    var maxCells: Int = CompactLayoutEngine.MAX_CELLS
    var compactFits: ((before: List<String>, after: List<String>, leftHub: Float, rightHub: Float, growing: Boolean) -> Int?)? = null
    var compactCellWidth: (String) -> Float = { 1f }
    var compactBubbleWidth: (cells: Int, split: Boolean) -> Float = { cells, _ -> cells.toFloat() }
    var balanceCompact: Boolean = true
    var persistentOrder: Boolean = false
    var chipsEnabled: Boolean = false
    var secondaryBubbleEnabled: Boolean = true
    var secondaryBubbleMax: Int = 0
    var wideMediaBubble: Boolean = false
    var expandedBubbles: Boolean = false
    var bubbleOnRight: Boolean = false
    var splitBubbles: Boolean = false
    var liveByPriority: Boolean = false
    var swipeSwitch: Boolean = true
    private var bubbledSources: Set<String> = emptySet()
    private val liveOrder = mutableListOf<String>()
    private val liveUrgent = mutableSetOf<String>()
    private var liveSortedByPriority = false
    private var rotation: QueueRotation? = null
    private var pairedInputs: PairedInputs? = null

    private var playgroundSession: Long? = null
    private var samples = emptyMap<String, List<IslandItem>>()
    private val renderedSources get() = if (playgroundSession == null) itemsBySource else samples
    private var liveDismissed = false
    private var savedOrder = emptyList<String>()

    /** Keep the live owners and their automation hide stamps intact behind the samples. */
    internal fun setPlayground(session: Long?) {
        if (playgroundSession == session) return
        clearFocus()
        userHold = false
        feedbackActive = false
        holdFocus = false
        pairedInputs = null
        rotation = null
        samples = emptyMap()
        if (playgroundSession == null) {
            liveDismissed = isDismissed
            savedOrder = liveOrder.toList()
        }
        liveOrder.clear()
        liveUrgent.clear()
        liveSortedByPriority = false
        if (session == null) {
            liveOrder.addAll(savedOrder)
            savedOrder = emptyList()
        }
        isDismissed = session == null && liveDismissed
        playgroundSession = session
        if (session != null && publishGlobalItems) {
            IslandItemsState.publish(emptyMap(), emptySet(), emptySet())
            IslandItemsState.publishPresence(emptyMap(), emptySet())
        }
        recompute()
    }

    internal fun setPlaygroundItems(session: Long, items: List<IslandItem>) {
        if (playgroundSession != session || samples["playground"] == items) return
        samples = mapOf("playground" to items)
        recompute()
    }

    fun setBubbledSources(sources: Set<String>) {
        if (bubbledSources == sources) return
        bubbledSources = sources
        recompute()
    }

    private var briefOnlySources: Set<String> = emptySet()

    fun setBriefOnlySources(sources: Set<String>) {
        if (briefOnlySources == sources) return
        briefOnlySources = sources
        recompute()
    }

    fun cycleLive(step: Int) {
        if (liveOrder.size < 2) return
        val moved = liveOrder.removeAt(if (step > 0) 0 else liveOrder.lastIndex)
        if (step > 0) liveOrder.add(moved) else liveOrder.add(0, moved)
        rotation = QueueRotation((rotation?.id ?: 0) + 1, moved, step)
        recompute()
    }
    private var feedbackActive = false

    fun setFeedbackActive(active: Boolean) {
        if (feedbackActive == active) return
        feedbackActive = active
        recompute()
    }
    var lineStageEnabled: Boolean = true
    var inlinePeekEnabled: Boolean = true
    var expandedTimeoutMs: Long = 0L
    var managesOwnTimeout: (String) -> Boolean = { false }
    var keepExpanded: (String) -> Boolean = { false }
    var holdFocus: Boolean = false
    var onStageChanged: ((IslandStage) -> Unit)? = null
    var onStateChanged: ((IslandUiState) -> Unit)? = null
    var onAutoExpand: (() -> Unit)? = null
    var onManualExpand: ((String) -> Unit)? = null
    var isDismissed = false
        private set

    var collapseAnimator: IslandCollapseAnimator? = null
        set(value) {
            if (field !== value) cancelPendingCollapse()
            field = value
        }
    private class PendingCollapse {
        var animation: Cancellable? = null
    }
    private var pendingCollapse: PendingCollapse? = null

    private fun cancelPendingCollapse() {
        val previous = pendingCollapse ?: return
        pendingCollapse = null
        previous.animation?.cancel()
    }

    private val itemsBySource = LinkedHashMap<String, List<IslandItem>>()

    // Hide current eligible elements only, never change a preference or invoke source callbacks.
    // Replacing or removing a source item releases the old hide automatically.
    private data class HiddenStamp(val contentId: String?, val sourcePackage: String?)
    private val automationHidden = mutableMapOf<Pair<String, String>, HiddenStamp>()
    private fun IslandItem.hideStamp() = HiddenStamp(contentId, sourcePackage)
    private fun isAutomationHidden(source: String, item: IslandItem): Boolean =
        automationHidden.isNotEmpty() && automationHidden[source to item.key] == item.hideStamp()
    private var suppressed = false
    private var automaticFocus = false
    private var expandedKey: String? = null
    private var peekKey: String? = null
    private var peekTimer: Cancellable? = null
    private var peekDurationMs: Long = 0L
    private var expandedTimer: Cancellable? = null
    private var stickyFocus = false

    private var onLauncher = true
    private var landscape = false
    private var launcherModes: Map<String, String> = emptyMap()
    private var rotationModes: Map<String, String> = emptyMap()
    private var lockModes: Map<String, String> = emptyMap()
    private var locked = false
    private var deviceLocked = false
    private var chipOverrides: Map<String, Boolean> = emptyMap()
    private var updateOnlySources: Set<String> = emptySet()
    private var updateOnlyProviders: Set<String> = emptySet()
    private var updateRevealMs: Long = 0L
    private val seenUpdates = mutableMapOf<String, String?>()
    private val revealTimers = mutableMapOf<String, Cancellable>()

    fun setItems(sourceId: String, items: List<IslandItem>) {
        val previous = itemsBySource[sourceId].orEmpty()
        itemsBySource[sourceId] = items
        if (automationHidden.isNotEmpty()) {
            val current = items.associateBy { it.key }
            automationHidden.entries.removeAll { (key, stamp) ->
                key.first == sourceId && current[key.second]?.hideStamp() != stamp
            }
        }
        val updated = trackUpdates(sourceId, previous, items)
        if (playgroundSession != null) return
        reconcileAutomaticReplacement(sourceId, previous, items)
        recompute()
        updated.firstOrNull()?.let { handle(PluginRequest.Peek(it, updateRevealMs)) }
    }

    // A plugin can reuse one Island key for multiple entries. Never publish a new
    // entry in the old automatic card before checking how the replacement may appear.
    internal var replacementPopup: (String, IslandItem) -> PluginRequest? = { _, _ -> null }

    private fun reconcileAutomaticReplacement(sourceId: String, previous: List<IslandItem>, items: List<IslandItem>) {
        if (!automaticFocus) return
        val focused = expandedKey ?: peekKey ?: return
        val old = previous.firstOrNull { it.key == focused } ?: return
        val next = items.firstOrNull { it.key == focused } ?: return
        if (old.contentId == next.contentId && old.sourcePackage == next.sourcePackage) return
        when (val request = replacementPopup(sourceId, next)) {
            is PluginRequest.Collapse -> clearFocus()
            is PluginRequest.Peek -> {
                if (expandedKey == null) return
                clearFocus()
                if (next.line != null) {
                    startPeek(next, request.durationMs, request.sticky, automatic = true)
                }
            }
            else -> Unit
        }
    }

    fun setUpdateOnly(sources: Set<String>, providers: Set<String>, revealMs: Long) {
        if (updateOnlySources == sources && updateOnlyProviders == providers && updateRevealMs == revealMs) return
        updateOnlySources = sources
        updateOnlyProviders = providers
        updateRevealMs = revealMs
        recompute()
    }

    private fun isUpdateOnly(sourceId: String, item: IslandItem): Boolean =
        sourceId in updateOnlySources || item.key.substringBefore(':') in updateOnlyProviders

    private fun trackUpdates(sourceId: String, previous: List<IslandItem>, items: List<IslandItem>): List<String> {
        if (seenUpdates.isEmpty() && updateOnlySources.isEmpty() && updateOnlyProviders.isEmpty()) return emptyList()
        val currentKeys = items.mapTo(mutableSetOf()) { it.key }
        previous.filter { it.key !in currentKeys }.forEach {
            seenUpdates.remove(it.key)
            revealTimers.remove(it.key)?.cancel()
        }
        return items.filter { isUpdateOnly(sourceId, it) }.mapNotNull { item ->
            val signature = item.updateKey ?: item.contentId
            if (item.key in seenUpdates && seenUpdates[item.key] == signature) return@mapNotNull null
            seenUpdates[item.key] = signature
            revealTimers.remove(item.key)?.cancel()
            if (playgroundSession != null) return@mapNotNull null
            revealTimers[item.key] = scheduler.schedule(updateRevealMs) {
                revealTimers.remove(item.key)
                recompute()
            }
            item.key
        }
    }

    fun setVisibilityRules(
        onLauncher: Boolean,
        landscape: Boolean,
        launcherModes: Map<String, String>,
        rotationModes: Map<String, String>,
        chipOverrides: Map<String, Boolean>,
        locked: Boolean = false,
        lockModes: Map<String, String> = emptyMap(),
        deviceLocked: Boolean = locked,
    ) {
        if (this.onLauncher == onLauncher && this.landscape == landscape && this.launcherModes == launcherModes &&
            this.rotationModes == rotationModes && this.chipOverrides == chipOverrides &&
            this.locked == locked && this.lockModes == lockModes && this.deviceLocked == deviceLocked
        ) {
            return
        }
        this.locked = locked
        this.deviceLocked = deviceLocked
        this.lockModes = lockModes
        this.onLauncher = onLauncher
        this.landscape = landscape
        this.launcherModes = launcherModes
        this.rotationModes = rotationModes
        this.chipOverrides = chipOverrides
        recompute()
    }

    private fun allowedByVisibilityRules(group: String, item: IslandItem): Boolean {
        val launcherOk =
            item.bypassLauncherOnly ||
                item.key == expandedKey ||
                when (launcherModes[group]) {
                    SettingsRepository.ISLAND_LAUNCHER_HIDE -> !onLauncher
                    SettingsRepository.ISLAND_LAUNCHER_ONLY -> onLauncher
                    else -> true
                }
        val rotationOk =
            when (rotationModes[group]) {
                SettingsRepository.ISLAND_ROTATION_PORTRAIT -> !landscape
                SettingsRepository.ISLAND_ROTATION_LANDSCAPE -> landscape
                else -> true
            }
        val lockOk =
            when (lockModes[group]) {
                SettingsRepository.ISLAND_LOCK_UNLOCKED -> !locked
                SettingsRepository.ISLAND_LOCK_UNLOCKED_KEYGUARD -> !deviceLocked
                SettingsRepository.ISLAND_LOCK_LOCKED -> locked
                else -> true
            }
        return launcherOk && rotationOk && lockOk
    }

    fun relayout() = recompute()

    fun dismissIsland() {
        if (isDismissed) return
        isDismissed = true
        clearFocus()
        recompute()
    }

    fun restoreIsland(): Boolean {
        if (!isDismissed) return false
        isDismissed = false
        recompute()
        return _state.value.stage != IslandStage.Hidden
    }

    fun setSuppressed(value: Boolean) {
        if (suppressed == value) return
        suppressed = value
        if (value) clearFocus()
        recompute()
    }

    internal var presentation: (String, IslandItem) -> Presentation = { _, _ -> Presentation.NORMAL }

    internal fun refreshPresentation() = recompute()

    fun handle(request: PluginRequest) {
        if (playgroundSession != null) return
        if (request is PluginRequest.Collapse) {
            if (expandedKey == request.itemKey || peekKey == request.itemKey) {
                collapseThen {
                    val duration = request.peekAfter?.invoke()
                    if (duration != null && expandedKey == null && peekKey == null) {
                        handle(PluginRequest.Peek(request.itemKey, duration))
                    }
                }
            }
            return
        }
        if (request is PluginRequest.Expand && request.manual) {
            expand(request.itemKey, request.sticky, manual = true)
            return
        }
        val key = when (request) {
            is PluginRequest.Peek -> request.itemKey
            is PluginRequest.Expand -> request.itemKey
            else -> return
        }
        val item = allItems()[key] ?: return
        val source = itemsBySource.entries.firstOrNull { (_, items) -> items.any { it.key == key } }?.key ?: return
        val style = presentation(source, item)
        val sticky = when (request) {
            is PluginRequest.Peek -> request.sticky
            is PluginRequest.Expand -> request.sticky
        }
        when (style) {
            Presentation.HIDDEN, Presentation.COMPACT, Presentation.COMPACT_INLINE -> return
            Presentation.LINE -> {
                if (expandedKey == key) {
                    clearFocus()
                    if (item.line == null) {
                        recompute()
                        return
                    }
                }
                val duration = (request as? PluginRequest.Peek)?.durationMs
                    ?: expandedTimeoutMs.takeIf { it > 0 } ?: 3000L
                peek(key, duration, force = true, sticky = sticky, automatic = true)
                return
            }
            Presentation.NORMAL -> if (request is PluginRequest.Peek) {
                peek(key, request.durationMs, sticky = sticky, automatic = true)
                return
            }
            Presentation.EXPANDED -> Unit
        }
        if (expandedKey?.let { it != key && holdsExpanded(it) } == true) return
        expand(key, sticky, automatic = true)
        if (expandedKey == key) onAutoExpand?.invoke()
    }

    var fallbackTapKey: (() -> String?)? = null
    var opensOnExpandedTap: (IslandItem) -> Boolean = { false }
    var onOpenRequested: ((String) -> Unit)? = null

    /** Shared callback for native opening requests, not a claim that the external app launched. */
    fun requestOpen(item: IslandItem): Boolean {
        val action = item.onOpen ?: return false
        onOpenRequested?.invoke(item.key)
        action()
        return true
    }

    fun onTap(itemKey: String?): Boolean = onTapOutcome(itemKey) != IslandTapOutcome.Rejected

    fun onTapOutcome(itemKey: String?): IslandTapOutcome {
        val current = _state.value
        return when (current.stage) {
            IslandStage.Hidden -> IslandTapOutcome.Rejected
            IslandStage.Expanded -> {
                val focused = current.focused
                val handled = focused?.interactions?.onExpandedTap?.invoke() == true
                if (!handled && focused != null && opensOnExpandedTap(focused)) requestOpen(focused)
                collapse()
                if (handled) IslandTapOutcome.Handled else IslandTapOutcome.Collapsed
            }
            IslandStage.Line -> current.focusedKey?.let {
                val focused = current.focused
                if (focused?.interactions?.onLineTap?.invoke() == true) return IslandTapOutcome.Handled
                if (focused != null && openSourceOnTap(focused)) {
                    collapse()
                    return IslandTapOutcome.Handled
                }
                expand(it, manual = true)
                if (_state.value.stage == IslandStage.Expanded) IslandTapOutcome.Expanded else IslandTapOutcome.Handled
            } ?: IslandTapOutcome.Rejected
            IslandStage.Compact -> {
                val tapped = itemKey?.let { current.items[it] }
                if (tapped?.expanded == null && tapped?.interactions?.onTap?.invoke() == true) return IslandTapOutcome.Handled
                if (tapped != null && openSourceOnTap(tapped)) return IslandTapOutcome.Handled
                val target = tapped?.takeIf { it.expanded != null }
                    ?: fallbackTapKey?.invoke()?.let { current.items[it] }?.takeIf { it.expanded != null }
                    ?: return IslandTapOutcome.Rejected
                if ((!target.interactions.directTapOnly || tapped?.key == target.key) &&
                    target.interactions.onTap?.invoke() == true
                ) return IslandTapOutcome.Handled
                expand(target.key, manual = true)
                if (_state.value.stage == IslandStage.Expanded) IslandTapOutcome.Expanded else IslandTapOutcome.Handled
            }
        }
    }

    private fun openSourceOnTap(item: IslandItem): Boolean =
        item.interactions.openOnTap && requestOpen(item)

    fun onLongPress(itemKey: String?) {
        val current = _state.value
        val item = (if (current.stage == IslandStage.Compact) itemKey?.let { current.items[it] } else current.focused)
            ?: return
        val action = item.interactions.onLongPress
        if (action != null) action() else if (!requestOpen(item)) return
        collapse()
    }

    fun dismissFocused(): Boolean {
        val item = _state.value.focused ?: return false
        if (!item.dismissible) return false
        if (item.dismissInPlace || item.queue != null) {
            item.onDismiss?.invoke()
            restartExpandedTimer()
            return true
        }
        clearFocus()
        item.onDismiss?.invoke()
        recompute()
        return true
    }

    fun advanceFocused(): Boolean {
        val queue = _state.value.focused?.queue ?: return false
        // An explicit gesture may open an entry even when its automatic mode is icons-only.
        automaticFocus = false
        queue.onAdvance()
        restartExpandedTimer()
        return true
    }

    fun collapse() = collapseThen {}

    private fun collapseThen(onCommitted: () -> Unit) {
        val animator = collapseAnimator
        val stage = _state.value.stage
        if (animator == null || isDismissed || (stage != IslandStage.Expanded && stage != IslandStage.Line)) {
            collapseNow()
            onCommitted()
            return
        }
        if (pendingCollapse != null) return
        val collapse = PendingCollapse()
        pendingCollapse = collapse
        collapse.animation = animator { completed ->
            if (pendingCollapse === collapse) {
                pendingCollapse = null
                if (completed) {
                    collapseNow()
                    onCommitted()
                }
            }
        }
    }

    fun collapseImmediately() = collapseNow()

    private fun collapseNow() {
        clearFocus()
        recompute()
    }

    fun holdsExpanded(itemKey: String): Boolean = allItems(includeBriefOnly = true)[itemKey]?.holdsExpanded == true

    fun canExpand(itemKey: String): Boolean = !suppressed && allItems(includeBriefOnly = true)[itemKey]?.expanded != null

    fun expand(itemKey: String, sticky: Boolean = false, manual: Boolean = false, automatic: Boolean = false) {
        val item = allItems(includeBriefOnly = true)[itemKey] ?: return
        if (item.expanded == null || suppressed) return
        if (manual) onManualExpand?.invoke(itemKey)
        cancelPendingCollapse()
        cancelPeek()
        expandedKey = itemKey
        automaticFocus = automatic
        stickyFocus = sticky
        restartExpandedTimer()
        recompute()
    }

    fun peek(itemKey: String, durationMs: Long, force: Boolean = false, sticky: Boolean = false, automatic: Boolean = false) {
        if ((!lineStageEnabled && !force) || suppressed || expandedKey != null) return
        val item = allItems()[itemKey] ?: return
        if (item.line == null) return
        startPeek(item, durationMs, sticky, automatic)
        recompute()
    }

    private fun startPeek(item: IslandItem, durationMs: Long, sticky: Boolean, automatic: Boolean) {
        val itemKey = item.key
        cancelPendingCollapse()
        cancelPeek()
        if (item.inlinePeek && inlinePeekEnabled) {
            inlineKey = itemKey
            inlineTimer = scheduler.schedule(durationMs) {
                if (inlineKey == itemKey) {
                    inlineKey = null
                    recompute()
                }
            }
            recompute()
            return
        }
        peekKey = itemKey
        automaticFocus = automatic
        stickyFocus = sticky
        peekDurationMs = durationMs
        schedulePeekEnd(itemKey)
    }

    private var userHold = false

    private var inlineKey: String? = null
    private var inlineTimer: Cancellable? = null

    fun setUserHold(held: Boolean) {
        if (userHold == held) return
        userHold = held
        if (held) {
            expandedTimer?.cancel()
            expandedTimer = null
        } else {
            restartExpandedTimer()
        }
    }

    fun onUserInteraction() {
        if (expandedKey != null) restartExpandedTimer()
        peekKey?.let { key ->
            peekTimer?.cancel()
            schedulePeekEnd(key)
        }
    }

    private fun schedulePeekEnd(itemKey: String) {
        if (holdFocus || stickyFocus) return
        peekTimer = scheduler.schedule(peekDurationMs) {
            if (peekKey == itemKey) {
                peekKey = null
                recompute()
            }
        }
    }

    private fun restartExpandedTimer() {
        expandedTimer?.cancel()
        expandedTimer = null
        val key = expandedKey ?: return
        val item = allItems()[key] ?: return
        val timeout = item.expandedTimeoutMs ?: expandedTimeoutMs
        if (timeout <= 0L || holdFocus || stickyFocus || userHold || managesOwnTimeout(key) || keepExpanded(key)) return
        expandedTimer = scheduler.schedule(timeout) {
            if (expandedKey == key) {
                expandedTimer = null
                val current = allItems()[key]
                current?.onExpandedTimeout?.invoke() ?: collapse()
            }
        }
    }

    private fun cancelPeek() {
        inlineTimer?.cancel()
        inlineTimer = null
        inlineKey = null
        peekTimer?.cancel()
        peekTimer = null
        peekKey = null
        stickyFocus = false
    }

    private fun clearFocus() {
        automaticFocus = false
        cancelPendingCollapse()
        cancelPeek()
        expandedTimer?.cancel()
        expandedTimer = null
        expandedKey = null
    }

    /** Called on the coordinator main thread, after the live/screen/preview authorization checks. */
    internal fun applyPresentationCommand(command: IslandPresentationCommand): IslandPresentationResult {
        if (playgroundSession != null) return IslandPresentationResult.BLOCKED
        if (suppressed || !IslandPresentationSources.supports(command.target, command.action))
            return IslandPresentationResult.BLOCKED
        val available = allItems(includeBriefOnly = true)
        val matching = itemsBySource.flatMap { (source, items) ->
            items.filter { IslandPresentationSources.matches(command.target, source, it.priorityGroup) }
                .map { source to it }
        }
        val candidates = matching.filter { (_, item) -> item.key in available }
        when (command.action) {
            IslandPresentationAction.HIDE -> {
                if (candidates.isEmpty()) return IslandPresentationResult.MISSING
                candidates.forEach { (source, item) -> automationHidden[source to item.key] = item.hideStamp() }
                val keys = candidates.mapTo(mutableSetOf()) { it.second.key }
                if (expandedKey in keys || peekKey in keys || inlineKey in keys) clearFocus()
                recompute()
            }
            IslandPresentationAction.RESTORE -> {
                val keys = matching.mapTo(mutableSetOf()) { (source, item) -> source to item.key }
                val removed = automationHidden.keys.removeAll(keys)
                if (!removed) return IslandPresentationResult.MISSING
                recompute()
            }
            IslandPresentationAction.COLLAPSE -> {
                if (candidates.none { (_, item) -> item.key == expandedKey || item.key == peekKey || item.key == inlineKey })
                    return IslandPresentationResult.MISSING
                collapse()
            }
            IslandPresentationAction.EXPAND -> {
                if (candidates.isEmpty()) return IslandPresentationResult.MISSING
                val item = candidates.mapNotNull { (_, item) -> available[item.key] }
                    .sortedBy { it.effectivePriority }.firstOrNull { it.expanded != null }
                    ?: return IslandPresentationResult.NO_VIEW
                expand(item.key, manual = true)
                if (_state.value.focusedKey != item.key || _state.value.stage != IslandStage.Expanded)
                    return IslandPresentationResult.BLOCKED
            }
            IslandPresentationAction.PEEK -> {
                if (candidates.isEmpty()) return IslandPresentationResult.MISSING
                val compactAvailable = allItems()
                val item = candidates.mapNotNull { (_, item) -> compactAvailable[item.key] }
                    .sortedBy { it.effectivePriority }.firstOrNull { it.line != null }
                    ?: return IslandPresentationResult.NO_LINE
                if (!lineStageEnabled || expandedKey != null) return IslandPresentationResult.BLOCKED
                peek(item.key, command.peekMs.coerceIn(IslandPresentationCommand.peekRangeMs))
                if (peekKey != item.key && inlineKey != item.key) return IslandPresentationResult.BLOCKED
            }
        }
        return IslandPresentationResult.APPLIED
    }

    private fun eligible(source: String, item: IslandItem): Boolean =
        !isAutomationHidden(source, item) && presentation(source, item) != Presentation.HIDDEN &&
            allowedByVisibilityRules(item.priorityGroup ?: source, item) &&
            (!isUpdateOnly(source, item) || item.key in revealTimers || item.key == expandedKey)

    internal fun allowedInSampleBrief(item: IslandItem) = playgroundSession != null && eligible("playground", item)

    private fun allItems(
        includeBriefOnly: Boolean = false,
        briefOnly: MutableMap<String, IslandItem>? = null,
    ): Map<String, IslandItem> = buildMap {
        for ((source, items) in renderedSources) {
            for (item in items) {
                val group = item.priorityGroup ?: source
                val inBrief = !includeBriefOnly && item.key != expandedKey && group in briefOnlySources
                if ((inBrief && briefOnly == null) || !eligible(source, item)) continue
                val chip = if (playgroundSession != null) item.chip else
                    item.chipOverride ?: chipOverrides[group] ?: (item.chip || group in IslandChips.items)
                val display = inlineBubbleIfDisabled(if (chip == item.chip) item else item.withChip(chip))
                if (inBrief) briefOnly?.put(item.key, display) else put(item.key, display)
            }
        }
    }

    private fun inlineBubbleIfDisabled(item: IslandItem): IslandItem {
        val bubble = item.sideBubble
        if (secondaryBubbleEnabled || bubble == null || !bubble.hasContent || bubble.whenOccupiedOnly) return item
        return item.withInlineBubble(inlineBubbleCell(bubble, item.key), replace = !item.compactVisible || bubble.priority == SideBubblePriority.MEDIA)
    }

    private fun recompute() {
        val publishLive = publishGlobalItems && playgroundSession == null
        val briefOnly = if (publishLive && !suppressed && briefOnlySources.isNotEmpty())
            linkedMapOf<String, IslandItem>() else null
        val items = if (suppressed) emptyMap() else allItems(briefOnly = briefOnly)
        if (expandedKey != null && items[expandedKey]?.expanded == null) {
            cancelPendingCollapse()
            expandedTimer?.cancel()
            expandedKey = null
        }
        if (peekKey != null && items[peekKey]?.line == null) {
            cancelPendingCollapse()
            cancelPeek()
        }
        val inline = inlineKey?.let { items[it] }?.takeIf { it.line != null && it.inlinePeek }
            ?.let { it.asInlinePeek(inlinePeekCells(it)) }
        if (inlineKey != null && inline == null) {
            inlineTimer?.cancel()
            inlineTimer = null
            inlineKey = null
        }

        val liveProgress = items.values.any { item ->
            item.sideBubble?.let { it.priority == SideBubblePriority.PROGRESS && !it.whenOccupiedOnly && it.icons.isNotEmpty() } == true
        }
        val anchor = anchorProvider()
        val center = anchor == CameraAnchor.Center
        val mediaItem = items.values.firstOrNull { it.sideBubble?.let { bubble -> bubble.priority == SideBubblePriority.MEDIA && bubble.icons.isNotEmpty() } == true }
        val chips = if (secondaryBubbleEnabled) {
            renderedSources.flatMap { (source, candidates) ->
                candidates.filter { item -> item.bubbleOverride ?: ((item.priorityGroup ?: source) in bubbledSources) }
            }
                .mapNotNull { items[it.key] }
                .filter { it.hasCompactContent && it.sideBubble?.hasContent != true }
                .filterNot { inline != null && it.key.substringBefore('.') == inline.key.substringBefore('.') }
                .sortedBy { it.effectivePriority }
        } else {
            emptyList()
        }
        fun ownerFor(split: Boolean): IslandItem? = items.values
            .filter { secondaryBubbleEnabled && it.sideBubble?.hasContent == true && it.sideBubble.priority != SideBubblePriority.MEDIA }
            .filter { !split || it.sideBubble!!.priority != SideBubblePriority.PROGRESS }
            .sortedBy { it.sideBubble!!.priority }
            .firstOrNull { candidate ->
                !candidate.sideBubble!!.whenOccupiedOnly || items.values.any {
                    it.key != candidate.key &&
                        it.hasCompactContent &&
                        it.placement == CompactPlacement.Dynamic &&
                        it.sideBubble?.whenOccupiedOnly != true
                }
            }
        val hasLive = liveProgress || mediaItem?.sideBubble?.icons?.isNotEmpty() == true || chips.isNotEmpty()
        val split = splitBubbles && secondaryBubbleEnabled && center && hasLive
        val notificationOwner = if (split) ownerFor(true) else null
        val mediaBubble = mediaItem?.sideBubble?.takeIf { secondaryBubbleEnabled && (split || !liveProgress) }
        val bubbleOwner = if (split) notificationOwner else ownerFor(false)
        val chipKeys = chips.mapTo(HashSet()) { it.key }
        val roomyMerged = mergedBubble(items, bubbleOwner.takeUnless { split }, mediaBubble, chips, single = false)
        val shrink = inline != null && !inlineFits(
            inline,
            hub = if (split) bubbleOwner?.sideBubble else roomyMerged ?: bubbleOwner?.sideBubble,
            activities = roomyMerged.takeIf { split },
            hubOnRight = bubbleOnRight && center,
        )
        val merged = if (shrink) mergedBubble(items, bubbleOwner.takeUnless { split }, mediaBubble, chips, single = true) else roomyMerged
        val usesBubbleOnly = (split || merged == null) && bubbleOwner?.sideBubble?.whenOccupiedOnly == true
        fun SideBubble?.fitted() = if (shrink) this?.singleIcon() else this
        val hub = (if (split) bubbleOwner?.sideBubble else merged ?: bubbleOwner?.sideBubble).fitted()
        val activities = merged.takeIf { split }.fitted()
        val hubFactor = hub?.let { overlapMinFactor(it.icons) } ?: 0f
        val activityFactor = activities?.let { overlapMinFactor(it.icons) } ?: 0f
        val hubCells = if (hub != null) ceil(hubFactor).toInt() else 0
        val activityCells = if (activities != null) ceil(activityFactor).toInt() else 0
        val hubWidth = hub?.let { compactBubbleWidth(it.cells.coerceAtLeast(1), false) } ?: 0f
        val activityWidth = activities?.let { compactBubbleWidth(it.cells.coerceAtLeast(1), true) } ?: 0f
        val hubOnRight = bubbleOnRight && center
        val leftWidth = if (hubOnRight) activityWidth else hubWidth
        val rightWidth = if (hubOnRight) hubWidth else activityWidth
        // Both bubbles still consume their own independent side width.
        val paired = split && hub != null && activities != null
        val mirrored = center && if (leftWidth != rightWidth) rightWidth > leftWidth else bubbleOnRight
        fun CompactArrangement.flipped() = if (mirrored) CompactArrangement(after, before, visibleItems) else this
        val bubbleCount = listOfNotNull(hub, activities).size
        val pool = inline?.let(::listOf) ?: items.values.filter {
            it.hasCompactContent &&
                !(usesBubbleOnly && it.key == bubbleOwner.key) &&
                !(mediaBubble != null && it.key == mediaItem.key) &&
                it.key !in chipKeys
        }
        val entries = pool.map { item ->
            CompactEntry(
                item.key,
                item.effectivePriority,
                item.placement == CompactPlacement.Pinned,
                item.compact.filterNot { it.soloOnly }.map { it.key },
                item.compact.filter { it.soloOnly }.map { it.key },
                item.needsCompanyAtCenter,
                item.companionOnly,
                chipsEnabled && item.chip,
            )
        }
        val leftHub = if (hubOnRight) activityFactor else hubFactor
        val rightHub = if (hubOnRight) hubFactor else activityFactor
        val inputs = if (paired) PairedInputs(entries, bubbleOnRight, balanceCompact, persistentOrder, maxCells) else null
        val wasPaired = pairedInputs != null
        val sameInputs = inputs != null && inputs == pairedInputs
        pairedInputs = inputs
        val arrangement = CompactLayoutEngine.arrange(
            entries,
            anchor,
            maxCells = maxCells,
            leftExtra = abs(hubCells - activityCells),
            balance = balanceCompact || paired,
            persistentOrder = persistentOrder,
            highFirst = bubbleCount > 0 || mirrored,
            cellWidth = compactCellWidth,
            leftExtraWidth = abs(leftWidth - rightWidth),
            previous = _state.value.arrangement.flipped(),
            fits = compactFits?.let { fits ->
                val shown = (_state.value.arrangement.before + _state.value.arrangement.after).toSet()
                val wrapped: (List<String>, List<String>) -> Int? = { before, after ->
                    val growing = (before + after).any { it !in shown }
                    if (mirrored) fits(after, before, leftHub, rightHub, growing) else fits(before, after, leftHub, rightHub, growing)
                }
                wrapped
            },
        ).flipped().let { next ->
            val current = _state.value.arrangement
            val fits = compactFits
            val stays = paired && next.canStayAs(current, sameInputs, wasPaired) &&
                (fits == null || fits(current.before, current.after, leftHub, rightHub, false) != null)
            if (stays) current else next
        }
        val focusedKey = expandedKey ?: peekKey
        val stage = when {
            feedbackActive && !suppressed && expandedKey == null && peekKey == null -> IslandStage.Compact
            items.isEmpty() -> IslandStage.Hidden
            inline != null && expandedKey == null -> IslandStage.Compact
            expandedKey != null -> IslandStage.Expanded
            peekKey != null -> IslandStage.Line
            isDismissed -> IslandStage.Hidden
            arrangement.visibleItems.isEmpty() && bubbleOwner == null && merged == null -> IslandStage.Hidden
            else -> IslandStage.Compact
        }
        val previous = _state.value.stage
        val shownArrangement = if (isDismissed && inline == null) CompactArrangement.Empty else arrangement
        val shownItems = if (inline != null) items + (inline.key to inline) else items
        val bubble = hub.takeUnless { isDismissed }
        // Adding/removing media must not animate the entire notification stack out and back in.
        val bubbleKey = when {
            isDismissed -> null
            bubbleOwner?.sideBubble?.priority == SideBubblePriority.NOTIFICATION -> bubbleOwner.key
            merged != null && !split -> MERGED_BUBBLE_KEY
            else -> bubbleOwner?.key
        }
        val splitBubble = activities.takeUnless { isDismissed }
        _state.value = IslandUiState(
            stage, shownItems, shownArrangement, focusedKey, bubble, bubbleKey,
            splitBubble, ACTIVITY_BUBBLE_KEY.takeIf { splitBubble != null }, playgroundSession,
        )
        if (publishLive) {
            val shownKeys = if (isDismissed) {
                listOfNotNull(focusedKey).toSet()
            } else {
                arrangement.visibleItems + listOfNotNull(bubbleOwner?.key, mediaItem?.key.takeIf { mediaBubble != null }, focusedKey) + chipKeys
            }
            briefOnly?.keys?.removeAll(items.keys)
            if (briefOnly.isNullOrEmpty()) IslandItemsState.publish(items, shownKeys)
            else IslandItemsState.publish(items + briefOnly, shownKeys, briefOnly.keys)
            IslandItemsState.publishPresence(itemsBySource, shownKeys)
        }
        if (previous != stage) onStageChanged?.invoke(stage)
        onStateChanged?.invoke(_state.value)
    }

    private data class PairedInputs(
        val entries: List<CompactEntry>,
        val bubbleOnRight: Boolean,
        val balance: Boolean,
        val persistentOrder: Boolean,
        val maxCells: Int,
    )

    // Keep cells between resizing bubbles on their side when they still fit.
    // An actual source/priority/layout change is not treated as bubble resize.
    private fun CompactArrangement.canStayAs(previous: CompactArrangement, sameInputs: Boolean, wasPaired: Boolean): Boolean {
        if (visibleItems != previous.visibleItems) return false
        val lone = visibleItems.size == 1 && (before.isEmpty() || after.isEmpty())
        val moved = before == previous.after && after == previous.before
        return (lone && moved && (sameInputs || !wasPaired)) ||
            (sameInputs && (before + after).toSet() == (previous.before + previous.after).toSet())
    }

    private class LiveEntry(val key: String, val narrow: StackIcon, val wide: StackIcon?, val urgent: Boolean = false, val priority: Int = IslandPriority.DEFAULT)

    private fun ordered(live: List<LiveEntry>): List<LiveEntry> {
        val byKey = live.associateBy { it.key }
        liveOrder.retainAll(byKey.keys)
        val added = byKey.keys.filter { it !in liveOrder }
        if (liveByPriority) {
            if (!liveSortedByPriority) liveOrder.sortBy { byKey.getValue(it).priority }
            added.sortedBy { byKey.getValue(it).priority }.forEach { key ->
                val priority = byKey.getValue(key).priority
                val at = liveOrder.indexOfFirst { byKey.getValue(it).priority > priority }
                liveOrder.add(if (at < 0) liveOrder.size else at, key)
            }
        } else {
            liveOrder.addAll(0, added)
        }
        liveSortedByPriority = liveByPriority
        liveUrgent.retainAll(live.filter { it.urgent }.mapTo(HashSet()) { it.key })
        live.asReversed().forEach {
            if (it.urgent && liveUrgent.add(it.key)) {
                liveOrder.remove(it.key)
                liveOrder.add(0, it.key)
            }
        }
        return liveOrder.mapNotNull(byKey::get)
    }

    private fun inlineFits(
        inline: IslandItem,
        hub: SideBubble?,
        activities: SideBubble?,
        hubOnRight: Boolean,
    ): Boolean {
        val fits = compactFits ?: return true
        val hubFactor = hub?.let { overlapMinFactor(it.icons) } ?: 0f
        val activityFactor = activities?.let { overlapMinFactor(it.icons) } ?: 0f
        val left = if (hubOnRight) activityFactor else hubFactor
        val right = if (hubOnRight) hubFactor else activityFactor
        val first = inline.compact.take(1).map { it.key }
        val rest = inline.compact.drop(1).map { it.key }
        return fits(first, rest, left, right, false) != null || fits(rest, first, left, right, false) != null
    }

    private fun SideBubble.singleIcon(): SideBubble =
        if (icons.isEmpty()) {
            this
        } else {
            SideBubble(
                priority = priority,
                onOpen = onOpen,
                icons = icons.take(1),
                content = content,
                whenOccupiedOnly = whenOccupiedOnly,
                onDismiss = onDismiss,
                maxIcons = 1,
                overflow = QueueOverflow.None,
                liveCount = minOf(liveCount, 1),
                onCycle = onCycle,
                rotation = rotation,
            )
        }

    private fun mergedBubble(
        items: Map<String, IslandItem>,
        owner: IslandItem?,
        media: SideBubble?,
        chips: List<IslandItem>,
        single: Boolean,
    ): SideBubble? {
        if (!secondaryBubbleEnabled) return null
        val progress = items.values
            .filter { item -> item.sideBubble?.let { it.priority == SideBubblePriority.PROGRESS && !it.whenOccupiedOnly && it.icons.isNotEmpty() } == true }
        val entries = buildList {
            progress.forEach { item ->
                val bubble = item.sideBubble ?: return@forEach
                bubble.icons.forEachIndexed { index, icon ->
                    add(LiveEntry(icon.key, icon, bubble.soloIcons?.getOrNull(index), priority = item.effectivePriority))
                }
            }
            media?.icons?.firstOrNull()?.let { add(LiveEntry(it.key, it, media.soloIcons?.firstOrNull(), priority = items.values.firstOrNull { item -> item.sideBubble === media }?.effectivePriority ?: IslandPriority.MEDIA)) }
            chips.forEach { item ->
                val (narrow, wide) = activityBubbleIcons(item, chipsEnabled && item.chip) { onTap(item.key) }
                add(LiveEntry(item.key, narrow, wide, item.priorityOverride != null || item.priority < 0, item.effectivePriority))
            }
        }
        if (entries.isEmpty()) return null
        val live = ordered(entries)
        val notifications = owner?.sideBubble?.takeIf { it.priority != SideBubblePriority.PROGRESS }
        val front = live.first()
        val expandFront = if (front.key == media?.icons?.firstOrNull()?.key) wideMediaBubble else expandedBubbles
        val liveIcons = listOf(front.wide?.takeIf { expandFront && !single } ?: front.narrow) +
            live.drop(1).take(OVERLAP_MAX - 1).map { it.narrow }
        val icons = liveIcons + notifications?.icons.orEmpty()
        val notificationCount = notifications?.icons?.size ?: 0
        val liveSlots = liveIcons.size + liveIcons.count { it.widthFactor > 1f }
        val maxIcons = when {
            notificationCount == 0 -> liveSlots
            secondaryBubbleMax > 0 -> liveSlots + minOf(notificationCount, secondaryBubbleMax)
            else -> 0
        }
        val cap = overlapSlots(icons, maxIcons.takeIf { it > 0 } ?: (liveSlots + OVERLAP_MAX))
        val shown = icons.size.coerceIn(1, cap)
        val overflow = if (icons.size > cap && notifications?.overflow != QueueOverflow.None) 0.3f else 0f
        val wide = icons.take(shown).sumOf { (it.widthFactor - 1f).coerceAtLeast(0f).toDouble() }.toFloat()
        val cells = maxOf(ceil(1f + 0.55f * (shown - 1) + overflow + wide).toInt(), notifications?.cells ?: 1)
        return SideBubble(
            priority = SideBubblePriority.PROGRESS,
            onOpen = notifications?.onOpen ?: front.narrow.onSelect ?: {},
            icons = icons,
            onDismiss = notifications?.onDismiss,
            maxIcons = maxIcons,
            overflow = notifications?.overflow ?: QueueOverflow.Number,
            cells = cells,
            liveCount = liveIcons.size,
            onCycle = if (swipeSwitch && live.size > 1) ::cycleLive else null,
            rotation = rotation,
        )
    }

    companion object {
        const val MERGED_BUBBLE_KEY = "bubbles.merged"
        const val ACTIVITY_BUBBLE_KEY = "bubbles.activities"
    }
}
