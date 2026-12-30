package com.sameerasw.essentials.island.model

import pl.nes0x.nesland.R

internal data class IslandAnimationConfig(
    val style: IslandAnimationStyle = IslandAnimationStyle.Smooth,
    val phaseStyles: Map<IslandAnimationPhase, IslandAnimationStyle> = emptyMap(),
    val speed: Float = 1f,
)

internal const val INHERIT_ANIMATION_STYLE = "inherit"

internal val IslandAnimationPhase.settingKey: String
    get() = when (this) {
        IslandAnimationPhase.Expand -> "island_animation_expand"
        IslandAnimationPhase.Collapse -> "island_animation_collapse"
        IslandAnimationPhase.Appear -> "island_animation_appear"
        IslandAnimationPhase.Disappear -> "island_animation_disappear"
    }

internal val IslandAnimationPhase.titleRes: Int
    get() = when (this) {
        IslandAnimationPhase.Expand -> R.string.island_animation_expand_title
        IslandAnimationPhase.Collapse -> R.string.island_animation_collapse_title
        IslandAnimationPhase.Appear -> R.string.island_animation_appear_title
        IslandAnimationPhase.Disappear -> R.string.island_animation_disappear_title
    }
