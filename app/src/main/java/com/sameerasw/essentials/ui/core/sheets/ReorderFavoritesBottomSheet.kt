/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Core Components
 * File: ReorderFavoritesBottomSheet.kt
 * Description: Bottom sheet allowing users to reorder and unpin favorite features.
 */

package com.sameerasw.essentials.ui.core.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.domain.registry.FeatureRegistry
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.ui.core.cards.SettingsIconBadge
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.viewmodels.MainViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReorderFavoritesBottomSheet(
    viewModel: MainViewModel,
    onDismissRequest: () -> Unit,
) {
    val saved = viewModel.pinnedFeatureKeys.value    val pinnedKeys = saved.filter { it in FeatureRegistry.ALL_FEATURES.map { f -> f.id } }
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current
    val lazyListState = rememberLazyListState()

    val featuresMap = FeatureRegistry.ALL_FEATURES.associateBy { it.id }

    val reorderableLazyListState =
        rememberReorderableLazyListState(lazyListState) { from, to ->
            val updatedList = pinnedKeys.toMutableList().apply {
                val item = removeAt(from.index)
                add(to.index, item)
            }
            viewModel.updatePinnedFeatures(updatedList)
            hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }

    EssentialsBottomSheet(
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
        ) {
            TranslatableText(
                stringResId = R.string.action_reorder,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp, bottom = 16.dp),
            )

            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(pinnedKeys, key = { it }) { featureId ->
                    val feature = featuresMap[featureId]
                    val resolvedTitle =
                        if (feature != null) stringResource(id = feature.title) else featureId

                    ReorderableItem(reorderableLazyListState, key = featureId) { isDragging ->
                        ListItem(
                            colors =
                                ListItemDefaults.colors(
                                    containerColor =
                                        if (isDragging) {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        } else {
                                            MaterialTheme.colorScheme.surfaceBright
                                        },
                                ),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp)),
                            leadingContent = {
                                SettingsIconBadge(
                                    iconRes = feature?.iconRes ?: R.drawable.rounded_bookmark_24,
                                    colorKey = featureId,
                                )
                            },
                            content = {
                                Text(
                                    text = resolvedTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            trailingContent = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = {
                                            HapticUtil.performVirtualKeyHaptic(view)
                                            viewModel.togglePinFeature(featureId)
                                        },
                                    ) {
                                        Icon(
                                            painter =
                                                painterResource(id = R.drawable.rounded_bookmark_remove_24),
                                            contentDescription = stringResource(R.string.action_unpin),
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }

                                    IconButton(
                                        modifier =
                                            Modifier.draggableHandle(
                                                onDragStarted = {
                                                    hapticFeedback.performHapticFeedback(
                                                        HapticFeedbackType.GestureThresholdActivate,
                                                    )
                                                },
                                                onDragStopped = {
                                                    hapticFeedback.performHapticFeedback(
                                                        HapticFeedbackType.GestureEnd,
                                                    )
                                                },
                                            ),
                                        onClick = {},
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.rounded_drag_handle_24),
                                            contentDescription = stringResource(R.string.content_desc_drag_reorder),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
