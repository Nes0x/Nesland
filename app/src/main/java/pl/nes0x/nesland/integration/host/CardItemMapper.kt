package pl.nes0x.nesland.integration.host

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.ExpandedContent
import com.sameerasw.essentials.island.model.InteractionOverrides
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.ui.LocalIslandTextColor
import com.sameerasw.essentials.island.ui.components.islandAccent
import pl.nes0x.islandkit.cards.configuration.CardActionKind
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.CardGesture
import pl.nes0x.islandkit.cards.configuration.CardKinds
import pl.nes0x.islandkit.cards.configuration.Gesture
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.targetKey
import pl.nes0x.islandkit.cards.model.EntryIcon
import pl.nes0x.islandkit.cards.model.IslandOption
import pl.nes0x.islandkit.cards.model.Pill
import pl.nes0x.islandkit.cards.model.resolveCompactCells
import pl.nes0x.islandkit.cards.model.PillCell
import pl.nes0x.islandkit.cards.model.Tone
import pl.nes0x.nesland.haptics.IslandHapticTarget

const val CARD_SOURCE_PACKAGE = "pl.nes0x.nesland"
const val CARD_PLUGIN_ID = "nesland_cards"

fun cardItemKey(rawKey: String): String = "$CARD_SOURCE_PACKAGE:$rawKey"

// Keep the item namespace stable. Arbitrary user keys can contain colons, so the
// switch discriminator belongs before the first separator.
internal fun cardOptionKey(rawKey: String): String = "$CARD_SOURCE_PACKAGE.option:$rawKey"
internal const val OPTION_TOGGLE_GESTURE = "toggle"

/** Receives a card gesture with its action token list. Returns true when the gesture is consumed. */
fun interface IslandEntryActionHandler {
    fun onGesture(kind: String, key: String, gesture: String, actions: String, identifier: String, value: String)
}

/** Maps saved cards to native Nesland Island items without an SDK payload round trip. */
object CardItemMapper {
    fun item(configuration: IslandConfiguration, handler: IslandEntryActionHandler, allowOpen: Boolean): IslandItem? {
        val presentation = NativePresentation.fromConfiguration(configuration)
        val fields = configuration + ("key" to targetKey(configuration))
        val pill = Pill.Builder(fields).build()
        if (pill.key.isBlank()) return null
        val key = pill.key

        fun consumes(list: String?): Boolean? {
            list ?: return null
            val plan = CardGesture.plan(CardKinds.ITEM, Gesture.OPEN.wire, list, allowOpen, expandable = true)
            return plan.consume && !plan.swallow
        }

        // One plan decides both consumption and execution for every gesture.
        fun tapOverride(gesture: String, list: String?): (() -> Boolean)? = list?.let { actionList ->
            {
                val plan = CardGesture.plan(
                    kind = CardKinds.ITEM,
                    gesture = gesture,
                    actions = actionList,
                    allowOpen = allowOpen,
                    expandable = pill.expanded != null,
                )
                when {
                    !plan.consume -> false
                    plan.swallow -> true
                    else -> {
                        handler.onGesture(CardKind.ITEM.wire, key, gesture, actionList, "", "")
                        true
                    }
                }
            }
        }
        fun gestureAction(gesture: Gesture, list: String?): (() -> Unit)? = list?.let { actionList ->
            {
                val plan = CardGesture.plan(
                    kind = CardKinds.ITEM,
                    gesture = gesture.wire,
                    actions = actionList,
                    allowOpen = allowOpen,
                    expandable = pill.expanded != null,
                )
                if (plan.consume && !plan.swallow) {
                    handler.onGesture(CardKind.ITEM.wire, key, gesture.wire, actionList, "", "")
                }
            }
        }

        // A candidate with an absent or undecodable image must not reserve an Island slot.
        // ChipUnit deliberately has a minimum circular surface, even for empty content.
        val compact = pill.resolveCompactCells { icon, _ ->
            CardIcons.bitmap(icon.emoji, icon.image)
        }.map { resolved ->
            val cell = resolved.cell
            CompactCell("$key:${cell.key}", cell.soloOnly) { CellContent(cell, resolved.icon) }
        }

        val timeout = pill.timeoutMs
        val timeoutActions = pill.action(Gesture.TIMEOUT)
        val dismissActions = pill.action(Gesture.DISMISS)?.takeIf { it.isNotBlank() } ?: CardActionKind.CALLBACK.token
        val priority = pill.priority.coerceIn(IslandPriority.NOTIFICATION + 1, IslandPriority.DEFAULT)
        val interactions = InteractionOverrides(
            onTap = tapOverride(Gesture.TAP.wire, pill.action(Gesture.TAP)),
            onLineTap = tapOverride(Gesture.TAP.wire, pill.action(Gesture.TAP)),
            onExpandedTap = tapOverride(Gesture.EXPANDED_TAP.wire, pill.action(Gesture.EXPANDED_TAP)),
            onLongPress = gestureAction(Gesture.LONG_PRESS, pill.action(Gesture.LONG_PRESS)),
            haptics = configuration.cardHapticOverrides(),
        )
        return IslandItem(
            key = cardItemKey(key),
            priority = priority,
            priorityOverride = pill.priorityOverride?.coerceIn(IslandPriority.NOTIFICATION + 1, IslandPriority.DEFAULT),
            placement = if (pill.pinned) CompactPlacement.Pinned else CompactPlacement.Dynamic,
            compact = compact,
            compactVisible = pill.compactVisible && compact.isNotEmpty(),
            line = pill.line?.let { line ->
                LineContent(
                    icon = {
                        val icon = line.icon.takeUnless { it.emoji.isBlank() && it.image.isBlank() } ?: EntryIcon.from(fields)
                        IconView(icon, line.tone, 18.dp)
                    },
                    start = line.start,
                    end = line.end,
                )
            },
            expanded = pill.expanded?.let { expanded ->
                ExpandedContent { scope ->
                    CardSurfaceView(
                        configuration = configuration,
                        kind = CardKind.ITEM.wire,
                        onGesture = { gesture, actions, identifier, value ->
                            handler.onGesture(CardKind.ITEM.wire, key, gesture, actions, identifier, value)
                        },
                        scope = scope,
                        scrollable = expanded.scrollable,
                        accentFallback = scope.accent,
                    )
                }
            },
            accent = pill.accent?.let { androidx.compose.ui.graphics.Color(it) },
            dismissible = pill.dismissible,
            expandedTimeoutMs = timeout,
            onExpandedTimeout = timeoutActions?.let { actionList ->
                {
                    handler.onGesture(CardKind.ITEM.wire, key, Gesture.TIMEOUT.wire, actionList, "", "")
                }
            },
            onDismiss = if (pill.dismissible) {
                { handler.onGesture(CardKind.ITEM.wire, key, Gesture.DISMISS.wire, dismissActions, "", "") }
            } else null,
            onOpen = pill.action(Gesture.OPEN)?.takeIf { consumes(it) == true }?.let { actionList ->
                { handler.onGesture(CardKind.ITEM.wire, key, Gesture.OPEN.wire, actionList, "", "") }
            },
            interactions = interactions,
            priorityGroup = CARD_PLUGIN_ID,
            chipOverride = presentation.capsuleOverride,
            bubbleOverride = presentation.bubbleOverride,
        )
    }

    fun option(configuration: IslandConfiguration, handler: IslandEntryActionHandler, allowOpen: Boolean): IslandItem? {
        val presentation = NativePresentation.fromConfiguration(configuration)
        val option = IslandOption(configuration)
        if (option.key.isBlank()) return null
        val key = option.key
        val cell = CompactCell("$key:option") {
            Text(
                text = option.title,
                color = LocalIslandTextColor.current ?: androidx.compose.ui.graphics.Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
        return IslandItem(
            key = cardOptionKey(key),
            priority = IslandPriority.DEFAULT,
            placement = CompactPlacement.Dynamic,
            compact = listOf(cell),
            interactions = InteractionOverrides(
                onTap = {
                    handler.onGesture(CardKind.OPTION.wire, key, OPTION_TOGGLE_GESTURE, CardActionKind.CALLBACK.token, option.key, (!option.checked).toString())
                    true
                },
                haptics = configuration.cardHapticOverrides(),
                hapticTarget = IslandHapticTarget.SWITCH,
            ),
            priorityGroup = CARD_PLUGIN_ID,
            chipOverride = presentation.capsuleOverride,
            bubbleOverride = presentation.bubbleOverride,
        )
    }
}

@Composable
private fun CellContent(cell: PillCell, bitmap: Bitmap?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (bitmap != null) BitmapView(bitmap, cell.tone, 18.dp)
        cell.text?.takeIf { it.isNotBlank() }?.let { text ->
            val color = when (cell.tone) {
                Tone.ACCENT -> islandAccent()
                Tone.ALERT -> MaterialTheme.colorScheme.error
                Tone.NONE -> LocalIslandTextColor.current ?: androidx.compose.ui.graphics.Color.White
            }
            Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
private fun IconView(icon: EntryIcon, tone: Tone, size: Dp) {
    val bitmap = remember(icon.emoji, icon.image) { CardIcons.bitmap(icon.emoji, icon.image) } ?: return
    BitmapView(bitmap, tone, size)
}

@Composable
private fun BitmapView(bitmap: Bitmap, tone: Tone, size: Dp) {
    val tint = when (tone) {
        Tone.ACCENT -> islandAccent()
        Tone.ALERT -> MaterialTheme.colorScheme.error
        Tone.NONE -> null
    }
    Image(
        bitmap = remember(bitmap) { bitmap.asImageBitmap() },
        contentDescription = null,
        colorFilter = tint?.let { ColorFilter.tint(it) },
        modifier = Modifier.size(size),
    )
}
