package com.sameerasw.essentials.ui.features.display

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.services.handlers.SoundModeHandler
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.pickers.SegmentedPicker
import com.sameerasw.essentials.ui.core.sheets.PermissionsBottomSheet
import com.sameerasw.essentials.ui.features.display.actions.GestureActionPickerSheet
import com.sameerasw.essentials.ui.features.display.actions.HorizontalSlideModeSheet
import com.sameerasw.essentials.ui.features.display.actions.horizontalSlideDescription
import com.sameerasw.essentials.ui.modifiers.CopyLinkHost
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.modifiers.linkKey
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.utils.PermissionUIHelper
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.R
import pl.nes0x.nesland.playground.IslandPlayground
import pl.nes0x.nesland.ui.design.NeslandSettingsCategoryPanels

@Composable
fun IslandInteractionsSettingsUI(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    highlightSetting: String? = null,
) {
    IslandSettingsPage(modifier = modifier) {
        NeslandSettingsCategoryPanels(
            categories = IslandInteractionCategory.entries,
            featureId = ISLAND_INTERACTIONS_FEATURE_ID,
            highlightSetting = highlightSetting,
        ) { category, target ->
            when (category) {
                IslandInteractionCategory.Touch -> IslandTouchSettings(viewModel, target)
                IslandInteractionCategory.Dismiss -> IslandDismissSettings(viewModel, target)
                IslandInteractionCategory.Horizontal -> IslandHorizontalSettings(viewModel, target)
                IslandInteractionCategory.Availability -> IslandGestureAvailabilitySettings(viewModel, target)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun IslandTouchSettings(
    viewModel: MainViewModel,
    highlightSetting: String?,
) {
    val view = LocalView.current
    var pickingGesture by remember { mutableStateOf(false) }
    RoundedCardContainer {
        IconToggleItem(
            iconRes = R.drawable.rounded_open_in_new_24,
            title = stringResource(R.string.island_tap_to_open_expanded_title),
            titleRes = R.string.island_tap_to_open_expanded_title,
            isChecked = viewModel.isIslandTapToOpenExpanded.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandTapToOpenExpanded(checked)
            },
            modifier = Modifier.highlight("island_tap_to_open_expanded", highlightSetting),
        )

        IconToggleItem(
            iconRes = R.drawable.rounded_touch_app_24,
            title = stringResource(R.string.island_dismiss_on_outside_title),
            titleRes = R.string.island_dismiss_on_outside_title,
            isChecked = viewModel.isIslandDismissOnOutside.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandDismissOnOutside(checked)
            },
            modifier = Modifier.highlight("island_dismiss_on_outside", highlightSetting),
        )

        IconToggleItem(
            iconRes = R.drawable.rounded_front_hand_24,
            title = stringResource(R.string.duo_action_long_press_title),
            titleRes = R.string.duo_action_long_press_title,
            description = if (viewModel.isIslandBriefEnabled.value) {
                stringResource(R.string.island_brief_hold_desc)
            } else {
                viewModel.islandLongPressAction.value?.let { stringResource(it.title) }
                    ?: stringResource(R.string.duo_action_none)
            },
            showToggle = false,
            enabled = !viewModel.isIslandBriefEnabled.value,
            onClick = {
                HapticUtil.performVirtualKeyHaptic(view)
                pickingGesture = true
            },
            modifier = Modifier.highlight("island_long_press_action", highlightSetting),
        )

        IconToggleItem(
            iconRes = R.drawable.rounded_favorite_24,
            title = stringResource(R.string.island_like_while_playing_title),
            titleRes = R.string.island_like_while_playing_title,
            description = if (viewModel.isIslandBriefEnabled.value) {
                stringResource(R.string.island_brief_hold_desc)
            } else null,
            isChecked = viewModel.isIslandLikeWhilePlaying.value,
            enabled = !viewModel.isIslandBriefEnabled.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandLikeWhilePlayingEnabled(checked)
            },
            modifier = Modifier.highlight("island_like_while_playing", highlightSetting),
        )
    }

    if (pickingGesture) {
        GestureActionPickerSheet(
            viewModel = viewModel,
            currentAction = viewModel.islandLongPressAction.value,
            onActionSelected = viewModel::setIslandLongPressAction,
            onPickerClosed = { pickingGesture = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun IslandDismissSettings(
    viewModel: MainViewModel,
    highlightSetting: String?,
) {
    val view = LocalView.current
    val context = LocalContext.current
    val settings = remember { SettingsRepository.islandEditor(context) }
    var dismissDirection by remember { mutableStateOf(settings.getIslandDismissDirection()) }
    RoundedCardContainer {
        CopyLinkHost(modifier = Modifier.fillMaxWidth().highlight("island_dismiss_direction", highlightSetting, aliases = setOf("island_dismiss_direction_down_picker")).background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.extraSmall).padding(top = 12.dp)) {
            Column() {
                TranslatableText(
                    stringResId = R.string.island_dismiss_direction_title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                val horizontalLabel = stringResource(R.string.island_dismiss_direction_horizontal)
                val downLabel = stringResource(R.string.island_dismiss_direction_down)
                SegmentedPicker(
                    items = listOf(SettingsRepository.ISLAND_DISMISS_HORIZONTAL, SettingsRepository.ISLAND_DISMISS_DOWN),
                    selectedItem = dismissDirection,
                    onItemSelected = {
                        dismissDirection = it
                        settings.setIslandDismissDirection(it)
                    },
                    labelProvider = { if (it == SettingsRepository.ISLAND_DISMISS_DOWN) downLabel else horizontalLabel },
                    title = R.string.island_dismiss_direction_title,
                    modifier = Modifier.fillMaxWidth().linkKey("island_dismiss_direction_down_picker"),
                )
            }
        }

        IconToggleItem(
            iconRes = R.drawable.rounded_pinch_24,
            title = stringResource(R.string.island_dismissible_title),
            titleRes = R.string.island_dismissible_title,
            isChecked = viewModel.isIslandDismissible.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandDismissible(checked)
            },
            modifier = Modifier.highlight("island_dismissible", highlightSetting),
        )
        if (viewModel.isIslandSecondaryBubble.value || highlightSetting == "island_swipe_switch_bubbles") {
            IconToggleItem(
                iconRes = R.drawable.rounded_swipe_right_alt_24,
                title = stringResource(R.string.island_swipe_switch_bubbles_title),
                titleRes = R.string.island_swipe_switch_bubbles_title,
                isChecked = viewModel.isIslandSwipeSwitchBubbles.value,
                enabled = viewModel.isIslandSecondaryBubble.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandSwipeSwitchBubbles(checked)
                },
                modifier = Modifier.highlight("island_swipe_switch_bubbles", highlightSetting),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun IslandHorizontalSettings(
    viewModel: MainViewModel,
    highlightSetting: String?,
) {
    val view = LocalView.current
    val context = LocalContext.current
    var requestingPermissionsFor by remember { mutableStateOf<Pair<Int, List<String>>?>(null) }
    var showSlideModeSheet by remember { mutableStateOf(false) }
    val soundModeHandler = remember { SoundModeHandler(context) }
    val essentialsPrefs = remember { IslandPlayground.editor(context) }
    var soundModeUseShizuku by remember { mutableStateOf(essentialsPrefs.getBoolean("sound_mode_use_shizuku", true)) }
    val canInvertDirection = viewModel.isIslandSlideTrack.value || viewModel.islandSlideMode.value == "sound_mode"
    RoundedCardContainer {
        IconToggleItem(
            iconRes = R.drawable.rounded_compare_arrows_24,
            title = stringResource(R.string.duo_action_horizontal_slide_title),
            titleRes = R.string.duo_action_horizontal_slide_title,
            description = horizontalSlideDescription(viewModel.islandSlideMode.value, viewModel.isIslandSlideTrack.value),
            showToggle = false,
            onClick = {
                HapticUtil.performVirtualKeyHaptic(view)
                showSlideModeSheet = true
            },
            modifier = Modifier.highlight("island_slide_mode", highlightSetting),
        )

        IconToggleItem(
            iconRes = R.drawable.rounded_skip_next_24,
            title = stringResource(R.string.duo_action_horizontal_slide_track),
            titleRes = R.string.duo_action_horizontal_slide_track,
            description = stringResource(R.string.duo_action_horizontal_slide_track_desc),
            descriptionRes = R.string.duo_action_horizontal_slide_track_desc,
            isChecked = viewModel.isIslandSlideTrack.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandSlideTrackEnabled(checked)
            },
            modifier = Modifier.highlight("island_slide_track", highlightSetting),
        )

        AnimatedVisibility(
            visible = viewModel.islandSlideMode.value == "sound_mode" || highlightSetting == "island_slide_sound_mode_shizuku",
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_adb_24,
                title = stringResource(R.string.sound_mode_use_shizuku_title),
                titleRes = R.string.sound_mode_use_shizuku_title,
                isChecked = soundModeUseShizuku,
                enabled = viewModel.islandSlideMode.value == "sound_mode",
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    soundModeUseShizuku = checked
                    essentialsPrefs.edit().putBoolean("sound_mode_use_shizuku", checked).apply()
                    if (!IslandPlayground.active.value && (!soundModeHandler.canChangeMode() || (checked && !soundModeHandler.isShizukuReady()))) {
                        viewModel.check(context)
                        requestingPermissionsFor =
                            R.string.duo_action_horizontal_slide_sound_mode to
                            if (checked) listOf("SHIZUKU") else listOf("NOTIFICATION_POLICY")
                    }
                },
                modifier = Modifier.highlight("island_slide_sound_mode_shizuku", highlightSetting),
            )
        }

        AnimatedVisibility(
            visible = canInvertDirection || highlightSetting == "island_slide_invert_direction",
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            IconToggleItem(
                title = stringResource(R.string.duo_slide_mirror_direction_title),
                titleRes = R.string.duo_slide_mirror_direction_title,
                isChecked = viewModel.isIslandSlideInvertDirection.value,
                enabled = canInvertDirection,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandSlideInvertDirection(checked)
                },
                modifier = Modifier.highlight("island_slide_invert_direction", highlightSetting),
            )
        }
    }

    AnimatedVisibility(
        visible = !viewModel.isIslandShowTimeBattery.value,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        TranslatableText(
            stringResId = R.string.island_gesture_visuals_hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    if (showSlideModeSheet) {
        HorizontalSlideModeSheet(
            mode = viewModel.islandSlideMode.value,
            onModeSelected = { mode ->
                viewModel.setIslandSlideMode(mode)
                if (!IslandPlayground.active.value && mode == "sound_mode" && !soundModeHandler.canChangeMode()) {
                    viewModel.check(context)
                    requestingPermissionsFor = R.string.duo_action_horizontal_slide_sound_mode to listOf("SHIZUKU", "NOTIFICATION_POLICY")
                }
            },
            onDismissRequest = { showSlideModeSheet = false },
        )
    }

    requestingPermissionsFor?.let { (titleRes, permKeys) ->
        PermissionsBottomSheet(
            onDismissRequest = {
                requestingPermissionsFor = null
                viewModel.check(context)
            },
            featureTitle = stringResource(titleRes),
            permissions = PermissionUIHelper.getPermissionItems(permKeys, context, viewModel),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun IslandGestureAvailabilitySettings(
    viewModel: MainViewModel,
    highlightSetting: String?,
) {
    val view = LocalView.current

    RoundedCardContainer {
        IconToggleItem(
            iconRes = R.drawable.rounded_lightbulb_24,
            title = stringResource(R.string.island_gesture_hints_title),
            titleRes = R.string.island_gesture_hints_title,
            isChecked = viewModel.isIslandGestureHints.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandGestureHints(checked)
            },
            modifier = Modifier.highlight("island_gesture_hints", highlightSetting),
        )

        IconToggleItem(
            iconRes = R.drawable.rounded_do_not_touch_24,
            title = stringResource(R.string.disable_interactions_in_full_screen_title),
            titleRes = R.string.disable_interactions_in_full_screen_title,
            isChecked = viewModel.isIslandDisableInteractionsInFullscreen.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandDisableInteractionsInFullscreen(checked)
            },
            modifier = Modifier.highlight("island_disable_interactions_in_fullscreen", highlightSetting),
        )

        IconToggleItem(
            iconRes = R.drawable.rounded_touch_app_24,
            title = stringResource(R.string.island_always_gestures_title),
            titleRes = R.string.island_always_gestures_title,
            description = stringResource(R.string.island_always_gestures_desc),
            descriptionRes = R.string.island_always_gestures_desc,
            isChecked = viewModel.isIslandAlwaysGestures.value,
            onCheckedChange = { checked ->
                HapticUtil.performVirtualKeyHaptic(view)
                viewModel.setIslandAlwaysGestures(checked)
            },
            modifier = Modifier.highlight("island_always_gestures", highlightSetting),
        )
        AnimatedVisibility(
            visible = viewModel.isIslandAlwaysGestures.value || highlightSetting == "island_always_gestures_portrait_only",
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            IconToggleItem(
                iconRes = R.drawable.rounded_stay_primary_portrait_24,
                title = stringResource(R.string.island_always_gestures_portrait_only_title),
                titleRes = R.string.island_always_gestures_portrait_only_title,
                isChecked = viewModel.isIslandAlwaysGesturesPortraitOnly.value,
                enabled = viewModel.isIslandAlwaysGestures.value,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    viewModel.setIslandAlwaysGesturesPortraitOnly(checked)
                },
                modifier = Modifier.highlight("island_always_gestures_portrait_only", highlightSetting),
            )
        }
    }
}
