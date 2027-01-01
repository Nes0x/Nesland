package com.sameerasw.essentials.island.plugins.alarm

/**
 * Correlate AlarmManager's PendingIntentRecord identifiers with the package-scoped
 * ActivityManager listing. Never use a package name alone as proof of profile ownership.
 * The dump is transient; only the resolved alarm is retained.
 */
internal object ClockPendingIntentOwners {
    private val group = Regex("""\* ([\w.]+): (\d+) items""")
    private val header = Regex("""#(\d+): (PendingIntentRecord\{([0-9a-fA-F]+) ([\w.]+)(?:/[^\s\}]+)? [^\}]+\})""")
    private val owner = Regex("""uid=(\d+) packageName=([\w.]+) .*""")
    private val record = Regex("""PendingIntentRecord\{([0-9a-fA-F]+) .+\}""")

    /** Reject truncated, ambiguous or vendor-incompatible dumps. */
    fun parse(dump: String, packageName: String): Map<String, Int>? {
        val lines = dump.lineSequence().map(String::trim).toList()
        if (lines.firstOrNull() != "ACTIVITY MANAGER PENDING INTENTS (dumpsys activity intents)") return null
        val groups = lines.indices.filter { group.matches(lines[it]) }
        if (groups.size != 1) return null
        val start = groups.single()
        val match = group.matchEntire(lines[start]) ?: return null
        if (match.groupValues[1] != packageName) return null
        val count = match.groupValues[2].toIntOrNull() ?: return null
        val end = (start + 1 until lines.size).firstOrNull { lines[it].startsWith("* ") } ?: lines.size
        val entries = (start + 1 until end).filter { header.matches(lines[it]) }
        if (entries.size != count || (start + 1 until end).count { lines[it].startsWith("uid=") } != count) return null
        val result = mutableMapOf<String, Int>()
        val identities = mutableSetOf<String>()
        for ((index, line) in entries.withIndex()) {
            val item = header.matchEntire(lines[line]) ?: return null
            if (item.groupValues[1].toIntOrNull() != index || item.groupValues[4] != packageName ||
                !identities.add(item.groupValues[3])) return null
            val uid = lines.getOrNull(line + 1)?.let(owner::matchEntire) ?: return null
            if (uid.groupValues[2] != packageName) return null
            val value = uid.groupValues[1].toIntOrNull() ?: return null
            result[item.groupValues[2]] = value
        }
        return result
    }

    enum class Profile { Current, Other, Unverified }

    fun profile(candidate: PendingClockAlarm.Candidate, owners: Map<String, Int>, ownUid: Int): Profile {
        val operation = candidate.operationRecord ?: return Profile.Unverified
        val showUid = owners[candidate.showRecord] ?: return Profile.Unverified
        val operationUid = owners[operation] ?: return Profile.Unverified
        if (showUid != operationUid ||
            record.matchEntire(candidate.showRecord) == null || record.matchEntire(operation) == null)
            return Profile.Unverified
        return if (showUid == ownUid) Profile.Current else Profile.Other
    }
}
