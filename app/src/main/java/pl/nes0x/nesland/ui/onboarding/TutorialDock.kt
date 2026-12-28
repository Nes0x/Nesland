package pl.nes0x.nesland.ui.onboarding

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandTokens
import pl.nes0x.nesland.ui.shell.NeslandDockRow
import pl.nes0x.nesland.ui.shell.NeslandTab

/** Local dock example using the same icons, order and shape, without leaving the tutorial. */
@Composable
internal fun TutorialDock(viewModel: MainViewModel) {
    var selectedName by rememberSaveable { mutableStateOf(NeslandTab.ISLAND.name) }
    val showTools = viewModel.showTools.value
    val selected = NeslandTab.restore(selectedName).takeUnless { it == NeslandTab.TOOLS && !showTools } ?: NeslandTab.ISLAND
    val tabs = NeslandTab.entries.filter { it != NeslandTab.TOOLS || showTools }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NeslandTokens.CardCorner),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TutorialExampleHeader()
            val reduced = tutorialReducedMotion()
            TutorialStage(Modifier.heightIn(min = 260.dp)) {
                AnimatedContent(
                    targetState = selected,
                    transitionSpec = {
                        (fadeIn(tween(if (reduced) 0 else 190)) + scaleIn(tween(if (reduced) 0 else 200), initialScale = 0.95f))
                            .togetherWith(fadeOut(tween(if (reduced) 0 else 110)))
                    },
                    label = "tutorial_dock_tab",
                ) { tab ->
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(painterResource(tab.icon), null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
                        TranslatableText(stringResId = tab.label, style = MaterialTheme.typography.titleLarge)
                        TranslatableText(stringResId = when (tab) {
                                NeslandTab.ISLAND -> R.string.tutorial_dock_island
                                NeslandTab.BUILDER -> R.string.tutorial_dock_builder
                                NeslandTab.INTEGRATIONS -> R.string.tutorial_dock_integrations
                                NeslandTab.TOOLS -> R.string.tutorial_dock_tools
                                NeslandTab.SETTINGS -> R.string.tutorial_dock_settings
                            }, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val cues = when (tab) {
                            NeslandTab.ISLAND -> listOf(R.drawable.rounded_pill_24 to R.string.tutorial_cue_appearance, R.drawable.rounded_widgets_24 to R.string.tutorial_cue_elements)
                            NeslandTab.BUILDER -> listOf(R.drawable.rounded_widgets_24 to R.string.tutorial_creator_content_title, R.drawable.rounded_motion_play_24 to R.string.tutorial_cue_test)
                            NeslandTab.INTEGRATIONS -> listOf(R.drawable.rounded_hub_24 to R.string.tutorial_cue_apps, R.drawable.rounded_motion_play_24 to R.string.tutorial_cue_actions)
                            NeslandTab.TOOLS -> listOf(R.drawable.rounded_schedule_24 to R.string.tutorial_cue_screen, R.drawable.rounded_notifications_unread_24 to R.string.tutorial_cue_notifications)
                            NeslandTab.SETTINGS -> listOf(R.drawable.rounded_settings_24 to R.string.tutorial_cue_theme, R.drawable.rounded_widgets_24 to R.string.tutorial_cue_backup)
                        }
                        cues.forEach { (icon, label) -> TutorialCue(icon, label, Modifier.fillMaxWidth()) }
                    }
                }
            }
            NeslandDockRow(Modifier.selectableGroup()) {
                tabs.forEach { tab -> key(tab) {
                    val active = tab == selected
                    val weight by animateFloatAsState(if (active) 1.7f else 1f, tween(if (reduced) 0 else 200), label = "tutorial_dock_weight")
                    val color by animateColorAsState(
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        tween(if (reduced) 0 else 180),
                        label = "tutorial_dock_color",
                    )
                    Box(
                        modifier = Modifier.weight(weight)
                            .height(NeslandTokens.DockItemHeight - 12.dp)
                            .clip(NeslandTokens.pillShape())
                            .background(color)
                            .translationEditTarget(tab.label)
                            .selectable(active, role = Role.Tab, onClick = { selectedName = tab.name }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(tab.icon),
                            contentDescription = stringResource(tab.label),
                            modifier = Modifier.size(24.dp),
                            tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } }
            }
        }
    }
    TutorialCustomization {
        RoundedCardContainer {
            IconToggleItem(
                iconRes = NeslandTab.TOOLS.icon,
                title = stringResource(R.string.setting_show_tools_title),
                titleRes = R.string.setting_show_tools_title,
                description = stringResource(R.string.tutorial_dock_tools_toggle),
                descriptionRes = R.string.tutorial_dock_tools_toggle,
                isChecked = showTools,
                onCheckedChange = viewModel::setShowToolsEnabled,
            )
        }
        TranslatableText(stringResId = R.string.tutorial_links_hint, style = MaterialTheme.typography.labelMedium)
    }
}
