package pl.nes0x.nesland.learning

import android.app.KeyguardManager
import android.os.PowerManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.model.ScoreField
import com.sameerasw.essentials.domain.model.SportsOptions
import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.ExpandedContent
import com.sameerasw.essentials.island.model.InteractionOverrides
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.model.NotificationContent
import com.sameerasw.essentials.island.plugins.BaseIslandPlugin
import com.sameerasw.essentials.island.ui.IslandTextStyles
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.island.ui.components.islandAccent
import com.sameerasw.essentials.services.NotificationListener
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.utils.AppUtil
import com.sameerasw.essentials.utils.CarConnectionMonitor
import java.util.concurrent.CopyOnWriteArraySet
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The editor observes every app. Runtime rules only need events from their own packages.
 * Filter before conflation so a burst from another app cannot mask a removal. */
internal class LearnedNotificationChanges {
    private val observers = CopyOnWriteArraySet<(String?) -> Unit>()

    fun invalidate(packageName: String? = null) {
        observers.forEach { it(packageName) }
    }

    fun observe(packages: Set<String>? = null, driving: Boolean = false) = callbackFlow<Unit> {
        val changed: (String?) -> Unit = { name ->
            if (name == null || packages == null || name in packages) trySend(Unit)
        }
        val carChanged: (Boolean) -> Unit = { trySend(Unit) }
        observers.add(changed)
        if (driving) CarConnectionMonitor.addListener(carChanged)
        trySend(Unit)
        awaitClose {
            observers.remove(changed)
            if (driving) CarConnectionMonitor.removeListener(carChanged)
        }
    }.conflate()
}

/** Source presets share a read-only text fallback. The coordinator gives native items precedence. */
internal class LearnedSourcesPlugin : BaseIslandPlugin() {
    override val id = "learned_sources"
    override val settingKeys = setOf(
        LearnedSources.KEY,
        SettingsRepository.KEY_ISLAND_SHOW_GOOGLE_SPORTS,
        SettingsRepository.KEY_ISLAND_SHOW_NAVIGATION,
        SettingsRepository.KEY_ISLAND_NAVIGATION_HIDE_WHILE_DRIVING,
        SettingsRepository.KEY_ISLAND_SHOW_TIMERS,
        SettingsRepository.KEY_ISLAND_TIMERS_FILTER_APPS,
        SettingsRepository.KEY_ISLAND_TIMERS_SELECTED_APPS,
        SettingsRepository.KEY_ISLAND_TIMERS_SHOW_SCREEN_RECORDER,
        SettingsRepository.KEY_ISLAND_NOTIF_KEEP_PROGRESS,
    ) + SportsOptions.keys

    private var observer: Job? = null
    private var current = emptyList<LearnedMatch>()
    private var contents = emptyMap<String, NotificationContent>()

    private fun allowed() = ctx?.isContentSuppressed?.invoke() == false &&
        context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false &&
        context.getSystemService(PowerManager::class.java)?.isInteractive == true

    private data class Selection(
        val raw: String,
        val enabled: Set<LearnedSource>,
        val selectedTimerApps: String?,
        val showRecorder: Boolean,
        val hideWhileDriving: Boolean,
    )

    private var observed: Selection? = null

    private fun selection(raw: String): Selection {
        val enabled = LearnedSource.entries.filterTo(mutableSetOf()) { it.enabled(settings) }
        // Plain text cannot enforce the scoreboard's team and field restrictions.
        if (LearnedSource.SPORTS in enabled) {
            val options = settings.sportsOptions()
            if (options.fields.size != ScoreField.entries.size || options.filter.isNotBlank()) enabled.remove(LearnedSource.SPORTS)
        }
        val timerApps = if (LearnedSource.TIMER in enabled && settings.isIslandTimersFilterAppsEnabled())
            settings.getString(SettingsRepository.KEY_ISLAND_TIMERS_SELECTED_APPS).orEmpty() else null
        return Selection(raw, enabled, timerApps, settings.isIslandTimersShowScreenRecorderEnabled(),
            LearnedSource.NAVIGATION in enabled && settings.isIslandNavigationHideWhileDrivingEnabled())
    }

    override fun onStop() {
        observer?.cancel()
        observer = null
        current = emptyList()
        contents = emptyMap()
        observed = null
    }

    override fun onSuppressionChanged(suppressed: Boolean) = refresh()

    override fun refresh() {
        val owner = ctx ?: return
        val raw = settings.getString(LearnedSources.KEY, null)
        if (raw.isNullOrBlank() || !allowed()) {
            onStop()
            publish(null)
            return
        }
        val request = selection(raw)
        if (request == observed) return
        observer?.cancel()
        // Withdraw obsolete text and actions before decoding replacement filters.
        observed = request
        update(emptyList(), emptyList(), raw)
        observer = owner.scope.launch {
            val rules = withContext(Dispatchers.Default) {
                val timerApps = request.selectedTimerApps?.let {
                    settings.loadIslandTimersSelectedApps().filter { it.isEnabled }.mapTo(hashSetOf()) { it.packageName }
                }
                LearnedSources.decode(raw).filter { rule ->
                    rule.enabled && rule.source in request.enabled &&
                        (rule.source != LearnedSource.TIMER || timerApps == null || rule.pattern.packageName in timerApps)
                }
            }
            if (rules.isEmpty()) return@launch
            val patterns = rules.mapTo(hashSetOf()) { it.pattern }
            val hideWhileDriving = request.hideWhileDriving && rules.any { it.source == LearnedSource.NAVIGATION }
            val drivingRules = if (hideWhileDriving) rules.filterNot { it.source == LearnedSource.NAVIGATION } else rules
            val packages = patterns.mapTo(hashSetOf()) { it.packageName }
            NotificationListener.learnedChanges.observe(packages, hideWhileDriving).collectLatest {
                val listener = NotificationListener.instance
                val matches = if (listener == null || !allowed()) emptyList() else withContext(Dispatchers.IO) {
                    val active = if (hideWhileDriving && AppUtil.isAndroidAutoRunning(owner.service)) drivingRules else rules
                    if (active.isEmpty()) emptyList()
                    else LearnedSources.visibleMatches(listener.learnedSamples(patterns), active, request.showRecorder)
                }
                if (ctx !== owner || raw != settings.getString(LearnedSources.KEY, null)) return@collectLatest
                update(if (listener === NotificationListener.instance && allowed()) matches else emptyList(), rules, raw)
            }
        }
    }

    private fun update(matches: List<LearnedMatch>, rules: List<LearnedRule>, raw: String) {
        if (matches == current) return
        current = matches
        contents = matches.associate { (rule, sample) ->
            key(rule, sample) to NotificationContent(
                sample.title, listOf(sample.body, sample.critical).filter(String::isNotBlank).joinToString(" · "),
                sample.displayChannel, sample.pattern.category,
            )
        }
        // Use a bounded rule slot for width measurements. Android notification keys
        // change on repost and must never become unbounded global cache keys.
        publish(matches.map { item(it, raw, rules.indexOf(it.rule)) })
    }

    fun notificationContent(key: String) = contents[key]

    private fun item(match: LearnedMatch, raw: String, slot: Int): IslandItem {
        val (rule, sample, text) = match
        val owner = ctx
        val cell = if (rule.isCustom) "learned.custom.$slot" else "learned.${rule.source.group}"
        return IslandItem(
            key = key(rule, sample),
            priority = rule.source.priority,
            priorityGroup = rule.source.group,
            placement = CompactPlacement.Dynamic,
            sourcePackage = sample.pattern.packageName,
            contentId = sample.key,
            compact = listOf(CompactCell(cell, edgePadded = true) {
                LearnedCompact(rule, text)
            }),
            line = LineContent(icon = { IslandIcon(rule.iconRes, tint = islandAccent()) },
                start = text, end = ""),
            expanded = ExpandedContent { scope ->
                Column(Modifier.fillMaxWidth().padding(scope.spec.expandedOutset)
                    .padding(horizontal = scope.spec.expandedPadding)) {
                    Spacer(Modifier.height(scope.spec.expandedTopPadding))
                    if (rule.isCustom) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            IslandIcon(rule.iconRes, tint = islandAccent())
                            Text(rule.name.ifBlank { stringResource(rule.source.label) }, style = IslandTextStyles.title)
                        }
                    } else Text(rule.name.ifBlank { stringResource(rule.source.label) }, style = IslandTextStyles.title)
                    Text(text, style = IslandTextStyles.body,
                        modifier = Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState()))
                    Spacer(Modifier.height(scope.spec.expandedBottomPadding))
                }
            },
            chipLabel = text,
            interactions = if (rule.opensNotification) InteractionOverrides(directTapOnly = true, onTap = {
                // Use the live rule and the same eligible notification, not a stored PendingIntent.
                ctx === owner && allowed() && match in current && selection(raw) == observed &&
                    settings.getString(LearnedSources.KEY, null) == raw &&
                    NotificationListener.instance?.openLearnedNotification(rule, sample) == true
            }) else InteractionOverrides.Default,
        )
    }

    private fun key(rule: LearnedRule, sample: LearnedSample) =
        if (rule.source == LearnedSource.CUSTOM) "learned:custom:${sample.key}" else "learned:${rule.source.group}"
}

@Composable
internal fun LearnedCompact(rule: LearnedRule, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IslandIcon(rule.iconRes, tint = islandAccent())
        Text(text, Modifier.widthIn(max = 108.dp), style = IslandTextStyles.compact,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
