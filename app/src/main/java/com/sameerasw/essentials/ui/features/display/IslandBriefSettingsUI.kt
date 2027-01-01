/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Feature - Display
 * File: IslandBriefSettingsUI.kt
 * Description: Settings page for Island Brief.
 */

package com.sameerasw.essentials.ui.features.display

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import pl.nes0x.nesland.ui.design.NeslandDisclosure
import pl.nes0x.nesland.ui.design.NeslandDisclosureChevron
import pl.nes0x.nesland.ui.design.NeslandSettingsCategoryPanels
import pl.nes0x.nesland.ui.design.NeslandSettingsCategoryGate
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.islandSourceGroup
import com.sameerasw.essentials.island.model.IslandPriorityEntries
import com.sameerasw.essentials.island.plugins.brief.BriefSections
import com.sameerasw.essentials.island.plugins.brief.BriefContentVisibility
import com.sameerasw.essentials.island.plugins.brief.BriefPart
import com.sameerasw.essentials.island.remote.ProviderDiscovery
import com.sameerasw.essentials.island.remote.ProviderTrustStore
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.ui.components.sliders.ConfigSliderItem
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.cards.LocalIconToggleStatus
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.sheets.PermissionsBottomSheet
import com.sameerasw.essentials.ui.features.display.sheets.IslandModeDropdownItem
import com.sameerasw.essentials.ui.features.display.sheets.IslandPrefToggle
import com.sameerasw.essentials.ui.modifiers.LocalWhatsNewScope
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.ui.navigation.PredictiveBackAction
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.utils.PermissionUIHelper
import com.sameerasw.essentials.utils.PermissionUtils
import com.sameerasw.essentials.viewmodels.MainViewModel
import com.sameerasw.island.sdk.IslandCardShape
import sh.calvin.reorderable.ReorderableColumn
import kotlin.math.roundToInt

private const val HIDE_LINE = "hide_line"

@Composable
internal fun IslandBriefDefaults(viewModel: MainViewModel, highlightSetting: String?) {
    BriefSettingsSection(
        enabled = viewModel.isIslandBriefEnabled.value,
        onEnabledChange = { viewModel.setIslandBriefEnabled(it) },
        highlightSetting = highlightSetting,
    ) {
        CompositionLocalProvider(LocalWhatsNewScope provides ISLAND_BRIEF_FEATURE_ID) {
            IslandBriefSettingsUI(
                viewModel = viewModel,
                highlightSetting = highlightSetting,
                contentPadding = PaddingValues(0.dp),
            )
        }
    }
}

@Composable
internal fun BriefSettingsSection(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    highlightSetting: String?,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        NeslandSettingsCategoryGate(
            categories = IslandBriefCategory.entries,
            featureId = ISLAND_BRIEF_FEATURE_ID,
            highlightSetting = highlightSetting,
            canConfigure = enabled,
            master = {
                RoundedCardContainer {
                    IconToggleItem(
                        iconRes = R.drawable.rounded_calendar_today_24,
                        title = stringResource(R.string.island_brief_title),
                        titleRes = R.string.island_brief_title,
                        description = stringResource(R.string.island_brief_desc),
                        descriptionRes = R.string.island_brief_desc,
                        isChecked = enabled,
                        onCheckedChange = onEnabledChange,
                        modifier = Modifier.highlight("island_brief_enabled", highlightSetting),
                    )
                }
            },
            content = content,
        )
    }
}

@Composable
fun IslandBriefSettingsUI(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    highlightSetting: String? = null,
    contentPadding: PaddingValues = IslandSettingsPagePadding,
) {
    val view = LocalView.current
    val context = LocalContext.current
    val settings = remember { SettingsRepository.islandEditor(context) }
    var wifiName by remember { mutableStateOf(settings.getBoolean(SettingsRepository.KEY_ISLAND_BRIEF_WIFI_NAME, false)) }
    var carouselPrefers by remember { mutableStateOf(settings.getIslandBriefCarouselPrefers()) }
    var contentVisibility by remember(settings) { mutableStateOf(BriefContentVisibility(settings.getIslandBriefHiddenParts())) }
    var hiddenSections by remember(settings) { mutableStateOf(settings.getIslandBriefHiddenSections()) }
    val showAlarm = viewModel.isIslandBriefShowAlarm.value

    DisposableEffect(settings) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                SettingsRepository.KEY_ISLAND_BRIEF_HIDDEN_PARTS ->
                    contentVisibility = BriefContentVisibility(settings.getIslandBriefHiddenParts())
                SettingsRepository.KEY_ISLAND_BRIEF_HIDDEN_SECTIONS ->
                    hiddenSections = settings.getIslandBriefHiddenSections()
            }
        }
        settings.registerOnSharedPreferenceChangeListener(listener)
        onDispose { settings.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    fun setPart(part: BriefPart, shown: Boolean) {
        HapticUtil.performVirtualKeyHaptic(view)
        contentVisibility = contentVisibility.with(part, shown)
        settings.setIslandBriefHiddenParts(contentVisibility.hidden)
    }

    IslandSettingsPage(
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        NeslandSettingsCategoryPanels(
            categories = IslandBriefCategory.entries,
            featureId = ISLAND_BRIEF_FEATURE_ID,
            highlightSetting = highlightSetting,
        ) { category, highlightSetting ->
            when (category) {
                IslandBriefCategory.Header -> {
                    var requestingLocation by remember { mutableStateOf(false) }
                    RoundedCardContainer {
                        BriefPartToggle(BriefPart.CLOCK, R.string.island_brief_header_clock, R.drawable.rounded_schedule_24, contentVisibility, ::setPart)
                        if (contentVisibility.shows(BriefPart.CLOCK) || highlightSetting == "island_brief_show_seconds") {
                            IslandPrefToggle(
                                settingKey = SettingsRepository.KEY_ISLAND_BRIEF_SHOW_SECONDS,
                                iconRes = R.drawable.rounded_timer_24,
                                title = stringResource(R.string.island_time_show_seconds_title),
                                enabled = contentVisibility.shows(BriefPart.CLOCK),
                                modifier = Modifier.highlight("island_brief_show_seconds", highlightSetting),
                            )
                        }
                        BriefPartToggle(BriefPart.DATE, R.string.island_brief_header_date, R.drawable.rounded_calendar_today_24, contentVisibility, ::setPart)
                        BriefPartToggle(
                            BriefPart.HEADER_BATTERY, R.string.island_brief_header_battery, R.drawable.rounded_battery_android_frame_alert_24,
                            contentVisibility, ::setPart, description = R.string.island_brief_header_battery_help,
                        )
                        BriefPartToggle(BriefPart.SIGNAL, R.string.island_brief_header_signal, R.drawable.rounded_android_wifi_3_bar_24, contentVisibility, ::setPart)
                        if (contentVisibility.shows(BriefPart.SIGNAL) || highlightSetting == "island_brief_wifi_name") {
                            IconToggleItem(
                                iconRes = R.drawable.rounded_label_24,
                                title = stringResource(R.string.island_brief_wifi_name_title),
                                titleRes = R.string.island_brief_wifi_name_title,
                                isChecked = wifiName,
                                onCheckedChange = { checked ->
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    val granted = PermissionUtils.hasLocationPermission(context) && PermissionUtils.hasBackgroundLocationPermission(context)
                                    if (checked && !granted) requestingLocation = true
                                    else {
                                        wifiName = checked
                                        settings.putBoolean(SettingsRepository.KEY_ISLAND_BRIEF_WIFI_NAME, checked)
                                    }
                                },
                                modifier = Modifier.highlight("island_brief_wifi_name", highlightSetting),
                            )
                        }
                        BriefPartToggle(BriefPart.SOUND, R.string.island_brief_header_sound, R.drawable.rounded_volume_up_24, contentVisibility, ::setPart)
                        IconToggleItem(
                            iconRes = R.drawable.rounded_alarm_24,
                            title = stringResource(R.string.island_brief_show_alarm_title),
                            titleRes = R.string.island_brief_show_alarm_title,
                            description = stringResource(R.string.island_brief_alarm_help),
                            descriptionRes = R.string.island_brief_alarm_help,
                            isChecked = showAlarm,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandBriefShowAlarm(checked)
                            },
                            modifier = Modifier.highlight("island_brief_show_alarm", highlightSetting),
                        )
                    }
                    if (requestingLocation) {
                        PermissionsBottomSheet(
                            onDismissRequest = {
                                requestingLocation = false
                                viewModel.check(context)
                            },
                            featureTitle = stringResource(R.string.island_brief_title),
                            permissions = PermissionUIHelper.getPermissionItems(listOf("LOCATION", "BACKGROUND_LOCATION"), context, viewModel),
                        )
                    }
                }
                IslandBriefCategory.Sections -> {
                    com.sameerasw.essentials.ui.core.cards.SettingsSectionDescription(
                        description = stringResource(R.string.island_brief_sections_summary),
                        descriptionRes = R.string.island_brief_sections_summary,
                        details = stringResource(R.string.island_brief_sections_personalization_help),
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    val activeSources = rememberActiveIslandSources(settings)
                    val availableLiveParts = BriefPart.availableLiveParts(activeSources.mapTo(mutableSetOf(), ::islandSourceGroup))
                    val calendarSourceEnabled = "calendar" in activeSources
                    BriefSectionEditor(
                        hasLiveSources = availableLiveParts.isNotEmpty(),
                        calendarSourceEnabled = calendarSourceEnabled,
                        modifier = Modifier.whatsNewSetting("island_brief_section_order").highlight("island_brief_section_order", highlightSetting),
                    )

                    val phoneOption = BriefSections.BATTERY !in hiddenSections
                    val liveSearch = highlightSetting == "island_brief_live_sources" || highlightSetting?.startsWith("island_brief_part_live_") == true
                    val liveOption = availableLiveParts.isNotEmpty() && (BriefSections.LIVE !in hiddenSections || liveSearch)
                    var liveOptionsExpanded by rememberSaveable(highlightSetting) { mutableStateOf(liveSearch) }
                    val calendarOption = calendarSourceEnabled &&
                        (BriefSections.CALENDAR !in hiddenSections || highlightSetting in setOf("island_brief_event_count_title", "island_brief_event_count"))
                    val phoneSearch = highlightSetting == "island_brief_phone_battery"
                    if (phoneOption || phoneSearch || calendarOption || liveOption) {
                        IslandSettingsSection(R.string.island_brief_section_options_title) {
                            if (phoneOption || phoneSearch) IslandPrefToggle(
                                settingKey = SettingsRepository.KEY_ISLAND_BRIEF_PHONE_BATTERY,
                                iconRes = R.drawable.rounded_mobile_24,
                                title = stringResource(R.string.island_brief_phone_battery_title),
                                enabled = phoneOption,
                                modifier = Modifier.highlight("island_brief_phone_battery", highlightSetting),
                            )
                            if (calendarOption) ConfigSliderItem(
                                modifier = Modifier.whatsNewSetting("island_brief_event_count").highlight("island_brief_event_count_title", highlightSetting, aliases = setOf("island_brief_event_count")),
                                titleRes = R.string.island_brief_event_count_title,
                                value = viewModel.islandBriefEventCount.intValue.toFloat(),
                                onValueChange = {
                                    val count = it.roundToInt()
                                    if (count != viewModel.islandBriefEventCount.intValue) {
                                        HapticUtil.performUIHaptic(view)
                                        viewModel.setIslandBriefEventCount(count)
                                    }
                                },
                                valueRange = 1f..5f, steps = 3, increment = 1f,
                                iconRes = R.drawable.rounded_calendar_today_24,
                            )
                            if (liveOption) {
                                Column {
                                    IconToggleItem(
                                        iconRes = R.drawable.rounded_timer_24,
                                        title = stringResource(R.string.island_brief_live_sources_title),
                                        titleRes = R.string.island_brief_live_sources_title,
                                        description = stringResource(R.string.island_brief_live_sources_help),
                                        descriptionRes = R.string.island_brief_live_sources_help,
                                        showToggle = false,
                                        modifier = Modifier.highlight("island_brief_live_sources", highlightSetting),
                                        onClick = {
                                            HapticUtil.performVirtualKeyHaptic(view)
                                            liveOptionsExpanded = !liveOptionsExpanded
                                        },
                                        trailingContent = {
                                            NeslandDisclosureChevron(expanded = liveOptionsExpanded)
                                        },
                                    )
                                    NeslandDisclosure(expanded = liveOptionsExpanded, topGap = 2.dp) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            BriefLiveSourceOptions(availableLiveParts, contentVisibility, ::setPart)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                IslandBriefCategory.Lists -> {
                    RoundedCardContainer {
                        BriefPartToggle(BriefPart.NOTIFICATIONS, R.string.island_section_notifications, R.drawable.rounded_notifications_unread_24, contentVisibility, ::setPart)
                        BriefPartToggle(BriefPart.HIDDEN_ITEMS, R.string.island_brief_show_below_hidden, R.drawable.rounded_visibility_off_24, contentVisibility, ::setPart)
                        if (contentVisibility.bothListsEnabled() || highlightSetting == "island_brief_carousel_prefers") {
                            IslandModeDropdownItem(
                                iconRes = R.drawable.rounded_view_headline_24,
                                titleRes = R.string.island_brief_show_below_title,
                                descriptionRes = R.string.island_brief_carousel_prefers_help,
                                selected = carouselPrefers,
                                options = listOf(
                                    SettingsRepository.ISLAND_BRIEF_CAROUSEL_LAST to R.string.island_brief_show_below_last,
                                    SettingsRepository.ISLAND_BRIEF_CAROUSEL_NOTIFICATIONS to R.string.island_section_notifications,
                                    SettingsRepository.ISLAND_BRIEF_CAROUSEL_HIDDEN to R.string.island_brief_show_below_hidden,
                                ),
                                onSelected = {
                                    carouselPrefers = it
                                    settings.setIslandBriefCarouselPrefers(it)
                                },
                                modifier = Modifier.highlight("island_brief_carousel_prefers", highlightSetting),
                            )
                        }
                    }
                }
                IslandBriefCategory.Visuals -> {
                    RoundedCardContainer {
                        IslandPrefToggle(
                            settingKey = SettingsRepository.KEY_ISLAND_BRIEF_TRANSLUCENT_CARDS,
                            iconRes = R.drawable.rounded_palette_24,
                            title = stringResource(R.string.island_brief_translucent_cards_title),
                            modifier = Modifier.highlight("island_brief_translucent_cards", highlightSetting),
                        )
                        if ((contentVisibility.shows(BriefPart.CLOCK) && contentVisibility.shows(BriefPart.DATE)) ||
                            highlightSetting == "island_brief_two_line_header"
                        ) IslandPrefToggle(
                            settingKey = SettingsRepository.KEY_ISLAND_BRIEF_TWO_LINE_HEADER,
                            iconRes = R.drawable.rounded_calendar_today_24,
                            title = stringResource(R.string.island_brief_two_line_header_title),
                            modifier = Modifier.highlight("island_brief_two_line_header", highlightSetting),
                        )
                        if (contentVisibility.shows(BriefPart.CLOCK) || highlightSetting == "island_brief_wide_font") IslandPrefToggle(
                            settingKey = SettingsRepository.KEY_ISLAND_BRIEF_WIDE_FONT,
                            iconRes = R.drawable.rounded_format_size_24,
                            title = stringResource(R.string.island_brief_wide_font_title),
                            modifier = Modifier.highlight("island_brief_wide_font", highlightSetting),
                        )
                    }
                }
                IslandBriefCategory.Behavior -> {
                    RoundedCardContainer {
                        IslandPrefToggle(
                            settingKey = SettingsRepository.KEY_ISLAND_BRIEF_KEEP_EXPANDED,
                            iconRes = R.drawable.rounded_timer_24,
                            title = stringResource(R.string.island_media_keep_expanded_title),
                            description = stringResource(R.string.island_brief_keep_expanded_help),
                            modifier = Modifier.highlight("island_brief_keep_expanded", highlightSetting),
                        )
                        IconToggleItem(
                            iconRes = R.drawable.rounded_search_24,
                            title = stringResource(R.string.island_brief_app_search_title),
                            titleRes = R.string.island_brief_app_search_title,
                            description = stringResource(R.string.island_brief_app_search_help),
                            descriptionRes = R.string.island_brief_app_search_help,
                            isChecked = viewModel.isIslandBriefAppSearch.value,
                            onCheckedChange = { checked ->
                                HapticUtil.performVirtualKeyHaptic(view)
                                viewModel.setIslandBriefAppSearch(checked)
                            },
                            modifier = Modifier.highlight("island_brief_app_search", highlightSetting),
                        )
                        if (viewModel.isIslandBriefAppSearch.value || highlightSetting == "island_brief_app_search_bubbles") IslandPrefToggle(
                            settingKey = SettingsRepository.KEY_ISLAND_BRIEF_APP_SEARCH_BUBBLES,
                            iconRes = R.drawable.rounded_bubble_24,
                            title = stringResource(R.string.island_brief_app_search_bubbles_title),
                            enabled = viewModel.isIslandBriefAppSearch.value,
                            modifier = Modifier.highlight("island_brief_app_search_bubbles", highlightSetting),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BriefPartToggle(
    part: BriefPart,
    title: Int,
    icon: Int,
    visibility: BriefContentVisibility,
    onChange: (BriefPart, Boolean) -> Unit,
    description: Int? = null,
) {
    IconToggleItem(
        title = stringResource(title),
        iconRes = icon,
        description = description?.let { stringResource(it) },
        isChecked = visibility.shows(part),
        onCheckedChange = { onChange(part, it) },
        modifier = Modifier.whatsNewSetting("island_brief_part_${part.id}", ISLAND_BRIEF_FEATURE_ID)
            .highlight("island_brief_part_${part.id}"),
    )
}

@Composable
private fun BriefLiveSourceOptions(available: Set<BriefPart>, visibility: BriefContentVisibility, onChange: (BriefPart, Boolean) -> Unit) {
    val items = listOf(
        Triple(BriefPart.LIVE_TIMER, R.string.island_show_timers_title, R.drawable.rounded_timer_24),
        Triple(BriefPart.LIVE_PROGRESS, R.string.island_progress_notifications_title, R.drawable.rounded_download_24),
        Triple(BriefPart.LIVE_NAVIGATION, R.string.island_show_navigation_title, R.drawable.rounded_navigation_24),
        Triple(BriefPart.LIVE_TRAVEL, R.string.feat_location_reached_title, R.drawable.rounded_travel_explore_24),
        Triple(BriefPart.LIVE_CALL, R.string.island_show_calls_title, R.drawable.rounded_call_24),
        Triple(BriefPart.LIVE_CAFFEINATE, R.string.feat_caffeinate_title, R.drawable.rounded_coffee_24),
        Triple(BriefPart.LIVE_FLASHLIGHT, R.string.feat_flashlight_title, R.drawable.rounded_flashlight_on_24),
        Triple(BriefPart.LIVE_HOTSPOT, R.string.island_show_hotspot_title, R.drawable.rounded_wifi_tethering_24),
    )
    items.filter { it.first in available }.forEach { (part, title, icon) -> BriefPartToggle(part, title, icon, visibility, onChange) }
}

@Composable
private fun BriefSectionEditor(hasLiveSources: Boolean, calendarSourceEnabled: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { SettingsRepository.islandEditor(context) }
    val providers = remember {
        val trust = ProviderTrustStore(settings)
        ProviderDiscovery.query(context)
            .filter { trust.isEnabled(it.packageName) && settings.getIslandProviderCardShapes(it.packageName).isNotEmpty() }
            .sortedBy { it.packageName }
            .associateBy { IslandPriorityEntries.providerId(it.packageName) }
    }
    val packages = remember { providers.values.map { it.packageName } }
    val unavailable = buildSet {
        if (!hasLiveSources) add(BriefSections.LIVE)
        if (!calendarSourceEnabled) add(BriefSections.CALENDAR)
    }
    var saved by remember(settings, packages, unavailable) {
        mutableStateOf(BriefSections.ordered(settings.getIslandBriefSectionOrder(), packages).filterNot { it in unavailable })
    }
    var hidden by remember(settings, packages, unavailable) {
        mutableStateOf(BriefSections.hidden(settings.getIslandBriefHiddenSections(), packages))
    }
    var shapes by remember { mutableStateOf(settings.getIslandBriefCardShapes()) }
    var editing by remember(unavailable) { mutableStateOf(false) }
    var working by remember(unavailable) { mutableStateOf(saved) }
    PredictiveBackAction(enabled = editing) { editing = false }

    fun squaresFor(picked: Map<String, String>): Set<String> = providers.filterValues { provider ->
        val shape = picked[provider.packageName]
        if (shape != null) {
            shape == IslandCardShape.SQUARE
        } else {
            settings.getIslandProviderCardShapes(provider.packageName) == setOf(IslandCardShape.SQUARE)
        }
    }.keys + setOfNotNull(BriefSections.LIVE.takeIf { (picked[BriefSections.LIVE] ?: IslandCardShape.SQUARE) == IslandCardShape.SQUARE })
    val squares = squaresFor(shapes)

    val commit = {
        saved = working - HIDE_LINE
        hidden = BriefSections.committedHidden(hidden, working, HIDE_LINE)
        settings.setIslandBriefSectionOrder(BriefSections.preserveUnavailableOrder(settings.getIslandBriefSectionOrder(), saved))
        settings.setIslandBriefHiddenSections(hidden)
        editing = false
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AnimatedVisibility(
            visible = editing,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            TranslatableText(stringResId = R.string.island_brief_square_hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
            ReorderableColumn(
                list = if (editing) working else BriefSections.grouped(saved, squares - hidden),
                onSettle = { from, to ->
                    val moved = working[from]
                    val wasShown = from < working.indexOf(HIDE_LINE)
                    val next = working.toMutableList().apply { add(to, removeAt(from)) }
                    val others = next.takeWhile { it != HIDE_LINE }.filter { it in squares && it != moved }
                    // A square drags its group along, anything else steps over the whole group
                    val anchor = if (moved in squares) {
                        if (wasShown) moved else others.firstOrNull()
                    } else {
                        if (from > to) others.lastOrNull() else others.firstOrNull()
                    }
                    working = BriefSections.grouped(next, squares, HIDE_LINE, anchor)
                },
                verticalArrangement = Arrangement.spacedBy(2.dp),
                onMove = { HapticUtil.performVirtualKeyHaptic(view) },
            ) { index, id, _ ->
                key(id) {
                    ReorderableItem {
                        if (id == HIDE_LINE) {
                            HideLine()
                            return@ReorderableItem
                        }
                        val provider = providers[id]
                        val below = editing && index > working.indexOf(HIDE_LINE)
                        val live = id == BriefSections.LIVE
                        val pickShape = { key: String, shape: String ->
                            settings.setIslandBriefCardShape(key, shape)
                            shapes = settings.getIslandBriefCardShapes()
                            val updated = squaresFor(shapes)
                            val anchor = working.takeWhile { entry -> entry != HIDE_LINE }.firstOrNull { entry -> entry in updated && entry != id }
                            working = BriefSections.grouped(working, updated, HIDE_LINE, anchor)
                        }
                        val handle: @Composable () -> Unit = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (live) {
                                    CardShapePicker(
                                        selected = shapes[BriefSections.LIVE] ?: IslandCardShape.SQUARE,
                                        onSelected = { pickShape(BriefSections.LIVE, it) },
                                    )
                                }
                                if (provider != null) {
                                    val declared = remember { settings.getIslandProviderCardShapes(provider.packageName) }
                                    CardShapePicker(
                                        selected = shapes[provider.packageName]
                                            ?: if (declared == setOf(IslandCardShape.SQUARE)) IslandCardShape.SQUARE else IslandCardShape.WIDE,
                                        onSelected = { pickShape(provider.packageName, it) },
                                    )
                                }
                                IconButton(modifier = Modifier.draggableHandle(), onClick = {}) {
                                    Icon(
                                        painter = painterResource(R.drawable.rounded_drag_handle_24),
                                        contentDescription = stringResource(R.string.content_desc_drag_reorder),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                        val onChecked = { checked: Boolean ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            if (editing) {
                                working = BriefSections.withDraftVisibility(working, id, checked, HIDE_LINE, squares)
                            } else {
                                hidden = if (checked) hidden - id else hidden + id
                                settings.setIslandBriefHiddenSections(hidden)
                            }
                        }
                        Box(Modifier.alpha(if (below) 0.45f else 1f)) {
                            if (provider != null) {
                                val shapeIcon = if (id in squares) R.drawable.rounded_check_box_outline_blank_24 else R.drawable.rounded_crop_16_9_24
                                val status: (@Composable () -> Unit)? = if (editing) {
                                    null
                                } else {
                                    {
                                        Icon(
                                            painter = painterResource(shapeIcon),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                CompositionLocalProvider(LocalIconToggleStatus provides status) {
                                    IconToggleItem(
                                        leadingIcon = ProviderAppIcon(provider.packageName),
                                        title = provider.label,
                                        description = stringResource(R.string.island_brief_section_provider_help),
                                        descriptionRes = R.string.island_brief_section_provider_help,
                                        isChecked = if (editing) !below else id !in hidden,
                                        onCheckedChange = onChecked,
                                        dragHandle = handle.takeIf { editing },
                                    )
                                }
                            } else if (live) {
                                val shapeIcon = if (id in squares) R.drawable.rounded_check_box_outline_blank_24 else R.drawable.rounded_crop_16_9_24
                                val status: (@Composable () -> Unit)? = if (editing) {
                                    null
                                } else {
                                    {
                                        Icon(
                                            painter = painterResource(shapeIcon),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                CompositionLocalProvider(LocalIconToggleStatus provides status) {
                                    IconToggleItem(
                                        iconRes = R.drawable.rounded_timer_24,
                                        title = stringResource(R.string.island_brief_live_activities_title),
                                        titleRes = R.string.island_brief_live_activities_title,
                                        description = stringResource(R.string.island_brief_section_live_help),
                                        descriptionRes = R.string.island_brief_section_live_help,
                                        isChecked = if (editing) !below else id !in hidden,
                                        onCheckedChange = onChecked,
                                        dragHandle = handle.takeIf { editing },
                                    )
                                }
                            } else {
                                val meta = when (id) {
                                    BriefSections.BATTERY -> Triple(R.drawable.rounded_battery_android_frame_alert_24, R.string.island_brief_devices_section_title, R.string.island_brief_section_devices_help)
                                    BriefSections.MEDIA -> Triple(R.drawable.rounded_music_note_24, R.string.island_brief_section_media_title, R.string.island_brief_section_media_help)
                                    else -> Triple(R.drawable.rounded_calendar_today_24, R.string.diy_category_calendar, R.string.island_brief_section_calendar_help)
                                }
                                IconToggleItem(
                                    iconRes = meta.first,
                                    title = stringResource(meta.second),
                                    description = stringResource(meta.third),
                                    isChecked = if (editing) !below else id !in hidden,
                                    onCheckedChange = onChecked,
                                    dragHandle = handle.takeIf { editing },
                                )
                            }
                        }
                    }
                }
            }
        }
        IslandPriorityActions(
            editing = editing,
            onStart = {
                val shown = BriefSections.grouped(saved.filterNot { it in hidden }, squares)
                working = shown + HIDE_LINE + saved.filter { it in hidden }
                editing = true
            },
            onSave = { commit() },
            onReset = { working = BriefSections.grouped(BriefSections.ordered(emptyList(), packages).filterNot { it in unavailable }, squares) + HIDE_LINE },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CardShapePicker(selected: String, onSelected: (String) -> Unit) {
    val view = LocalView.current
    val options = listOf(
        IslandCardShape.WIDE to R.drawable.rounded_crop_16_9_24,
        IslandCardShape.SQUARE to R.drawable.rounded_check_box_outline_blank_24,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        options.forEachIndexed { index, (shape, iconRes) ->
            ToggleButton(
                checked = shape == selected,
                onCheckedChange = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    onSelected(shape)
                },
                shapes = if (index == 0) ButtonGroupDefaults.connectedLeadingButtonShapes() else ButtonGroupDefaults.connectedTrailingButtonShapes(),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.height(36.dp),
            ) {
                Icon(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun HideLine() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        TranslatableText(stringResId = R.string.island_reorder_hide_line,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}
