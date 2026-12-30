package com.sameerasw.essentials.island.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import com.sameerasw.essentials.island.model.IslandAnimationStyle
import com.sameerasw.essentials.island.ui.IslandMotion
import com.sameerasw.essentials.island.ui.IslandTextStyles
import com.sameerasw.essentials.island.ui.motionSpring
import kotlin.math.roundToInt

@Composable
fun RollingText(text: String, modifier: Modifier = Modifier, style: TextStyle = IslandTextStyles.compact) {
    val tracker = remember { DirectionTracker() }
    val rollDown = tracker.update(text)
    if (text.isClockTime) {
        ClockRollingText(text, modifier, style, rollDown)
        return
    }
    val direction = if (text.isRtlText()) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        val measurer = rememberTextMeasurer()
        val resolvedStyle = LocalTextStyle.current.merge(style)
        val line = measurer.measure(text, resolvedStyle, maxLines = 1, softWrap = false)
        Row(modifier.clipToBounds()) {
            text.forEachIndexed { index, char ->
                key(text.length - index) {
                    AnimatedContent(
                        targetState = char,
                        transitionSpec = {
                            val slide = motionSpring<IntOffset>(dampingRatio = 0.8f, stiffness = 500f)
                            val sign = if (rollDown) -1 else 1
                            val profile = IslandMotion.style
                            val movement = profile.contentMovement
                            val fadeEnter = if (profile == IslandAnimationStyle.Smooth) fadeIn() else fadeIn(IslandMotion.contentIn())
                            val fadeExit = if (profile == IslandAnimationStyle.Smooth) fadeOut() else fadeOut(IslandMotion.contentOut())
                            (slideInVertically(slide) { (sign * it * movement).toInt() } + fadeEnter)
                                .togetherWith(slideOutVertically(slide) { (-sign * it * movement).toInt() } + fadeExit)
                                .using(SizeTransform(clip = true))
                        },
                        label = "roll",
                    ) {
                        Text(
                            it.toString(),
                            style = style,
                            // Fallback fonts can have different metrics. Keep every animated cell
                            // on the full line's baseline without inheriting the slide offset.
                            modifier = Modifier.layout { measurable, constraints ->
                                val glyph = measurable.measure(constraints)
                                layout(glyph.width, line.size.height) {
                                    glyph.placeRelative(0, line.firstBaseline.roundToInt() - glyph[FirstBaseline])
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Timing digits are an odometer, not a series of independent text resizes.
 * Keep the numeral columns stable even in a proportional fallback font.
 */
@Composable
private fun ClockRollingText(text: String, modifier: Modifier, style: TextStyle, rollDown: Boolean) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val measurer = rememberTextMeasurer()
        val resolvedStyle = LocalTextStyle.current.merge(style).copy(fontFeatureSettings = "tnum")
        val widths = rememberClockDigitWidths(text, resolvedStyle, measurer)
        val line = measurer.measure(text, resolvedStyle, maxLines = 1, softWrap = false)
        val profile = IslandMotion.style
        val duration = clockRollDuration(IslandMotion.scaled(320, profile))
        val displacement = clockRollDisplacement(profile.contentMovement)
        val easing = IslandMotion.easingFor(profile)
        val sign = if (rollDown) -1 else 1
        Row(modifier.clipToBounds()) {
            text.forEachIndexed { index, char ->
                key(text.length - index) {
                    val columnWidth = clockDigitZero(char)?.let(widths::get)
                    val glyph: @Composable (Char) -> Unit = { value ->
                        Text(
                            value.toString(),
                            style = resolvedStyle,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.layout { measurable, constraints ->
                                val p = measurable.measure(constraints)
                                val w = maxOf(columnWidth ?: p.width, p.width)
                                    .coerceIn(constraints.minWidth, constraints.maxWidth)
                                val h = line.size.height.coerceIn(constraints.minHeight, constraints.maxHeight)
                                layout(w, h) {
                                    p.placeRelative((w - p.width) / 2, line.firstBaseline.roundToInt() - p[FirstBaseline])
                                }
                            },
                        )
                    }
                    if (columnWidth == null) {
                        // Colons and the sign stay still while the seconds tick.
                        glyph(char)
                    } else {
                        AnimatedContent(
                            targetState = char,
                            transitionSpec = {
                                // Use the same finite curve for entry and exit, with no delay
                                // or overshoot into the following one-second update.
                                val slide = tween<IntOffset>(duration, easing = easing)
                                val fade = tween<Float>(duration, easing = easing)
                                (slideInVertically(slide) { (sign * it * displacement).roundToInt() } + fadeIn(fade))
                                    .togetherWith(slideOutVertically(slide) { (-sign * it * displacement).roundToInt() } + fadeOut(fade))
                                    .using(SizeTransform(clip = true))
                            },
                            contentAlignment = Alignment.Center,
                            label = "clockDigit",
                            content = { glyph(it) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberClockDigitWidths(text: String, style: TextStyle, measurer: TextMeasurer): Map<Char, Int> {
    val scripts = remember(text) { text.mapNotNull(::clockDigitZero).distinct() }
    return remember(measurer, style, scripts) {
        scripts.associateWith { zero ->
            (0..9).maxOf { digit ->
                measurer.measure((zero + digit).toString(), style, maxLines = 1, softWrap = false).size.width
            }
        }
    }
}

/** Width used by the expanded overview when fitting its clock into the available space. */
@Composable
internal fun stableClockWidth(text: String, style: TextStyle, measurer: TextMeasurer): Int {
    val resolvedStyle = LocalTextStyle.current.merge(style)
    if (!text.isClockTime) return measurer.measure(text, resolvedStyle, maxLines = 1, softWrap = false).size.width
    val tabular = resolvedStyle.copy(fontFeatureSettings = "tnum")
    val widths = rememberClockDigitWidths(text, tabular, measurer)
    return text.sumOf { char ->
        clockDigitZero(char)?.let(widths::get)
            ?: measurer.measure(char.toString(), tabular, maxLines = 1, softWrap = false).size.width
    }
}

internal fun clockDigitZero(char: Char): Char? =
    Character.digit(char, 10).takeIf { it in 0..9 }?.let { char - it }

internal fun clockRollDuration(scaledMillis: Int): Int = scaledMillis.coerceIn(120, 450)

internal fun clockRollDisplacement(profileMovement: Float): Float =
    (profileMovement * 0.62f).coerceIn(0f, 0.78f)

/** Compare durations in seconds, including the negative elapsed time of a ringing timer. */
internal fun clockSeconds(text: String): Long? {
    if (!text.isClockTime) return null
    val negative = text.startsWith('-')
    var seconds = 0L
    var component = 0L
    for (index in (if (negative) 1 else 0) until text.length) {
        val char = text[index]
        if (char == ':') {
            seconds = (seconds + component) * 60L
            component = 0L
        } else component = component * 10L + Character.digit(char, 10)
    }
    val total = seconds + component
    return if (negative) -total else total
}

private val CLOCK = Regex("""-?\p{Nd}{1,3}(:\p{Nd}{2}){1,2}""")

val String.isClockTime: Boolean get() = CLOCK.matches(this)

private fun String.isRtlText(): Boolean {
    val first = firstOrNull { !it.isWhitespace() } ?: return false
    if (first.isDigit()) return false
    return any {
        val dir = Character.getDirectionality(it)
        dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT || dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC
    }
}

private class DirectionTracker {
    private var last: String? = null
    private var down = false

    fun update(text: String): Boolean {
        val previous = last
        if (previous != null && previous != text) {
            val clockChange = previous.isClockTime && text.isClockTime
            val old = if (clockChange) clockSeconds(previous) else previous.filter(Char::isDigit).toLongOrNull()
            val new = if (clockChange) clockSeconds(text) else text.filter(Char::isDigit).toLongOrNull()
            if (old != null && new != null && old != new) down = new < old
        }
        last = text
        return down
    }
}
