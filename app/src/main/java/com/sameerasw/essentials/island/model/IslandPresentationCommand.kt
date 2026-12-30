package com.sameerasw.essentials.island.model

/** Explicit native-only presentation actions. They never call a source's destructive callbacks. */
enum class IslandPresentationAction(val wire: String, val requiresSource: Boolean = false) {
    HIDE("native_hide"),
    RESTORE("native_restore"),
    EXPAND("native_expand", true),
    COLLAPSE("native_collapse"),
    PEEK("native_peek", true);

    companion object {
        fun fromWire(value: String?) = entries.firstOrNull { it.wire == value }
    }
}

/** Source IDs match the Island source settings catalog, not user-supplied item identifiers. */
object IslandPresentationSources {
    const val ALL_BUILT_IN = "builtin_all"
    const val ALL_ELEMENTS = "island_all"
    private val byPlugin = IslandPriorityEntries.all
        .filterNot { it.id == IslandPriorityEntries.NATIVE_ITEMS }
        .flatMap { entry -> entry.pluginIds.map { it to entry.id } }.toMap() +
        mapOf("brief" to "brief", "call" to "calls")
    val builtIn = (byPlugin.values + listOf("time", "battery")).toSet()

    /** The actual plugin owns classification. A provider cannot impersonate a built-in via priorityGroup. */
    fun sourceGroup(pluginId: String, priorityGroup: String?): String? = when (pluginId) {
        IslandPriorityEntries.NATIVE_ITEMS -> IslandPriorityEntries.NATIVE_ITEMS
        "time_battery" -> priorityGroup?.takeIf { it == "time" || it == "battery" }
        else -> byPlugin[pluginId]
    }

    // Definitively unsupported view types are omitted from the editor; dynamically absent
    // presentation types are still detected from the actual current IslandItem.
    private val noExpanded = setOf("time", "battery", "devices", "device_state", "nfc", "other_profile", "hotspot", "network", "sound_mode")
    private val noLine = setOf("time", "brief", "live_updates")

    fun supports(target: String, action: IslandPresentationAction): Boolean =
        if (target !in builtIn) !action.requiresSource && target in setOf(ALL_BUILT_IN, ALL_ELEMENTS)
        else when (action) {
            IslandPresentationAction.EXPAND -> target !in noExpanded
            IslandPresentationAction.PEEK -> target !in noLine
            else -> true
        }

    fun matches(target: String, pluginId: String, priorityGroup: String?): Boolean {
        val group = sourceGroup(pluginId, priorityGroup) ?: return false
        return when (target) {
            ALL_ELEMENTS -> true
            ALL_BUILT_IN -> group != IslandPriorityEntries.NATIVE_ITEMS
            else -> group == target && group in builtIn
        }
    }
}

data class IslandPresentationCommand(
    val action: IslandPresentationAction,
    val target: String,
    val peekMs: Long = DEFAULT_PEEK_MS,
) {
    companion object {
        const val DEFAULT_PEEK_MS = 3_000L
        val peekRangeMs = 1_000L..10_000L
        fun parsePeekMs(value: String?): Long? =
            if (value == null) DEFAULT_PEEK_MS else value.trim().toLongOrNull()?.takeIf { it in peekRangeMs }
    }
}

enum class IslandPresentationResult { APPLIED, MISSING, BLOCKED, NO_VIEW, NO_LINE }
