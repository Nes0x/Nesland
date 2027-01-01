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
    val finished: Boolean = false,
    val postTime: Long = 0L,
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
    fun hasFinishedMarker(text: String): Boolean = finished.containsMatchIn(text)
    fun hasLiveMarker(text: String): Boolean = live.containsMatchIn(text)
    fun hasSportsMarker(text: String): Boolean = sports.containsMatchIn(text)

    private val rangeUnit = Regex("""(?i)^\s*(?:[ap]\.?m\.?\b|hours?\b|mins?\b|minut\w*\b|godz\b|[%°])""")
    private val pair = Regex("""(?<![\p{L}\d./+:\-])(\d{1,3})\s*([:\-\u2010-\u2014\u2212])\s*(\d{1,3})(?![\p{L}\d./:%\-])""")
    private val row = Regex("""^([\p{L}][\p{L}\p{M} .&'’()-]{0,62})\s+(\d{1,3})$""")
    private val versus = Regex("""(?i)\s+v(?:s\.?)?\s+""")
    private val whitespace = Regex("""[\s\u00a0\u2007\u202f]+""")
    private val directionMarks = Regex("""[\u200e\u200f\u202a-\u202e\u2066-\u2069]""")

    fun active(
        notifications: List<StatusBarNotification>,
        locked: Boolean,
        options: SportsOptions = SportsOptions(),
        now: Long = System.currentTimeMillis(),
    ): List<GoogleMatch> =
        notifications.asSequence().filter { it.packageName == PACKAGE }
            .distinctBy { it.key } // Active entries precede snoozed copies of the same key.
            .mapNotNull { sbn -> match(sbn, locked, options.showFinished) }
            .filter { options.visible(it, now) }
            .sortedWith(compareBy<GoogleMatch> { it.finished }.thenByDescending { it.postTime })
            .toList()

    fun match(sbn: StatusBarNotification, locked: Boolean, includeFinished: Boolean = false): GoogleMatch? {
        if (sbn.packageName != PACKAGE || sbn.user != Process.myUserHandle()) return null
        return runCatching { read(sbn, locked) }.getOrNull()?.takeIf { includeFinished || !it.finished }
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
        if (lines.isEmpty()) return null
        val finalStatus = lines.firstNotNullOfOrNull { finished.find(it)?.value?.trim(' ', '•', '·', '|', ',', '(') }
        val sportHint = sports.containsMatchIn(n.channelId.orEmpty()) || sports.containsMatchIn(sbn.tag.orEmpty()) ||
            lines.any(sports::containsMatchIn)
        val liveHint = lines.any(live::containsMatchIn) || finalStatus != null
        val ongoing = sbn.isOngoing || e.getBoolean("android.requestPromotedOngoing")
        return parseScore(lines, sportHint, liveHint, ongoing, finalStatus)?.let { (score, teams, status) ->
            GoogleMatch(sbn.key, score, teams, status, n.contentIntent, finalStatus != null, sbn.postTime)
        }
    }

    private data class Score(val value: String, val teams: String, val status: String?)

    // A status after the team name belongs to the clock, never to the team filter.
    private fun teamText(text: String): String {
        val raw = text.trim()
        val marker = live.find(raw) ?: finished.find(raw) ?: return raw
        if (raw.substring(marker.range.last + 1).trim(' ', ')').isNotEmpty()) return ""
        return raw.substring(0, marker.range.first).trimEnd(' ', '(', ',')
    }

    private fun parseScore(
        lines: List<String>, sportHint: Boolean, liveHint: Boolean, ongoing: Boolean, finalStatus: String?,
    ): Score? {
        // A notification can contain a clock, elapsed time or another number pair before
        // the actual score. Evaluate each candidate with its team context, not just the first.
        val fixture = lines.asSequence().flatMap { it.splitToSequence('•', '·', '|') }
            .filterNot(pair::containsMatchIn).map(::teamText).firstOrNull(versus::containsMatchIn)
        for (line in lines) {
            for (result in pair.findAll(line)) {
                if (rangeUnit.containsMatchIn(line.substring(result.range.last + 1))) continue
                val left = teamText(line.substring(0, result.range.first).split('•', '·', '|').last())
                val right = teamText(line.substring(result.range.last + 1).split('•', '·', '|', limit = 2).first())
                val paired = left.any(Char::isLetter) && right.any(Char::isLetter)
                // Only a standalone score can borrow a fixture from another field.
                val named = when {
                    versus.containsMatchIn(left) -> left
                    versus.containsMatchIn(right) -> right
                    left.isEmpty() && right.isEmpty() -> fixture
                    else -> null
                }
                val looksLikeTime = result.groupValues[2] == ":" && result.groupValues[3].length == 2 &&
                    result.groupValues[1].toInt() <= 23 && result.groupValues[3].toInt() < 60
                // A colon between two explicit team names can be a basketball/handball score.
                // A lone clock in a fixture announcement is still never considered a score.
                if (looksLikeTime && !(paired && (sportHint || liveHint) && (liveHint || ongoing))) continue
                val liveMatch = (liveHint && paired) || (named != null && (liveHint || ongoing))
                if (!sportHint && !liveMatch) continue
                val teams = when {
                    named != null -> named
                    paired -> "$left · $right"
                    else -> continue
                }
                val status = finalStatus ?: lines.firstNotNullOfOrNull { live.find(it)?.value }
                return Score(result.groupValues[1] + "-" + result.groupValues[3], teams, status)
            }
        }
        // InboxStyle can put one team and its points on each row.
        if (!sportHint || (!ongoing && !liveHint)) return null
        val rows = lines.mapNotNull { row.matchEntire(it)?.groupValues }
        if (rows.size != 2) return null
        val score = rows[0][2] + "-" + rows[1][2]
        val teams = rows[0][1] + " · " + rows[1][1]
        // Never expose team names or the score again through a status-only presentation.
        val status = finalStatus ?: lines.firstNotNullOfOrNull { live.find(it)?.value }
        return Score(score, teams, status)
    }
}
