package pl.nes0x.nesland.ui.onboarding

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandTokens

@Composable
internal fun tutorialReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { SettingsRepository(context).isReducedVisualCostEnabled() }
}

/** A local stage, not another Island renderer. The illustration never receives gestures or touches runtime state. */
@Composable
internal fun TutorialStage(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(NeslandTokens.CardCorner - 4.dp))
            .background(Brush.verticalGradient(listOf(colors.surfaceContainerLowest, colors.surfaceContainer, colors.secondaryContainer.copy(alpha = 0.6f)))),
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(colors.primary.copy(alpha = 0.065f), radius = size.width * 0.43f, center = Offset(size.width * 0.97f, size.height * 0.35f))
            drawCircle(colors.tertiary.copy(alpha = 0.055f), radius = size.width * 0.33f, center = Offset(size.width * 0.04f, size.height * 0.96f))
        }
        content()
    }
}

/** One finite entrance for an example affordance; normal interaction remains available with motion off. */
@Composable
internal fun TutorialEntrance(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduce = tutorialReducedMotion()
    val entrance = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(reduce) {
        if (reduce) entrance.snapTo(1f)
        else entrance.animateTo(1f, tween(440))
    }
    Box(modifier.graphicsLayer {
        alpha = entrance.value
        translationY = 12.dp.toPx() * (1f - entrance.value)
    }) { content() }
}

@Composable
internal fun TutorialExampleHeader(@StringRes label: Int = R.string.tutorial_sample_label) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f).translationEditTarget(label), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.rounded_motion_play_24), null, Modifier.size(19.dp), tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
        }
        TranslatableText(stringResId = R.string.tutorial_example_local, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun TutorialCue(@DrawableRes icon: Int, @StringRes label: Int, modifier: Modifier = Modifier) {
    Surface(modifier.translationEditTarget(label), shape = RoundedCornerShape(NeslandTokens.CardCorner - 8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(icon), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        }
    }
}
