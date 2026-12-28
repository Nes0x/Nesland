package pl.nes0x.nesland.ui.onboarding

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.R
import pl.nes0x.nesland.config.NeslandPresetChooser
import pl.nes0x.nesland.ui.design.NeslandTokens
import pl.nes0x.nesland.ui.design.NavigationSwipeActions
import pl.nes0x.nesland.ui.design.navigationStepSwipe
import pl.nes0x.nesland.ui.shell.NeslandDockRow
import pl.nes0x.nesland.ui.shell.NeslandDockSurface

internal enum class TutorialStep(@StringRes val title: Int, @StringRes val description: Int) {
    PRESETS(R.string.tutorial_presets_title, R.string.tutorial_presets_desc),
    DOCK(R.string.tutorial_dock_title, R.string.tutorial_dock_desc),
    ACCESS_BAR(R.string.tutorial_access_title, R.string.tutorial_access_desc),
    ELEMENTS(R.string.tutorial_elements_title, R.string.tutorial_elements_desc),
    NOTIFICATIONS(R.string.tutorial_notifications_title, R.string.tutorial_notifications_desc),
    CREATOR(R.string.tutorial_creator_title, R.string.tutorial_creator_desc);

    fun next(): TutorialStep? = entries.getOrNull(ordinal + 1)
    fun previous(): TutorialStep? = entries.getOrNull(ordinal - 1)
}

/** Swipes move only between lesson steps; the last step still requires explicit Finish. */
internal fun TutorialStep.navigationSwipeActions(
    enabled: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
): NavigationSwipeActions? = NavigationSwipeActions(
    previous = onBack.takeIf { previous() != null },
    next = onNext.takeIf { next() != null },
).takeIf { enabled }

/** Reusable visual walkthrough from first run and Help. No onboarding or service state is changed here. */
@Composable
internal fun NeslandTutorial(
    viewModel: MainViewModel,
    step: TutorialStep,
    onFinish: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val reducedMotion = tutorialReducedMotion()
    val swipe = step.navigationSwipeActions(viewModel.isSwipeTabsEnabled.value, onBack, onNext)

    Surface(modifier = modifier.fillMaxSize().navigationStepSwipe(swipe), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = NeslandTokens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(modifier = Modifier.translationEditTarget(R.string.tutorial_exit), onClick = onBack) {
                        Icon(
                            painterResource(if (step.previous() == null) R.drawable.rounded_close_24 else R.drawable.rounded_arrow_back_24),
                            contentDescription = stringResource(if (step.previous() == null) R.string.tutorial_exit else R.string.tutorial_back),
                        )
                    }
                    Text(
                        stringResource(R.string.tutorial_title) + " · " + stringResource(R.string.tutorial_progress, step.ordinal + 1, TutorialStep.entries.size),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(modifier = Modifier.translationEditTarget(R.string.tutorial_skip_all), onClick = onFinish) { Text(stringResource(R.string.tutorial_skip_all)) }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    TutorialStep.entries.forEach { part ->
                        val active = part.ordinal <= step.ordinal
                        val weight by animateFloatAsState(if (part == step) 1.6f else 1f, tween(if (reducedMotion) 0 else 240), label = "step_segment")
                        Box(Modifier.weight(weight).height(5.dp).background(
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                            RoundedCornerShape(50),
                        ))
                    }
                }
            }
            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                    (fadeIn(tween(if (reducedMotion) 0 else 190)) + slideInHorizontally(tween(if (reducedMotion) 0 else 220)) { direction * it / 10 })
                        .togetherWith(fadeOut(tween(if (reducedMotion) 0 else 130)) + slideOutHorizontally(tween(if (reducedMotion) 0 else 180)) { -direction * it / 10 })
                },
                label = "tutorial_step",
            ) { visibleStep ->
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(horizontal = NeslandTokens.ScreenPadding, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(NeslandTokens.SectionSpacing),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("tutorial_step_heading"),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                    TranslatableText(stringResId = visibleStep.title, style = MaterialTheme.typography.headlineLarge)
                    TranslatableText(stringResId = visibleStep.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    when (visibleStep) {
                        TutorialStep.PRESETS -> NeslandPresetChooser(onApplied = { viewModel.check(context) })
                        TutorialStep.DOCK -> TutorialDock(viewModel)
                        TutorialStep.ACCESS_BAR -> TutorialAccessBar()
                        TutorialStep.ELEMENTS -> TutorialElements(viewModel)
                        TutorialStep.NOTIFICATIONS -> TutorialNotifications(viewModel)
                        TutorialStep.CREATOR -> TutorialCreator()
                    }
                }
            }
            TutorialNavigationDock(step.next() == null, onNext)
        }
    }
}

/** Real navigation remains fixed outside the simulated dock and scrollable examples. */
@Composable
private fun TutorialNavigationDock(last: Boolean, onNext: () -> Unit) {
    NeslandDockSurface {
        NeslandDockRow {
            if (!last) {
                TextButton(onClick = onNext, modifier = Modifier.translationEditTarget(R.string.tutorial_skip_step).weight(1f)) {
                    Text(stringResource(R.string.tutorial_skip_step), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Button(onClick = onNext, modifier = Modifier.translationEditTarget(if (last) R.string.tutorial_finish else R.string.tutorial_next).weight(if (last) 1f else 1.4f)) {
                Text(stringResource(if (last) R.string.tutorial_finish else R.string.tutorial_next))
                Spacer(Modifier.size(6.dp))
                Icon(
                    painterResource(if (last) R.drawable.rounded_check_24 else R.drawable.rounded_arrow_forward_24),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** Keep genuine preferences available without making the visual lesson a settings screen. */
@Composable
internal fun TutorialCustomization(content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
        Icon(painterResource(R.drawable.rounded_settings_24), contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(8.dp))
        TranslatableText(stringResId = if (expanded) R.string.tutorial_hide_customization else R.string.tutorial_customize)
    }
    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(tween(180)) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(150)) + fadeOut(tween(130)),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
            TranslatableText(stringResId = R.string.tutorial_preferences_note,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
