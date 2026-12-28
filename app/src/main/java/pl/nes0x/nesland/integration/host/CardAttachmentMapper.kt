package pl.nes0x.nesland.integration.host

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.island.model.IslandAttachment
import com.sameerasw.essentials.island.model.IslandBeat
import com.sameerasw.essentials.island.ui.LocalAttachmentTextInput
import com.sameerasw.essentials.island.ui.components.islandAccent
import com.sameerasw.island.sdk.IslandAnchor
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.targetKey
import pl.nes0x.islandkit.cards.model.MediaAttachment
import kotlin.math.roundToInt

/** Native media attachments share the Island resolver but do not require a remote SurfaceView. */
object CardAttachmentMapper {
    fun map(configuration: IslandConfiguration, handler: IslandEntryActionHandler): IslandAttachment {
        val fields = configuration + ("key" to targetKey(configuration))
        val attachment = MediaAttachment(fields)
        return IslandAttachment(
            key = "$CARD_SOURCE_PACKAGE:${attachment.key}",
            anchor = IslandAnchor.MEDIA,
            matchTitle = attachment.matchTitle?.takeIf { it.isNotBlank() },
            beat = attachment.beatMs?.let { IslandBeat(it, attachment.beatOffsetMs ?: 0f) },
            movingLights = attachment.movingLights,
        ) { outerWidthPx, settled, outerCornerPx ->
            val density = LocalDensity.current
            val insetPx = (outerCornerPx * 0.15f).roundToInt()
            val widthPx = (outerWidthPx - insetPx * 2).coerceAtLeast(1)
            val modifier = with(density) {
                Modifier
                    .padding(insetPx.toDp())
                    .width(widthPx.toDp())
                    .heightIn(max = attachment.heightDp.dp)
            }
            CardSurfaceView(
                configuration = fields,
                kind = CardKind.ATTACH.wire,
                onGesture = { gesture, actions, identifier, value ->
                    if (settled || gesture == "shown" || gesture == "hidden") {
                        handler.onGesture(CardKind.ATTACH.wire, attachment.key, gesture, actions, identifier, value)
                    }
                },
                modifier = modifier,
                scrollable = true,
                accentFallback = islandAccent(),
                reportLifecycleEvents = settled,
                onInputFocusChanged = LocalAttachmentTextInput.current,
            )
        }
    }
}
