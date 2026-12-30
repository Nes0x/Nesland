package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.island.model.IslandPriorityEntries
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import pl.nes0x.nesland.R

internal enum class IslandSourceGroup {
    COMMUNICATION, DAILY, MEDIA, DEVICE, CONNECTION, EXTERNAL,
}

/** Presentation only: never use this order for runtime priority resolution. */
internal object IslandSourceGroups {
    fun group(id: String): IslandSourceGroup = when (id) {
        "calls", "notifications", "live_updates", "google_sports" -> IslandSourceGroup.COMMUNICATION
        "time", "timer", "alarm", "calendar", "navigation", "travel" -> IslandSourceGroup.DAILY
        "media" -> IslandSourceGroup.MEDIA
        "battery", "device_state", "other_profile", "flashlight", "sound_mode", "caffeinate", "conscious_gate" -> IslandSourceGroup.DEVICE
        "network", "hotspot", "nfc", "devices", "starlink" -> IslandSourceGroup.CONNECTION
        else -> IslandSourceGroup.EXTERNAL
    }

    fun visible(
        order: List<String>,
        hidden: Set<String>,
        isEntryAvailable: (String) -> Boolean = { true },
    ): List<Pair<IslandSourceGroup, List<String>>> {
        val entries = (listOf("calls") + order.filter {
            it !in hidden && it != IslandPriorityEntries.HIDE_LINE && isEntryAvailable(it)
        }).distinct()
        return IslandSourceGroup.entries.mapNotNull { group ->
            entries.filter { this.group(it) == group }.takeIf { it.isNotEmpty() }?.let { group to it }
        }
    }

    fun visibleDraft(order: List<String>, isEntryAvailable: (String) -> Boolean): List<String> =
        order.filter { it == IslandPriorityEntries.HIDE_LINE || isEntryAvailable(it) }

    /** Moving the separator cannot toggle a source omitted because its controlling tool is off. */
    fun hiddenAfterEdit(
        draft: List<String>,
        previouslyHidden: Set<String>,
        isEntryAvailable: (String) -> Boolean,
    ): Set<String> = draft.drop(draft.indexOf(IslandPriorityEntries.HIDE_LINE) + 1)
        .filterTo(mutableSetOf()) { it != IslandPriorityEntries.HIDE_LINE && isEntryAvailable(it) }
        .apply { addAll(previouslyHidden.filterNot(isEntryAvailable)) }

    /** Reordering or resetting visible rows must not move omitted tools in the saved order. */
    fun orderAfterEdit(draft: List<String>, saved: List<String>, available: (String) -> Boolean): List<String> {
        val edited = visibleDraft(draft, available) - IslandPriorityEntries.HIDE_LINE
        if (edited.toSet() != saved.filter(available).toSet()) return saved
        val rows = edited.iterator()
        return saved.map { if (available(it)) rows.next() else it }
    }

    fun priorityDraft(order: List<String>, hidden: Set<String>): List<String> =
        order.filter { it !in hidden } + IslandPriorityEntries.HIDE_LINE + order.filter { it in hidden }
}

internal fun islandSourceIcon(id: String) = islandSourceLabels[id]?.icon ?: R.drawable.rounded_apps_24
