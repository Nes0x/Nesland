package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.domain.model.SearchSetting
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandSettingsCategory
import pl.nes0x.nesland.ui.design.categoryForSetting
import pl.nes0x.nesland.ui.design.categorySearchSettings

internal enum class IslandPlacementCategory(
    override val key: String,
    override val titleRes: Int,
    override val descriptionRes: Int,
    override val iconRes: Int,
    override val settings: List<SearchSetting>,
    override val legacyKeys: Set<String> = emptySet(),
) : NeslandSettingsCategory {
    Position(
        "island_placement_category_position", R.string.island_placement_position_title,
        R.string.island_placement_position_desc, R.drawable.rounded_center_focus_strong_24,
        listOf(
            SearchSetting(R.string.island_camera_position_title, R.string.island_camera_position_center, "island_camera_position"),
            SearchSetting(R.string.island_auto_align_camera, R.string.island_placement_position_desc, "island_use_auto_detect"),
            SearchSetting(R.string.island_camera_offset_x_title, R.string.island_placement_position_desc, "island_camera_offset_x_title"),
            SearchSetting(R.string.island_camera_offset_y_title, R.string.island_placement_position_desc, "island_camera_offset_y_title"),
        ),
        legacyKeys = setOf("island_camera_position_right_picker", "foldable_orientation_profiles_title_2"),
    ),
    Size(
        "island_placement_category_size", R.string.island_placement_size_title,
        R.string.island_placement_size_desc, R.drawable.rounded_arrows_outward_24,
        listOf(
            SearchSetting(R.string.island_max_width_title, R.string.island_max_width_desc, "island_max_width"),
            SearchSetting(R.string.island_peek_width_title, R.string.island_section_placement, "island_peek_width"),
            SearchSetting(R.string.island_camera_size_title, R.string.island_placement_size_desc, "island_camera_size"),
            SearchSetting(R.string.island_camera_gap_toggle_title, R.string.island_placement_size_desc, "island_camera_gap_enabled"),
            SearchSetting(R.string.island_cutout_gap_title, R.string.island_placement_size_desc, "island_cutout_gap"),
            SearchSetting(R.string.island_padding_around_title, R.string.island_placement_size_desc, "island_padding_around"),
        ),
    ),
    Expanded(
        "island_placement_category_expanded", R.string.island_section_expanded,
        R.string.island_placement_expanded_desc, R.drawable.rounded_magnify_fullscreen_24,
        listOf(
            SearchSetting(R.string.island_expanded_scale_title, R.string.island_expanded_scale_desc, "island_expanded_scale"),
            SearchSetting(R.string.island_carousel_scale_title, R.string.island_carousel_scale_title, "island_carousel_scale"),
            SearchSetting(R.string.island_expanded_width_title, R.string.island_placement_expanded_desc, "island_expanded_width"),
            SearchSetting(R.string.island_expanded_offset_y_title, R.string.island_placement_expanded_desc, "island_expanded_offset_y"),
        ),
    ),
    Shape(
        "island_placement_category_shape", R.string.island_expanded_shape,
        R.string.island_placement_shape_desc, R.drawable.rounded_rounded_corner_24,
        listOf(
            SearchSetting(R.string.island_expanded_roundness_title, R.string.island_expanded_shape, "island_expanded_roundness"),
            SearchSetting(R.string.island_expanded_padding_title, R.string.island_expanded_shape, "island_expanded_padding"),
            SearchSetting(R.string.island_expanded_top_padding_title, R.string.island_expanded_shape, "island_expanded_top_padding"),
            SearchSetting(R.string.island_expanded_bottom_padding_title, R.string.island_expanded_shape, "island_expanded_bottom_padding"),
        ),
    ),
    Edges(
        "island_placement_category_edges", R.string.island_placement_edges_title,
        R.string.island_placement_edges_desc, R.drawable.rounded_vertical_align_top_24,
        listOf(
            SearchSetting(R.string.island_landscape_top_spacing_title, R.string.island_placement_edges_desc, "island_landscape_top_spacing"),
            SearchSetting(R.string.island_bond_edge_title, R.string.island_placement_edges_desc, "island_bond_edge"),
            SearchSetting(R.string.island_always_bond_title, R.string.island_placement_edges_desc, "island_always_bond"),
            SearchSetting(R.string.island_bond_scale_title, R.string.island_placement_edges_desc, "island_bond_scale"),
            SearchSetting(R.string.island_bond_keep_gap_title, R.string.island_placement_edges_desc, "island_bond_keep_gap"),
        ),
    );

    companion object {
        fun forSetting(setting: String?): IslandPlacementCategory? = entries.categoryForSetting(setting)

        val searchableSettings: List<SearchSetting> get() = entries.categorySearchSettings()
    }
}
