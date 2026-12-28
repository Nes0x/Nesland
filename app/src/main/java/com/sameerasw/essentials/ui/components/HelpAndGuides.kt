/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Module
 * Description: Nesland help and guides.
 */
package com.sameerasw.essentials.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.domain.registry.AppSettingsRegistry
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.modifiers.linkTarget
import pl.nes0x.nesland.R

private data class GuideSection(
    val key: String,
    val title: Int,
    val iconRes: Int,
    val tips: List<Int>,
)

private val guideSections = listOf(
    GuideSection(
        AppSettingsRegistry.GUIDE_ISLAND,
        R.string.ns_help_island_title,
        R.drawable.rounded_upcoming_24,
        listOf(
            R.string.ns_help_island_step_1,
            R.string.ns_help_island_step_2,
            R.string.ns_help_island_step_3,
            R.string.ns_help_island_step_4,
            R.string.ns_help_island_step_5,
            R.string.ns_help_island_step_6,
        ),
    ),
    GuideSection(
        AppSettingsRegistry.GUIDE_BUILDER,
        R.string.ns_help_builder_title,
        R.drawable.rounded_widgets_24,
        listOf(
            R.string.ns_help_builder_step_1,
            R.string.ns_help_builder_step_2,
            R.string.ns_help_builder_step_3,
            R.string.ns_help_builder_step_4,
            R.string.ns_help_builder_step_5,
        ),
    ),
    GuideSection(
        AppSettingsRegistry.GUIDE_API,
        R.string.ns_help_api_title,
        R.drawable.rounded_hub_24,
        listOf(
            R.string.ns_help_api_step_1,
            R.string.ns_help_api_step_2,
            R.string.ns_help_api_step_3,
            R.string.ns_help_api_step_4,
            R.string.ns_help_api_step_5,
        ),
    ),
    GuideSection(
        AppSettingsRegistry.GUIDE_PERMISSIONS,
        R.string.ns_help_perms_title,
        R.drawable.rounded_shield_24,
        listOf(
            R.string.ns_help_perms_step_1,
            R.string.ns_help_perms_step_2,
            R.string.ns_help_perms_step_3,
            R.string.ns_help_perms_step_4,
            R.string.ns_help_perms_step_5,
        ),
    ),
)

@Composable
fun HelpAndGuidesContent(highlightSetting: String? = null) {
    var expandedKey by rememberSaveable(highlightSetting) {
        mutableStateOf(guideSections.firstOrNull { it.key == highlightSetting || highlightSetting == AppSettingsRegistry.HELP_GUIDE }?.key)
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TranslatableText(stringResId = R.string.ns_help_subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        guideSections.forEach { section ->
            val expanded = expandedKey == section.key
            RoundedCardContainer(
                modifier = Modifier.fillMaxWidth(),
                spacing = 0.dp,
                containerColor = MaterialTheme.colorScheme.surfaceBright,
            ) {
                IconToggleItem(
                    title = stringResource(section.title),
                    iconRes = section.iconRes,
                    showToggle = false,
                    onClick = { expandedKey = if (expanded) null else section.key },
                    modifier = Modifier.linkTarget(DeepLinkTarget.Settings(section.key)),
                    trailingContent = {
                        Icon(
                            painter = painterResource(if (expanded) R.drawable.rounded_keyboard_arrow_up_24 else R.drawable.rounded_keyboard_arrow_down_24),
                            contentDescription = stringResource(if (expanded) R.string.action_collapse else R.string.action_expand),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                )
                AnimatedVisibility(expanded) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        section.tips.forEach { tip ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text("•", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                                TranslatableText(stringResId = tip, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
