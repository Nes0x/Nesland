package pl.nes0x.nesland.compatibility

/** Keep the exact current setting; never replay a saved list from the start of a session. */
@ConsistentCopyVisibility
internal data class CompatibilityServiceList private constructor(
    val raw: String?,
    val entries: List<String>,
) {
    fun containsOwn(own: String, shortOwn: String): Boolean = own in entries || shortOwn in entries

    fun canSuspend(own: String, shortOwn: String, allowShared: Boolean): Boolean =
        containsOwn(own, shortOwn) && (allowShared || entries.all { it == own || it == shortOwn })

    /** Android can reformat the setting on disable. Only accept removal of our own component. */
    fun confirmsRemoval(previous: CompatibilityServiceList, own: String, shortOwn: String): Boolean =
        raw != null && previous.containsOwn(own, shortOwn) && !containsOwn(own, shortOwn) &&
            entries.sorted() == previous.entries.filterNot { it == own || it == shortOwn }.sorted()

    /** Exactly one notification is expected between preflight and restore, our own removal.
     * A second change can hide an intervening user edit even if the resulting text matches. */
    fun observedRemoval(
        current: CompatibilityServiceList?, own: String, shortOwn: String, changes: Long, connected: Boolean,
    ): Removal {
        if (changes > 1 || current == null) return Removal.Conflict
        if (changes == 0L) return Removal.Waiting
        if (!current.confirmsRemoval(this, own, shortOwn)) return Removal.Conflict
        return if (connected) Removal.Waiting else Removal.Confirmed
    }

    enum class Removal { Waiting, Confirmed, Conflict }

    /** Append exactly one own entry; never remove, reorder, or normalize another entry. */
    fun appendOwn(own: String, shortOwn: String, allowShared: Boolean): String? {
        if (containsOwn(own, shortOwn) || (!allowShared && entries.isNotEmpty())) return null
        val current = raw.orEmpty()
        return if (current.isEmpty() || current.endsWith(':')) current + own else "$current:$own"
    }

    companion object {
        private val component = Regex("[A-Za-z0-9_.]+/[A-Za-z0-9_.$]+")
        fun parse(raw: String?): CompatibilityServiceList? {
            val entries = raw.orEmpty().split(':').filter { it.isNotEmpty() }
            if (entries.any { !component.matches(it) }) return null
            return CompatibilityServiceList(raw, entries)
        }
    }
}
