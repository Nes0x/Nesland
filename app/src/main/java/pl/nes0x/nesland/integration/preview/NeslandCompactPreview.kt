package pl.nes0x.nesland.integration.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandStage
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.remote.BriefSquareNaturalSize
import com.sameerasw.essentials.island.remote.briefWideHeight
import com.sameerasw.essentials.island.state.CompactArrangement
import com.sameerasw.essentials.island.state.IslandUiState
import com.sameerasw.essentials.island.ui.CompactTemplate
import com.sameerasw.essentials.island.ui.IslandLayoutSpec
import com.sameerasw.essentials.island.ui.LineTemplate
import com.sameerasw.essentials.island.ui.LocalIslandTextColor
import com.sameerasw.essentials.island.ui.components.LocalIslandIconColor
import com.sameerasw.essentials.island.ui.components.LocalIslandContentColors
import kotlin.math.roundToInt
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.Gesture
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.NativeImageSize
import pl.nes0x.islandkit.cards.configuration.booleanValue
import pl.nes0x.islandkit.cards.configuration.isDisabled
import pl.nes0x.islandkit.cards.configuration.targetKey
import pl.nes0x.islandkit.cards.model.MediaAttachment
import pl.nes0x.islandkit.cards.ui.R as KitR
import pl.nes0x.islandkit.cards.ui.preview.IslandPreviewTarget
import pl.nes0x.nesland.integration.host.CardItemMapper
import pl.nes0x.nesland.integration.host.IslandEntryActionHandler

/** The line preview only exists while the line is enabled in the configuration. */
internal fun previewLineVisible(configuration: IslandConfiguration): Boolean =
    !configuration.isDisabled("line_visible")

/**
 * Live compact preview for the collapsed preview panel. It renders only the compact miniature
 * of the current element: the pill (and the line only when the line is enabled), the card,
 * the switch or the audio attachment. Expanded views are never drawn here.
 */
@Composable
fun NeslandCompactPreview(
    mode: String,
    configuration: IslandConfiguration,
    modifier: Modifier = Modifier,
    onCompactGesture: ((IslandPreviewTarget, Gesture) -> Unit)? = null,
    onOtherTap: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier.fillMaxWidth().height(CompactPreviewHeight),
        contentAlignment = Alignment.CenterStart,
    ) {
        when (mode) {
            CardKind.ITEM.wire, CardKind.OPTION.wire -> CompactItemPreview(mode, configuration, Modifier.fillMaxWidth(), onCompactGesture)
            CardKind.BRIEF.wire -> {
                if (isEmptyDefaultBriefPreview(configuration)) {
                    EmptyCompactPreviewDot(rememberNativePreviewAppearance(configuration))
                } else {
                    val square = rememberBriefPreviewShape(configuration) == com.sameerasw.island.sdk.IslandCardShape.SQUARE
                    CompactMiniature(
                        modifier = Modifier.fillMaxWidth().then(if (onOtherTap != null) Modifier.combinedClickable(onClick = onOtherTap) else Modifier),
                        baseWidth = if (square) BriefSquareNaturalSize else 400.dp,
                        baseHeight = if (square) BriefSquareNaturalSize else briefWideHeight(
                            NativeImageSize.fromWire(configuration[NativeImageSize.BRIEF_FIELD]), configuration.booleanValue("draws_content"),
                        ),
                        background = Color.Transparent,
                    ) {
                        BriefPreview(configuration, null, compact = true)
                    }
                }
            }

            CardKind.ATTACH.wire -> CompactTextCapsule(modifier = if (onOtherTap != null) Modifier.combinedClickable(onClick = onOtherTap) else Modifier) {
                val attachment = remember(configuration) { MediaAttachment(configuration) }
                val track = attachment.matchTitle.orEmpty()
                CompactCapsuleText(
                    if (track.isBlank()) stringResource(KitR.string.preview_audio_fallback)
                    else stringResource(KitR.string.preview_audio_track, track),
                )
            }
        }
    }
}

@Composable
private fun CompactItemPreview(
    mode: String,
    configuration: IslandConfiguration,
    modifier: Modifier = Modifier,
    onCompactGesture: ((IslandPreviewTarget, Gesture) -> Unit)? = null,
) {
    val handler = remember { IslandEntryActionHandler { _, _, _, _, _, _ -> } }
    val content = rememberNativeItemPreviewContent(mode, configuration, handler)
    val (item, line, emptyDot) = content
    val appearance = rememberNativePreviewAppearance(configuration, item)
    BoxWithConstraints(modifier) {
        val pillMax = if (line != null && item?.compactVisible == true) (maxWidth * 0.42f).coerceAtLeast(48.dp) else maxWidth
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (emptyDot) {
                EmptyCompactPreviewDot(appearance)
            }
            if (item != null && item.compactVisible) {
                NativeCompactSurface(
                    item, appearance, Modifier.widthIn(max = pillMax),
                    interactive = onCompactGesture != null,
                    onTap = { onCompactGesture?.invoke(IslandPreviewTarget.PILL, Gesture.TAP) },
                    onLongPress = { onCompactGesture?.invoke(IslandPreviewTarget.PILL, Gesture.LONG_PRESS) },
                )
            }
            if (line != null) {
                CompactIslandFrame(
                    appearance.spec.compactHeight,
                    Modifier.weight(1f).then(if (onCompactGesture != null) Modifier.combinedClickable(
                        onClick = { onCompactGesture(IslandPreviewTarget.LINE, Gesture.TAP) },
                        onLongClick = { onCompactGesture(IslandPreviewTarget.LINE, Gesture.LONG_PRESS) },
                    ) else Modifier),
                    appearance.iconColor,
                    appearance.textColor,
                    contentColors = appearance.spec.iconDynamic,
                ) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val lineSpec = appearance.spec.copy(peekWidth = maxWidth, lineWidth = maxWidth)
                        LineTemplate(line, lineSpec, preview = true)
                    }
                }
            }
        }
    }
}

/** Preview-only visibility derived from the same native mapper in every preview size. */
internal data class NativeItemPreviewContent(
    val item: IslandItem?,
    val line: LineContent?,
    val emptyDot: Boolean,
)

@Composable
internal fun rememberNativeItemPreviewContent(
    mode: String,
    configuration: IslandConfiguration,
    handler: IslandEntryActionHandler,
): NativeItemPreviewContent = remember(mode, configuration, handler) {
    val item = if (mode == CardKind.OPTION.wire) {
        val fields = if (configuration["key"].isNullOrBlank() &&
            listOf("option", "title").any { !configuration[it].isNullOrBlank() }
        ) configuration + ("key" to targetKey(configuration)) else configuration
        CardItemMapper.option(fields, handler, allowOpen = false)
    } else CardItemMapper.item(configuration, handler, allowOpen = false)
    val line = if (mode == CardKind.ITEM.wire && previewLineVisible(configuration)) item?.line else null
    NativeItemPreviewContent(
        item = item,
        line = line,
        emptyDot = !configuration.isDisabled("compact_visible") && item?.compactVisible != true && line == null,
    )
}

/** A placeholder for an empty draft, never an actual Island cell or a fake test event. */
@Composable
internal fun EmptyCompactPreviewDot(appearance: NativePreviewAppearance) {
    val size = appearance.spec.compactHeight
    CompactIslandFrame(
        height = size,
        modifier = Modifier.width(size).testTag("empty_compact_preview_dot"),
        iconColor = appearance.iconColor,
        textColor = appearance.textColor,
    ) {}
}

/** Real native capsule or bubble renderer, shared by both preview sizes. */
@Composable
internal fun NativeCompactSurface(
    item: com.sameerasw.essentials.island.model.IslandItem,
    appearance: NativePreviewAppearance,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    onTap: () -> Unit = {},
    onLongPress: () -> Unit = {},
) {
    if (!item.compactVisible) return
    val spec = appearance.spec
    val rendered = remember(item, appearance.capsule) { item.withChip(appearance.capsule) }
    if (appearance.bubble) {
        val icon = remember(rendered, appearance.capsule, onTap) {
            com.sameerasw.essentials.island.ui.activityBubbleIcons(rendered, appearance.capsule, onTap).first
        }
        CompactIslandFrame(
            spec.compactHeight,
            modifier.width(spec.compactHeight),
            appearance.iconColor,
            appearance.textColor,
            contentColors = spec.iconDynamic,
        ) {
            Box(
                Modifier.size(spec.cellSize).then(if (interactive) Modifier.combinedClickable(onClick = onTap, onLongClick = onLongPress) else Modifier),
                contentAlignment = Alignment.Center,
            ) { icon.content(spec.cellSize) }
        }
    } else {
        val state = remember(rendered) {
            // A colored capsule is a single unit, not split across the camera.
            IslandUiState(
                stage = IslandStage.Compact,
                items = mapOf(rendered.key to rendered),
                arrangement = CompactArrangement(emptyList(), rendered.compact.map { it.key }, setOf(rendered.key)),
            )
        }
        CompactIslandFrame(spec.compactHeight, modifier, appearance.iconColor, appearance.textColor, contentColors = spec.iconDynamic) {
            CompactTemplate(
                state = state,
                spec = spec,
                onCellTap = { onTap() },
                onCellLongPress = { onLongPress() },
                preview = true,
            )
        }
    }
}

/**
 * Real component laid out at its natural size and scaled down to fit the collapsed row.
 * The scale is bounded by both the available width and the shared preview height so every
 * miniature keeps its proportions and aligns to the start edge without a coerced child offset.
 */
@Composable
internal fun CompactMiniature(
    modifier: Modifier = Modifier,
    baseWidth: Dp = 400.dp,
    baseHeight: Dp = 64.dp,
    background: Color = Color.Black,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalIslandIconColor provides Color.White,
        LocalIslandTextColor provides Color.White,
        LocalContentColor provides Color.White,
    ) {
        Box(
            modifier = modifier.fillMaxWidth().height(CompactPreviewHeight),
            contentAlignment = Alignment.CenterStart,
        ) {
            Layout(
                modifier = Modifier.clipToBounds(),
                content = {
                    Box(
                        Modifier.fillMaxSize().then(
                            if (background == Color.Transparent) Modifier
                            else Modifier.clip(RoundedCornerShape(baseHeight / 2.4f)).background(background),
                        ),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        content()
                    }
                },
            ) { measurables, constraints ->
                val naturalWidth = baseWidth.roundToPx().coerceAtLeast(1)
                val naturalHeight = baseHeight.roundToPx().coerceAtLeast(1)
                // Measure at the real component size, then scale only the placed layer.
                // requiredSize() would be centered within the constrained parent before scaling.
                val card = measurables.single().measure(Constraints.fixed(naturalWidth, naturalHeight))
                val scale = minOf(1f, constraints.maxWidth.toFloat() / naturalWidth, constraints.maxHeight.toFloat() / naturalHeight)
                val width = (naturalWidth * scale).roundToInt().coerceIn(constraints.minWidth, constraints.maxWidth)
                val height = (naturalHeight * scale).roundToInt().coerceIn(constraints.minHeight, constraints.maxHeight)
                layout(width, height) {
                    if (scale > 0f) {
                        card.placeWithLayer(0, 0) {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactIslandFrame(
    height: Dp,
    modifier: Modifier = Modifier,
    iconColor: Color = Color.White,
    textColor: Color = Color.White,
    contentColors: Boolean = true,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalIslandIconColor provides iconColor,
        LocalIslandContentColors provides contentColors,
        LocalIslandTextColor provides textColor,
    ) {
        Box(
            modifier = modifier
                .height(height)
                .clip(RoundedCornerShape(height / 2))
                .background(Color.Black),
            contentAlignment = Alignment.Center,
            content = { content() },
        )
    }
}

@Composable
private fun CompactTextCapsule(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalIslandTextColor provides Color.White) {
        Box(
            modifier = modifier
                .height(CompactPreviewHeight)
                .widthIn(max = 240.dp)
                .clip(RoundedCornerShape(CompactPreviewHeight / 2))
                .background(Color.Black)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            content()
        }
    }
}

@Composable
private fun CompactCapsuleText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private val CompactPreviewHeight = 40.dp
