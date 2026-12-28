package com.sameerasw.essentials.island.plugins.notifications

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clipToBounds
import com.sameerasw.essentials.island.ui.IslandMotion
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandExpandedScope
import com.sameerasw.essentials.island.ui.IslandTextStyles
import com.sameerasw.essentials.island.ui.components.CameraRow
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.island.ui.components.ResizeHandle
import com.sameerasw.essentials.island.ui.components.rememberExpandedResize
import com.sameerasw.essentials.island.ui.components.resizableCard
import com.sameerasw.essentials.island.ui.islandTextColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

internal data class GroupNotificationRow(
    val key: String,
    val title: String,
    val preview: String,
    val dismissible: Boolean,
    val version: Any = key,
)

@Composable
internal fun NotificationGroupList(
    scope: IslandExpandedScope,
    appLabel: String,
    rows: List<GroupNotificationRow>,
    onSelect: (String) -> Unit,
    onDismiss: (String) -> Unit,
    onDismissGroup: (List<String>) -> Unit,
) {
    val spec = scope.spec
    val horizontalPadding = spec.expandedPadding + spec.expandedCorner * 0.35f
    val resize = scope.rememberExpandedResize(SettingsRepository.KEY_ISLAND_NOTIF_MAX_HEIGHT)
    val list = rememberLazyListState()
    val currentScope by rememberUpdatedState(scope)
    val feedbackScope = rememberCoroutineScope()
    val feedback = remember(feedbackScope) {
        NotificationDismissFeedback<GroupNotificationRow>(feedbackScope, { it.key }) { first, second ->
            first.version === second.version
        }
    }
    val groupDirection = feedback.groupDirection(rows)
    val canClearGroup = scope.current && rows.any { it.dismissible && feedback.direction(it) == null }
    LaunchedEffect(list, scope.current) {
        if (!scope.current) return@LaunchedEffect
        snapshotFlow { list.isScrollInProgress }.collectLatest { scrolling ->
            if (scrolling) {
                while (list.isScrollInProgress) {
                    currentScope.keepAlive()
                    delay(250)
                }
            }
        }
    }
    val scrollConnection = remember(list) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                if (source == NestedScrollSource.UserInput && (list.canScrollBackward || list.canScrollForward)) {
                    Offset(0f, available.y)
                } else Offset.Zero
        }
    }

    Column(Modifier.fillMaxWidth().resizableCard(resize).padding(spec.expandedOutset)) {
        Spacer(Modifier.height(spec.expandedTopPadding))
        scope.CameraRow(
            modifier = Modifier.notificationGroupSwipe(
                identity = rows,
                enabled = canClearGroup,
                pendingDirection = groupDirection,
                captureWhenDisabled = scope.current,
            ) { direction ->
                feedback.request(rows, direction, { it.dismissible }) { targets -> onDismissGroup(targets.map { it.key }) }
            }.testTag("notification_group_header"),
            title = stringResource(R.string.island_rule_group_count, appLabel, rows.size),
            start = { IslandIcon(R.drawable.rounded_notifications_unread_24, size = spec.cellSize) },
        )
        LazyColumn(
            state = list,
            modifier = Modifier.weight(1f, fill = false).fillMaxWidth().clipToBounds().nestedScroll(scrollConnection),
        ) {
            items(rows, key = { it.key }) { row ->
                val pendingDirection = feedback.direction(row)
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .animateItem(fadeInSpec = null, placementSpec = IslandMotion.offset, fadeOutSpec = null)
                        .notificationRowSwipe(row.version, scope.current && row.dismissible, pendingDirection,
                            captureWhenDisabled = scope.current) { direction ->
                            feedback.request(listOf(row), direction, { it.dismissible }) { onDismiss(row.key) }
                        }
                        .testTag("notification_group_row_" + row.key)
                        .heightIn(min = 48.dp)
                        .clickable(enabled = scope.current && pendingDirection == null, role = Role.Button) { onSelect(row.key) }
                        .padding(horizontal = horizontalPadding, vertical = 6.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(row.title, style = IslandTextStyles.body, color = islandTextColor(),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (row.preview.isNotBlank()) {
                        Text(row.preview, style = IslandTextStyles.body, color = islandTextColor().copy(alpha = 0.74f),
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        ResizeHandle(resize, spec.expandedBottomPadding.coerceAtLeast(18.dp))
    }
}
