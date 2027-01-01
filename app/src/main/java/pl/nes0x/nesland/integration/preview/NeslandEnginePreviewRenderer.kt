package pl.nes0x.nesland.integration.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.island.plugins.brief.briefCardColor
import com.sameerasw.essentials.island.remote.SquareTemplate
import com.sameerasw.essentials.island.remote.WideTemplate
import com.sameerasw.essentials.island.remote.BriefCardShape
import com.sameerasw.essentials.island.remote.wideHeight
import com.sameerasw.essentials.island.remote.briefSquareSide
import com.sameerasw.essentials.island.remote.withSourceShape
import com.sameerasw.essentials.island.ui.LineTemplate
import com.sameerasw.essentials.island.ui.LocalIslandTextColor
import com.sameerasw.essentials.island.ui.components.LocalIslandIconColor
import com.sameerasw.essentials.island.ui.components.LocalIslandContentColors
import com.sameerasw.essentials.island.ui.components.islandAccent
import com.sameerasw.island.sdk.IslandCardShape
import kotlin.math.abs
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.Gesture
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.briefTap
import pl.nes0x.islandkit.cards.configuration.stringValue
import pl.nes0x.islandkit.cards.configuration.targetKey
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules
import pl.nes0x.islandkit.cards.model.MediaAttachment
import pl.nes0x.islandkit.cards.ui.R as KitR
import pl.nes0x.islandkit.cards.ui.preview.IslandPreviewRenderer
import pl.nes0x.islandkit.cards.ui.preview.IslandPreviewTarget
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.host.CardBriefContentView
import pl.nes0x.nesland.integration.host.CardBriefMapper
import pl.nes0x.nesland.integration.host.CardSurfaceView
import pl.nes0x.nesland.integration.host.IslandEntryActionHandler

/**
 * Real Island engine preview: compact pills and lines use Nesland CompactTemplate/LineTemplate,
 * cards use the Brief plugin templates and expanded views use the shared CardSurfaceView.
 * Every preview sits under its own left-aligned label so the builder matches the real Island.
 */
object NeslandEnginePreviewRenderer : IslandPreviewRenderer {
    @Composable
    override fun Component(
        mode: String,
        configuration: IslandConfiguration,
        includeSurface: Boolean,
        showCaption: Boolean,
        compact: Boolean,
        capsulePreview: Boolean,
        onCompactGesture: ((IslandPreviewTarget, Gesture) -> Unit)?,
        onAction: ((String, String, String, String) -> Unit)?,
    ) {
        if (mode == CardCommand.MODE) return
        if (compact) {
            NeslandCompactPreview(mode, configuration, Modifier.fillMaxWidth())
            return
        }
        val hasSurface = remember(configuration, mode) { BuilderRules(mode, configuration).surface }
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (mode) {
                CardKind.ITEM.wire -> {
                    ItemPreview(mode, configuration, onCompactGesture, onAction)
                    if (includeSurface && hasSurface) ExpandedPreview(mode, configuration, onAction)
                }
                CardKind.BRIEF.wire -> {
                    PreviewSection(R.string.card_studio_preview_card) {
                        BriefPreview(configuration, onAction)
                    }
                    if (includeSurface && hasSurface) ExpandedPreview(mode, configuration, onAction)
                }
                CardKind.OPTION.wire -> ItemPreview(mode, configuration, onCompactGesture, onAction)
                CardKind.ATTACH.wire -> {
                    PreviewSection(KitR.string.inline_attachment_62ed0464) {
                        AttachPreview(configuration, onTap = onAction?.let { action -> { action("shown", configuration.stringValue("on_shown"), "", "") } })
                    }
                    if (includeSurface) ExpandedPreview(mode, configuration, onAction)
                }
            }
        }
    }

    @Composable
    override fun Surface(
        key: String,
        kind: String,
        configuration: IslandConfiguration,
        onAction: ((String, String, String, String) -> Unit)?,
    ) {
        CardSurfaceView(
            configuration = configuration,
            kind = kind,
            onGesture = { gesture, actions, identifier, value ->
                onAction?.invoke(gesture, actions, identifier, value)
            },
            scrollable = false,
            accentFallback = islandAccent(),
        )
    }

    @Composable
    override fun BriefCard(configuration: IslandConfiguration, compact: Boolean) {
        BriefPreview(configuration, null, compact = compact)
    }
}

/** Left-aligned preview label placed above each real Island element preview. */
@Composable
internal fun PreviewSection(
    labelRes: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TranslatableText(
            stringResId = labelRes,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
        )
        content()
    }
}

@Composable
internal fun ExpandedPreview(
    mode: String,
    configuration: IslandConfiguration,
    onAction: ((String, String, String, String) -> Unit)?,
) {
    val appearance = rememberNativePreviewAppearance(configuration)
    PreviewSection(R.string.card_studio_preview_expanded) {
        CompositionLocalProvider(
            LocalIslandIconColor provides appearance.iconColor,
            LocalIslandContentColors provides appearance.spec.iconDynamic,
            LocalIslandTextColor provides appearance.textColor,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(appearance.spec.expandedCorner))
                    .background(Color.Black),
            ) {
                NeslandEnginePreviewRenderer.Surface(
                    key = configuration.stringValue("key"),
                    kind = mode,
                    configuration = configuration,
                    onAction = onAction,
                )
            }
        }
    }
}

@Composable
private fun previewHandler(onAction: ((String, String, String, String) -> Unit)?): IslandEntryActionHandler =
    remember(onAction) {
        IslandEntryActionHandler { _, _, gesture, actions, identifier, value ->
            onAction?.invoke(gesture, actions, identifier, value)
        }
    }

@Composable
internal fun ItemPreview(
    mode: String,
    configuration: IslandConfiguration,
    onCompactGesture: ((IslandPreviewTarget, Gesture) -> Unit)?,
    onAction: ((String, String, String, String) -> Unit)?,
    showPill: Boolean = true,
    showLine: Boolean = true,
    onDismiss: (() -> Unit)? = null,
) {
    val handler = previewHandler(onAction)
    val (item, line, emptyDot) = rememberNativeItemPreviewContent(mode, configuration, handler)
    val appearance = rememberNativePreviewAppearance(configuration, item)
    val spec = appearance.spec
    val currentDismiss by rememberUpdatedState(onDismiss)
    val hasInteractiveContent = (showPill && item?.compactVisible == true) || (showLine && line != null)
    val swipe = if (onDismiss != null && hasInteractiveContent) Modifier.pointerInput(Unit) {
        var distance = 0f
        detectHorizontalDragGestures(
            onDragStart = { distance = 0f },
            onHorizontalDrag = { change, amount -> change.consume(); distance += amount },
            onDragEnd = { if (abs(distance) >= 48.dp.toPx()) currentDismiss?.invoke() },
        )
    } else Modifier
    Column(modifier = swipe, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showPill && emptyDot) {
            PreviewSection(R.string.card_studio_preview_pill) {
                EmptyCompactPreviewDot(appearance)
            }
        }
        if (showPill && item != null && item.compactVisible) {
            PreviewSection(if (appearance.bubble) R.string.ux_preview_bubble else R.string.card_studio_preview_pill) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    NativeCompactSurface(
                        item = item,
                        appearance = appearance,
                        interactive = true,
                        onTap = {
                            if (onCompactGesture != null) onCompactGesture(IslandPreviewTarget.PILL, Gesture.TAP)
                            else item.interactions.onTap?.invoke()
                        },
                        onLongPress = {
                            if (onCompactGesture != null) onCompactGesture(IslandPreviewTarget.PILL, Gesture.LONG_PRESS)
                            else item.interactions.onLongPress?.invoke()
                        },
                    )
                }
            }
        }
        if (showLine && item != null) {
            line?.let { line ->
                PreviewSection(R.string.card_studio_preview_line) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val lineWidth = minOf(maxWidth, 280.dp)
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            val gestures = if (onCompactGesture != null) Modifier.combinedClickable(
                                onClick = { onCompactGesture(IslandPreviewTarget.LINE, Gesture.TAP) },
                                onLongClick = { onCompactGesture(IslandPreviewTarget.LINE, Gesture.LONG_PRESS) },
                            ) else Modifier.combinedClickable(
                                onClick = { item.interactions.onLineTap?.invoke() },
                                onLongClick = { item.interactions.onLongPress?.invoke() },
                            )
                            PreviewIslandFrame(spec.compactHeight, Modifier.width(lineWidth).then(gestures), appearance.iconColor, appearance.textColor, contentColors = spec.iconDynamic) {
                                LineTemplate(line, spec.copy(peekWidth = lineWidth, lineWidth = lineWidth), preview = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PreviewIslandFrame(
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
            modifier.height(height).clip(RoundedCornerShape(height / 2)).background(Color.Black),
            contentAlignment = Alignment.Center,
            content = { content() },
        )
    }
}

@Composable
internal fun BriefPreview(
    configuration: IslandConfiguration,
    onAction: ((String, String, String, String) -> Unit)?,
    compact: Boolean = false,
) {
    val appearance = rememberNativePreviewAppearance(configuration)
    if (isEmptyDefaultBriefPreview(configuration)) {
        EmptyCompactPreviewDot(appearance)
        return
    }
    val handler = previewHandler(if (compact) null else onAction)
    val effectiveShape = rememberBriefPreviewShape(configuration)
    val card = remember(configuration, onAction, compact, effectiveShape) {
        CardBriefMapper.remoteCard(configuration, handler, allowOpen = false).withSourceShape(effectiveShape)
    }
    val square = card.payload.shape == IslandCardShape.SQUARE
    CompositionLocalProvider(
        LocalIslandIconColor provides appearance.iconColor,
        LocalIslandContentColors provides appearance.spec.iconDynamic,
        LocalIslandTextColor provides appearance.textColor,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val shape = when {
                square -> Modifier.size(if (compact) minOf(maxWidth, maxHeight) else briefSquareSide(maxWidth))
                card.payload.drawsContent -> Modifier.fillMaxWidth().height(card.wideHeight)
                else -> Modifier.fillMaxWidth().heightIn(min = card.wideHeight)
            }
            Box(
                shape.testTag("native_brief_preview_card")
                    .clip(BriefCardShape).background(briefCardColor(appearance.iconColor))
                    .then(if (!compact && onAction != null) Modifier.clickable {
                        val cardTap = configuration.stringValue("card_tap").takeIf { it.isNotBlank() }
                        onAction(if (cardTap == null) "tap" else "card_tap", cardTap ?: configuration.briefTap().ifBlank { "default" }, "", "")
                    } else Modifier),
            ) {
                if (card.payload.drawsContent) {
                    val fields = remember(configuration) { configuration + ("key" to targetKey(configuration)) }
                    CardBriefContentView(configuration = fields, accentFallback = appearance.iconColor)
                } else if (square) {
                    SquareTemplate(card)
                } else {
                    WideTemplate(card)
                }
            }
        }
    }
}

@Composable
internal fun AttachPreview(configuration: IslandConfiguration, onTap: (() -> Unit)? = null) {
    val attachment = remember(configuration) { MediaAttachment(configuration) }
    val track = attachment.matchTitle.orEmpty()
    Text(
        text = if (track.isBlank()) stringResource(KitR.string.preview_audio_fallback)
        else stringResource(KitR.string.preview_audio_track, track),
        modifier = Modifier.fillMaxWidth().then(if (onTap != null) Modifier.clickable(onClick = onTap) else Modifier),
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
