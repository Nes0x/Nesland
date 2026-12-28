/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Domain Layer Models & Registries
 * File: DIYTabs.kt
 * Description: Domain model and business logic entry for DIYTabs.kt.
 */

package com.sameerasw.essentials.domain

import androidx.annotation.StringRes
import pl.nes0x.nesland.R

enum class DIYTabs(
    @StringRes val title: Int,
    val subtitle: Any,
    val iconRes: Int,
) {
    ESSENTIALS(
        R.string.app_name,
        if (pl.nes0x.nesland.BuildConfig.DEV_BUILD) "=^._.^= ∫ Debug" else "=^..^=",
        R.drawable.ic_stat_name,
    ),
    YOUR_ANDROID(R.string.tab_your_android, "", R.drawable.rounded_mobile_24),
    SETTINGS(R.string.label_settings, "", R.drawable.rounded_settings_24),
    ;

    @get:StringRes
    val displayTitle: Int
        get() = title

    companion object {
        val MOVABLE = listOf(YOUR_ANDROID)
        val DEFAULT_VISIBLE = listOf(YOUR_ANDROID)
        const val MAX_LABELED_TOOLBAR_ITEMS = 4

        fun toolbarTabs(middle: List<DIYTabs>): List<DIYTabs> = listOf(ESSENTIALS) + middle + SETTINGS
    }
}
