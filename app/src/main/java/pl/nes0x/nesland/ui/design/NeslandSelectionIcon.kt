package pl.nes0x.nesland.ui.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.nesland.R

/** Subtle, theme-tinted selection glyph, without a pastel background or a duplicated label. */
@Composable
internal fun NeslandSelectionIcon(@DrawableRes iconRes: Int) {
    Icon(
        painterResource(iconRes),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(24.dp),
    )
}

@DrawableRes
internal fun elementModeSelectionIcon(mode: String): Int = when (mode) {
    CardCommand.MODE -> R.drawable.rounded_bolt_24
    CardKind.BRIEF.wire -> R.drawable.rounded_view_headline_24
    CardKind.OPTION.wire -> R.drawable.rounded_toggle_on_24
    CardKind.ATTACH.wire -> R.drawable.rounded_link_24
    else -> R.drawable.rounded_widgets_24
}
