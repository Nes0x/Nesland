package com.sameerasw.essentials.island.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import pl.nes0x.nesland.R

enum class IslandAnimationPhase { Expand, Collapse, Appear, Disappear }

/** Persist stable keys; the default is the existing Island motion, not a migration. */
enum class IslandAnimationStyle(
    val key: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    @DrawableRes val iconRes: Int,
    val durationScale: Float,
    val contentMovement: Float,
) {
    Smooth("smooth", R.string.island_animation_smooth, R.string.island_animation_smooth_desc, R.drawable.rounded_waves_24, 1f, 1f),
    Spring("spring", R.string.island_animation_spring, R.string.island_animation_spring_desc, R.drawable.rounded_bubble_chart_24, 1.05f, 1.26f),
    Quick("quick", R.string.island_animation_quick, R.string.island_animation_quick_desc, R.drawable.rounded_bolt_24, 0.68f, 0.55f),
    Glide("glide", R.string.island_animation_glide, R.string.island_animation_glide_desc, R.drawable.rounded_air_24, 1.36f, 0.25f),
    Minimal("minimal", R.string.island_animation_minimal, R.string.island_animation_minimal_desc, R.drawable.rounded_square_24, 0.90f, 0f),
    Unfold("unfold", R.string.island_animation_unfold, R.string.island_animation_unfold_desc, R.drawable.rounded_arrows_outward_24, 1.18f, 0f),
    Bloom("bloom", R.string.island_animation_bloom, R.string.island_animation_bloom_desc, R.drawable.rounded_auto_awesome_24, 1.16f, 0.6f),
    Fusion("fusion", R.string.island_animation_fusion, R.string.island_animation_fusion_desc, R.drawable.rounded_water_drop_24, 1.24f, 1.15f),
    Reveal("reveal", R.string.island_animation_reveal, R.string.island_animation_reveal_desc, R.drawable.rounded_visibility_24, 1.13f, 0f);

    val isSmoothVariant: Boolean get() = this in smoothVariants

    companion object {
        val smoothVariants = listOf(Smooth, Spring, Quick, Glide, Minimal)
        fun fromKey(key: String?): IslandAnimationStyle = entries.firstOrNull { it.key == key } ?: Smooth
    }
}
