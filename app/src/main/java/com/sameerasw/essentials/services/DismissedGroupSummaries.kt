package com.sameerasw.essentials.services

internal data class NativeNotificationGroup(
    val key: String,
    val group: String,
    val summary: Boolean,
    val payload: List<String> = emptyList(),
    val clearable: Boolean = true,
)

/** Only dismiss a native summary with the last selected child; never remove unselected siblings. */
internal fun completedGroupHeaderKeys(
    selected: Set<String>,
    active: List<NativeNotificationGroup>,
): Set<String> = active.groupBy { it.group }.values.flatMap { group ->
    val children = group.filterNot { it.summary }
    if (children.isNotEmpty() && children.all { it.key in selected && it.clearable }) {
        group.filter { it.summary && it.clearable }.map { it.key }
    } else emptyList()
}.toSet()

/** A known group header is not a new alert when its last child leaves the list. */
internal class DismissedGroupSummaries(
    private val nowMs: () -> Long = { System.nanoTime() / 1_000_000L },
) {
    private val byKey = LinkedHashMap<String, NativeNotificationGroup>()
    private data class Completed(
        val headers: List<NativeNotificationGroup>,
        val expiresAt: Long,
        var retried: Boolean = false,
    )
    private val completed = LinkedHashMap<String, Completed>()

    @Synchronized
    fun remember(
        dismissed: Collection<NativeNotificationGroup>,
        active: List<NativeNotificationGroup>,
        completedHeaders: Set<String> = emptySet(),
    ): List<String> {
        val affectedGroups = dismissed.filterNot { it.summary }.mapTo(hashSetOf()) { it.group }
        val headers = active.filter { it.summary && it.group in affectedGroups }
        headers.filter { it.key in completedHeaders }.groupBy { it.group }.forEach { (group, records) ->
            completed.remove(group)
            completed[group] = Completed(records, nowMs() + ORPHAN_GRACE_MS)
            if (completed.size > 128) completed.remove(completed.keys.first())
        }
        pruneCompleted()
        return headers.map { summary ->
            byKey.remove(summary.key)
            byKey[summary.key] = summary
            if (byKey.size > 128) byKey.remove(byKey.keys.first())
            summary.key
        }
    }

    @Synchronized
    fun isSuppressed(summary: NativeNotificationGroup): Boolean {
        if (!summary.summary) return false
        pruneCompleted()
        val previous = byKey[summary.key]
        return (previous != null && previous.group == summary.group && sameOrReducedPayload(previous, summary)) ||
            completed[summary.group]?.headers?.any { sameOrReducedPayload(it, summary) } == true
    }

    /** At most one cancellation retry for an immediately recreated, unchanged orphan header. */
    @Synchronized
    fun claimOrphanRetry(summary: NativeNotificationGroup, active: List<NativeNotificationGroup>): Boolean {
        pruneCompleted()
        val record = completed[summary.group] ?: return false
        if (!summary.summary || !summary.clearable || record.retried) return false
        if (active.any { it.group == summary.group && !it.summary }) return false
        if (active.none { it.key == summary.key && it.group == summary.group && it.summary && it.clearable &&
                it.payload == summary.payload }) return false
        if (record.headers.none { sameOrReducedPayload(it, summary) }) return false
        record.retried = true
        return true
    }

    @Synchronized
    fun onNewChild(child: NativeNotificationGroup) {
        if (!child.summary) completed.remove(child.group)
    }

    private fun sameOrReducedPayload(original: NativeNotificationGroup, summary: NativeNotificationGroup): Boolean {
        if (summary.payload == original.payload) return true
        // Count titles can change when children leave (including "You have 2 new alerts").
        // Accept only a count update and a subset of the original substantive entries.
        if (original.payload.none(countLabel::matches) || summary.payload.none(countLabel::matches)) return false
        val originalContent = original.payload.filterNot(countLabel::matches).toSet()
        return summary.payload.filterNot(countLabel::matches).all { it in originalContent }
    }

    private val countLabel = Regex(
        """(?:masz\s+|you\s+have\s+)?\p{Nd}+(?:\s+(?:(?:new|nowe|nowych|nowy)\s+)?(?:notifications?|powiadomienia|powiadomienie|powiadomień|alerts?|alerty|alertów|alert))?""",
        RegexOption.IGNORE_CASE,
    )

    private fun pruneCompleted() {
        val now = nowMs()
        completed.entries.removeAll { it.value.expiresAt <= now }
    }

    @Synchronized
    fun forget(key: String) {
        byKey.remove(key)
    }

    @Synchronized
    fun clear() {
        byKey.clear()
        completed.clear()
    }

    private companion object {
        const val ORPHAN_GRACE_MS = 3_000L
    }
}
