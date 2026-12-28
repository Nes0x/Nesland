package pl.nes0x.nesland.integration.builder

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.ui.core.cards.MessageIcon
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import com.sameerasw.essentials.ui.core.cards.rememberUnavailableFeatureFeedback
import com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_HAPTICS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_INTERACTIONS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_NOTIFICATIONS_FEATURE_ID
import com.sameerasw.essentials.ui.navigation.Destinations
import kotlinx.coroutines.flow.collect
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules
import pl.nes0x.nesland.R
import pl.nes0x.nesland.haptics.IslandHapticCodec
import pl.nes0x.nesland.haptics.IslandHapticSettingsStore
import pl.nes0x.nesland.haptics.islandHapticUnavailableReason
import pl.nes0x.nesland.haptics.islandHapticRecoveryAction
import pl.nes0x.nesland.haptics.rememberIslandHapticCapabilities
import pl.nes0x.taskerislandintegration.builder.BuilderDependencyBlock
import pl.nes0x.taskerislandintegration.builder.BuilderPresentationBlocks

internal data class NativeBuilderCapabilities(
    val line: Boolean,
    val brief: Boolean,
    val globalHold: Boolean,
    val haptics: Boolean,
) {
    // Compact gestures intercept item holds only in the compact stage. Never block
    // an item with another possible presentation, including partial/variable updates.
    // A display rule can force an existing line even when the ordinary line stage is off.
    fun compactHoldConflict(rules: BuilderRules): Boolean =
        rules.mode == CardKind.ITEM.wire && !rules.partialUpdate && !rules.line && !rules.surface &&
            (brief || globalHold)
}

internal data class NativeBuilderDependencies(
    val presentation: BuilderPresentationBlocks,
    val haptics: BuilderDependencyBlock?,
)

/** Only the local simulator sees this effective presentation; never modify a saved/exported draft. */
internal fun nativeBuilderPreviewConfiguration(
    mode: String,
    configuration: IslandConfiguration,
    lineEnabled: Boolean,
): IslandConfiguration =
    if (mode == CardKind.ITEM.wire && !lineEnabled) configuration + mapOf("line_visible" to "false", "peek" to "false")
    else configuration

@Composable
internal fun rememberNativeBuilderDependencies(rules: BuilderRules): NativeBuilderDependencies {
    val context = LocalContext.current
    val settings = remember(context) { SettingsRepository(context) }
    fun read() = NativeBuilderCapabilities(
        line = settings.isIslandLineStageEnabled(),
        brief = settings.isIslandBriefEnabled(),
        globalHold = settings.getIslandLongPressAction() != null,
        haptics = IslandHapticSettingsStore.get(context).enabled,
    )
    val preferences by produceState(read(), settings) {
        settings.observeKeyChanges().collect { key ->
            if (key == null || key == IslandHapticCodec.ENABLED) IslandHapticSettingsStore.invalidate()
            value = read()
        }
    }

    val lineBlock = if (!preferences.line) dependencyBlock(R.string.builder_dependency_line_disabled) {
        Destinations.openFeature(context, ISLAND_NOTIFICATIONS_FEATURE_ID, SettingsRepository.KEY_ISLAND_LINE_STAGE_ENABLED)
    } else null
    val holdBlock = if (preferences.compactHoldConflict(rules)) {
        if (preferences.brief) dependencyBlock(R.string.builder_dependency_hold_brief) {
            Destinations.openFeature(context, ISLAND_BRIEF_FEATURE_ID, SettingsRepository.KEY_ISLAND_BRIEF_ENABLED)
        } else dependencyBlock(R.string.builder_dependency_hold_action) {
            Destinations.openFeature(context, ISLAND_INTERACTIONS_FEATURE_ID, SettingsRepository.KEY_ISLAND_LONG_PRESS_ACTION)
        }
    } else null

    val capabilities = rememberIslandHapticCapabilities()
    val systemReason = islandHapticUnavailableReason(capabilities)
    val hapticBlock = when {
        systemReason != null -> dependencyBlock(
            systemReason,
            islandHapticRecoveryAction(context, capabilities),
        )
        !preferences.haptics -> dependencyBlock(R.string.builder_vibration_global_off) {
            Destinations.openFeature(context, ISLAND_HAPTICS_FEATURE_ID, IslandHapticCodec.ENABLED)
        }
        else -> null
    }
    return NativeBuilderDependencies(BuilderPresentationBlocks(lineBlock, holdBlock), hapticBlock)
}

@Composable
private fun dependencyBlock(reason: Int, onOpenSettings: (() -> Unit)? = null): BuilderDependencyBlock {
    val message = stringResource(reason)
    val explain = checkNotNull(rememberUnavailableFeatureFeedback(message, onOpenSettings))
    return BuilderDependencyBlock(
        explain = explain,
        warning = { MessageIcon(message = message, severity = MessageSeverity.Warning, onClick = explain) },
    )
}
