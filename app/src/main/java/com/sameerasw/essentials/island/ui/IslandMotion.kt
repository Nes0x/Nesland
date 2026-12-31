package com.sameerasw.essentials.island.ui

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandAnimationConfig
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import com.sameerasw.essentials.island.model.IslandAnimationStyle
import com.sameerasw.essentials.island.model.IslandAnimationPhase
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

fun <T> motionTween(durationMillis: Int = 300, delayMillis: Int = 0, easing: androidx.compose.animation.core.Easing = IslandMotion.defaultEasing): androidx.compose.animation.core.TweenSpec<T> =
    IslandMotion.motionTween(durationMillis, delayMillis, easing)

fun <T> motionSpring(dampingRatio: Float = Spring.DampingRatioNoBouncy, stiffness: Float = Spring.StiffnessMedium, visibilityThreshold: T? = null): androidx.compose.animation.core.SpringSpec<T> =
    IslandMotion.motionSpring(dampingRatio, stiffness, visibilityThreshold)

/** For previously unscaled decorative effects, preserve the original timing in Smooth. */
fun <T> profileTween(durationMillis: Int, easing: androidx.compose.animation.core.Easing = IslandMotion.defaultEasing): androidx.compose.animation.core.TweenSpec<T> =
    IslandMotion.profileTween(durationMillis, easing)

fun <T> profileSpring(dampingRatio: Float = Spring.DampingRatioNoBouncy, stiffness: Float = Spring.StiffnessMedium, visibilityThreshold: T? = null): androidx.compose.animation.core.SpringSpec<T> =
    IslandMotion.profileSpring(dampingRatio, stiffness, visibilityThreshold)

/** Independent motion configuration. The live instance and every Playground have different state. */
open class IslandMotionProfile internal constructor(initial: IslandAnimationConfig = IslandAnimationConfig()) {
    internal var configuration by mutableStateOf(initial)
        private set

    internal fun updateConfiguration(value: IslandAnimationConfig) { configuration = value }

    fun <T> motionTween(durationMillis: Int = 300, delayMillis: Int = 0, easing: androidx.compose.animation.core.Easing = defaultEasing): androidx.compose.animation.core.TweenSpec<T> =
        tween(scaled(durationMillis), scaled(delayMillis), easing)

    fun <T> motionSpring(dampingRatio: Float = Spring.DampingRatioNoBouncy, stiffness: Float = Spring.StiffnessMedium, visibilityThreshold: T? = null): androidx.compose.animation.core.SpringSpec<T> =
        spring(springDamping(dampingRatio), stiffness * effectiveSpeed * effectiveSpeed, visibilityThreshold)

    fun <T> profileTween(durationMillis: Int, easing: androidx.compose.animation.core.Easing = defaultEasing): androidx.compose.animation.core.TweenSpec<T> =
        if (style == IslandAnimationStyle.Smooth) tween(durationMillis, easing = easing)
        else motionTween(durationMillis, easing = easing)

    fun <T> profileSpring(dampingRatio: Float = Spring.DampingRatioNoBouncy, stiffness: Float = Spring.StiffnessMedium, visibilityThreshold: T? = null): androidx.compose.animation.core.SpringSpec<T> =
        if (style == IslandAnimationStyle.Smooth) spring(dampingRatio, stiffness, visibilityThreshold)
        else motionSpring(dampingRatio, stiffness, visibilityThreshold)

    var speed: Float
        get() = configuration.speed
        internal set(value) { configuration = configuration.copy(speed = value) }
    var style: IslandAnimationStyle
        get() = configuration.style
        internal set(value) { configuration = configuration.copy(style = value) }
    var phaseStyles: Map<IslandAnimationPhase, IslandAnimationStyle>
        get() = configuration.phaseStyles
        internal set(value) { configuration = configuration.copy(phaseStyles = value) }

    fun styleFor(phase: IslandAnimationPhase): IslandAnimationStyle =
        configuration.let { it.phaseStyles[phase] ?: it.style }

    private val springEasing = CubicBezierEasing(0.24f, 0f, 0.16f, 1f)
    private val quickEasing = CubicBezierEasing(0.18f, 0f, 0.08f, 1f)
    private val glideEasing = CubicBezierEasing(0.48f, 0f, 0.32f, 1f)
    val defaultEasing get() = easingFor(style)
    fun easingFor(style: IslandAnimationStyle) = when (style) {
        IslandAnimationStyle.Smooth -> FastOutSlowInEasing
        IslandAnimationStyle.Spring -> springEasing
        IslandAnimationStyle.Quick -> quickEasing
        IslandAnimationStyle.Glide -> glideEasing
        IslandAnimationStyle.Minimal -> LinearOutSlowInEasing
        IslandAnimationStyle.Unfold, IslandAnimationStyle.Reveal -> FastOutSlowInEasing
        IslandAnimationStyle.Bloom -> springEasing
        IslandAnimationStyle.Fusion -> glideEasing
    }
    val effectiveSpeed get() = speed / style.durationScale
    fun springDamping(base: Float, style: IslandAnimationStyle = this.style): Float = when (style) {
        IslandAnimationStyle.Smooth -> base
        // Preserve intentionally non-bouncing progress/value springs. More elasticity is spatial only.
        IslandAnimationStyle.Spring -> if (base < 1f) (base * 0.86f).coerceAtLeast(0.35f) else base
        IslandAnimationStyle.Quick -> maxOf(base, 0.84f)
        IslandAnimationStyle.Glide -> maxOf(base, 0.94f)
        IslandAnimationStyle.Minimal, IslandAnimationStyle.Unfold, IslandAnimationStyle.Reveal -> maxOf(base, 1f)
        IslandAnimationStyle.Bloom -> if (base < 1f) (base * 0.82f).coerceAtLeast(0.55f) else base
        IslandAnimationStyle.Fusion -> maxOf(base, 0.80f)
    }

    private val LIQUID_PACE = 1.35f
    val liquidSpeed get() = liquidSpeed(style)
    internal fun liquidSpeed(profile: IslandAnimationStyle) = speed / profile.durationScale * LIQUID_PACE

    @Volatile
    var systemScale = 1f

    fun scaled(ms: Int, style: IslandAnimationStyle = this.style) = (ms * style.durationScale / speed).toInt()
    fun wall(ms: Int, style: IslandAnimationStyle = this.style) = (ms * systemScale * style.durationScale / speed).toInt()
    fun wall(ms: Long) = (ms * systemScale * style.durationScale / speed).toLong()

    val DAMPING = 0.86f
    val STIFFNESS = 260f

    private val EXPAND_MS_BASE = 460
    val EXPAND_MS get() = wall(EXPAND_MS_BASE, styleFor(IslandAnimationPhase.Expand))
    // Initial opening is a bounded, monotonic transition. Later content resizes keep their spring.
    val openingSize: FiniteAnimationSpec<IntSize> get() = openingSize(styleFor(IslandAnimationPhase.Expand))
    fun openingSize(style: IslandAnimationStyle): FiniteAnimationSpec<IntSize> = when (style) {
        IslandAnimationStyle.Spring -> phaseSpring(style, 0.75f, 260f, IntSize(1, 1))
        IslandAnimationStyle.Unfold -> UnfoldSizeSpec(scaled(EXPAND_MS_BASE, style).coerceAtLeast(1))
        IslandAnimationStyle.Bloom -> phaseTween(style, EXPAND_MS_BASE, easing = springEasing)
        IslandAnimationStyle.Fusion -> phaseTween(style, EXPAND_MS_BASE, easing = glideEasing)
        else -> phaseTween(style, EXPAND_MS_BASE)
    }
    private val SIZE_DAMPING = 0.84f
    private val SIZE_STIFFNESS = 380f
    val size: FiniteAnimationSpec<IntSize> get() = motionSpring(SIZE_DAMPING, SIZE_STIFFNESS, IntSize(1, 1))
    fun <T> sizeFloat(): FiniteAnimationSpec<T> = motionSpring(SIZE_DAMPING, SIZE_STIFFNESS)
    val sizeSteady: FiniteAnimationSpec<IntSize> get() = motionSpring(Spring.DampingRatioNoBouncy, 700f, IntSize(1, 1))
    val COMPACT_DAMPING = 0.78f
    val COMPACT_STIFFNESS = 230f
    private val COMPACT_MS_BASE = 380
    val COMPACT_MS get() = wall(COMPACT_MS_BASE)
    val compactSize: FiniteAnimationSpec<IntSize> get() = motionSpring(0.9f, 520f, IntSize(1, 1))
    val compactOffset: FiniteAnimationSpec<IntOffset> get() = motionSpring(0.9f, 520f, IntOffset(1, 1))
    fun <T> compactFloat(): FiniteAnimationSpec<T> = motionSpring(COMPACT_DAMPING, COMPACT_STIFFNESS)
    private val COLLAPSE_MS_BASE = 480
    val COLLAPSE_MS get() = wall(COLLAPSE_MS_BASE, styleFor(IslandAnimationPhase.Collapse))
    val collapseSize: FiniteAnimationSpec<IntSize> get() = phaseSpring(styleFor(IslandAnimationPhase.Collapse), Spring.DampingRatioNoBouncy, 240f, IntSize(1, 1))
    val offset: FiniteAnimationSpec<IntOffset> get() = motionSpring(Spring.DampingRatioNoBouncy, 300f, IntOffset(1, 1))
    fun <T> float(): FiniteAnimationSpec<T> = motionSpring(DAMPING, STIFFNESS)
    fun <T> collapseFloat(): FiniteAnimationSpec<T> = motionSpring(Spring.DampingRatioNoBouncy, 380f)
    // Programmatic collapse uses the complete configured duration, not a spring that front-loads the shrink.
    fun collapseProgress(): FiniteAnimationSpec<Float> = phaseTween(styleFor(IslandAnimationPhase.Collapse), COLLAPSE_MS_BASE)
    fun collapseCommit(): FiniteAnimationSpec<Float> = phaseSpring(styleFor(IslandAnimationPhase.Collapse), Spring.DampingRatioNoBouncy, 130f)

    private val HIDE_BUBBLE_MS_BASE = 460
    val HIDE_BUBBLE_MS get() = wall(HIDE_BUBBLE_MS_BASE, styleFor(IslandAnimationPhase.Disappear))
    fun hideBubble(): FiniteAnimationSpec<Float> = phaseSpring(styleFor(IslandAnimationPhase.Disappear), Spring.DampingRatioNoBouncy, 220f)
    fun <T> showBubble(): FiniteAnimationSpec<T> = phaseSpring(styleFor(IslandAnimationPhase.Appear), Spring.DampingRatioNoBouncy, 160f)

    fun splitBubble(): FiniteAnimationSpec<Float> {
        val style = styleFor(IslandAnimationPhase.Appear)
        return if (style == IslandAnimationStyle.Fusion) phaseTween(style, 460)
        else phaseSpring(style, 0.72f, 150f * LIQUID_PACE * LIQUID_PACE)
    }

    private val BUBBLE_POP_DELAY_MS_BASE = 75
    val BUBBLE_POP_DELAY_MS get() = wall(BUBBLE_POP_DELAY_MS_BASE, styleFor(IslandAnimationPhase.Appear))

    private val SQUASH_MS_BASE = 560
    val SQUASH_MS get() = wall(SQUASH_MS_BASE, styleFor(IslandAnimationPhase.Disappear))
    fun squash(): FiniteAnimationSpec<Float> = phaseSpring(styleFor(IslandAnimationPhase.Disappear), Spring.DampingRatioNoBouncy, 380f)

    fun release(): FiniteAnimationSpec<Float> = motionSpring(Spring.DampingRatioNoBouncy, 380f)

    fun fling(): FiniteAnimationSpec<Float> = motionSpring(Spring.DampingRatioNoBouncy, 700f)
    fun <T> settle(): FiniteAnimationSpec<T> = motionSpring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)

    /** Spatial content settling is distinct from scalar value/opacity springs. */
    fun contentEntranceMotion(growing: Boolean, synchronizedOpening: Boolean, style: IslandAnimationStyle = this.style): FiniteAnimationSpec<Float> = when (style) {
        IslandAnimationStyle.Smooth -> when {
            synchronizedOpening -> phaseTween(style, 340)
            growing -> phaseSpring(style, 0.9f, 300f)
            else -> phaseSpring(style, Spring.DampingRatioNoBouncy, 380f)
        }
        IslandAnimationStyle.Spring -> if (growing) phaseSpring(style, 0.67f, 330f) else phaseSpring(style, 0.78f, 330f)
        IslandAnimationStyle.Quick -> phaseTween(style, 210)
        IslandAnimationStyle.Glide -> phaseTween(style, 370)
        IslandAnimationStyle.Minimal -> phaseTween(style, 180)
        IslandAnimationStyle.Unfold -> phaseTween(style, 380)
        IslandAnimationStyle.Bloom -> phaseSpring(style, 0.62f, 250f)
        IslandAnimationStyle.Fusion -> phaseTween(style, 380)
        IslandAnimationStyle.Reveal -> phaseTween(style, 390)
    }

    fun <T> phaseTween(style: IslandAnimationStyle, durationMillis: Int, delayMillis: Int = 0,
        easing: androidx.compose.animation.core.Easing = easingFor(style)): androidx.compose.animation.core.TweenSpec<T> =
        tween(scaled(durationMillis, style), scaled(delayMillis, style), easing)

    fun <T> phaseSpring(style: IslandAnimationStyle, damping: Float, stiffness: Float, visibilityThreshold: T? = null): androidx.compose.animation.core.SpringSpec<T> {
        val pace = speed / style.durationScale
        return spring(springDamping(damping, style), stiffness * pace * pace, visibilityThreshold)
    }

    fun <T> contentIn(): FiniteAnimationSpec<T> = phaseTween(styleFor(IslandAnimationPhase.Appear), durationMillis = 220, delayMillis = 40)
    fun <T> contentOut(): FiniteAnimationSpec<T> = phaseTween(styleFor(IslandAnimationPhase.Disappear), durationMillis = 120)

    val CONTENT_SCALE = 0.06f
    fun contentSpring(): FiniteAnimationSpec<Float> = motionSpring(0.9f, 300f)

    fun <T> smoothSpatial(): FiniteAnimationSpec<T> = motionSpring(Spring.DampingRatioNoBouncy, 320f)
    fun <T> expressiveFastSpatial(): FiniteAnimationSpec<T> = motionSpring(0.7f, 650f)
    fun <T> expressiveDefaultSpatial(): FiniteAnimationSpec<T> = motionSpring(0.82f, 300f)
    fun <T> expressiveSlowSpatial(): FiniteAnimationSpec<T> = motionSpring(0.82f, 160f)
    fun <T> expressiveFastEffects(): FiniteAnimationSpec<T> = motionSpring(1f, 3000f)
    fun <T> expressiveDefaultEffects(): FiniteAnimationSpec<T> = motionSpring(1f, 1300f)
    fun <T> expressiveSlowEffects(): FiniteAnimationSpec<T> = motionSpring(1f, 650f)

    val COLLAPSE_THRESHOLD = 0.3f
    val DISMISS_THRESHOLD = 0.3f
}

object IslandMotion : IslandMotionProfile() {
    // One application-scoped observer covers live and conventional previews.
    private var preferences: SettingsRepository? = null
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key in SettingsRepository.ISLAND_MOTION_KEYS) {
            preferences?.let { updateConfiguration(it.islandAnimationConfig()) }
        }
    }

    internal fun bind(settings: SettingsRepository) {
        check(!settings.isPreview)
        preferences?.unregisterOnSharedPreferenceChangeListener(listener)
        preferences = settings
        settings.registerOnSharedPreferenceChangeListener(listener)
        updateConfiguration(settings.islandAnimationConfig())
    }
}

/** Horizontal expansion leads vertical expansion. Each axis uses its own smooth tween. */
internal data class UnfoldSizeSpec(private val duration: Int) : FiniteAnimationSpec<IntSize> {
    override fun <V : AnimationVector> vectorize(converter: TwoWayConverter<IntSize, V>): VectorizedFiniteAnimationSpec<V> {
        val widthDuration = (duration * 0.66f).toInt().coerceAtLeast(1)
        val heightDelay = (duration * 0.34f).toInt().coerceAtMost(duration - 1)
        val width = tween<IntSize>(widthDuration).vectorize(converter)
        val height = tween<IntSize>(duration - heightDelay, heightDelay).vectorize(converter)
        return object : VectorizedFiniteAnimationSpec<V> by height {
            override fun getValueFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V {
                val x = converter.convertFromVector(width.getValueFromNanos(playTimeNanos, initialValue, targetValue, initialVelocity)).width
                val y = converter.convertFromVector(height.getValueFromNanos(playTimeNanos, initialValue, targetValue, initialVelocity)).height
                return converter.convertToVector(IntSize(x, y))
            }
            override fun getVelocityFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V {
                val x = converter.convertFromVector(width.getVelocityFromNanos(playTimeNanos, initialValue, targetValue, initialVelocity)).width
                val y = converter.convertFromVector(height.getVelocityFromNanos(playTimeNanos, initialValue, targetValue, initialVelocity)).height
                return converter.convertToVector(IntSize(x, y))
            }
        }
    }
}