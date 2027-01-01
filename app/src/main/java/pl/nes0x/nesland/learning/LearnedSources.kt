package pl.nes0x.nesland.learning

import android.app.Notification
import android.os.Process
import android.service.notification.StatusBarNotification
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.model.GoogleSports
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.utils.chronometer.isScreenRecordingSession
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import pl.nes0x.nesland.R

/** A learned source is a display fallback, never an inferred command or synthetic measurement. */
internal enum class LearnedSource(val group: String, val label: Int, val icon: Int, val priority: Int) {
    SPORTS("google_sports", R.string.island_show_google_sports_title, R.drawable.rounded_sports_score_24, IslandPriority.GOOGLE_SPORTS),
    NAVIGATION("navigation", R.string.island_show_navigation_title, R.drawable.rounded_navigation_24, IslandPriority.NAVIGATION),
    PROGRESS("progress", R.string.island_progress_notifications_title, R.drawable.rounded_download_24, IslandPriority.PROGRESS),
    TIMER("timer", R.string.island_timer_options_title, R.drawable.rounded_timer_24, IslandPriority.TIMER),
    CUSTOM("notifications", R.string.learn_custom_title, R.drawable.rounded_notifications_24, IslandPriority.NOTIFICATION);

    fun acceptsPackage(packageName: String) = this != SPORTS || packageName == GoogleSports.PACKAGE
    fun accepts(sample: LearnedSample) = acceptsPackage(sample.pattern.packageName) &&
        (this == CUSTOM || (!sample.transientCategory && (sample.ongoing || (this == SPORTS && sample.sportsLive))))

    fun recommends(sample: LearnedSample): Boolean {
        if (!accepts(sample)) return false
        val category = sample.pattern.category
        return when (this) {
            SPORTS -> sample.sportsLive
            NAVIGATION -> category == Notification.CATEGORY_NAVIGATION
            PROGRESS -> sample.hasProgress || category == Notification.CATEGORY_PROGRESS
            TIMER -> category == Notification.CATEGORY_STOPWATCH || category == Notification.CATEGORY_ALARM || sample.screenRecording
            CUSTOM -> sample.ongoing
        }
    }

    fun enabled(settings: SettingsRepository): Boolean = when (this) {
        SPORTS -> settings.isIslandShowGoogleSportsEnabled()
        NAVIGATION -> settings.isIslandShowNavigationEnabled()
        PROGRESS -> settings.isIslandNotifKeepProgressEnabled()
        TIMER -> settings.isIslandShowTimersEnabled()
        CUSTOM -> true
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

/** Native fallbacks retain a single owner; custom tracking may distinguish the same channel by text. */
internal data class LearnedRuleKey(val pattern: LearnedPattern, val customFilter: String?)

internal data class LearnedRule(
    val source: LearnedSource,
    val pattern: LearnedPattern,
    val field: LearnedField = LearnedField.BOTH,
    val enabled: Boolean = true,
    val transform: LearnedTransform? = null,
    val name: String = "",
    val matchingText: String = "",
    val allowOtherNotifications: Boolean = false,
    val ongoingOnly: Boolean = false,
    val customIcon: LearnedIcon = LearnedIcon.DEFAULT,
    val openNotificationOnTap: Boolean = false,
) {
    val isCustom: Boolean get() = source == LearnedSource.CUSTOM
    val iconRes: Int get() = if (isCustom) customIcon.drawable else source.icon
    val opensNotification: Boolean get() = isCustom && openNotificationOnTap

    val identity: LearnedRuleKey = LearnedRuleKey(pattern,
        matchingText.trim().lowercase(Locale.ROOT).takeIf { source == LearnedSource.CUSTOM })

    fun valid() = pattern.valid() && source.acceptsPackage(pattern.packageName) &&
        transform?.valid() != false && name.length <= 80 && matchingText.length <= 256 &&
        name.none(Char::isISOControl) && matchingText.none(Char::isISOControl) &&
        (isCustom || (customIcon == LearnedIcon.DEFAULT && !openNotificationOnTap))

    fun accepts(sample: LearnedSample): Boolean =
        sample.pattern == pattern && (source.accepts(sample) ||
            (allowOtherNotifications && source.acceptsPackage(sample.pattern.packageName) && !sample.transientCategory)) &&
            (!ongoingOnly || sample.ongoing) &&
            (matchingText.isBlank() || sample.compact(LearnedField.BOTH).contains(matchingText.trim(), ignoreCase = true))
    fun canOpen(sample: LearnedSample): Boolean =
        enabled && opensNotification && valid() && accepts(sample) && render(sample) != null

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
    val sportsLive: Boolean = false,
    val hasProgress: Boolean = false,
    val displayChannel: String = pattern.channel,
) {
    val transientCategory: Boolean get() = when (pattern.category) {
        Notification.CATEGORY_CALL, Notification.CATEGORY_MESSAGE, Notification.CATEGORY_PROMO -> true
        else -> false
    }

    private val combined by lazy { listOf(title, body, critical).filter(String::isNotBlank).distinct().joinToString(" · ") }

    fun compact(field: LearnedField): String = when (field) {
        LearnedField.TITLE -> title
        LearnedField.BODY -> body
        LearnedField.CRITICAL -> critical
        LearnedField.BOTH -> combined
    }

    companion object {
        fun read(sbn: StatusBarNotification, ownPackage: String): LearnedSample? = runCatching {
            val n = sbn.notification
            // Never expose private-profile, secret or synthetic group-summary content.
            if (sbn.packageName == ownPackage || sbn.user != Process.myUserHandle() ||
                n.visibility == Notification.VISIBILITY_SECRET || n.flags and Notification.FLAG_GROUP_SUMMARY != 0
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
            val sportsLive = sbn.packageName == GoogleSports.PACKAGE &&
                GoogleSports.hasSportsMarker(pattern.channel + " " + sbn.tag.orEmpty() + " " + title + " " + body) &&
                GoogleSports.hasLiveMarker(title + " " + body + " " + critical) &&
                !GoogleSports.hasFinishedMarker(title + " " + body + " " + critical)
            LearnedSample(sbn.key, pattern, title, body, sbn.postTime, sbn.isScreenRecordingSession(),
                ongoing, critical, sportsLive, extras.getInt(Notification.EXTRA_PROGRESS_MAX) > 0 ||
                    extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE))
        }.getOrNull()
    }
}

internal data class LearnedMatch(val rule: LearnedRule, val sample: LearnedSample, val text: String)

internal object LearnedSources {
    const val KEY = "island_learned_sources_local"
    const val MAX_RULES = 32
    private const val MAX_ENCODED_LENGTH = 65_536

    val nativeGroups = LearnedSource.entries.filterNot { it == LearnedSource.CUSTOM }.mapTo(hashSetOf()) { it.group }

    fun fallbackAllowed(sourceGroup: String?, activeNativeGroups: Set<String>): Boolean =
        sourceGroup == LearnedSource.CUSTOM.group || (sourceGroup in nativeGroups && sourceGroup !in activeNativeGroups)

    fun rules(settings: SettingsRepository): List<LearnedRule> = decode(settings.getString(KEY, null))

    fun save(settings: SettingsRepository, rules: List<LearnedRule>): Boolean {
        if (rules.size > MAX_RULES || !rules.all(LearnedRule::valid)) return false
        val encoded = encode(rules)
        if (encoded.length > MAX_ENCODED_LENGTH) return false
        settings.putString(KEY, encoded)
        return true
    }

    /** Only replace the same rules that the editor actually presented to the user. */
    fun targetsUnchanged(
        shown: List<LearnedRule>, current: List<LearnedRule>, original: LearnedRule?, replacement: LearnedRule,
    ): Boolean {
        if (original != null && original !in current) return false
        return shown.firstOrNull { it.identity == replacement.identity } ==
            current.firstOrNull { it.identity == replacement.identity }
    }

    fun upsert(rules: List<LearnedRule>, rule: LearnedRule): List<LearnedRule>? {
        if (!rule.valid()) return null
        // One native fallback per type and one custom rule per type + filter.
        val next = rules.filterNot { it.identity == rule.identity } + rule
        // JSON false is one character longer than true. Leave room for disabling every rule.
        return next.takeIf { it.size <= MAX_RULES && encode(it).length + it.count(LearnedRule::enabled) <= MAX_ENCODED_LENGTH }
    }

    fun decode(raw: String?): List<LearnedRule> {
        if (raw.isNullOrBlank() || raw.length > MAX_ENCODED_LENGTH) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until minOf(array.length(), MAX_RULES)).mapNotNull { i ->
                runCatching {
                    val obj = array.getJSONObject(i)
                    val source = LearnedSource.valueOf(obj.getString("source"))
                    val custom = source == LearnedSource.CUSTOM
                    LearnedRule(
                        source,
                        LearnedPattern(obj.getString("package"), obj.getString("channel"),
                            if (obj.isNull("category")) null else obj.getString("category")),
                        LearnedField.valueOf(obj.getString("field")),
                        obj.getBoolean("enabled"),
                        if (obj.has("transform")) obj.getJSONObject("transform").let {
                            LearnedTransform(it.getString("regex"), it.getString("template"))
                        } else null,
                        obj.optString("name"),
                        obj.optString("matchingText"),
                        obj.optBoolean("allowOtherNotifications"),
                        obj.optBoolean("ongoingOnly"),
                        if (custom) LearnedIcon.entries.firstOrNull { it.name == obj.optString("customIcon") }
                            ?: LearnedIcon.DEFAULT else LearnedIcon.DEFAULT,
                        custom && obj.optBoolean("openNotificationOnTap"),
                    ).takeIf(LearnedRule::valid)
                }.getOrNull()
            }.distinctBy { it.identity }
        }.getOrDefault(emptyList())
    }

    fun encode(rules: List<LearnedRule>): String = JSONArray().apply {
        rules.forEach { rule ->
            put(JSONObject().put("source", rule.source.name).put("package", rule.pattern.packageName)
                .put("channel", rule.pattern.channel).put("category", rule.pattern.category ?: JSONObject.NULL)
                .put("field", rule.field.name).put("enabled", rule.enabled)
                .put("name", rule.name).put("matchingText", rule.matchingText)
                .put("allowOtherNotifications", rule.allowOtherNotifications).put("ongoingOnly", rule.ongoingOnly)
                .apply {
                    if (rule.isCustom) {
                        put("customIcon", rule.customIcon.name)
                        put("openNotificationOnTap", rule.openNotificationOnTap)
                    }
                    rule.transform?.let { put("transform", JSONObject().put("regex", it.regex).put("template", it.template)) }
                })
        }
    }.toString()

    fun match(samples: List<LearnedSample>, rules: List<LearnedRule>): List<LearnedMatch> {
        val byPattern = rules.filter { it.enabled && it.valid() }.groupBy { it.pattern }
        return buildList {
            val seen = hashSetOf<String>()
            for (sample in samples.sortedByDescending { it.postTime }) {
                if (!seen.add(sample.key)) continue
                var custom: LearnedMatch? = null
                var bestLength = -1
                for (rule in byPattern[sample.pattern] ?: continue) {
                    if (!rule.accepts(sample)) continue
                    val text = rule.render(sample) ?: continue
                    if (!rule.isCustom) {
                        add(LearnedMatch(rule, sample, text))
                    } else if (rule.matchingText.trim().length > bestLength) {
                        bestLength = rule.matchingText.trim().length
                        custom = LearnedMatch(rule, sample, text)
                    }
                }
                custom?.let(::add)
            }
        }
    }

    /** Keep the newest eligible sample per owner, after applying source-specific restrictions. */
    fun visibleMatches(samples: List<LearnedSample>, rules: List<LearnedRule>, showRecorder: Boolean): List<LearnedMatch> =
        match(samples, rules).asSequence().filter { (rule, sample) ->
            when (rule.source) {
                LearnedSource.SPORTS -> !GoogleSports.hasFinishedMarker(sample.compact(LearnedField.BOTH))
                LearnedSource.TIMER -> showRecorder || !sample.screenRecording
                else -> true
            }
        }.distinctBy { if (it.rule.isCustom) it.rule.identity else it.rule.source }.toList()

    fun previewSample(samples: List<LearnedSample>, rule: LearnedRule, selectedKey: String?): LearnedSample? {
        if (selectedKey != null) return samples.firstOrNull { it.key == selectedKey && it.pattern == rule.pattern }
        return samples.firstOrNull { rule.accepts(it) && rule.render(it) != null }
    }
}
