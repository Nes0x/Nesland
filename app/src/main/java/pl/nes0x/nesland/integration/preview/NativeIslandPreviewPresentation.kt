package pl.nes0x.nesland.integration.preview

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.flow.conflate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.ui.IslandLayoutSpec
import com.sameerasw.essentials.island.ui.pastelOf
import com.sameerasw.essentials.island.ui.readableOnDark
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.canBeEnabled
import pl.nes0x.islandkit.cards.configuration.cardContentFields
import pl.nes0x.islandkit.cards.configuration.hasValue
import pl.nes0x.islandkit.cards.configuration.hasExpanded
import pl.nes0x.nesland.integration.host.CARD_SOURCE_PACKAGE
import pl.nes0x.nesland.integration.host.CARD_PLUGIN_ID
import pl.nes0x.islandkit.cards.model.BriefCard
import com.sameerasw.essentials.island.remote.BriefCardShapePolicy
import pl.nes0x.taskerislandintegration.surface.colorOf
import pl.nes0x.nesland.integration.host.NativePresentation

/** The preview uses the same item/source/global presentation precedence as the runtime. */
internal data class NativePreviewAppearance(
    val capsule: Boolean,
    val bubble: Boolean,
    val spec: IslandLayoutSpec,
    val iconColor: Color,
    val textColor: Color,
)

internal data class PreviewPreferences(
    val capsule: Boolean,
    val bubble: Boolean,
    val chipsEnabled: Boolean,
    val bubbleEnabled: Boolean,
    val fontScale: Float,
    val expandedCorner: Float,
    val iconCustomMode: Boolean,
    val iconMaterialYou: Boolean,
    val iconCustom: Color?,
    val themedText: Boolean,
    val briefShape: String?,
)

private fun SettingsRepository.previewPreferences(): PreviewPreferences {
    val customMode = getString(SettingsRepository.KEY_ISLAND_ICON_COLOR_MODE, null) == SettingsRepository.ISLAND_ICON_COLOR_CUSTOM
    val materialYou = getBoolean(SettingsRepository.KEY_ISLAND_ICON_MATERIAL_YOU, true)
    return PreviewPreferences(
        capsule = getIslandChipOverride(CARD_PLUGIN_ID) == true,
        bubble = isIslandShowInBubble(CARD_PLUGIN_ID),
        chipsEnabled = getBoolean(SettingsRepository.KEY_ISLAND_CHIPS, false),
        bubbleEnabled = isIslandSecondaryBubbleEnabled(),
        fontScale = getIslandFontScale().coerceIn(0.8f, 1.3f),
        expandedCorner = getIslandExpandedRoundness(),
        iconCustomMode = customMode,
        iconMaterialYou = materialYou,
        iconCustom = if (customMode && !materialYou) runCatching {
            Color(AndroidColor.parseColor(getString(SettingsRepository.KEY_ISLAND_ICON_COLOR_CUSTOM, null) ?: "#FFFFFF"))
        }.getOrDefault(Color.White) else null,
        themedText = getBoolean(SettingsRepository.KEY_ISLAND_THEMED_TEXT, false),
        briefShape = getIslandBriefCardShapes()[CARD_SOURCE_PACKAGE],
    )
}

internal val LocalNativePreviewPreferences = compositionLocalOf<PreviewPreferences?> { null }

@Composable
internal fun rememberPreviewPreferences(): PreviewPreferences {
    LocalNativePreviewPreferences.current?.let { return it }
    val context = LocalContext.current
    val settings = remember(context) { SettingsRepository(context) }
    val initialPreferences = remember(settings) { settings.previewPreferences() }
    val preferences by produceState(initialPreferences, settings) {
        settings.observeKeyChanges().conflate().collect { value = settings.previewPreferences() }
    }
    return preferences
}

/** Source preferences used by inherited switch states; global gates still apply in preview/runtime. */
@Composable
internal fun rememberNativePlacementDefaults(): Map<String, Boolean> {
    val preferences = rememberPreviewPreferences()
    return remember(preferences.capsule, preferences.bubble) {
        mapOf(NativePresentation.CAPSULE to preferences.capsule, NativePresentation.BUBBLE to preferences.bubble)
    }
}

@Composable
internal fun rememberBriefPreviewShape(configuration: IslandConfiguration): String =
    nativeBriefPreviewShape(configuration, rememberPreviewPreferences().briefShape)

internal fun nativeBriefPreviewShape(configuration: IslandConfiguration, inherited: String?): String =
    BriefCardShapePolicy.native(configuration["shape"]).resolve(BriefCard(configuration).shape, inherited)

/** Only a truly empty default card is represented by the neutral Creator placeholder. */
internal fun isEmptyDefaultBriefPreview(configuration: IslandConfiguration): Boolean =
    configuration["shape"].orEmpty().trim().lowercase() in setOf("", "default") &&
        !configuration.canBeEnabled("draws_content") && !configuration.hasExpanded() &&
        (setOf("title", "text", "subtitle", "emoji", "icon_b64", "trailing_text", "trailing_emoji", "trailing_icon_b64") +
            cardContentFields).none { configuration.hasValue(it) }

@Composable
internal fun rememberNativePreviewAppearance(configuration: IslandConfiguration, item: IslandItem? = null): NativePreviewAppearance {
    val preferences = rememberPreviewPreferences()
    val resolved = NativePresentation.fromConfiguration(configuration).resolve(
        preferences.capsule, preferences.bubble, preferences.chipsEnabled, preferences.bubbleEnabled,
    )
    val context = LocalContext.current
    val androidConfig = LocalConfiguration.current
    val wallpaperColor = remember(context, androidConfig) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamicDarkColorScheme(context).primary
        else darkColorScheme().primary
    }
    val baseColor = if (preferences.iconMaterialYou) wallpaperColor else Color.White
    val iconColor = readableOnDark(
        if (preferences.iconCustomMode) preferences.iconCustom ?: baseColor else item?.accent ?: colorOf(configuration["accent"]) ?: baseColor,
    )
    return NativePreviewAppearance(
        capsule = resolved.capsule,
        bubble = resolved.bubble && item?.compactVisible == true,
        spec = IslandLayoutSpec(
            cameraPresence = 0f,
            chips = preferences.chipsEnabled,
            expandedCorner = preferences.expandedCorner.dp,
            fontScale = preferences.fontScale,
        ),
        iconColor = iconColor,
        textColor = if (preferences.themedText) pastelOf(iconColor) else Color.White,
    )
}
