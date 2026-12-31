package com.sameerasw.essentials.island.plugins.sports

import android.app.KeyguardManager
import android.os.PowerManager
import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.model.GoogleMatch
import com.sameerasw.essentials.domain.model.GoogleSports
import com.sameerasw.essentials.domain.model.ScoreField
import com.sameerasw.essentials.domain.model.SportsOptions
import com.sameerasw.essentials.domain.model.SportsTap
import com.sameerasw.essentials.island.islandTextContext
import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.ExpandedContent
import com.sameerasw.essentials.island.model.InteractionOverrides
import com.sameerasw.essentials.island.model.IslandExpandedScope
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.plugins.BaseIslandPlugin
import com.sameerasw.essentials.island.plugins.sendPendingIntent
import com.sameerasw.essentials.island.ui.IslandTextStyles
import com.sameerasw.essentials.island.ui.components.CameraRow
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.island.ui.components.RollingText
import com.sameerasw.essentials.island.ui.components.islandAccent
import com.sameerasw.essentials.services.NotificationListener
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.R

internal class GoogleSportsPlugin : BaseIslandPlugin() {
    override val id = "google_sports"
    override val settingKeys = SportsOptions.keys + SettingsRepository.KEY_ISLAND_SHOW_GOOGLE_SPORTS

    private var observer: Job? = null
    private var observingLocked = false
    private var options = SportsOptions()
    private var renderedRevision = -1L
    private var current = emptyList<GoogleMatch>()

    private fun locked() = context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != false

    override fun onStop() {
        observer?.cancel()
        observer = null
        current = emptyList()
    }

    fun onTimeChanged() {
        if (observer != null && options.showFinished) {
            observer?.cancel()
            refresh()
        }
    }

    override fun refresh() {
        val owner = ctx ?: return
        val observe = settings.isIslandShowGoogleSportsEnabled() &&
            context.getSystemService(PowerManager::class.java)?.isInteractive == true
        val requested = if (observe) settings.sportsOptions() else null
        if (requested == options && observer?.isActive == true && observingLocked == locked()) return
        onStop()
        publish(null)
        options = requested ?: return
        observingLocked = locked()
        observer = owner.scope.launch {
            NotificationListener.googleScoreChanges.collectLatest { revision ->
                val keyguard = locked()
                val matches = withContext(Dispatchers.IO) {
                    runCatching { NotificationListener.instance?.googleMatches(keyguard, requested) }.getOrNull().orEmpty()
                }
                // One deadline for the next visible final. A repost, removal or stop cancels it.
                while (ctx === owner && revision == NotificationListener.googleScoreChanges.value) {
                    if (keyguard != locked() || !settings.isIslandShowGoogleSportsEnabled()) {
                        render(emptyList())
                        break
                    }
                    val now = System.currentTimeMillis()
                    val visible = matches.filter { !it.finished || requested.visible(it, now) }
                    renderedRevision = revision
                    render(visible)
                    val remaining = visible.asSequence().filter { it.finished }
                        .minOfOrNull { requested.window.millis - (now - it.postTime) } ?: break
                    delay(remaining)
                }
            }
        }
    }

    private fun open(match: GoogleMatch) {
        val owner = ctx ?: return
        if (locked() || owner.isContentSuppressed() || current.none { it === match } ||
            !settings.isIslandShowGoogleSportsEnabled()) return
        if (NotificationListener.instance == null || renderedRevision != NotificationListener.googleScoreChanges.value ||
            !options.visible(match, System.currentTimeMillis()) || !sendPendingIntent(context, match.open)
        ) {
            Toast.makeText(context, context.islandTextContext().getString(R.string.sports_action_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun render(matches: List<GoogleMatch>) {
        if (matches == current) return
        current = matches
        publish(sportsIslandItem(matches, options, if (observingLocked) null else ::open))
    }
}

internal fun sportsIslandItem(
    matches: List<GoogleMatch>, options: SportsOptions, open: ((GoogleMatch) -> Unit)? = null,
): IslandItem? {
    val first = matches.firstOrNull() ?: return null
    val fields = options.fields
    val score = first.score.takeIf { ScoreField.SCORE in fields }
    val teams = first.teams.takeIf { ScoreField.TEAMS in fields }
    val status = first.status.takeIf { ScoreField.STATUS in fields }
    val label = score ?: teams ?: status ?: return null
    val openOnTap = options.tap == SportsTap.OPEN && first.open != null && open != null
    return IslandItem(
        key = "google_sports",
        priorityGroup = "google_sports",
        priority = IslandPriority.GOOGLE_SPORTS,
        placement = CompactPlacement.Dynamic,
        sourcePackage = GoogleSports.PACKAGE,
        compact = listOf(
            CompactCell("google_sports.score", edgePadded = true) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    ScoreIcon()
                    if (score != null) RollingText(score)
                    else Text(label, Modifier.widthIn(max = 96.dp), style = IslandTextStyles.compact,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
        ),
        line = LineContent(icon = { ScoreIcon() }, start = teams ?: status ?: label,
            end = if (teams != null || status != null) score.orEmpty() else ""),
        expanded = ExpandedContent { scope -> ScorePanel(scope, matches, fields, open) },
        chipLabel = label,
        interactions = InteractionOverrides(openOnTap = openOnTap),
        onOpen = open?.takeIf { first.open != null }?.let { action -> { action(first) } },
    )
}

@Composable
private fun ScoreIcon() = IslandIcon(R.drawable.rounded_sports_score_24, tint = islandAccent())

@Composable
private fun ScorePanel(scope: IslandExpandedScope, matches: List<GoogleMatch>, fields: Set<ScoreField>, open: ((GoogleMatch) -> Unit)?) {
    val spec = scope.spec
    val side = spec.expandedPadding + spec.expandedCorner * 0.35f
    Column(Modifier.fillMaxWidth().padding(spec.expandedOutset)) {
        Spacer(Modifier.height(spec.expandedTopPadding))
        scope.CameraRow(title = stringResource(R.string.island_show_google_sports_title), start = { ScoreIcon() })
        Column(Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState())) {
            for (match in matches) key(match.key) {
                Row(
                    Modifier.fillMaxWidth()
                        .clickable(enabled = open != null && match.open != null && !scope.isolatedPreview, role = Role.Button) { open?.invoke(match) }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = side, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        if (ScoreField.TEAMS in fields) Text(match.teams, style = IslandTextStyles.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (ScoreField.STATUS in fields) match.status?.let { Text(it, style = IslandTextStyles.body, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    if (ScoreField.SCORE in fields) RollingText(match.score, style = IslandTextStyles.compact.copy(fontSize = 21.sp))
                }
            }
        }
        Spacer(Modifier.height(spec.expandedBottomPadding))
    }
}
