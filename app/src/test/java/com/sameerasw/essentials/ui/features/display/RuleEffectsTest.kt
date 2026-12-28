package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.island.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RuleEffectsTest {
    private val rule = DisplayRule(
        target = RuleTarget(ScreenMode.ALWAYS, group = NOTIFICATION_RULE_GROUP),
        presentation = Presentation.LINE,
        grouping = NotificationGrouping.GROUP,
        options = NotificationOptions(icon = GroupIcon.APP, appIconMinCount = 4, pulse = ArrivalPulse.ALL),
        ownerPresentation = Presentation.COMPACT_INLINE,
        ownerOptions = NotificationOptions(pulse = ArrivalPulse.OFF),
    )

    @Test fun ordinaryAndInsideEffectsDoNotRepeatInheritedSettings() {
        val effects = rule.effects()
        assertEquals(rule.options, effects.usual.options)
        assertEquals(rule.ownerOptions, effects.inside?.options)
        assertEquals(NotificationGrouping.DEFAULT, effects.inside?.grouping)
        assertEquals(Presentation.COMPACT_INLINE, effects.inside?.presentation)
    }

    @Test fun insideOnlyUsesThePerPropertyFallbackOnce() {
        val effects = rule.copy(target = rule.target.copy(ownerAppCondition = OwnerAppCondition.INSIDE)).effects()
        assertNull(effects.inside)
        assertEquals(rule.ownerPresentation, effects.usual.presentation)
        assertEquals(rule.grouping, effects.usual.grouping)
        assertEquals(rule.options.copy(pulse = ArrivalPulse.OFF), effects.usual.options)
    }

    @Test fun outsideOnlyAndHiddenEffectsLeaveDormantValuesIntact() {
        val outside = rule.copy(target = rule.target.copy(ownerAppCondition = OwnerAppCondition.OUTSIDE))
        assertNull(outside.effects().inside)
        val hidden = outside.copy(presentation = Presentation.HIDDEN)
        val effects = hidden.effects()
        assertEquals(NotificationGrouping.DEFAULT, effects.usual.grouping)
        assertEquals(NotificationOptions.Default, effects.usual.options)
        assertEquals(hidden, DisplayRule.read(hidden.encode()).single())
    }

    @Test fun inheritedViewAndOwnerExceptionsDoNotAddAStandardView() {
        val inherited = rule.copy(presentation = Presentation.NORMAL, inheritPresentation = true,
            ownerPresentation = null, exceptions = setOf(VisibilityException.OWNER, VisibilityException.FULLSCREEN))
        assertNull(inherited.effects().usual.presentation)
        assertEquals(OwnerVisibility.SHOW, inherited.effects().inside?.ownerVisibility)
        assertEquals(setOf(VisibilityException.FULLSCREEN), inherited.effects().exceptions)
    }
}
