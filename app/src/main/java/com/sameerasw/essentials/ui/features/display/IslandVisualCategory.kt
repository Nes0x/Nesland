package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.domain.model.SearchSetting
import pl.nes0x.nesland.R

/** Single registry for the visual index, search routes and inherited novelty marks. */
internal enum class IslandVisualCategory(
    val key: String,
    val titleRes: Int,
    val descriptionRes: Int,
    val iconRes: Int,
    val settings: List<SearchSetting>,
    private val legacyPrefixes: List<String> = emptyList(),
) {
    Layout(
        "island_visual_category_layout", R.string.island_visual_layout_title,
        R.string.island_visual_layout_desc, R.drawable.rounded_format_align_center_24,
        listOf(
            SearchSetting(R.string.island_chips_title, R.string.island_visual_layout_desc, "island_chips"),
            SearchSetting(R.string.island_balance_compact_title, R.string.island_section_visuals, "island_balance_compact"),
            SearchSetting(R.string.island_persistent_order_title, R.string.island_section_visuals, "island_persistent_order"),
            SearchSetting(R.string.island_font_scale_title, R.string.island_visual_layout_desc, "island_font_scale"),
        ),
    ),
    Colors(
        "island_visual_category_colors", R.string.island_visual_colors_title,
        R.string.island_visual_colors_desc, R.drawable.rounded_palette_24,
        listOf(
            SearchSetting(R.string.island_section_icon_color, R.string.island_icon_colors_from_wallpaper_desc, "island_icon_color_mode"),
            SearchSetting(R.string.island_icon_colors_wallpaper_fallback, R.string.island_visual_colors_desc, "island_icon_material_you_title"),
            SearchSetting(R.string.island_wallpaper_tone_title, R.string.island_wallpaper_tone_desc, "island_wallpaper_tone"),
            SearchSetting(R.string.island_themed_text_title, R.string.island_visual_colors_desc, "island_themed_text_title"),
            SearchSetting(R.string.island_themed_app_icons_title, R.string.island_icon_colors_themed_apps_desc, "island_themed_app_icons_title"),
        ),
    ),
    Background(
        "island_visual_category_background", R.string.island_visual_background_title,
        R.string.island_visual_background_desc, R.drawable.rounded_opacity_24,
        listOf(
            SearchSetting(R.string.island_transparency_title, R.string.island_visual_background_desc, "island_transparency"),
            SearchSetting(R.string.island_transparency_intensity_title, R.string.island_visual_background_desc, "island_transparency_intensity"),
            SearchSetting(R.string.island_backdrop_blur_title, R.string.island_visual_background_desc, "island_backdrop_blur"),
            SearchSetting(R.string.island_backdrop_blur_radius_title, R.string.island_backdrop_blur_title, "island_backdrop_blur_radius"),
            SearchSetting(R.string.island_progressive_blur_title, R.string.island_progressive_blur_light_desc, "island_progressive_blur"),
            SearchSetting(R.string.island_progressive_blur_exact_title, R.string.island_progressive_blur_exact_desc, "island_progressive_blur_exact"),
            SearchSetting(R.string.island_progressive_blur_strength_title, R.string.island_progressive_blur_light_desc, "island_progressive_blur_strength"),
            SearchSetting(R.string.island_progressive_blur_reach_title, R.string.island_progressive_blur_light_desc, "island_progressive_blur_reach"),
            SearchSetting(R.string.island_neural_expressive_title, R.string.island_visual_background_desc, "island_neural_expressive"),
            SearchSetting(R.string.island_neural_expressive_always_title, R.string.island_neural_expressive_title, "island_neural_expressive_always"),
        ),
    ),
    Effects(
        "island_visual_category_effects", R.string.island_visual_effects_title,
        R.string.island_visual_effects_desc, R.drawable.rounded_square_24,
        listOf(
            SearchSetting(R.string.island_border_outline_title, R.string.island_visual_effects_desc, "island_border_outline_enabled"),
            SearchSetting(R.string.island_show_glow_title, R.string.island_visual_effects_desc, "island_show_glow"),
            SearchSetting(R.string.island_shadow_title, R.string.island_visual_effects_desc, "island_shadow"),
            SearchSetting(R.string.island_other_pulse_title, R.string.island_other_pulse_description, "island_pulse_shadow_on_notification"),
        ),
        legacyPrefixes = listOf("island_border_outline_options_", "island_glow_options_", "island_shadow_options_", "island_pulse_shadow_options_"),
    ),
    Motion(
        "island_visual_category_motion", R.string.settings_section_animations,
        R.string.island_visual_motion_desc, R.drawable.rounded_motion_play_24,
        listOf(
            SearchSetting(R.string.island_animation_styles_title, R.string.island_animation_style_help, "island_animation_styles"),
            SearchSetting(R.string.island_animation_default_title, R.string.island_animation_style_help, "island_animation_style"),
            SearchSetting(R.string.island_animation_variant_title, R.string.island_animation_variant_help, "island_animation_smooth_variant"),
            SearchSetting(R.string.island_animation_expand_title, R.string.island_animation_phase_help, "island_animation_expand"),
            SearchSetting(R.string.island_animation_collapse_title, R.string.island_animation_phase_help, "island_animation_collapse"),
            SearchSetting(R.string.island_animation_appear_title, R.string.island_animation_phase_help, "island_animation_appear"),
            SearchSetting(R.string.island_animation_disappear_title, R.string.island_animation_phase_help, "island_animation_disappear"),
            SearchSetting(R.string.island_animation_speed_title, R.string.island_visual_motion_desc, "island_animation_speed"),
            SearchSetting(R.string.island_prefer_still_title, R.string.island_prefer_still_summary, "island_prefer_still"),
            SearchSetting(R.string.island_still_hide_media_icon_title, R.string.island_prefer_still_title, "island_still_hide_media_icon_title"),
        ),
    );

    private fun matches(setting: String): Boolean =
        setting == key || settings.any { it.targetSettingHighlightKey == setting } ||
            legacyPrefixes.any { setting.startsWith(it) }

    companion object {
        fun forSetting(setting: String?): IslandVisualCategory? =
            setting?.let { key -> entries.firstOrNull { it.matches(key) } }

        val searchableSettings: List<SearchSetting>
            get() = entries.flatMap { category ->
                listOf(SearchSetting(category.titleRes, category.descriptionRes, category.key)) + category.settings
            }
    }
}
