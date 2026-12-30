package pl.nes0x.nesland.integration.host

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.sameerasw.essentials.island.model.IslandExpandedScope
import com.sameerasw.essentials.island.remote.BriefCardShapePolicy
import com.sameerasw.essentials.island.remote.RemoteBriefCard
import com.sameerasw.essentials.island.remote.RemoteItemHandler
import com.sameerasw.essentials.island.remote.RemoteSurfaceSession
import com.sameerasw.essentials.island.ui.IslandLayoutSpec
import com.sameerasw.island.sdk.BriefCardPayload
import com.sameerasw.island.sdk.IslandAction
import com.sameerasw.island.sdk.IslandActionType
import com.sameerasw.island.sdk.IslandCardShape
import com.sameerasw.island.sdk.IslandTone
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.CardGesture
import pl.nes0x.islandkit.cards.configuration.CardKinds
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.NativeImageSize
import pl.nes0x.islandkit.cards.configuration.briefTap
import pl.nes0x.islandkit.cards.configuration.targetKey
import pl.nes0x.islandkit.cards.model.BriefCard
import pl.nes0x.islandkit.cards.model.EntryIcon
import pl.nes0x.islandkit.cards.model.Tone

/** Maps saved Brief cards to the existing Brief plugin card pipeline, including in-process pages. */
object CardBriefMapper {
    fun remoteCard(configuration: IslandConfiguration, handler: IslandEntryActionHandler, allowOpen: Boolean): RemoteBriefCard {
        val key = targetKey(configuration)
        val fields = configuration + ("key" to key)
        val card = BriefCard(fields)
        val assets = HashMap<String, Bitmap>()
        val imageSize = NativeImageSize.fromWire(fields[NativeImageSize.BRIEF_FIELD])
        fun addIcon(prefix: String, icon: EntryIcon): String? {
            val bitmap = CardIcons.bitmap(icon.emoji, icon.image, imageSize.scaled(64)) ?: return null
            val id = "$prefix.$key"
            assets[id] = bitmap
            return id
        }
        val cardTap = card.tap?.takeIf { it.isNotBlank() }
        val briefTap = fields.briefTap().takeIf { it.isNotBlank() } ?: "default"
        val hasCardTap = cardTap != null
        val tapTarget = when {
            cardTap != null -> "card_tap:$key"
            briefTap != "default" -> "brief_tap:$key"
            else -> null
        }
        val briefPlan = CardGesture.plan(
            kind = CardKinds.BRIEF,
            gesture = "tap",
            actions = briefTap,
            allowOpen = allowOpen,
            cardTapConfigured = hasCardTap,
        )
        fun meaningful(gesture: String, actionList: String?): Boolean {
            if (actionList.isNullOrBlank()) return false
            val plan = CardGesture.plan(
                kind = CardKinds.BRIEF,
                gesture = gesture,
                actions = actionList,
                allowOpen = allowOpen,
                cardTapConfigured = gesture == "card_tap" || hasCardTap,
            )
            return plan.consume && !plan.swallow
        }
        // brief_tap runs its configured steps; closing steps and card_tap suppress the page.
        val openPageAfterTap = !hasCardTap && briefPlan.openPageAfterTap
        val payload = BriefCardPayload(
            key = key,
            title = card.title,
            subtitle = card.subtitle.ifBlank { null },
            iconId = addIcon("b", card.icon),
            tone = sdkTone(card.tone),
            trailingIconId = addIcon("bt", card.trailingIcon),
            trailingText = card.trailingText,
            trailingTone = sdkTone(card.trailingTone),
            pageHeightDp = card.pageHeightDp,
            shape = if (card.shape == "square") IslandCardShape.SQUARE else IslandCardShape.WIDE,
            drawsContent = card.drawsContent,
            onTap = tapTarget?.let { IslandAction(IslandActionType.CALLBACK, it) },
        )
        val itemHandler = object : RemoteItemHandler {
            override val priorityGroup = CARD_PLUGIN_ID
            override val chip = false
            override fun namespaced(rawKey: String): String = cardItemKey(rawKey)
            override fun invoke(action: IslandAction, itemKey: String, siblings: Set<String>): Boolean {
                if (action.type != IslandActionType.CALLBACK) return false
                val id = action.target ?: return false
                val (gesture, actions) = when {
                    id.startsWith("card_tap:") -> "card_tap" to cardTap
                    id.startsWith("brief_tap:") -> "tap" to briefTap
                    else -> return false
                }
                val target = id.substringAfter(':')
                if (target != key || !meaningful(gesture, actions)) return false
                handler.onGesture(CardKind.BRIEF.wire, key, gesture, actions.orEmpty(), "", "")
                return true
            }
            override fun surfaceSession(rawKey: String): RemoteSurfaceSession? = null
            override fun bindScope(rawKey: String, scope: IslandExpandedScope?) {}
            override fun reportedHeightPx(rawKey: String): Int = 0
            override fun snapshot(rawKey: String): ImageBitmap? = null
            override fun onLayout(spec: IslandLayoutSpec, density: Float, accent: Color) {}
        }
        val page: (@Composable (IslandExpandedScope) -> Unit)? = if (card.pageHeightDp != null) {
            { scope ->
                CardSurfaceView(
                    configuration = fields,
                    kind = CardKind.BRIEF.wire,
                    onGesture = { gesture, actions, identifier, value ->
                        handler.onGesture(CardKind.BRIEF.wire, key, gesture, actions, identifier, value)
                    },
                    scope = scope,
                    scrollable = true,
                    accentFallback = scope.accent,
                )
            }
        } else null
        val cardContent: (@Composable (IslandExpandedScope) -> Unit)? = if (card.drawsContent) {
            { scope -> CardBriefContentView(fields, scope.accent) }
        } else null
        // card_tap replaces the page action and closes the panel after it is consumed.
        // brief_tap runs its configured tokens; explicit closing tokens suppress page opening.
        return RemoteBriefCard(
            CARD_SOURCE_PACKAGE,
            payload,
            assets,
            itemHandler,
            page,
            collapseAfterTap = hasCardTap,
            openPageAfterTap = openPageAfterTap,
            cardContent = cardContent,
            haptic = configuration.cardHapticOverrides().card,
            shapePolicy = BriefCardShapePolicy.native(configuration["shape"]),
            imageSize = imageSize,
        )
    }

    private fun sdkTone(tone: Tone): String = when (tone) {
        Tone.ALERT -> IslandTone.ALERT
        Tone.NONE -> IslandTone.NONE
        Tone.ACCENT -> IslandTone.ACCENT
    }
}
