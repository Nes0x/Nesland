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
import com.sameerasw.essentials.domain.model.GoogleSports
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    private var activeRules = emptyList<LearnedRule>()
    private var samples = emptyMap<String, LearnedSample>()
    private var current = emptyList<Pair<LearnedRule, LearnedSample>>()

    private fun allowed() = ctx?.isContentSuppressed?.invoke() == false &&
        context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false &&
        context.getSystemService(PowerManager::class.java)?.isInteractive == true

    private fun eligible(rule: LearnedRule): Boolean {
        if (!rule.enabled || !rule.source.enabled(settings)) return false
        return when (rule.source) {
            // A text fallback cannot enforce a scoreboard's per-field restrictions reliably.
            // Do not guess team identities or expose fields that an explicit filter might hide.
            LearnedSource.SPORTS -> settings.sportsOptions().let {
                it.fields == ScoreField.entries.toSet() && it.filter.isBlank()
            }
            LearnedSource.NAVIGATION -> !settings.isIslandNavigationHideWhileDrivingEnabled() ||
                !AppUtil.isAndroidAutoRunning(context)
            LearnedSource.TIMER -> !settings.isIslandTimersFilterAppsEnabled() || settings.loadIslandTimersSelectedApps()
                .any { it.isEnabled && it.packageName == rule.pattern.packageName }
            LearnedSource.PROGRESS, LearnedSource.CUSTOM -> true
        }
    }

    override fun onStop() {
        observer?.cancel()
        observer = null
        activeRules = emptyList()
        samples = emptyMap()
        current = emptyList()
    }

    override fun onSuppressionChanged(suppressed: Boolean) = refresh()

    override fun refresh() {
        val owner = ctx ?: return
        val rules = if (allowed()) LearnedSources.rules(settings).filter(::eligible) else emptyList()
        if (rules == activeRules && observer?.isActive == true) return
        onStop()
        publish(null)
        if (rules.isEmpty()) return
        activeRules = rules
        observer = owner.scope.launch {
            val patterns = rules.mapTo(hashSetOf()) { it.pattern }
            NotificationListener.learnedNotificationChanges.collectLatest {
                val snapshot = withContext(Dispatchers.IO) {
                    NotificationListener.instance?.learnedSamples(patterns).orEmpty()
                }
                if (ctx !== owner || !allowed()) {
                    samples = emptyMap()
                    current = emptyList()
                    publish(null)
                    return@collectLatest
                }
                val matches = LearnedSources.match(snapshot, rules)
                    .filter { (rule, sample) ->
                        eligible(rule) &&
                            (rule.source != LearnedSource.SPORTS || !GoogleSports.hasFinishedMarker(sample.compact(LearnedField.BOTH))) &&
                            (rule.source != LearnedSource.TIMER || !sample.screenRecording || settings.isIslandTimersShowScreenRecorderEnabled())
                    }
                    .groupBy { (rule, _) -> if (rule.source == LearnedSource.CUSTOM) rule.identity else rule.source }
                    .values.mapNotNull { it.firstOrNull() }
                if (matches == current) return@collectLatest
                current = matches
                samples = matches.associate { (rule, sample) -> key(rule, sample) to sample }
                publish(matches.map { (rule, sample) -> item(rule, sample) })
            }
        }
    }

    fun notificationContent(key: String): NotificationContent? = samples[key]?.let {
        NotificationContent(it.title, listOf(it.body, it.critical).filter(String::isNotBlank).joinToString(" · "), it.pattern.channel, it.pattern.category)
    }

    private fun item(rule: LearnedRule, sample: LearnedSample): IslandItem {
        val text = requireNotNull(rule.render(sample))
        return IslandItem(
            key = key(rule, sample),
            priority = rule.source.priority,
            priorityGroup = rule.source.group,
            placement = CompactPlacement.Dynamic,
            sourcePackage = sample.pattern.packageName,
            contentId = sample.key,
            compact = listOf(CompactCell("learned.${rule.source.group}", edgePadded = true) {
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
            interactions = if (rule.opensNotification) InteractionOverrides(onTap = {
                // Use the live rule and the same eligible notification, not a stored PendingIntent.
                val liveRule = LearnedSources.rules(settings).firstOrNull { it.identity == rule.identity }
                liveRule != null && allowed() && liveRule.canOpen(sample) &&
                    NotificationListener.instance?.openLearnedNotification(liveRule, sample) == true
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
