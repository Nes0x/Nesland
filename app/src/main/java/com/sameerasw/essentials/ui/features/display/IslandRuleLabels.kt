package com.sameerasw.essentials.ui.features.display

import android.content.res.Resources
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import pl.nes0x.nesland.R
import com.sameerasw.essentials.island.model.*

internal class IslandRuleLabels(private val resources: Resources) {
    val groups = mapOf(
        "" to resources.getString(R.string.island_rule_whole),
        PROVIDER_RULE_GROUP to resources.getString(R.string.island_rule_remote),
    ) + islandSourceLabels.mapValues { resources.getString(it.value.title) }
    val providerSurfaces = mapOf(
        ProviderSurface.PILL to resources.getString(R.string.island_rule_provider_pill),
        ProviderSurface.LINE to resources.getString(R.string.island_rule_line),
        ProviderSurface.EXPANDED to resources.getString(R.string.island_rule_provider_expanded),
        ProviderSurface.BRIEF to resources.getString(R.string.island_brief_title),
    )
    val modes = mapOf(
        ScreenMode.ALWAYS to resources.getString(R.string.island_rule_always),
        ScreenMode.PORTRAIT to resources.getString(R.string.island_rule_portrait),
        ScreenMode.LANDSCAPE to resources.getString(R.string.island_rule_landscape),
        ScreenMode.WINDOWED to resources.getString(R.string.island_rule_windowed),
        ScreenMode.FULLSCREEN to resources.getString(R.string.island_rule_fullscreen),
        ScreenMode.FULL_PORTRAIT to resources.getString(R.string.island_rule_full_portrait),
        ScreenMode.BOTH to resources.getString(R.string.island_rule_both),
        ScreenMode.WINDOWED_PORTRAIT to resources.getString(R.string.island_rule_windowed_portrait),
        ScreenMode.WINDOWED_LANDSCAPE to resources.getString(R.string.island_rule_windowed_landscape),
    )
    val styles = mapOf(
        Presentation.NORMAL to resources.getString(R.string.island_rule_normal),
        Presentation.EXPANDED to resources.getString(R.string.island_rule_expanded),
        Presentation.LINE to resources.getString(R.string.island_rule_line),
        Presentation.COMPACT to resources.getString(R.string.island_rule_compact),
        Presentation.HIDDEN to resources.getString(R.string.island_rule_hidden),
    )
    val locations = mapOf(
        Presentation.COMPACT to resources.getString(R.string.island_rule_auto_bubble),
        Presentation.COMPACT_INLINE to resources.getString(R.string.island_rule_inline),
    )
    fun styleLabel(style: Presentation, includesNotifications: Boolean): String {
        if (style !in locations) return styles.getValue(style)
        val label = styles.getValue(Presentation.COMPACT)
        return if (includesNotifications) "$label · ${locations[style]}" else label
    }
    val exceptionLabels = mapOf(
        VisibilityException.LANDSCAPE to resources.getString(R.string.island_rule_exception_landscape),
        VisibilityException.FULLSCREEN to resources.getString(R.string.island_rule_exception_fullscreen),
        VisibilityException.OWNER to resources.getString(R.string.island_rule_exception_owner),
    )
    val exceptionIcons = mapOf(
        VisibilityException.LANDSCAPE to R.drawable.rounded_landscape_24,
        VisibilityException.FULLSCREEN to R.drawable.rounded_fullscreen_portrait_24,
        VisibilityException.OWNER to R.drawable.rounded_smartphone_24,
    )
    val textFields = mapOf(
        NotificationTextField.TITLE to resources.getString(R.string.island_rule_text_title),
        NotificationTextField.BODY to resources.getString(R.string.island_rule_text_body),
        NotificationTextField.TITLE_OR_BODY to resources.getString(R.string.island_rule_text_either),
    )
    val textMatches = mapOf(
        NotificationTextMatch.CONTAINS to resources.getString(R.string.island_rule_text_contains),
        NotificationTextMatch.EXACT to resources.getString(R.string.island_rule_text_exact),
    )
    val inherit = resources.getString(R.string.island_rule_options_default)
    val ownerConditions = mapOf(
        OwnerAppCondition.ANY to resources.getString(R.string.island_rule_always),
        OwnerAppCondition.INSIDE to resources.getString(R.string.island_rule_when_owner_inside),
        OwnerAppCondition.OUTSIDE to resources.getString(R.string.island_rule_when_owner_outside),
    )
    fun ownerConditionSummary(condition: OwnerAppCondition) = condition.takeUnless { it == OwnerAppCondition.ANY }?.let(ownerConditions::getValue)

    val ownerChoices = mapOf(
        OwnerVisibility.INHERIT to inherit,
        OwnerVisibility.SHOW to resources.getString(R.string.island_rule_owner_show),
        OwnerVisibility.HIDE to resources.getString(R.string.island_rule_owner_hide),
    )
    val groupingChoices = mapOf(
        NotificationGrouping.DEFAULT to inherit,
        NotificationGrouping.GROUP to resources.getString(R.string.island_rule_grouping_merge),
        NotificationGrouping.SEPARATE to resources.getString(R.string.island_rule_grouping_separate),
    )
    val icons = mapOf(
        GroupIcon.DEFAULT to inherit,
        GroupIcon.APP to resources.getString(R.string.island_rule_group_app),
        GroupIcon.NOTIFICATION to resources.getString(R.string.island_rule_group_original),
    )
    val pulses = mapOf(
        ArrivalPulse.DEFAULT to inherit,
        ArrivalPulse.OFF to resources.getString(R.string.island_rule_pulse_off),
        ArrivalPulse.ALL to resources.getString(R.string.island_rule_pulse_all),
        ArrivalPulse.GROUPS to resources.getString(R.string.island_rule_pulse_group),
        ArrivalPulse.INDIVIDUAL to resources.getString(R.string.island_rule_pulse_single),
    )
    val layouts = mapOf(
        NotificationLayout.DEFAULT to inherit,
        NotificationLayout.INDIVIDUAL to resources.getString(R.string.island_rule_layout_all),
        NotificationLayout.GROUPED to resources.getString(R.string.island_rule_layout_group),
        NotificationLayout.GROUPS_ONLY to resources.getString(R.string.island_rule_layout_groups_only),
    )
    val iconTitle = resources.getString(R.string.island_rule_group_icon)
    val pulseTitle = resources.getString(R.string.island_rule_pulse)
    val panelTitle = resources.getString(R.string.island_rule_panel_layout)
    val carouselTitle = resources.getString(R.string.island_rule_carousel_layout)
    fun notificationSummary(grouping: NotificationGrouping, options: NotificationOptions): String? = buildList {
        if (grouping != NotificationGrouping.DEFAULT) add(groupingChoices.getValue(grouping))
        with(options) {
            when (icon) {
                GroupIcon.DEFAULT -> Unit
                GroupIcon.APP -> add(resources.getQuantityString(R.plurals.island_rule_app_icon_from, appIconMinCount, appIconMinCount))
                GroupIcon.NOTIFICATION -> add(icons.getValue(icon))
            }
            if (pulse != ArrivalPulse.DEFAULT) add(resources.getString(R.string.rule_effect_pulse, pulses.getValue(pulse)))
            if (panel == carousel && panel != NotificationLayout.DEFAULT) {
                add(resources.getString(R.string.rule_effect_both_lists, layouts.getValue(panel)))
            } else {
                if (panel != NotificationLayout.DEFAULT) add(resources.getString(R.string.rule_effect_panel, layouts.getValue(panel)))
                if (carousel != NotificationLayout.DEFAULT) add(resources.getString(R.string.rule_effect_list, layouts.getValue(carousel)))
            }
        }
    }.joinToString(" · ").ifEmpty { null }

    fun effectSummary(effect: RuleEffect, notifications: Boolean): String? = listOfNotNull(
        effect.presentation?.let { styleLabel(it, notifications) },
        effect.ownerVisibility.takeUnless { it == OwnerVisibility.INHERIT }?.let(ownerChoices::getValue),
        notificationSummary(effect.grouping, effect.options),
    ).joinToString(" · ").ifEmpty { null }

    fun changes(rule: DisplayRule): String {
        val effects = rule.effects()
        val notifications = rule.target.includesNotifications
        return listOfNotNull(
            effectSummary(effects.usual, notifications),
            effects.inside?.let { effectSummary(it, notifications) }?.let {
                resources.getString(R.string.island_rule_owner_summary, it)
            },
            effects.exceptions.takeIf { it.isNotEmpty() }?.let {
                resources.getString(R.string.rule_effect_keep_visible, exceptions(it))
            },
        ).joinToString("\n").ifEmpty { inherit }
    }

    val groupingLabel = resources.getString(R.string.island_rule_grouping)
    val sourceLabel = resources.getString(R.string.island_rule_source)
    val foregroundLabel = resources.getString(R.string.island_rule_foreground)

    fun exceptions(selected: Set<VisibilityException>) =
        VisibilityException.entries.filter { it in selected }
            .joinToString(", ") { exceptionLabels.getValue(it) }
            .ifEmpty { resources.getString(R.string.island_rule_editor_no_exceptions) }

    fun inherited(rule: DisplayRule) = buildList {
        if (rule.grouping == NotificationGrouping.DEFAULT) add(groupingLabel)
        with(rule.options) {
            if (icon == GroupIcon.DEFAULT) add(iconTitle)
            if (pulse == ArrivalPulse.DEFAULT) add(pulseTitle)
            if (panel == NotificationLayout.DEFAULT) add(panelTitle)
            if (carousel == NotificationLayout.DEFAULT) add(carouselTitle)
        }
    }
}
