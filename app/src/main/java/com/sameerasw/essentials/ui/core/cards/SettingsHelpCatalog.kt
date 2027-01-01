package com.sameerasw.essentials.ui.core.cards

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import pl.nes0x.nesland.R

/** Authored, setting-specific explanations. Category/search summaries are deliberately excluded. */
internal object SettingsHelpCatalog {
    private val summaries = mapOf(
        R.string.island_chips_title to R.string.settings_help_chips,
        R.string.island_balance_compact_title to R.string.settings_help_balance,
        R.string.island_persistent_order_title to R.string.island_persistent_order_info,
        R.string.island_bond_edge_title to R.string.settings_help_bond,
        R.string.island_always_bond_title to R.string.settings_help_always_bond,
        R.string.island_bond_keep_gap_title to R.string.settings_help_bond_gap,
        R.string.island_tap_to_open_expanded_title to R.string.settings_help_expanded_tap,
        R.string.island_dismiss_on_outside_title to R.string.settings_help_dismiss_outside,
        R.string.island_gesture_hints_title to R.string.settings_help_gesture_hints,
        R.string.island_dismissible_title to R.string.settings_help_dismissible,
        R.string.island_swipe_switch_bubbles_title to R.string.settings_help_switch_bubbles,
        R.string.island_always_gestures_title to R.string.island_always_gestures_desc,
        R.string.island_always_gestures_portrait_only_title to R.string.settings_help_portrait_gestures,
        R.string.island_inline_peek_title to R.string.island_inline_peek_info,
        R.string.island_expanded_scale_title to R.string.island_expanded_scale_desc,
        R.string.island_carousel_scale_title to R.string.island_carousel_scale_desc,
        R.string.island_line_peek_title to R.string.island_line_peek_desc,
        R.string.island_hide_on_shade_title to R.string.settings_help_hide_shade,
    )

    private val details = mapOf(
        R.string.island_balance_compact_title to R.string.settings_help_balance_detail,
        R.string.island_tap_to_open_expanded_title to R.string.settings_help_expanded_tap_detail,
        R.string.island_dismiss_on_outside_title to R.string.settings_help_dismiss_outside_detail,
        R.string.island_bond_edge_title to R.string.settings_help_bond_detail,
        R.string.island_always_bond_title to R.string.settings_help_bond_detail,
    )

    @StringRes
    fun detailsFor(@StringRes title: Int?): Int? = title?.let(details::get)

    @StringRes
    fun summaryFor(@StringRes title: Int?): Int? = title?.let(summaries::get)
}

@Composable
internal fun settingSummary(text: String?, @StringRes resource: Int?, @StringRes title: Int?): MessageParagraph? {
    if (!text.isNullOrBlank()) return MessageParagraph(text, resource)
    val id = resource ?: SettingsHelpCatalog.summaryFor(title) ?: return null
    return MessageParagraph(stringResource(id), id)
}

@Composable
internal fun settingDetails(
    text: String?,
    @StringRes resource: Int?,
    @StringRes title: Int? = null,
): MessageParagraph? {
    if (!text.isNullOrBlank()) return MessageParagraph(text, resource)
    val id = resource ?: SettingsHelpCatalog.detailsFor(title) ?: return null
    return MessageParagraph(stringResource(id), id)
}
