package com.sameerasw.essentials.island.plugins.notifications

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import com.sameerasw.essentials.island.model.ShadeEntry
import com.sameerasw.essentials.island.ui.NotificationActions
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import pl.nes0x.nesland.R
import com.sameerasw.essentials.domain.model.ActiveNotificationAlert
import com.sameerasw.essentials.island.model.IslandExpandedScope
import com.sameerasw.essentials.island.ui.IslandMotion
import com.sameerasw.essentials.island.ui.IslandTextStyles
import com.sameerasw.essentials.island.ui.QuickPanelTouchArea
import com.sameerasw.essentials.island.ui.quickPanelCollapseSwipe
import com.sameerasw.essentials.island.ui.components.CameraRow
import com.sameerasw.essentials.island.ui.islandTextColor

internal fun togglePanelExpandedKey(currentKey: String?, requestedKey: String): String? =
    if (currentKey == requestedKey) null else requestedKey

@Composable
internal fun NotificationPanel(
    scope: IslandExpandedScope,
    slots: List<NotificationSlot>,
    onClear: (List<ActiveNotificationAlert>) -> Unit,
    entryFor: (ActiveNotificationAlert) -> ShadeEntry,
    open: (ActiveNotificationAlert) -> Unit,
    groupPreviewCount: Int = SettingsRepository.DEFAULT_ISLAND_NOTIF_QUICK_GROUP_PREVIEW_COUNT,
    icon: @Composable (NotificationSlot) -> Unit,
) {
    val rows = remember(slots) { slots.flatMap { it.members } }
    val openGroups = remember { mutableStateMapOf<String, Boolean>() }
    val feedbackScope = rememberCoroutineScope()
    val feedback = remember(feedbackScope) {
        NotificationDismissFeedback<ActiveNotificationAlert>(feedbackScope, { it.key }) { first, second -> first === second }
    }
    fun pending(alert: ActiveNotificationAlert) = feedback.direction(alert)
    fun requestClear(requested: List<ActiveNotificationAlert>, direction: Float = 1f) =
        feedback.request(requested, direction, { it.panelClearable }, onClear)
    val shown by remember(slots, groupPreviewCount) {
        derivedStateOf {
            quickPanelRows(slots, groupPreviewCount) { openGroups[it] == true }
        }
    }
    var expandedKey by remember { mutableStateOf<String?>(null) }
    val rowKeys = remember(rows) { rows.map { it.key } }
    LaunchedEffect(rowKeys) {
        if (expandedKey !in rowKeys) expandedKey = null
    }
    val spec = scope.spec
    val listState = rememberLazyListState()
    val touchArea = remember { QuickPanelTouchArea() }
    var replying by remember { mutableStateOf(false) }
    val actionScope = remember(scope) {
        object : IslandExpandedScope by scope {
            override fun setTextInput(active: Boolean) {
                replying = active
                scope.setTextInput(active)
            }
        }
    }
    val inset = spec.expandedPadding + spec.expandedCorner * 0.35f
    val canClear = remember(rows) { rows.any { it.panelClearable } }
    val clearAvailable = rows.any { it.panelClearable && pending(it) == null }
    val maxListHeight = if (spec.maxExpandedHeight == Dp.Unspecified) 264.dp else {
        val chrome = spec.expandedOutset * 2 + spec.expandedTopPadding + spec.compactHeight +
            spec.expandedBottomPadding + (if (canClear) 48.dp else 0.dp)
        (spec.maxExpandedHeight - chrome).coerceIn(48.dp, 264.dp)
    }
    Column(
        Modifier.fillMaxWidth().quickPanelCollapseSwipe(listState, touchArea, scope.current && !replying, scope::collapse)
            .testTag("notification_panel_surface").padding(spec.expandedOutset)
            .padding(top = spec.expandedTopPadding, bottom = spec.expandedBottomPadding),
    ) {
        scope.CameraRow(
            start = {
                Icon(painterResource(R.drawable.rounded_notifications_unread_24), null, tint = islandTextColor())
                Text(rows.size.toString(), style = IslandTextStyles.title)
            },
            end = {
                IconButton(onClick = scope::collapse) {
                    Icon(
                        painterResource(R.drawable.rounded_keyboard_arrow_up_24),
                        stringResource(R.string.action_collapse),
                        tint = islandTextColor(),
                    )
                }
            },
        )
        if (rows.isEmpty()) {
            TranslatableText(stringResId = R.string.panel_empty,
                style = IslandTextStyles.body,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(24.dp),
            )
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().heightIn(max = maxListHeight).clipToBounds()
                .onGloballyPositioned { touchArea.list = it }.testTag("notification_panel_list"),
        ) {
            items(shown, key = { it.slot.key }) { row ->
                // Move live rows into the space left by a removed item. Never retain a
                // disappearing notification layer: privacy or rule changes can also remove rows.
                Column(Modifier.fillMaxWidth().animateItem(
                    fadeInSpec = null,
                    placementSpec = IslandMotion.offset,
                    fadeOutSpec = null,
                )) {
                    if (row.silentHeading) {
                        TranslatableText(stringResId = R.string.panel_quick_silent_heading,
                            style = IslandTextStyles.title,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = inset, vertical = 8.dp)
                                .semantics { heading() },
                        )
                    }
                    val slot = row.slot
                    val alert = slot.lead
                    if (slot.grouped) {
                        val expanded = openGroups[slot.key] == true
                        val arrowRotation by animateFloatAsState(
                            targetValue = if (expanded) 180f else 0f,
                            animationSpec = IslandMotion.smoothSpatial(),
                            label = "quickGroupArrow",
                        )
                        val groupDirection = feedback.groupDirection(slot.members)
                        val canClearGroup = scope.current && slot.members.any { it.panelClearable && pending(it) == null }
                        Row(
                            Modifier.fillMaxWidth()
                                .notificationGroupSwipe(
                                    identity = slot.members,
                                    enabled = canClearGroup,
                                    pendingDirection = groupDirection,
                                    captureWhenDisabled = scope.current,
                                ) { direction -> requestClear(slot.members, direction) }
                                .testTag("notification_panel_group_" + slot.key)
                                .animateContentSize(IslandMotion.size)
                                .clickable(enabled = groupDirection == null, onClickLabel = stringResource(if (expanded) R.string.action_collapse else R.string.action_expand)) {
                                    openGroups[slot.key] = !expanded
                                }
                                .heightIn(min = 56.dp).padding(horizontal = inset, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            icon(slot)
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(
                                    stringResource(R.string.island_rule_group_count, alert.appName ?: alert.packageName, slot.members.size),
                                    style = IslandTextStyles.title,
                                )
                                row.previewMembers.forEach { member ->
                                    val entry = entryFor(member)
                                    val preview = quickPanelPreview(entry.title, entry.message, entry.appName)
                                    if (preview.isNotBlank()) {
                                        Text(
                                            preview,
                                            modifier = Modifier.padding(top = 2.dp),
                                            style = IslandTextStyles.body.copy(color = islandTextColor(0.72f)),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            Icon(
                                painterResource(R.drawable.rounded_keyboard_arrow_down_24), null,
                                modifier = Modifier.graphicsLayer { rotationZ = arrowRotation },
                            )
                        }
                    } else {
                        // Use the same privacy-aware display values as the full notification shade.
                        val entry = entryFor(alert)
                        val title = entry.title.ifBlank { entry.appName }
                        val expanded by remember(alert.key) {
                            derivedStateOf(structuralEqualityPolicy()) { expandedKey == alert.key }
                        }
                        val preview = entry.message.ifBlank { entry.fullMessage }
                        val dismissal = pending(alert)
                        val clear by rememberUpdatedState<(Float) -> Unit> { direction ->
                            requestClear(listOf(alert), direction)
                        }
                        val openLabel = stringResource(R.string.panel_open_notification)
                        Column(
                            Modifier.fillMaxWidth().notificationRowSwipe(
                                identity = alert,
                                enabled = alert.panelClearable,
                                pendingDirection = dismissal,
                                onDismiss = clear,
                            ),
                        ) {
                            Row(
                                Modifier.fillMaxWidth()
                                    .clickable(enabled = dismissal == null, onClickLabel = if (expanded) openLabel else stringResource(R.string.action_expand)) {
                                        if (expanded) open(alert)
                                        else expandedKey = togglePanelExpandedKey(expandedKey, alert.key)
                                    }
                                    .heightIn(min = 64.dp).padding(horizontal = inset),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { open(alert) }, enabled = dismissal == null, modifier = Modifier.semantics { contentDescription = openLabel }) {
                                    icon(slot)
                                }
                                Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
                                    Text(
                                        title,
                                        style = IslandTextStyles.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!expanded && preview.isNotBlank()) {
                                        Text(
                                            preview,
                                            modifier = Modifier.padding(top = 2.dp),
                                            style = IslandTextStyles.body.copy(color = islandTextColor(0.72f)),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (!expanded) entry.image?.let { bitmap ->
                                    Image(
                                        bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.padding(end = if (alert.panelClearable) 0.dp else 8.dp)
                                            .size(44.dp).clip(RoundedCornerShape(10.dp)),
                                    )
                                }
                                if (expanded) {
                                    IconButton(onClick = { expandedKey = togglePanelExpandedKey(expandedKey, alert.key) }, enabled = dismissal == null) {
                                        Icon(painterResource(R.drawable.rounded_keyboard_arrow_up_24),
                                            stringResource(R.string.action_collapse), tint = islandTextColor())
                                    }
                                }
                                if (alert.panelClearable) {
                                    IconButton(onClick = { clear(1f) }, enabled = dismissal == null) {
                                        Icon(
                                            painterResource(R.drawable.rounded_close_24),
                                            stringResource(R.string.island_notif_hub_panel_clear, title),
                                            modifier = Modifier.size(20.dp),
                                            tint = islandTextColor(0.75f),
                                        )
                                    }
                                }
                            }
                            AnimatedVisibility(
                                visible = expanded,
                                enter = expandVertically(IslandMotion.size) + fadeIn(IslandMotion.contentIn()),
                                exit = shrinkVertically(IslandMotion.collapseSize) + fadeOut(IslandMotion.contentOut()),
                            ) {
                                Column(Modifier.fillMaxWidth().padding(start = inset, end = inset, bottom = 12.dp)) {
                                    if (entry.fullMessage.isNotBlank() || entry.image != null) {
                                        Column(Modifier.fillMaxWidth().clickable(enabled = dismissal == null, onClickLabel = openLabel) { open(alert) }) {
                                            if (entry.fullMessage.isNotBlank()) {
                                                Text(
                                                    entry.fullMessage,
                                                    style = IslandTextStyles.body.copy(color = islandTextColor(0.86f)),
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                            entry.image?.let { bitmap ->
                                                Image(
                                                    bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)
                                                        .padding(top = 8.dp).clip(RoundedCornerShape(12.dp)),
                                                )
                                            }
                                        }
                                    }
                                    // Notification buttons retain their own actions, not the body click.
                                    if (dismissal == null) NotificationActions(entry, actionScope)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (canClear) {
            TextButton(onClick = { requestClear(rows) }, enabled = clearAvailable, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                TranslatableText(stringResId = R.string.label_clear_all, style = IslandTextStyles.title)
            }
        }
    }
}
