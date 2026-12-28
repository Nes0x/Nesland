package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.island.model.*

internal data class RuleEffect(
    val presentation: Presentation?,
    val ownerVisibility: OwnerVisibility,
    val grouping: NotificationGrouping,
    val options: NotificationOptions,
)

internal data class RuleEffects(
    val usual: RuleEffect,
    val inside: RuleEffect?,
    val exceptions: Set<VisibilityException>,
)

/** Keep the summary scoped to this rule. Other rules and device defaults belong in the simulator. */
internal fun DisplayRule.effects(): RuleEffects {
    val insideOnly = target.ownerAppCondition == OwnerAppCondition.INSIDE
    val both = target.ownerAppCondition == OwnerAppCondition.ANY
    val usual = effect(inside = insideOnly)
    val inside = if (both) effect(inside = true, overridesOnly = true) else null
    val visible = usual.presentation != Presentation.HIDDEN && usual.ownerVisibility != OwnerVisibility.HIDE ||
        (both && ownerPresentation != null && ownerPresentation != Presentation.HIDDEN)
    return RuleEffects(usual, inside, if (visible) exceptions - VisibilityException.OWNER else emptySet())
}

internal fun DisplayRule.effect(inside: Boolean, overridesOnly: Boolean = false): RuleEffect {
    val view = effectivePresentation(inside)
    val owner = if (inside && ownerPresentation == null && view != Presentation.HIDDEN) ownerVisibility else OwnerVisibility.INHERIT
    val show = view != Presentation.HIDDEN && owner != OwnerVisibility.HIDE
    val notifications = show && target.includesNotifications
    return RuleEffect(
        presentation = when {
            owner == OwnerVisibility.HIDE -> null
            overridesOnly -> ownerPresentation
            else -> view
        },
        ownerVisibility = owner,
        grouping = when {
            !notifications -> NotificationGrouping.DEFAULT
            overridesOnly -> ownerGrouping
            else -> effectiveGrouping(inside)
        },
        options = when {
            !notifications -> NotificationOptions.Default
            overridesOnly -> ownerOptions
            else -> effectiveOptions(inside)
        },
    )
}
