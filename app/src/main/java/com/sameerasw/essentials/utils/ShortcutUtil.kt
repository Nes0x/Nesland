/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Utilities - General
 * File: ShortcutUtil.kt
 * Description: Keeps launcher dynamic shortcuts in sync with pinned features.
 */

package com.sameerasw.essentials.utils

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Build
import com.sameerasw.essentials.FeatureSettingsActivity
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.registry.FeatureRegistry

object ShortcutUtil {
    /**
     * Executes the update launcher dynamic shortcuts operation.
     *
     * @param context [Context] Target context.
     */
    fun updateLauncherDynamicShortcuts(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            val repository = SettingsRepository(context)
            val shortcutManager = context.getSystemService(ShortcutManager::class.java) ?: return

            val shortcuts = mutableListOf<ShortcutInfo>()
            val pinnedKeys = repository.getPinnedFeatures()
            val featuresMap = FeatureRegistry.ALL_FEATURES.associateBy { it.id }

            var count = 0
            for (key in pinnedKeys) {
                if (count >= 2) break
                val feature = featuresMap[key] ?: continue

                val intent =
                    Intent(context, FeatureSettingsActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        putExtra("feature", feature.id)
                    }
                val shortcut =
                    ShortcutInfo
                        .Builder(context, "shortcut_feat_${feature.id}")
                        .setShortLabel(context.getString(feature.title))
                        .setLongLabel(context.getString(feature.title))
                        .setIcon(Icon.createWithResource(context, feature.iconRes))
                        .setIntent(intent)
                        .build()
                shortcuts.add(shortcut)
                count++
            }

            shortcutManager.dynamicShortcuts = shortcuts
        }
    }
}
