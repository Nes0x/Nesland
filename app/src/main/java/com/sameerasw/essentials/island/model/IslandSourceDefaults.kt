package com.sameerasw.essentials.island.model

internal data class IslandSourceDefaultsPatch(
    val lockMode: String? = null,
    val launcherMode: String? = null,
    val rotationMode: String? = null,
    val briefOnly: Boolean? = null,
    val bubble: Boolean? = null,
    val capsule: Boolean? = null,
) {
    val hasChanges: Boolean
        get() = lockMode != null || launcherMode != null || rotationMode != null ||
            briefOnly != null || bubble != null || capsule != null
}

internal enum class IslandSourceCapsule { Override, Clock, Starlink, Provider }

internal data class IslandSourceDefaultsCapabilities(
    val briefEnabled: Boolean,
    val bubbleEnabled: Boolean,
    val capsulesEnabled: Boolean,
    val starlinkCompact: Boolean,
) {
    fun bubbleGroup(entryId: String): String? =
        islandSourceGroup(entryId).takeIf { bubbleEnabled && supportsIslandSourceBubble(entryId) }

    fun supportsBriefOnly(entryId: String): Boolean = briefEnabled && entryId != "brief"

    fun capsuleTarget(entryId: String): IslandSourceCapsule? = when {
        IslandPriorityEntries.isProvider(entryId) -> IslandSourceCapsule.Provider
        entryId == "time" -> IslandSourceCapsule.Clock
        entryId == "starlink" -> IslandSourceCapsule.Starlink.takeIf { starlinkCompact }
        entryId == "brief" -> null
        capsulesEnabled -> IslandSourceCapsule.Override
        else -> null
    }

    fun applicablePatch(entryId: String, patch: IslandSourceDefaultsPatch): IslandSourceDefaultsPatch =
        patch.copy(
            briefOnly = patch.briefOnly.takeIf { supportsBriefOnly(entryId) },
            bubble = patch.bubble.takeIf { bubbleGroup(entryId) != null },
            capsule = patch.capsule.takeIf { capsuleTarget(entryId) != null },
        )
}

/** Dedicated media, notification and live update bubbles coexist with generic compact-source bubbles. */
internal fun supportsIslandSourceBubble(entryId: String): Boolean {
    val source = islandSourceGroup(entryId)
    return source in IslandChips.bubbleable || source in setOf("media", "progress", "notifications") || IslandPriorityEntries.isProvider(source)
}

internal fun islandSourceGroup(entryId: String): String = when {
    entryId == "calls" -> "call"
    IslandPriorityEntries.isProvider(entryId) -> entryId
    else -> IslandPriorityEntries.all.firstOrNull { it.id == entryId }?.pluginIds?.firstOrNull() ?: entryId
}
