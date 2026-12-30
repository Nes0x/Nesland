package com.sameerasw.essentials.island.plugins.sports

import android.app.KeyguardManager
import android.os.PowerManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.model.GoogleMatch
import com.sameerasw.essentials.domain.model.GoogleSports
import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.ExpandedContent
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.R

internal class GoogleSportsPlugin : BaseIslandPlugin() {
    override val id = "google_sports"
    override val settingKeys = setOf(SettingsRepository.KEY_ISLAND_SHOW_GOOGLE_SPORTS)

    private var observer: Job? = null
    private var observingLocked = false
    private var current = emptyList<GoogleMatch>()

    private fun locked() = context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != false

    override fun onStop() {
        observer?.cancel()
        observer = null
        current = emptyList()
    }

    override fun refresh() {
        val owner = ctx ?: return
        val observe = settings.isIslandShowGoogleSportsEnabled() &&
            context.getSystemService(PowerManager::class.java)?.isInteractive == true
        if (observe && observer?.isActive == true && observingLocked == locked()) return
        onStop()
        publish(null)
        if (!observe) return
        observingLocked = locked()
        observer = owner.scope.launch {
            NotificationListener.googleScoreChanges.collectLatest { revision ->
                val keyguard = locked()
                val matches = withContext(Dispatchers.IO) {
                    runCatching { NotificationListener.instance?.googleMatches(keyguard) }.getOrNull().orEmpty()
                }
                if (revision != NotificationListener.googleScoreChanges.value || ctx !== owner) return@collectLatest
                render(if (keyguard == locked() && settings.isIslandShowGoogleSportsEnabled()) matches else emptyList())
            }
        }
    }

    private fun open(match: GoogleMatch) {
        if (ctx != null && !locked() && current.any { it === match } && NotificationListener.instance != null) {
            sendPendingIntent(context, match.open)
        }
    }

    private fun render(matches: List<GoogleMatch>) {
        if (matches == current) return
        current = matches
        val first = matches.firstOrNull() ?: return publish(null)
        publish(
            IslandItem(
                key = id,
                priority = IslandPriority.GOOGLE_SPORTS,
                placement = CompactPlacement.Dynamic,
                sourcePackage = GoogleSports.PACKAGE,
                compact = listOf(
                    CompactCell("google_sports.score", edgePadded = true) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            ScoreIcon()
                            RollingText(first.score)
                        }
                    },
                ),
                line = LineContent(icon = { ScoreIcon() }, start = first.teams, end = first.score),
                expanded = ExpandedContent { scope -> ScorePanel(scope, matches, ::open) },
                chipLabel = first.score,
                onOpen = first.open?.let { { open(first) } },
            ),
        )
    }
}

@Composable
private fun ScoreIcon() = IslandIcon(R.drawable.rounded_sports_score_24, tint = islandAccent())

@Composable
private fun ScorePanel(scope: IslandExpandedScope, matches: List<GoogleMatch>, open: (GoogleMatch) -> Unit) {
    val spec = scope.spec
    val side = spec.expandedPadding + spec.expandedCorner * 0.35f
    Column(Modifier.fillMaxWidth().padding(spec.expandedOutset)) {
        Spacer(Modifier.height(spec.expandedTopPadding))
        scope.CameraRow(title = stringResource(R.string.island_show_google_sports_title), start = { ScoreIcon() })
        Column(Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState())) {
            matches.forEach { match ->
                Row(
                    Modifier.fillMaxWidth()
                        .clickable(enabled = match.open != null && !scope.isolatedPreview, role = Role.Button) { open(match) }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = side, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(match.teams, style = IslandTextStyles.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        match.status?.let { Text(it, style = IslandTextStyles.body, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    RollingText(match.score, style = IslandTextStyles.compact.copy(fontSize = 21.sp))
                }
            }
        }
        Spacer(Modifier.height(spec.expandedBottomPadding))
    }
}
