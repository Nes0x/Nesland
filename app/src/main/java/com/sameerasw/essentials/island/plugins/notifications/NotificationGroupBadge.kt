package com.sameerasw.essentials.island.plugins.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.ui.components.islandAccent
import pl.nes0x.nesland.R

internal fun notificationBadgeText(count: Int, style: String, allowed: Boolean): String? =
    when {
        !allowed || count < 2 || style == SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_OFF -> null
        count > 99 -> "99+"
        else -> count.toString()
    }

/** A count is decorative, positioned inside its existing icon bounds, never a new stack cell. */
@Composable
internal fun NotificationGroupedIcon(
    size: Dp,
    count: Int,
    style: String,
    position: String,
    allowed: Boolean = true,
    content: @Composable () -> Unit,
) {
    val label = notificationBadgeText(count, style, allowed)
    if (label == null) {
        content()
        return
    }
    val description = pluralStringResource(R.plurals.island_notif_group_badge_count, count, count)
    val color = if (style == SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_ACCENT) islandAccent().copy(alpha = 1f) else Color.Black
    val ink = if (color.luminance() > 0.179f) Color.Black else Color.White
    val badgeSize = size * if (label.length >= 3) 0.76f else 0.61f
    val fontSize = with(LocalDensity.current) { (badgeSize * if (label.length >= 3) 0.44f else 0.66f).toSp() }
    val corner = if (position == SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_TOP) Alignment.TopEnd else Alignment.BottomEnd
    Box(
        Modifier.size(size).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        content()
        Box(
            Modifier.align(corner).padding(size * 0.045f).size(badgeSize)
                .background(color, CircleShape)
                .border(0.5.dp, ink.copy(alpha = 0.65f), CircleShape)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            Text(label, color = ink, fontSize = fontSize, lineHeight = fontSize,
                fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, textAlign = TextAlign.Center)
        }
    }
}
