package com.sameerasw.essentials.ui.features.display.sheets

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandPriorityEntries
import com.sameerasw.essentials.island.model.IslandChips
import com.sameerasw.essentials.island.model.IslandSourceCapsule
import com.sameerasw.essentials.island.remote.ProviderTrustStore
import com.sameerasw.essentials.ui.features.display.TIME_CHIP_HIGHLIGHT
import com.sameerasw.essentials.ui.features.display.STARLINK_CHIP_HIGHLIGHT
import com.sameerasw.essentials.island.model.islandSourceGroup
import com.sameerasw.essentials.island.model.supportsIslandSourceBubble
import com.sameerasw.essentials.ui.core.cards.ConfigPickerItem
import com.sameerasw.essentials.ui.modifiers.LocalHighlightSetting
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenuItem
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheet
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.utils.HapticUtil

@Composable
internal fun IslandVisibilityOptions(entryId: String, settings: SettingsRepository) {
    val view = LocalView.current
    val capabilities = settings.islandSourceDefaultsCapabilities()
    val target = LocalHighlightSetting.current
    var lockMode by remember(entryId) { mutableStateOf(settings.getIslandLockMode(entryId)) }
    var launcherMode by remember(entryId) { mutableStateOf(settings.getIslandLauncherMode(entryId)) }
    var rotationMode by remember(entryId) { mutableStateOf(settings.getIslandRotationMode(entryId)) }
    RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
        IslandModeDropdownItem(
            iconRes = R.drawable.rounded_lock_24,
            titleRes = if (entryId == "brief") R.string.island_available_when_title else R.string.island_lock_mode_title,
            modifier = Modifier.highlight("island_visibility_${entryId}_lock").whatsNewSetting("island_lock_mode", "Island"),
            selected = lockMode,
            options = islandLockOptions(),
            onSelected = {
                lockMode = it
                settings.setIslandLockMode(entryId, it)
            },
        )
        IslandModeDropdownItem(
            iconRes = R.drawable.rounded_home_24,
            titleRes = R.string.island_launcher_mode_title,
            modifier = Modifier.highlight("island_visibility_${entryId}_launcher"),
            selected = launcherMode,
            options = islandLauncherOptions(),
            onSelected = {
                launcherMode = it
                settings.setIslandLauncherMode(entryId, it)
            },
        )
        IslandModeDropdownItem(
            iconRes = R.drawable.rounded_mobile_rotate_24,
            titleRes = R.string.island_rotation_mode_title,
            modifier = Modifier.highlight("island_visibility_${entryId}_rotation"),
            selected = rotationMode,
            options = islandRotationOptions(),
            onSelected = {
                rotationMode = it
                settings.setIslandRotationMode(entryId, it)
            },
        )
        val briefAvailable = capabilities.supportsBriefOnly(entryId)
        if (briefAvailable || (entryId != "brief" && target == "island_visibility_${entryId}_island_brief_only_title")) {
            var briefOnly by remember(entryId) { mutableStateOf(settings.isIslandBriefOnly(entryId)) }
            IconToggleItem(
                iconRes = R.drawable.rounded_calendar_today_24,
                title = stringResource(R.string.island_brief_only_title),
                titleRes = R.string.island_brief_only_title,
                isChecked = briefOnly,
                enabled = briefAvailable,
                onCheckedChange = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    briefOnly = it
                    settings.setIslandBriefOnly(entryId, it)
                },
                modifier = Modifier.highlight("island_visibility_${entryId}_island_brief_only_title").whatsNewSetting("island_brief_only", "Island"),
            )
        }
        val bubbleSource = islandSourceGroup(entryId)
        val mediaBubbleHighlights = setOf("island_media_bubble", "island_media_bubble_wide", "island_media_bubble_fill_art")
        val mediaBubbleHighlight = entryId == "media" && target in mediaBubbleHighlights
        val bubbleHighlight = "island_visibility_${entryId}_island_show_in_bubble_title"
        val secondaryBubble = capabilities.bubbleGroup(entryId) != null
        if (supportsIslandSourceBubble(entryId) &&
            (secondaryBubble || target == bubbleHighlight || mediaBubbleHighlight)
        ) {
            var bubbled by remember(entryId) { mutableStateOf(settings.isIslandShowInBubble(bubbleSource)) }
            IconToggleItem(
                iconRes = R.drawable.rounded_bubble_24,
                title = stringResource(R.string.island_show_in_bubble_title),
                titleRes = R.string.island_show_in_bubble_title,
                description = if (entryId == "notifications") stringResource(R.string.island_source_notifications_bubble_hint) else null,
                isChecked = bubbled,
                enabled = secondaryBubble,
                onCheckedChange = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    bubbled = it
                    settings.setIslandShowInBubble(bubbleSource, it)
                },
                modifier = Modifier.highlight(if (target == "island_media_bubble") "island_media_bubble" else bubbleHighlight)
                    .whatsNewSetting("island_show_in_bubble", "Island"),
            )
            if (entryId == "media" && (bubbled || mediaBubbleHighlight)) {
                var wide by remember { mutableStateOf(settings.isIslandMediaBubbleWideEnabled()) }
                IslandPrefToggle(
                    settingKey = SettingsRepository.KEY_ISLAND_MEDIA_BUBBLE_WIDE,
                    iconRes = R.drawable.rounded_pill_24,
                    title = stringResource(R.string.island_media_bubble_wide_title),
                    defaultValue = settings.isIslandMediaBubbleWideEnabled(),
                    enabled = secondaryBubble && bubbled,
                    onChanged = { wide = it },
                    modifier = Modifier.highlight("island_media_bubble_wide"),
                )
                if (wide || target == "island_media_bubble_fill_art") {
                    IslandPrefToggle(
                        settingKey = SettingsRepository.KEY_ISLAND_MEDIA_BUBBLE_FILL_ART,
                        iconRes = R.drawable.rounded_image_24,
                        title = stringResource(R.string.island_media_bubble_fill_art_title),
                        enabled = secondaryBubble && bubbled && wide,
                        modifier = Modifier.highlight("island_media_bubble_fill_art"),
                    )
                }
            }
        }
        val capsule = capabilities.capsuleTarget(entryId)
        val genericKey = "island_visibility_${entryId}_island_time_chip_title"
        when {
            capsule == IslandSourceCapsule.Provider -> {
                val pkg = IslandPriorityEntries.providerPackage(entryId)
                val store = remember(settings) { ProviderTrustStore(settings) }
                var chip by remember(pkg, store) { mutableStateOf(pkg in store.chipped()) }
                IconToggleItem(
                    iconRes = R.drawable.rounded_palette_24,
                    title = stringResource(R.string.island_provider_chip_title),
                    titleRes = R.string.island_provider_chip_title,
                    isChecked = chip,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        chip = it
                        store.setChip(pkg, it)
                    },
                    modifier = Modifier.highlight(if (target == genericKey) genericKey else "island_visibility_${entryId}_provider_chip"),
                )
            }
            capsule == IslandSourceCapsule.Clock || capsule == IslandSourceCapsule.Starlink ||
                (entryId == "starlink" && (target == STARLINK_CHIP_HIGHLIGHT || target == genericKey)) -> {
                val clock = capsule == IslandSourceCapsule.Clock
                IslandPrefToggle(
                    settingKey = if (clock) SettingsRepository.KEY_ISLAND_TIME_CHIP else SettingsRepository.KEY_ISLAND_STARLINK_CHIP,
                    iconRes = R.drawable.rounded_palette_24,
                    title = stringResource(R.string.island_time_chip_title),
                    enabled = capsule != null,
                    modifier = Modifier.highlight(if (target == genericKey) genericKey else if (clock) TIME_CHIP_HIGHLIGHT else STARLINK_CHIP_HIGHLIGHT),
                )
            }
            capsule == IslandSourceCapsule.Override || (target == genericKey && entryId != "brief") -> {
                var chip by remember(entryId) {
                    mutableStateOf(settings.getIslandChipOverride(entryId) ?: (bubbleSource in IslandChips.items))
                }
                IconToggleItem(
                    iconRes = R.drawable.rounded_palette_24,
                    title = stringResource(R.string.island_time_chip_title),
                    titleRes = R.string.island_time_chip_title,
                    isChecked = chip,
                    enabled = capsule != null,
                    onCheckedChange = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        chip = it
                        settings.setIslandChip(entryId, it)
                    },
                    modifier = Modifier.highlight(genericKey),
                )
            }
        }
    }
}

@Composable
internal fun IslandDeviceStateOptionsBottomSheet(onDismissRequest: () -> Unit) {
    EssentialsBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        RoundedCardContainer(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            IslandPrefToggle(
                settingKey = SettingsRepository.KEY_ISLAND_DEVICE_STATE_KEEP_UNTIL_DISMISS,
                iconRes = R.drawable.rounded_mobile_lock_portrait_24,
                title = stringResource(R.string.island_device_state_keep_until_dismiss_title),
                defaultValue = true,
                modifier = Modifier.highlight("island_device_state_options_keep_until_dismiss"),
            )
        }
    }
}

@Composable
internal fun <T> IslandModeDropdownItem(
    iconRes: Int = 0,
    @androidx.annotation.StringRes titleRes: Int,
    selected: T,
    options: List<Pair<T, Int>>,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    @androidx.annotation.StringRes descriptionRes: Int? = null,
) {
    val view = LocalView.current
    ConfigPickerItem(
        title = stringResource(titleRes),
        titleRes = titleRes,
        description = descriptionRes?.let { stringResource(it) },
        descriptionRes = descriptionRes,
        selectedValue = stringResource(options.firstOrNull { it.first == selected }?.second ?: options.first().second),
        iconRes = iconRes,
        modifier = modifier,
    ) {
        options.forEach { (value, labelRes) ->
            SegmentedDropdownMenuItem(
                labelRes = labelRes,
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    onSelected(value)
                },
            )
        }
    }
}

internal fun islandLockOptions() = listOf(
    SettingsRepository.ISLAND_LOCK_ALWAYS to R.string.island_lock_mode_always,
    SettingsRepository.ISLAND_LOCK_UNLOCKED to R.string.island_lock_mode_after_lock_screen,
    SettingsRepository.ISLAND_LOCK_UNLOCKED_KEYGUARD to R.string.island_lock_mode_unlocked_keyguard,
    SettingsRepository.ISLAND_LOCK_LOCKED to R.string.island_lock_mode_on_lock_screen,
)

internal fun islandLauncherOptions() = listOf(
    SettingsRepository.ISLAND_LAUNCHER_DEFAULT to R.string.island_mode_default,
    SettingsRepository.ISLAND_LAUNCHER_HIDE to R.string.island_launcher_mode_hide,
    SettingsRepository.ISLAND_LAUNCHER_ONLY to R.string.island_launcher_mode_only,
)

internal fun islandRotationOptions() = listOf(
    SettingsRepository.ISLAND_ROTATION_DEFAULT to R.string.island_mode_default,
    SettingsRepository.ISLAND_ROTATION_PORTRAIT to R.string.island_rotation_mode_portrait,
    SettingsRepository.ISLAND_ROTATION_LANDSCAPE to R.string.island_rotation_mode_landscape,
)
