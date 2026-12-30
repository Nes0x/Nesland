package com.sameerasw.essentials.domain.model

import android.app.Notification
import android.app.PendingIntent
import android.os.Process
import android.service.notification.StatusBarNotification

internal data class GoogleMatch(
    val key: String,
    val score: String,
    val teams: String,
    val status: String?,
    val open: PendingIntent?,
)

/** Read only Google app notifications. A score needs match context, not just two numbers. */
internal object GoogleSports {
    const val PACKAGE = "com.google.android.googlequicksearchbox"

    private val sports = Regex(
        """(?i)(?:^|[^\p{L}])(?:sports?|livescores?|football|soccer|basketball|hockey|baseball|tennis|nba|nfl|nhl|mlb|uefa|fifa|premier league|champions league|la liga|liga mistrzów|ekstraklasa)(?:$|[^\p{L}])""",
    )
    private val live = Regex("""(?i)\b(?:live|in progress|half[ -]?time|HT|[12](?:st|nd) half|Q[1-4]|na żywo|przerwa|połowa)\b|\b\d{1,3}(?:\+\d{1,2})?['\u2019\u2032]""")
    private val finished = Regex(
        """(?i)\b(?:full[ -]?time|FT|final score|game over|match ended|koniec meczu|zakończony|wynik końcowy)\b|(?:^|[•·|,(]\s*)(?:final|koniec)(?:$|\s*[•·|,)/])""",
    )
    private val rangeUnit = Regex("""(?i)^\s*(?:[ap]\.?m\.?\b|hours?\b|mins?\b|minut\w*\b|godz\b|[%°])""")
    private val pair = Regex("""(?<![\p{L}\d./+:\-])(\d{1,3})\s*([:\-\u2010-\u2014\u2212])\s*(\d{1,3})(?![\p{L}\d./:%\-])""")
    private val row = Regex("""^([\p{L}][\p{L}\p{M} .&'’()-]{0,62})\s+(\d{1,3})$""")
    private val versus = Regex("""(?i)\s+v(?:s\.?)?\s+""")
    private val whitespace = Regex("""[\s\u00a0\u2007\u202f]+""")
    private val directionMarks = Regex("""[\u200e\u200f\u202a-\u202e\u2066-\u2069]""")

    fun active(notifications: List<StatusBarNotification>, locked: Boolean): List<GoogleMatch> =
        notifications.asSequence().filter { it.packageName == PACKAGE }
            .distinctBy { it.key }.sortedByDescending { it.postTime }
            .mapNotNull { sbn -> match(sbn, locked) }
            .toList()

    fun match(sbn: StatusBarNotification, locked: Boolean): GoogleMatch? {
        if (sbn.packageName != PACKAGE || sbn.user != Process.myUserHandle()) return null
        return runCatching { read(sbn, locked) }.getOrNull()
    }

    private fun read(sbn: StatusBarNotification, locked: Boolean): GoogleMatch? {
        val n = sbn.notification
        if (n.visibility == Notification.VISIBILITY_SECRET || (locked && n.visibility != Notification.VISIBILITY_PUBLIC) ||
            n.flags and Notification.FLAG_GROUP_SUMMARY != 0 || n.category == Notification.CATEGORY_PROMO
        ) return null
        val e = n.extras ?: return null
        val lines = buildList<String> {
            fun addText(text: CharSequence?) {
                text?.take(512)?.toString()?.lineSequence()?.take(6)?.forEach { raw ->
                    val clean = raw.replace(directionMarks, "").replace(whitespace, " ").trim()
                    if (clean.isNotEmpty()) add(clean)
                }
            }
            addText(e.getCharSequence(Notification.EXTRA_TITLE))
            addText(e.getCharSequence(Notification.EXTRA_TITLE_BIG))
            addText(e.getCharSequence(Notification.EXTRA_TEXT))
            addText(e.getCharSequence(Notification.EXTRA_BIG_TEXT))
            e.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.take(6)?.forEach { addText(it) }
            addText(e.getCharSequence(Notification.EXTRA_SUB_TEXT))
            addText(e.getCharSequence(Notification.EXTRA_SUMMARY_TEXT))
            addText(e.getCharSequence("android.shortCriticalText"))
        }.distinct()
        if (lines.isEmpty() || lines.any(finished::containsMatchIn)) return null
        val sportHint = sports.containsMatchIn(n.channelId.orEmpty()) || sports.containsMatchIn(sbn.tag.orEmpty()) ||
            lines.any(sports::containsMatchIn)
        val liveHint = lines.any(live::containsMatchIn)
        val ongoing = sbn.isOngoing || e.getBoolean("android.requestPromotedOngoing")
        val match = lines.firstNotNullOfOrNull { line ->
            pair.findAll(line).firstOrNull { candidate ->
                // Keep fixture times and ranges such as 19:45 and 7-9 PM out of the pill.
                val time = candidate.groupValues[2] == ":" && candidate.groupValues[3].length == 2
                !time && !rangeUnit.containsMatchIn(line.substring(candidate.range.last + 1))
            }?.let { line to it }
        }
        val score: String
        val teams: String
        if (match != null) {
            val (line, result) = match
            val left = line.substring(0, result.range.first).substringAfterLast('•').substringAfterLast('·').trim()
            val right = line.substring(result.range.last + 1).substringBefore('•').substringBefore('·').trim()
            val paired = left.any(Char::isLetter) && right.any(Char::isLetter) &&
                !live.containsMatchIn(left) && !live.containsMatchIn(right)
            val named = lines.firstOrNull(versus::containsMatchIn)?.let {
                if (it == line) listOf(left, right).firstOrNull(versus::containsMatchIn) else it
            }
            // On generic Google channels require a named fixture or two teams plus a live marker.
            val liveMatch = (liveHint && paired) || (named != null && (liveHint || ongoing))
            if (!sportHint && !liveMatch) return null
            if (!ongoing && !liveHint && !paired && named == null) return null
            score = result.groupValues[1] + "-" + result.groupValues[3]
            teams = when {
                named != null -> named
                paired -> "$left · $right"
                else -> lines.firstOrNull { it.any(Char::isLetter) && it != line } ?: return null
            }
        } else {
            // InboxStyle can put one team and its points on each row.
            if (!sportHint || (!ongoing && !liveHint)) return null
            val rows = lines.mapNotNull { row.matchEntire(it)?.groupValues }
            if (rows.size != 2) return null
            score = rows[0][2] + "-" + rows[1][2]
            teams = rows[0][1] + " · " + rows[1][1]
        }
        val status = lines.firstOrNull { it != teams && live.containsMatchIn(it) && !pair.containsMatchIn(it) }
        return GoogleMatch(sbn.key, score, teams, status, n.contentIntent)
    }
}
