package com.sameerasw.essentials.island.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.sameerasw.essentials.island.ui.IslandLayoutSpec
import pl.nes0x.nesland.haptics.IslandHapticOverrides
import pl.nes0x.nesland.haptics.IslandHapticTarget

enum class IslandStage { Hidden, Compact, Line, Expanded }

enum class IslandTapOutcome { Rejected, Handled, Expanded, Collapsed }

enum class QueueOverflow { Number, Dot, None }

enum class CompactPlacement { Pinned, Dynamic }

// Island item priority
object IslandPriority {
    // Calls outrank everything, including the pinned time/battery.
    const val CALL = -10
    const val TIME = 0
    const val BATTERY = 1
    const val BATTERY_ALERT = 2
    const val DEVICE_STATE = 4

    const val TIMER_OVERRIDE = 5
    const val CALENDAR_OVERRIDE = 6

    const val PROGRESS = 8
    const val NOTIFICATION = 10
    const val FLASHLIGHT = 20
    const val NAVIGATION = 22
    const val GOOGLE_SPORTS = 24
    const val TIMER = 25
    const val MEDIA = 30
    const val CONSCIOUS_GATE = 40
    const val CAFFEINATE = 44
    const val TRAVEL = 45
    const val CALENDAR = 50
    const val SOUND_MODE = 55
    const val SIGNAL = 57
    const val NETWORK = 60
    const val HOTSPOT = 61
    const val DEVICES = 62
    const val STARLINK = 63
    const val NFC = 64
    const val OTHER_PROFILE = 65
    const val ALARM = 90
    const val DEFAULT = 100
}

class CompactCell(
    val key: String,
    // Shown only when this item is alone in a centred compact island, on the side opposite its cells.
    val soloOnly: Boolean = false,
    val edgePadded: Boolean = false,
    val content: @Composable () -> Unit,
)

class IslandLiveCard(
    val key: String,
    val icon: @Composable () -> Unit,
    val value: String,
    val label: String,
    val onClick: (() -> Unit)? = null,
)

class LineContent(
    val icon: @Composable () -> Unit,
    start: String,
    end: String,
    val endSlot: (@Composable () -> Unit)? = null,
    val showLeftIcon: Boolean = true,
    // Icon + title only on line peek
    val condensed: Boolean = false,
    val counter: Boolean = false,
    val inlineText: String? = null,
) {
    val start: String = start.singleLine()
    val end: String = end.singleLine()
}

private val LINE_BREAKS = Regex("\\s*[\\r\\n\\u2028\\u2029]+\\s*")

private fun String.singleLine(): String = trim().replace(LINE_BREAKS, "  ")

interface IslandExpandedScope {
    val isolatedPreview: Boolean get() = false
    val spec: IslandLayoutSpec
    val accent: Color
    val current: Boolean get() = true
    fun collapse()
    fun dismiss()
    fun openApp()

    // Makes the island window focusable so a text field can take the keyboard
    fun setTextInput(active: Boolean)

    // Call while the user is doing something
    fun keepAlive()

    fun holdOpen(held: Boolean) {}
}

class ExpandedContent(val content: @Composable (IslandExpandedScope) -> Unit)

class InteractionOverrides(
    val onTap: (() -> Boolean)? = null,
    val onLongPress: (() -> Unit)? = null,
    val onExpandedTap: (() -> Boolean)? = null,
    val onLineTap: (() -> Boolean)? = null,
    val haptics: IslandHapticOverrides = IslandHapticOverrides.Empty,
    val hapticTarget: IslandHapticTarget = IslandHapticTarget.PILL,
    // Opt in only when tapping should open the source before the ordinary expansion path.
    val openOnTap: Boolean = false,
    // Side-effecting actions may require the actual tapped source, not a fallback expansion target.
    val directTapOnly: Boolean = false,
) {
    companion object {
        val Default = InteractionOverrides()
    }
}

class StackIcon(
    val key: String,
    val current: Boolean = false,
    val onSelect: (() -> Unit)? = null,
    val animateVisibility: Boolean = true,
    val fill: Boolean = false,
    val widthFactor: Float = 1f,
    val onLongPress: (() -> Unit)? = null,
    // Notifications keep stable, immediate entry but may still animate removal.
    val animateRemoval: Boolean = animateVisibility,
    val groupSize: Int = 1,
    val onGroupTap: (() -> Unit)? = null,
    val content: @Composable (size: Dp) -> Unit,
)

class SideBubble(
    val priority: Int,
    val onOpen: () -> Unit,
    val icons: List<StackIcon> = emptyList(),
    val content: (@Composable (Dp) -> Unit)? = null,
    val whenOccupiedOnly: Boolean = false,
    val onDismiss: (() -> Unit)? = null,
    val maxIcons: Int? = null,
    val overflow: QueueOverflow = QueueOverflow.Number,
    // Compact cells' worth of room the bubble takes beside the camera
    val cells: Int = 1,
    val soloIcons: List<StackIcon>? = null,
    val liveCount: Int = 0,
    val onCycle: ((step: Int) -> Unit)? = null,
    val rotation: QueueRotation? = null,
) {
    val hasContent: Boolean get() = content != null || icons.isNotEmpty()
}

class QueueRotation(val id: Int, val key: String, val step: Int)

object SideBubblePriority {
    const val NOTIFICATION = 0
    const val MEDIA = 5
    const val PROGRESS = 10
}

object IslandChips {
    val items = setOf(
        "media", "calendar", "timer", "alarm", "caffeinate", "flashlight", "sound_mode", "devices", "travel", "navigation", "call",
    )

    // These sources use normal compact cells; notifications, media and progress provide their own bubbles.
    val bubbleable: Set<String> by lazy {
        IslandPriorityEntries.all.flatMapTo(mutableSetOf()) { it.pluginIds }
            .plus("call") - setOf("media", "notifications", "progress")
    }
}

data class OutlineEffect(val color: Color, val style: Style, val shadow: Boolean = false) {
    enum class Style {
        Trace,
        Pulse,
    }
}

enum class IslandShake {
    Once,
    Ringing,
}

class QueueInfo(
    val next: IslandItem,
    val onAdvance: () -> Unit,
)

enum class ExpandedSurfaceStyle { Default, Layered }

class IslandItem(
    val key: String,
    val priority: Int,
    val placement: CompactPlacement,
    val compact: List<CompactCell>,
    val line: LineContent? = null,
    val expanded: ExpandedContent? = null,
    val accent: Color? = null,
    val outlineAccent: Color? = null,
    val outlineEffect: OutlineEffect? = null,
    val shake: IslandShake? = null,
    val dismissible: Boolean = false,
    val onDismiss: (() -> Unit)? = null,
    val expandedTimeoutMs: Long? = null,
    val onExpandedTimeout: (() -> Unit)? = null,
    val onClearAll: (() -> Unit)? = null,
    val onSnoozeAll: ((Int) -> Unit)? = null,
    val onOpen: (() -> Unit)? = null,
    val interactions: InteractionOverrides = InteractionOverrides.Default,
    val queue: QueueInfo? = null,
    // Owning app; used to hide the item while that app is in the foreground.
    val sourcePackage: String? = null,
    // Temporary priority while the item's state is urgent; null falls back to `priority`.
    val priorityOverride: Int? = null,
    // Identifies the content currently shown, so a new one pulses even when the item key is unchanged.
    val contentId: String? = null,
    val updateKey: String? = null,
    
    val compactVisible: Boolean = true,
    val needsCompanyAtCenter: Boolean = false,
    val sideBubble: SideBubble? = null,
    val companionOnly: Boolean = false,
    val bypassLauncherOnly: Boolean = false,
    val hideExpandedQueue: Boolean = false,
    val expandedQueueOnly: Boolean = false,
    val queueAccent: Color? = null,

    val attachmentAnchor: String? = null,
    val attachmentTitle: String? = null,
    val attachmentActive: Boolean = true,
    val attachmentPositionMs: (() -> Long)? = null,

    val stack: List<StackIcon> = emptyList(),
    val queued: List<StackIcon>? = null,
    val priorityGroup: String? = null,
    // Rendered inside a colored chip when Island chips is enabled.
    val chip: Boolean = key in IslandChips.items,
    val expandedSurfaceStyle: ExpandedSurfaceStyle = ExpandedSurfaceStyle.Layered,
    val expandedParticles: Boolean = false,
    val chipLabel: String? = null,
    val chipProgress: Float? = null,
    val chipStacked: Boolean = false,
    val holdsExpanded: Boolean = false,
    val liveCards: List<IslandLiveCard> = emptyList(),
    val inlinePeek: Boolean = false,
    // Optional native element choices override source defaults, not global feature gates.
    val chipOverride: Boolean? = null,
    val bubbleOverride: Boolean? = null,
    // A list can consume a dismissal without dismissing its entire expanded surface.
    val dismissInPlace: Boolean = false,
) {
    var userPriority: Int? = null

    // Solo cells supplement a primary cell. They cannot own a compact surface by themselves.
    val hasCompactContent: Boolean get() = compactVisible && compact.any { !it.soloOnly }

    fun withInlineBubble(cell: CompactCell, replace: Boolean = !compactVisible) = IslandItem(
        key = key,
        priority = priority,
        placement = placement,
        compact = if (replace) listOf(cell) else listOf(cell) + compact.take(1),
        line = line,
        expanded = expanded,
        accent = accent,
        outlineAccent = outlineAccent,
        outlineEffect = outlineEffect,
        shake = shake,
        dismissible = dismissible,
        onDismiss = onDismiss,
        dismissInPlace = dismissInPlace,
        expandedTimeoutMs = expandedTimeoutMs,
        onExpandedTimeout = onExpandedTimeout,
        onOpen = onOpen,
        onClearAll = onClearAll,
        onSnoozeAll = onSnoozeAll,
        interactions = interactions,
        queue = queue,
        sourcePackage = sourcePackage,
        priorityOverride = priorityOverride,
        contentId = contentId,
        updateKey = updateKey,
        compactVisible = true,
        needsCompanyAtCenter = needsCompanyAtCenter,
        sideBubble = null,
        companionOnly = companionOnly,
        bypassLauncherOnly = bypassLauncherOnly,
        hideExpandedQueue = hideExpandedQueue,
        expandedQueueOnly = expandedQueueOnly,
        queueAccent = queueAccent,
        attachmentAnchor = attachmentAnchor,
        attachmentTitle = attachmentTitle,
        attachmentActive = attachmentActive,
        attachmentPositionMs = attachmentPositionMs,
        stack = stack,
        queued = queued,
        priorityGroup = priorityGroup,
        chip = chip,
        expandedSurfaceStyle = expandedSurfaceStyle,
        expandedParticles = expandedParticles,
        chipLabel = chipLabel,
        chipProgress = chipProgress,
        chipStacked = chipStacked,
        holdsExpanded = holdsExpanded,
        liveCards = liveCards,
        inlinePeek = inlinePeek,
        chipOverride = chipOverride,
        bubbleOverride = bubbleOverride,
    ).also { it.userPriority = userPriority }

    fun asInlinePeek(cells: List<CompactCell>) = IslandItem(
        key = key,
        priority = priority,
        placement = CompactPlacement.Dynamic,
        compact = cells,
        line = line,
        expanded = expanded,
        accent = accent,
        outlineAccent = outlineAccent,
        outlineEffect = outlineEffect,
        shake = shake,
        onOpen = onOpen,
        interactions = interactions,
        sourcePackage = sourcePackage,
        contentId = contentId,
        updateKey = updateKey,
        chip = false,
        inlinePeek = true,
    ).also { it.userPriority = userPriority }

    fun withChip(value: Boolean) = IslandItem(
        key = key,
        priority = priority,
        placement = placement,
        compact = compact,
        line = line,
        expanded = expanded,
        accent = accent,
        outlineAccent = outlineAccent,
        outlineEffect = outlineEffect,
        shake = shake,
        dismissible = dismissible,
        onDismiss = onDismiss,
        dismissInPlace = dismissInPlace,
        expandedTimeoutMs = expandedTimeoutMs,
        onExpandedTimeout = onExpandedTimeout,
        onClearAll = onClearAll,
        onSnoozeAll = onSnoozeAll,
        onOpen = onOpen,
        interactions = interactions,
        queue = queue,
        sourcePackage = sourcePackage,
        priorityOverride = priorityOverride,
        contentId = contentId,
        updateKey = updateKey,
        compactVisible = compactVisible,
        needsCompanyAtCenter = needsCompanyAtCenter,
        sideBubble = sideBubble,
        companionOnly = companionOnly,
        bypassLauncherOnly = bypassLauncherOnly,
        hideExpandedQueue = hideExpandedQueue,
        expandedQueueOnly = expandedQueueOnly,
        queueAccent = queueAccent,
        attachmentAnchor = attachmentAnchor,
        attachmentTitle = attachmentTitle,
        attachmentActive = attachmentActive,
        attachmentPositionMs = attachmentPositionMs,
        stack = stack,
        queued = queued,
        priorityGroup = priorityGroup,
        chip = value,
        expandedSurfaceStyle = expandedSurfaceStyle,
        expandedParticles = expandedParticles,
        chipLabel = chipLabel,
        chipProgress = chipProgress,
        chipStacked = chipStacked,
        holdsExpanded = holdsExpanded,
        liveCards = liveCards,
        inlinePeek = inlinePeek,
        chipOverride = chipOverride,
        bubbleOverride = bubbleOverride,
    ).also { it.userPriority = userPriority }

    val effectivePriority: Int get() = priorityOverride ?: userPriority ?: priority

    init {
        require(compact.size <= 2 && (compact.isNotEmpty() || (!compactVisible && !inlinePeek))) {
            "IslandItem $key must have 1..2 compact cells when compact or inline content is shown"
        }
    }
}

sealed interface PluginRequest {
    data class ProviderArrival(val item: IslandItem) : PluginRequest
    data class Peek(val itemKey: String, val durationMs: Long, val sticky: Boolean = false) : PluginRequest
    data class Expand(val itemKey: String, val sticky: Boolean = false, val manual: Boolean = false) : PluginRequest
    // Resolve the optional follow-up only after this collapse commits and its focus is released.
    data class Collapse(val itemKey: String, val peekAfter: (() -> Long?)? = null) : PluginRequest
}
