package com.sameerasw.essentials.ui.features.display.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.island.plugins.media.MediaPlayerStyle
import com.sameerasw.essentials.island.ui.components.EqualizerBars
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.core.cards.ConfigPickerItem
import pl.nes0x.nesland.ui.design.NeslandChoiceSheet
import pl.nes0x.nesland.ui.design.SelectionStyle
import pl.nes0x.nesland.ui.design.resourceSelectionOption

/** Show only the current style on the page; previews belong to the shared dismissible picker. */
@Composable
fun MediaPlayerStylePicker(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    initiallyOpen: Boolean = false,
) {
    var open by rememberSaveable(initiallyOpen) { mutableStateOf(initiallyOpen) }
    val selectedStyle = MediaPlayerStyle.from(selected)
    ConfigPickerItem(
        title = stringResource(R.string.island_media_player_style_title),
        titleRes = R.string.island_media_player_style_title,
        selectedValue = stringResource(selectedStyle.titleRes),
        iconRes = R.drawable.rounded_music_note_24,
        modifier = modifier,
        onOpenPicker = { open = true },
    ) {}
    if (open) {
        NeslandChoiceSheet(
            title = stringResource(R.string.island_media_player_style_title),
            titleRes = R.string.island_media_player_style_title,
            options = MediaPlayerStyle.entries.map { style ->
                resourceSelectionOption(style, style.titleRes, style.descriptionRes)
            },
            selected = setOf(selectedStyle),
            style = SelectionStyle.SINGLE,
            onDismissRequest = { open = false },
            onChoose = { style ->
                if (selectedStyle != style) onSelect(style.key)
                open = false
            },
            leadingContent = { style ->
                PlayerStylePreview(style, Modifier.width(124.dp).height(88.dp))
            },
        )
    }
}

@Composable
private fun PlayerStylePreview(style: MediaPlayerStyle, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    if (style == MediaPlayerStyle.Square) {
        BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
            val side = minOf(maxWidth, maxHeight)
            val pad = side * 0.08f
            val line = side * 0.05f
            Box(
                Modifier
                    .size(side)
                    .clip(RoundedCornerShape(side * 0.18f))
                    .background(Brush.linearGradient(listOf(primary, tertiary)))
                    .background(Brush.verticalGradient(0f to Color.Black, 0.4f to Color.Black.copy(alpha = 0.25f), 1f to Color.Black.copy(alpha = 0.7f)))
                    .padding(pad),
            ) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .size(side * 0.1f)
                        .clip(CircleShape)
                        .background(Color.White),
                )
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(side * 0.24f, side * 0.1f)
                        .clip(CircleShape)
                        .background(primary),
                )
                Column(
                    Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(line * 0.7f),
                ) {
                    PreviewLine(0.65f, line, Color.White)
                    PreviewLine(0.4f, line, Color.White.copy(alpha = 0.55f))
                    Icon(
                        painterResource(R.drawable.round_favorite_24),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(side * 0.14f),
                    )
                }
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(line * 0.45f)
                        .clip(CircleShape)
                        .background(primary),
                )
            }
        }
        return
    }
    if (style == MediaPlayerStyle.Tall) {
        BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
            val cardH = maxHeight
            val cardW = minOf(maxWidth, cardH * 0.9f)
            val pad = cardH * 0.06f
            Column(
                Modifier
                    .size(cardW, cardH)
                    .clip(RoundedCornerShape(cardH * 0.18f))
                    .background(Color.Black)
                    .padding(pad),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(pad * 0.5f),
            ) {
                val art = cardH * 0.3f
                Box(
                    Modifier
                        .size(art)
                        .clip(RoundedCornerShape(art * 0.18f))
                        .background(Brush.linearGradient(listOf(primary, tertiary))),
                )
                val line = cardH * 0.05f
                PreviewLine(0.55f, line, Color.White)
                PreviewLine(0.35f, line, Color.White.copy(alpha = 0.55f))
                Box(
                    Modifier
                        .fillMaxWidth(0.9f)
                        .height(line * 0.45f)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.5f)),
                )
                Row(
                    Modifier
                        .fillMaxWidth(0.9f)
                        .height(cardH * 0.16f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    repeat(4) { i ->
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(if (i == 0 || i == 3) cardH * 0.08f else cardH * 0.02f))
                                .background(if (i == 2) primary else Color.White.copy(alpha = 0.18f)),
                        )
                    }
                }
            }
        }
        return
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val cardW = minOf(maxWidth, maxHeight * 2.7f)
        val cardH = cardW / 2.7f
        val pad = cardH * 0.08f
        val art = cardH - pad * 2
        Box(
            Modifier
                .size(cardW, cardH)
                .clip(RoundedCornerShape(cardH * 0.22f))
                .background(Color.Black)
                .padding(pad),
        ) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(pad)) {
                Box(
                    Modifier
                        .size(art)
                        .clip(RoundedCornerShape(art * 0.14f))
                        .background(Brush.linearGradient(listOf(primary, tertiary))),
                    contentAlignment = Alignment.Center,
                ) {
                    if (style == MediaPlayerStyle.ArtControls) {
                        EqualizerBars(true, Color.White, size = art * 0.28f)
                    } else {
                        Icon(
                            painterResource(R.drawable.rounded_favorite_24),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(art * 0.28f),
                        )
                    }
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    val line = cardH * 0.08f
                    if (style == MediaPlayerStyle.ArtControls) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            Icon(
                                painterResource(R.drawable.round_favorite_24),
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(cardH * 0.16f),
                            )
                            Column(
                                Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(bottom = pad * 0.6f),
                                verticalArrangement = Arrangement.spacedBy(line * 0.6f),
                            ) {
                                PreviewLine(0.75f, line, Color.White)
                                PreviewLine(0.45f, line, Color.White.copy(alpha = 0.55f))
                            }
                        }
                    } else {
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(
                                    Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(line * 0.6f),
                                ) {
                                    PreviewLine(0.85f, line, Color.White)
                                    PreviewLine(0.55f, line, Color.White.copy(alpha = 0.55f))
                                }
                                Box(
                                    Modifier
                                        .size(cardH * 0.3f, cardH * 0.22f)
                                        .clip(CircleShape)
                                        .background(primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painterResource(R.drawable.rounded_pause_24),
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(cardH * 0.14f),
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(cardH * 0.18f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .weight(0.45f)
                                .height(line * 0.45f)
                                .clip(CircleShape)
                                .background(primary),
                        )
                        Box(
                            Modifier
                                .weight(0.55f)
                                .height(line * 0.45f)
                                .clip(CircleShape)
                                .background(primary.copy(alpha = 0.35f)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewLine(fraction: Float, height: androidx.compose.ui.unit.Dp, color: Color) {
    Box(
        Modifier
            .fillMaxWidth(fraction)
            .height(height)
            .clip(CircleShape)
            .background(color),
    )
}
