package pl.nes0x.nesland.learning

import android.app.Notification
import android.os.Process
import android.service.notification.StatusBarNotification
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.model.GoogleSports
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.utils.chronometer.isScreenRecordingSession
import org.json.JSONArray
import org.json.JSONObject
import pl.nes0x.nesland.R

/** A learned source is a display fallback, never an inferred command or synthetic measurement. */
internal enum class LearnedSource(val group: String, val label: Int, val icon: Int, val priority: Int) {
    SPORTS("google_sports", R.string.island_show_google_sports_title, R.drawable.rounded_sports_score_24, IslandPriority.GOOGLE_SPORTS),
    NAVIGATION("navigation", R.string.island_show_navigation_title, R.drawable.rounded_navigation_24, IslandPriority.NAVIGATION),
    PROGRESS("progress", R.string.island_progress_notifications_title, R.drawable.rounded_download_24, IslandPriority.PROGRESS),
    TIMER("timer", R.string.island_timer_options_title, R.drawable.rounded_timer_24, IslandPriority.TIMER);

    fun acceptsPackage(packageName: String) = this != SPORTS || packageName == GoogleSports.PACKAGE
    fun accepts(sample: LearnedSample) = acceptsPackage(sample.pattern.packageName) &&
        (sample.ongoing || this == SPORTS)

    fun enabled(settings: SettingsRepository): Boolean = when (this) {
        SPORTS -> settings.isIslandShowGoogleSportsEnabled()
        NAVIGATION -> settings.isIslandShowNavigationEnabled()
        PROGRESS -> settings.isIslandNotifKeepProgressEnabled()
        TIMER -> settings.isIslandShowTimersEnabled()
    }
}

internal enum class LearnedField(val label: Int) {
    TITLE(R.string.learn_title), BODY(R.string.learn_body), CRITICAL(R.string.learn_short_text), BOTH(R.string.learn_both);
}

/** Only stable platform metadata is saved, never the selected notification text, key or intent. */
internal data class LearnedPattern(val packageName: String, val channel: String, val category: String?) {
    fun valid() = packageName.length in 1..255 && channel.isNotBlank() && channel.length <= 256 &&
        (category == null || (category.length <= 80 && category.none(Char::isISOControl))) &&
        packageName.none(Char::isISOControl) && channel.none(Char::isISOControl)
}

internal data class LearnedRule(
    val source: LearnedSource,
    val pattern: LearnedPattern,
    val field: LearnedField = LearnedField.BOTH,
    val enabled: Boolean = true,
    val transform: LearnedTransform? = null,
) {
    fun valid() = pattern.valid() && source.acceptsPackage(pattern.packageName) && transform?.valid() != false
    fun render(sample: LearnedSample): String? = sample.compact(field).takeIf(String::isNotBlank)?.let {
        if (transform == null) it else transform.render(it)
    }
}

/** Notification text lives only in the active, in-memory snapshot. */
internal data class LearnedSample(
    val key: String, val pattern: LearnedPattern, val title: String, val body: String, val postTime: Long,
    val screenRecording: Boolean = false,
    val ongoing: Boolean = true,
    val critical: String = "",
) {
    fun compact(field: LearnedField): String = when (field) {
        LearnedField.TITLE -> title
        LearnedField.BODY -> body
        LearnedField.CRITICAL -> critical
        LearnedField.BOTH -> listOf(title, body, critical).filter(String::isNotBlank).distinct().joinToString(" · ")
    }

    companion object {
        fun read(sbn: StatusBarNotification, ownPackage: String): LearnedSample? = runCatching {
            val n = sbn.notification
            // Do not learn private-profile, secret, group-summary, call, message or transient notifications.
            if (sbn.packageName == ownPackage || sbn.user != Process.myUserHandle() ||
                n.visibility == Notification.VISIBILITY_SECRET || n.flags and Notification.FLAG_GROUP_SUMMARY != 0 ||
                n.category in setOf(Notification.CATEGORY_CALL, Notification.CATEGORY_MESSAGE, Notification.CATEGORY_PROMO)
            ) return@runCatching null
            val pattern = LearnedPattern(sbn.packageName, n.channelId.orEmpty(), n.category)
            if (!pattern.valid()) return@runCatching null
            val extras = n.extras ?: return@runCatching null
            fun text(vararg keys: String) = keys.firstNotNullOfOrNull { key ->
                extras.getCharSequence(key)?.take(512)?.toString()?.trim()?.takeIf(String::isNotBlank)
            }.orEmpty()
            val title = text(Notification.EXTRA_TITLE, Notification.EXTRA_TITLE_BIG)
            val critical = text("android.shortCriticalText")
            val body = text(Notification.EXTRA_BIG_TEXT, Notification.EXTRA_TEXT)
                .ifBlank { extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.take(4)
                    ?.joinToString(" · ") { it.take(128).toString() }.orEmpty() }
                .take(512)
            if (title.isBlank() && body.isBlank() && critical.isBlank()) return@runCatching null
            val ongoing = sbn.isOngoing || extras.getBoolean("android.requestPromotedOngoing")
            // Some Google live match updates are not marked ongoing. Require both a sport
            // signal and an actual live marker; ordinary Google alerts cannot enter this path.
            if (!ongoing && (sbn.packageName != GoogleSports.PACKAGE ||
                !GoogleSports.hasSportsMarker(pattern.channel + " " + sbn.tag.orEmpty() + " " + title + " " + body) ||
                !GoogleSports.hasLiveMarker(title + " " + body + " " + critical) || GoogleSports.hasFinishedMarker(title + " " + body + " " + critical))
            ) return@runCatching null
            LearnedSample(sbn.key, pattern, title, body, sbn.postTime, sbn.isScreenRecordingSession(), ongoing, critical)
        }.getOrNull()
    }
}

internal object LearnedSources {
    const val KEY = "island_learned_sources_local"
    const val MAX_RULES = 32

    fun fallbackAllowed(sourceGroup: String?, activeNativeGroups: Set<String>): Boolean =
        sourceGroup != null && LearnedSource.entries.any { it.group == sourceGroup } &&
            sourceGroup !in activeNativeGroups

    fun rules(settings: SettingsRepository): List<LearnedRule> = decode(settings.getString(KEY, null))

    fun save(settings: SettingsRepository, rules: List<LearnedRule>) {
        require(rules.size <= MAX_RULES && rules.all(LearnedRule::valid))
        settings.putString(KEY, encode(rules))
    }

    fun upsert(rules: List<LearnedRule>, rule: LearnedRule): List<LearnedRule>? {
        if (!rule.valid()) return null
        // One owner per exact type. Re-teaching is an explicit replacement, not a second duplicate.
        val next = rules.filterNot { it.pattern == rule.pattern } + rule
        return next.takeIf { it.size <= MAX_RULES }
    }

    fun decode(raw: String?): List<LearnedRule> {
        if (raw.isNullOrBlank() || raw.length > 65_536) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until minOf(array.length(), MAX_RULES)).mapNotNull { i ->
                runCatching {
                    val obj = array.getJSONObject(i)
                    LearnedRule(
                        LearnedSource.valueOf(obj.getString("source")),
                        LearnedPattern(obj.getString("package"), obj.getString("channel"),
                            if (obj.isNull("category")) null else obj.getString("category")),
                        LearnedField.valueOf(obj.getString("field")),
                        obj.getBoolean("enabled"),
                        if (obj.has("transform")) obj.getJSONObject("transform").let {
                            LearnedTransform(it.getString("regex"), it.getString("template"))
                        } else null,
                    ).takeIf(LearnedRule::valid)
                }.getOrNull()
            }.distinctBy { it.pattern }
        }.getOrDefault(emptyList())
    }

    fun encode(rules: List<LearnedRule>): String = JSONArray().apply {
        rules.forEach { rule ->
            put(JSONObject().put("source", rule.source.name).put("package", rule.pattern.packageName)
                .put("channel", rule.pattern.channel).put("category", rule.pattern.category ?: JSONObject.NULL)
                .put("field", rule.field.name).put("enabled", rule.enabled)
                .apply { rule.transform?.let { put("transform", JSONObject().put("regex", it.regex).put("template", it.template)) } })
        }
    }.toString()

    fun match(samples: List<LearnedSample>, rules: List<LearnedRule>): List<Pair<LearnedRule, LearnedSample>> {
        val byPattern = rules.filter { it.enabled && it.valid() }.associateBy { it.pattern }
        return samples.sortedByDescending { it.postTime }.distinctBy { it.key }.mapNotNull { sample ->
            byPattern[sample.pattern]?.let { rule ->
                (rule to sample).takeIf { rule.source.accepts(sample) && rule.render(sample) != null }
            }
        }
    }
}
