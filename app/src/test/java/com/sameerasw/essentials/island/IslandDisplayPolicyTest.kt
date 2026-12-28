package com.sameerasw.essentials.island

import com.sameerasw.essentials.island.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

class IslandDisplayPolicyTest {
    private val rules = listOf(
        DisplayRule(RuleTarget(ScreenMode.LANDSCAPE), Presentation.COMPACT),
        DisplayRule(RuleTarget(ScreenMode.FULLSCREEN), Presentation.HIDDEN),
        DisplayRule(RuleTarget(ScreenMode.BOTH), Presentation.LINE),
        DisplayRule(RuleTarget(ScreenMode.BOTH, "notifications", "chat"), Presentation.EXPANDED),
        DisplayRule(RuleTarget(ScreenMode.BOTH, "notifications", "chat", "game"), Presentation.NORMAL),
    )

    @Test fun notificationBubbleDefaultNeverOverridesExplicitRules() {
        val policy = IslandDisplayPolicy(listOf(
            DisplayRule(RuleTarget(ScreenMode.ALWAYS, "notifications", "inline"), Presentation.COMPACT_INLINE),
            DisplayRule(RuleTarget(ScreenMode.ALWAYS, "notifications", "normal"), Presentation.NORMAL),
            DisplayRule(RuleTarget(ScreenMode.ALWAYS, "notifications", "hidden"), Presentation.HIDDEN),
        ))
        val defaults = IslandHiding(notificationBubble = true)
        assertEquals(Presentation.COMPACT, policy.resolve("notifications", "other", null, false, false, defaults))
        assertEquals(Presentation.COMPACT_INLINE, policy.resolve("notifications", "inline", null, false, false, defaults))
        assertEquals(Presentation.NORMAL, policy.resolve("notifications", "normal", null, false, false, defaults))
        assertEquals(Presentation.HIDDEN, policy.resolve("notifications", "hidden", null, false, false, defaults))
        assertEquals(Presentation.NORMAL, policy.resolve("media", "other", null, false, false, defaults))
        assertEquals(Presentation.NORMAL, policy.resolve("notifications", "other", null, false, false))
    }

    @Test fun manualVideoPanelIgnoresPreviewSuppressionButKeepsOwnerTextAndGroupingRules() {
        val video = "com.google.android.youtube"
        val target = RuleTarget(ScreenMode.ALWAYS, "notifications", "chat")
        val title = NotificationTextCondition(NotificationTextField.TITLE, NotificationTextMatch.EXACT, "Private")
        val body = NotificationTextCondition(NotificationTextField.BODY, NotificationTextMatch.CONTAINS, "invoice")
        val policy = IslandDisplayPolicy(listOf(
            DisplayRule(target, Presentation.COMPACT, grouping = NotificationGrouping.GROUP),
            DisplayRule(target.copy(notificationText = title), Presentation.HIDDEN),
            DisplayRule(target.copy(notificationText = body), Presentation.LINE, grouping = NotificationGrouping.SEPARATE),
            DisplayRule(target.copy(mode = ScreenMode.BOTH), Presentation.EXPANDED),
        ))
        val hiding = IslandHiding(landscape = true, fullscreen = true, owner = true)
        val message = NotificationContent("Mail", "INVOICE ready")
        for (landscape in listOf(false, true)) for (fullscreen in listOf(false, true)) {
            val panel = capturePanelVisibility(fullscreen) { content: NotificationContent, mode ->
                policy.manualNotification("chat", video, landscape, mode, hiding, content)
            }
            assertEquals(Presentation.LINE, panel(message))
            assertEquals(Presentation.HIDDEN, panel(NotificationContent("private", "unread")))
            assertEquals(Presentation.HIDDEN, policy.manualNotification(video, video, landscape, fullscreen, hiding, message))
            assertEquals(NotificationGrouping.SEPARATE, policy.notificationGrouping("chat", video, landscape, fullscreen, message))
            assertEquals(if (landscape || fullscreen) Presentation.HIDDEN else Presentation.LINE,
                policy.resolve("notifications", "chat", video, landscape, fullscreen, hiding, message))
        }
    }

    @Test fun transientBarDoesNotRegroupAnOpenList() {
        val content = NotificationContent("Chat", "Hi")
        val policy = IslandDisplayPolicy(listOf(
            DisplayRule(RuleTarget(ScreenMode.FULLSCREEN), Presentation.NORMAL, grouping = NotificationGrouping.GROUP),
            DisplayRule(RuleTarget(ScreenMode.WINDOWED), Presentation.NORMAL, grouping = NotificationGrouping.SEPARATE),
        ))
        var fullscreen = false
        val group = capturePanelVisibility(fullscreen) { source: String, mode ->
            policy.notificationGrouping(source, "video", true, mode, content)
        }
        fullscreen = true
        assertEquals(NotificationGrouping.GROUP, policy.notificationGrouping("chat", "video", true, fullscreen, content))
        assertEquals(NotificationGrouping.SEPARATE, group("chat"))
    }

    @Test fun groupingIsIndependentFromPresentationAndKeepsExistingRulesUnchanged() {
        val general = RuleTarget(ScreenMode.ALWAYS, group = "notifications", source = "chat")
        val specific = RuleTarget(
            ScreenMode.ALWAYS,
            source = "chat",
            notificationText = NotificationTextCondition(NotificationTextField.BODY, NotificationTextMatch.CONTAINS, "urgent"),
        )
        val defaults = DisplayRule(general, Presentation.LINE, grouping = NotificationGrouping.GROUP)
        val exception = DisplayRule(specific, Presentation.NORMAL, grouping = NotificationGrouping.SEPARATE)
        val moreSpecificStyle = DisplayRule(RuleTarget(ScreenMode.PORTRAIT, foreground = "other", source = "chat"), Presentation.EXPANDED)
        val policy = IslandDisplayPolicy(listOf(defaults, exception, moreSpecificStyle))
        val matching = NotificationContent("Message", "Urgent!")
        val other = NotificationContent("Urgent", "Message")
        assertEquals(Presentation.EXPANDED, policy.resolve("notifications", "chat", "other", false, false, notification = matching))
        assertEquals(NotificationGrouping.SEPARATE, policy.notificationGrouping("chat", "other", false, false, matching))
        assertEquals(NotificationGrouping.GROUP, policy.notificationGrouping("chat", "other", false, false, other))
        assertEquals(NotificationGrouping.DEFAULT, policy.notificationGrouping("mail", "other", false, false, matching))
        assertEquals(listOf(defaults, exception), DisplayRule.read(defaults.encode() + "\n" + exception.encode()))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read(defaults.encode() + "|SEPARATE_NOTIFICATIONS"))
        assertEquals(NotificationGrouping.DEFAULT, DisplayRule.read("ALWAYS|notifications|||LINE").single().grouping)
    }

    @Test fun literalTextRulesMatchOnlyNotificationsAndRespectSpecificity() {
        val target = RuleTarget(ScreenMode.ALWAYS, group = "notifications,media", source = "chat")
        val fallback = DisplayRule(target, Presentation.COMPACT)
        val query = NotificationTextCondition(NotificationTextField.TITLE_OR_BODY, NotificationTextMatch.CONTAINS, "Łódź [.]")
        val filter = DisplayRule(target.copy(notificationText = query), Presentation.LINE)
        val policy = IslandDisplayPolicy(listOf(fallback, filter))
        val content = NotificationContent("Inne", "Przejazd do ŁÓDŹ [.] dziś")
        assertEquals(Presentation.LINE, policy.resolve("notifications", "chat", null, false, false, notification = content))
        assertEquals(Presentation.COMPACT, policy.resolve("notifications", "chat", null, false, false,
            notification = NotificationContent("", "Łódź a")))
        assertEquals(Presentation.COMPACT, policy.resolve("notifications", "chat", null, false, false))
        assertEquals(Presentation.NORMAL, policy.resolve("notifications", "mail", null, false, false, notification = content))
        assertEquals(Presentation.COMPACT, policy.resolve("media", "chat", null, false, false, notification = content))
    }

    @Test fun exactAndTitleOnlyMatchWholeFieldAndDoNotDeferExplicitlyHiddenMessages() {
        val title = NotificationTextCondition(NotificationTextField.TITLE, NotificationTextMatch.EXACT, "Alarm")
        val rule = DisplayRule(RuleTarget(ScreenMode.ALWAYS, notificationText = title), Presentation.HIDDEN)
        val policy = IslandDisplayPolicy(listOf(rule))
        val hiding = IslandHiding(owner = true)
        val matching = NotificationContent(" alarm ", "")
        val other = NotificationContent("Alarm from app", "Alarm")
        assertEquals(Presentation.HIDDEN, policy.resolve("notifications", "chat", null, false, false, notification = matching))
        assertEquals(Presentation.NORMAL, policy.resolve("notifications", "chat", null, false, false, notification = other))
        assertEquals(false, policy.defersOwnerNotification("chat", "chat", false, false, hiding, matching))
        assertEquals(true, policy.defersOwnerNotification("chat", "chat", false, false, hiding, other))
        assertEquals(false, title.copy(field = NotificationTextField.BODY).matches(matching))
        assertEquals(true, title.copy(field = NotificationTextField.BODY).matches(other))
    }

    @Test fun textRuleStorageRoundTripsUnicodeSeparatorsAndNeverBroadensMalformedRules() {
        val query = NotificationTextCondition(NotificationTextField.BODY, NotificationTextMatch.CONTAINS, "Zażółć|gęślą\njaźń!")
        val rule = DisplayRule(RuleTarget(ScreenMode.ALWAYS, "notifications", notificationText = query), Presentation.HIDDEN)
        val encoded = rule.encode()
        assertEquals(1, encoded.lineSequence().count())
        assertEquals(listOf(rule), DisplayRule.read(encoded))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read(encoded + "|" + query.encode()))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read(encoded.replace("notifications", "media")))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read("ALWAYS|notifications|||LINE|TEXT:TITLE:EXACT:"))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read("ALWAYS|notifications|||LINE|TEXT:TITLE:EXACT:_w"))
    }

    @Test fun editingTargetsRefreshesAllMatchesWithoutChangingTheOriginal() {
        val original = RuleTarget(ScreenMode.ALWAYS, "media", "old", "reader")
        val edited = original.copy(group = "notifications,timer", source = "chat,mail", foreground = "game,video")
        val rule = DisplayRule(edited, Presentation.LINE, setOf(VisibilityException.FULLSCREEN))
        val policy = IslandDisplayPolicy(listOf(rule, DisplayRule(original, Presentation.COMPACT)))
        val hiding = IslandHiding(fullscreen = true)
        assertEquals(Presentation.LINE, policy.resolve("timer", "mail", "video", false, true, hiding))
        assertEquals(Presentation.NORMAL, policy.resolve("timer", "mailbox", "video", false, false))
        assertEquals(Presentation.COMPACT, policy.resolve("media", "old", "reader", false, false))
        val paused = IslandDisplayPolicy(listOf(rule.copy(enabled = false)))
        assertEquals(false, paused.canShowException("video", false, true, hiding))
        assertEquals(Presentation.HIDDEN, paused.resolve("timer", "mail", "video", false, true, hiding))
    }

    @Test fun multipleSelectionsMatchAnyValueWithinEachFieldAndAllFieldsTogether() {
        val target = RuleTarget(
            ScreenMode.PORTRAIT,
            group = setOf("notifications", "media").encodeRuleValues(),
            source = setOf("chat", "mail").encodeRuleValues(),
            foreground = setOf("game", "video").encodeRuleValues(),
        ).withScreenModes(setOf(ScreenMode.PORTRAIT, ScreenMode.BOTH))
        val rule = DisplayRule(target, Presentation.COMPACT_INLINE, setOf(VisibilityException.OWNER))
        assertEquals(listOf(rule), DisplayRule.read(rule.encode()))
        val policy = IslandDisplayPolicy(listOf(rule))
        for (group in listOf("notifications", "media", "timer")) {
            for (source in listOf("chat", "mail", "other", null)) {
                for (foreground in listOf("game", "video", "other", null)) {
                    for (landscape in listOf(false, true)) {
                        for (fullscreen in listOf(false, true)) {
                            val matches = group in listOf("notifications", "media") &&
                                source in listOf("chat", "mail") && foreground in listOf("game", "video") &&
                                (!landscape || fullscreen)
                            assertEquals(
                                if (matches) Presentation.COMPACT_INLINE else Presentation.NORMAL,
                                policy.resolve(group, source, foreground, landscape, fullscreen),
                            )
                        }
                    }
                }
            }
        }
        assertEquals(listOf(rule.copy(enabled = false)), DisplayRule.read(rule.copy(enabled = false).encode()))
    }

    @Test fun priorityUsesOnlyTheMatchingScreenAlternativeAndStableSavedOrder() {
        val multi = DisplayRule(
            RuleTarget(ScreenMode.PORTRAIT, source = "chat,mail").withScreenModes(setOf(ScreenMode.PORTRAIT, ScreenMode.BOTH)),
            Presentation.LINE,
        )
        val full = DisplayRule(RuleTarget(ScreenMode.FULLSCREEN, source = "chat"), Presentation.EXPANDED)
        val policy = IslandDisplayPolicy(listOf(multi, full))
        assertEquals(Presentation.EXPANDED, policy.resolve("notifications", "chat", null, false, true))
        assertEquals(Presentation.LINE, policy.resolve("notifications", "chat", null, true, true))
        val first = DisplayRule(RuleTarget(ScreenMode.PORTRAIT, source = "chat"), Presentation.HIDDEN)
        assertEquals(Presentation.HIDDEN, IslandDisplayPolicy(listOf(first, multi)).resolve("notifications", "chat", null, false, false))
    }

    @Test fun groupedRulesRoundTripCanonicalSelectionsAndRejectMalformedWildcards() {
        val raw = "BOTH,PORTRAIT|notifications,media|mail,chat|video,game|LINE|SHOW_OWNER|OFF"
        val rule = DisplayRule.read(raw).single()
        assertEquals("PORTRAIT,BOTH|media,notifications|chat,mail|game,video|LINE|SHOW_OWNER|OFF", rule.encode())
        assertEquals(listOf(rule), DisplayRule.read(raw + "\n" + rule.encode()))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read("ALWAYS,PORTRAIT||||LINE"))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read("ALWAYS||chat,||LINE"))
        assertEquals("ALWAYS||||LINE", DisplayRule(RuleTarget(ScreenMode.ALWAYS).withScreenModes(emptySet()), Presentation.LINE).encode())
    }

    @Test fun multiForegroundExceptionsKeepHostOnlyForMatchingAppsAndScreens() {
        val rule = DisplayRule(
            RuleTarget(ScreenMode.ALWAYS, foreground = "game,video").withScreenModes(setOf(ScreenMode.LANDSCAPE, ScreenMode.FULL_PORTRAIT)),
            Presentation.EXPANDED, setOf(VisibilityException.LANDSCAPE, VisibilityException.FULLSCREEN),
        )
        val hiding = IslandHiding(landscape = true, fullscreen = true)
        val policy = IslandDisplayPolicy(listOf(rule))
        assertEquals(true, policy.canShowException("video", true, false, hiding))
        assertEquals(true, policy.canShowException("game", false, true, hiding))
        assertEquals(false, policy.canShowException("other", true, false, hiding))
        assertEquals(false, policy.canShowException(null, false, true, hiding))
        assertEquals(Presentation.HIDDEN, policy.resolve("notifications", "chat", "other", true, false, hiding))
        assertEquals(Presentation.EXPANDED, policy.resolve("notifications", "chat", "video", true, false, hiding))
    }

    @Test fun iconPlacementFollowsTheSecondaryBubbleUnlessPinnedToTheIsland() {
        val legacy = DisplayRule.read("ALWAYS|notifications|||COMPACT|SHOW").single()
        assertEquals(true, legacy.presentation.useNotificationBubble(true))
        assertEquals(false, legacy.presentation.useNotificationBubble(false))
        val inline = legacy.copy(presentation = Presentation.COMPACT_INLINE)
        val restored = DisplayRule.read(inline.encode())
        assertEquals(listOf(inline), restored)
        val style = IslandDisplayPolicy(restored).resolve("notifications", "chat", null, false, false)
        assertEquals(Presentation.COMPACT_INLINE, style)
        assertEquals(false, style.useNotificationBubble(true))
        assertEquals(false, style.useNotificationBubble(false))
    }

    @Test fun ownerHiddenNotificationsAreDeferredButExplicitAndScreenHidingAreNot() {
        val defaults = IslandHiding(owner = true, fullscreen = true)
        val policy = IslandDisplayPolicy(emptyList())
        assertEquals(true, policy.defersOwnerNotification("chat", "chat", false, false, defaults))
        assertEquals(false, policy.defersOwnerNotification("chat", "other", false, false, defaults))
        assertEquals(false, policy.defersOwnerNotification("chat", "chat", false, true, defaults))
        val hidden = DisplayRule(RuleTarget(ScreenMode.ALWAYS, source = "chat"), Presentation.HIDDEN)
        assertEquals(false, IslandDisplayPolicy(listOf(hidden)).defersOwnerNotification("chat", "chat", false, false, defaults))
        val expanded = hidden.copy(presentation = Presentation.EXPANDED, exceptions = allVisibilityExceptions)
        assertEquals(false, IslandDisplayPolicy(listOf(expanded)).defersOwnerNotification("chat", "chat", false, false, defaults))
    }

    @Test fun pausedRulesRoundTripWithoutTakingEffect() {
        val old = DisplayRule(RuleTarget(ScreenMode.ALWAYS, source = "chat"), Presentation.EXPANDED, allVisibilityExceptions)
        val paused = old.copy(enabled = false)
        assertEquals(listOf(paused), DisplayRule.read(paused.encode()))
        val policy = IslandDisplayPolicy(listOf(paused))
        assertEquals(false, policy.canShowException(null, false, false, IslandHiding()))
        assertEquals(Presentation.NORMAL, policy.resolve("notifications", "chat", null, false, false))
        assertEquals(Presentation.EXPANDED, IslandDisplayPolicy(listOf(old)).resolve("notifications", "chat", null, false, false))
    }

    @Test fun exactScreenConditionsAreMoreSpecificWithoutChangingLegacyPriority() {
        val general = DisplayRule(RuleTarget(ScreenMode.PORTRAIT), Presentation.LINE)
        val fullscreen = DisplayRule(RuleTarget(ScreenMode.FULLSCREEN), Presentation.COMPACT)
        val exact = DisplayRule(RuleTarget(ScreenMode.FULL_PORTRAIT), Presentation.EXPANDED)
        val windowed = DisplayRule(RuleTarget(ScreenMode.WINDOWED_LANDSCAPE), Presentation.HIDDEN)
        val policy = IslandDisplayPolicy(listOf(general, fullscreen, exact, windowed))
        assertEquals(Presentation.LINE, policy.resolve("notifications", "chat", null, false, false))
        assertEquals(Presentation.EXPANDED, policy.resolve("notifications", "chat", null, false, true))
        assertEquals(Presentation.COMPACT, policy.resolve("notifications", "chat", null, true, true))
        assertEquals(Presentation.HIDDEN, policy.resolve("notifications", "chat", null, true, false))
        assertEquals(listOf(general, fullscreen, exact, windowed), DisplayRule.read(listOf(general, fullscreen, exact, windowed).joinToString("\n") { it.encode() }))
    }

    @Test fun everyExceptionCombinationRoundTripsAndOnlyBypassesSelectedRestrictions() {
        val restrictions = VisibilityException.entries
        val defaults = IslandHiding(landscape = true, fullscreen = true, owner = true)
        for (mask in 0 until (1 shl restrictions.size)) {
            val exceptions = restrictions.filterIndexed { index, _ -> mask and (1 shl index) != 0 }.toSet()
            val rule = DisplayRule(RuleTarget(ScreenMode.ALWAYS), Presentation.EXPANDED, exceptions)
            assertEquals(listOf(rule), DisplayRule.read(rule.encode()))
            assertEquals(listOf(rule.copy(enabled = false)), DisplayRule.read(rule.copy(enabled = false).encode()))
            val policy = IslandDisplayPolicy(listOf(rule))
            for (landscape in listOf(false, true)) {
                for (fullscreen in listOf(false, true)) {
                    for (sameApp in listOf(false, true)) {
                        val expected = if (
                            landscape && VisibilityException.LANDSCAPE !in exceptions ||
                            fullscreen && VisibilityException.FULLSCREEN !in exceptions ||
                            sameApp && VisibilityException.OWNER !in exceptions
                        ) Presentation.HIDDEN else Presentation.EXPANDED
                        assertEquals(expected, policy.resolve("notifications", "chat", if (sameApp) "chat" else "other", landscape, fullscreen, defaults))
                    }
                }
            }
        }
        val legacy = DisplayRule.read("ALWAYS|notifications|chat||LINE|SHOW|OFF").single()
        assertEquals(allVisibilityExceptions, legacy.exceptions)
        assertEquals(false, legacy.enabled)
        assertEquals("ALWAYS|notifications|chat||LINE|SHOW|OFF", legacy.encode())
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read("ALWAYS||||LINE|SHOW_OWNER|UNKNOWN"))
    }

    @Test fun hostNeedsOneRuleCoveringAllActiveScreenRestrictions() {
        val defaults = IslandHiding(landscape = true, fullscreen = true)
        val land = DisplayRule(RuleTarget(ScreenMode.ALWAYS, source = "chat"), Presentation.LINE, setOf(VisibilityException.LANDSCAPE))
        val full = land.copy(target = land.target.copy(source = "mail"), exceptions = setOf(VisibilityException.FULLSCREEN))
        val owner = land.copy(exceptions = setOf(VisibilityException.OWNER))
        assertEquals(true, IslandDisplayPolicy(listOf(land)).canShowException(null, true, false, defaults))
        assertEquals(false, IslandDisplayPolicy(listOf(land)).canShowException(null, true, true, defaults))
        assertEquals(false, IslandDisplayPolicy(listOf(land, full)).canShowException(null, true, true, defaults))
        assertEquals(false, IslandDisplayPolicy(listOf(owner)).canShowException(null, false, true, defaults))
        assertEquals(true, IslandDisplayPolicy(listOf(land.copy(exceptions = land.exceptions + full.exceptions))).canShowException(null, true, true, defaults))
        assertEquals(true, IslandDisplayPolicy(listOf(land)).canShowException(null, true, true, defaults.copy(fullscreen = false)))
    }

    @Test fun sourceExceptionAlsoAppliesToMediaAndNavigationButNotScreenHiding() {
        val rule = DisplayRule(RuleTarget(ScreenMode.ALWAYS), Presentation.LINE, setOf(VisibilityException.OWNER))
        val policy = IslandDisplayPolicy(listOf(rule))
        val defaults = IslandHiding(mediaOwner = true, navigationOwner = true, fullscreen = true)
        for (group in listOf("media", "navigation")) {
            assertEquals(Presentation.LINE, policy.resolve(group, "app", "app", false, false, defaults))
            assertEquals(Presentation.HIDDEN, policy.resolve(group, "app", "app", false, true, defaults))
        }
    }

    @Test fun selectiveExceptionsPreserveDeferredNotificationBehavior() {
        val defaults = IslandHiding(owner = true, fullscreen = true)
        val rule = DisplayRule(RuleTarget(ScreenMode.ALWAYS), Presentation.EXPANDED, setOf(VisibilityException.FULLSCREEN))
        val policy = IslandDisplayPolicy(listOf(rule))
        assertEquals(true, policy.defersOwnerNotification("chat", "chat", false, true, defaults))
        assertEquals(false, IslandDisplayPolicy(listOf(rule.copy(exceptions = allVisibilityExceptions))).defersOwnerNotification("chat", "chat", false, true, defaults))
        assertEquals(false, IslandDisplayPolicy(emptyList()).defersOwnerNotification("chat", "chat", false, true, defaults))
    }

    @Test fun hiddenAndOrdinaryRulesCannotKeepTheHostVisible() {
        val target = RuleTarget(ScreenMode.ALWAYS)
        val hidden = DisplayRule(target, Presentation.HIDDEN, exceptions = allVisibilityExceptions)
        val ordinary = DisplayRule(target.copy(source = "mail"), Presentation.LINE)
        val policy = IslandDisplayPolicy(listOf(hidden, ordinary))
        assertEquals(false, policy.canShowException(null, true, true, IslandHiding(landscape = true, fullscreen = true)))
    }

    @Test fun sourceAndForegroundAreIndependentAndOrderDoesNotMatter() {
        val policy = IslandDisplayPolicy(rules.reversed())
        assertEquals(Presentation.EXPANDED, policy.resolve("notifications", "chat", "video", true, true))
        assertEquals(Presentation.NORMAL, policy.resolve("notifications", "chat", "game", true, true))
        assertEquals(Presentation.LINE, policy.resolve("media", "chat", "video", true, true))
        assertEquals(Presentation.LINE, policy.resolve("notifications", "video", "chat", true, true))
    }

    @Test fun missingContextAndMissingSourceNeverMatchAppExceptions() {
        val policy = IslandDisplayPolicy(rules)
        assertEquals(Presentation.NORMAL, policy.resolve("timer", null, null, false, false))
        assertEquals(Presentation.COMPACT, policy.resolve("timer", null, null, true, false))
        assertEquals(Presentation.HIDDEN, policy.resolve("timer", null, null, false, true))
        assertEquals(Presentation.LINE, policy.resolve("notifications", null, null, true, true))
    }

    @Test fun malformedAndDuplicateRulesDoNotBreakRestoration() {
        val saved = rules.joinToString("\n") { it.encode() }
        assertEquals(rules, DisplayRule.read("bad\n$saved\nUNKNOWN||||LINE\n$saved"))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read(null))
    }

    @Test fun existingRulesRespectHidingUntilExplicitlyOverridden() {
        val defaults = IslandHiding(landscape = true, fullscreen = true, owner = true)
        val old = DisplayRule.read("ALWAYS|notifications|chat||LINE").single()
        val exception = old.copy(exceptions = allVisibilityExceptions)
        assertEquals(listOf(exception), DisplayRule.read(exception.encode()))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read(old.encode() + "|unknown"))
        for (landscape in listOf(false, true)) {
            for (fullscreen in listOf(false, true)) {
                val policy = IslandDisplayPolicy(listOf(exception))
                assertEquals(Presentation.HIDDEN, IslandDisplayPolicy(listOf(old)).resolve(
                    "notifications", "chat", "chat", landscape, fullscreen, defaults,
                ))
                assertEquals(Presentation.LINE, policy.resolve("notifications", "chat", "chat", landscape, fullscreen, defaults))
                val other = if (fullscreen || landscape) Presentation.HIDDEN else Presentation.NORMAL
                assertEquals(other, policy.resolve("notifications", "mail", "chat", landscape, fullscreen, defaults))
            }
        }
    }

    @Test fun onlyWinningRuleMayBypassHiding() {
        val fallback = DisplayRule(RuleTarget(ScreenMode.FULLSCREEN, foreground = "game"), Presentation.NORMAL, allVisibilityExceptions)
        val specific = DisplayRule(RuleTarget(ScreenMode.ALWAYS, source = "chat"), Presentation.EXPANDED)
        val policy = IslandDisplayPolicy(listOf(fallback, specific))
        val defaults = IslandHiding(fullscreen = true)
        assertEquals(listOf(specific, fallback), policy.ordered)
        assertEquals(false, policy.canShowException("game", true, false, defaults))
        assertEquals(false, policy.canShowException("other", false, true, defaults))
        assertEquals(true, policy.canShowException("game", false, true, defaults))
        assertEquals(Presentation.HIDDEN, policy.resolve("notifications", "chat", "game", false, true, defaults))
        assertEquals(Presentation.NORMAL, policy.resolve("notifications", "mail", "game", false, true, defaults))
    }

    @Test fun taskerProviderSkipsOnlyOwnerHiding() {
        val tasker = "pl.nes0x.taskerislandintergration"
        val defaults = IslandHiding(owner = true, fullscreen = true, landscape = true)
        val policy = IslandDisplayPolicy(emptyList())
        fun resolve(group: String, source: String) =
            policy.resolve(group, source, source, false, false, defaults)

        assertEquals(Presentation.NORMAL, resolve("remote_providers", tasker))
        assertEquals(Presentation.HIDDEN, resolve("notifications", tasker))
        assertEquals(Presentation.HIDDEN, resolve("remote_providers", "other.provider"))
        assertEquals(Presentation.HIDDEN, policy.resolve("remote_providers", tasker, tasker, false, true, defaults))
        assertEquals(Presentation.HIDDEN, policy.resolve("remote_providers", tasker, tasker, true, false, defaults))

        val target = RuleTarget(ScreenMode.ALWAYS, "remote_providers", tasker, tasker)
        for (style in listOf(Presentation.HIDDEN, Presentation.COMPACT)) {
            val custom = IslandDisplayPolicy(listOf(DisplayRule(target, style)))
            assertEquals(style, custom.resolve("remote_providers", tasker, tasker, false, false, defaults))
        }
    }

    @Test fun mediaAndNavigationHidingOnlyAffectTheirOwnItems() {
        val defaults = IslandHiding(mediaOwner = true, navigationOwner = true)
        val policy = IslandDisplayPolicy(emptyList())
        for (group in listOf("media", "navigation")) {
            assertEquals(Presentation.HIDDEN, policy.resolve(group, "maps", "maps", false, false, defaults))
            assertEquals(Presentation.NORMAL, policy.resolve(group, "maps", "chat", false, false, defaults))
            assertEquals(Presentation.NORMAL, policy.resolve(group, null, null, false, false, defaults))
        }
        assertEquals(Presentation.NORMAL, policy.resolve("notifications", "maps", "maps", false, false, defaults))
    }

    @Test fun ownerOverridesUseFirstExplicitRuleWithoutChangingInheritedView() {
        val generalRule = DisplayRule(RuleTarget(ScreenMode.ALWAYS, group = "notifications"), Presentation.LINE,
            exceptions = setOf(VisibilityException.OWNER))
        val chatRule = DisplayRule(RuleTarget(ScreenMode.ALWAYS, group = "notifications", source = "chat"), Presentation.NORMAL,
            inheritPresentation = true)
        val defaults = IslandHiding(owner = true, notificationBubble = true)
        val content = NotificationContent("Chat", "Message")
        fun resolve(policy: IslandDisplayPolicy, owner: String?, hiding: IslandHiding = defaults) =
            policy.resolve("notifications", "chat", owner, false, false, hiding, content)
        val inheritedPolicy = IslandDisplayPolicy(listOf(generalRule, chatRule))
        assertEquals(Presentation.LINE, resolve(inheritedPolicy, "chat"))
        val hideChat = chatRule.copy(hideInOwnerApp = true)
        val policy = IslandDisplayPolicy(listOf(generalRule, hideChat))
        assertEquals(Presentation.HIDDEN, resolve(policy, "chat", IslandHiding()))
        assertEquals(Presentation.LINE, resolve(policy, "mail"))
        assertEquals(true, policy.defersOwnerNotification("chat", "chat", false, false, IslandHiding(), content))
        assertEquals(Presentation.HIDDEN, policy.manualNotification("chat", "chat", false, false, IslandHiding(), content))
        assertEquals(Presentation.HIDDEN, policy.preview(
            RulePreviewInput(PreviewSource("notifications", "chat", "chat"), PreviewScreen(false, false), "Chat", "Message"),
            IslandHiding()).style)
        val allowChat = chatRule.copy(exceptions = setOf(VisibilityException.OWNER))
        val hideGeneral = generalRule.copy(exceptions = emptySet(), hideInOwnerApp = true)
        assertEquals(Presentation.LINE, resolve(IslandDisplayPolicy(listOf(hideGeneral, allowChat)), "chat"))
        assertEquals(Presentation.COMPACT, resolve(IslandDisplayPolicy(listOf(allowChat)), "chat"))
        // Explicit screen restriction remains independent of the owner override.
        assertEquals(Presentation.HIDDEN, IslandDisplayPolicy(listOf(allowChat))
            .resolve("notifications", "chat", "chat", false, true, defaults.copy(fullscreen = true)))
        val fullscreenGeneral = generalRule.copy(exceptions = setOf(VisibilityException.FULLSCREEN))
        assertEquals(Presentation.LINE, IslandDisplayPolicy(listOf(fullscreenGeneral, allowChat))
            .resolve("notifications", "chat", "chat", false, true, defaults.copy(fullscreen = true)))
        val explicitHide = hideChat.copy(inheritPresentation = false, presentation = Presentation.HIDDEN)
        assertEquals(false, IslandDisplayPolicy(listOf(explicitHide)).defersOwnerNotification("chat", "chat", false, false, defaults, content))
        assertEquals(Presentation.HIDDEN, resolve(IslandDisplayPolicy(listOf(allowChat.copy(enabled = false))), "chat"))
    }

    @Test fun notificationChannelAndCategoryConditionsAreExactScopedAndBackwardCompatible() {
        val target = RuleTarget(ScreenMode.ALWAYS, group = "notifications", source = "chat",
            notificationChannelId = "messages|parent", notificationCategory = "msg",
            notificationText = NotificationTextCondition(NotificationTextField.TITLE, NotificationTextMatch.CONTAINS, "hello"))
        val rule = DisplayRule(target, Presentation.HIDDEN)
        val policy = IslandDisplayPolicy(listOf(rule))
        fun resolve(source: String, content: NotificationContent?) =
            policy.resolve("notifications", source, "home", false, false, notification = content)
        val matching = NotificationContent("hello", "", "messages|parent", "msg")
        assertEquals(Presentation.HIDDEN, resolve("chat", matching))
        assertEquals(Presentation.NORMAL, resolve("other", matching))
        assertEquals(Presentation.NORMAL, resolve("chat", NotificationContent("hello", "", "child", "msg")))
        assertEquals(Presentation.NORMAL, resolve("chat", NotificationContent("hello", "", "messages|parent", null)))
        assertEquals(Presentation.NORMAL, resolve("chat", NotificationContent("other", "", "messages|parent", "msg")))
        assertEquals(Presentation.NORMAL, resolve("chat", null))
        assertEquals(Presentation.HIDDEN, policy.preview(
            RulePreviewInput(PreviewSource("notifications", "chat", "home"), PreviewScreen(false, false),
                "hello", "", "messages|parent", "msg"), IslandHiding()).style)
        assertEquals(listOf(rule), DisplayRule.read(rule.encode()))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read(rule.copy(target = target.copy(source = "")).encode()))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read(rule.copy(target = target.copy(group = "media")).encode()))
        val broad = DisplayRule(RuleTarget(ScreenMode.ALWAYS), Presentation.NORMAL)
        assertEquals(listOf(broad), DisplayRule.read(broad.encode()))
    }

    @Test fun staticLiveUpdateExclusionDoesNotAffectOtherSourcesOrContextSpecificRules() {
        val live = DisplayRule(RuleTarget(ScreenMode.ALWAYS, group = "live_updates", source = "delivery"), Presentation.HIDDEN)
        val policy = IslandDisplayPolicy(listOf(live))
        assertEquals(true, policy.excludesLiveUpdates("delivery"))
        assertEquals(false, policy.excludesLiveUpdates("mail"))
        assertEquals(Presentation.NORMAL, policy.resolve("notifications", "delivery", "home", false, false))
        assertEquals(Presentation.HIDDEN, policy.resolve("live_updates", "delivery", "home", false, false))
        assertEquals(false, IslandDisplayPolicy(listOf(live.copy(enabled = false))).excludesLiveUpdates("delivery"))
        assertEquals(false, IslandDisplayPolicy(listOf(live.copy(target = live.target.copy(mode = ScreenMode.FULLSCREEN)))).excludesLiveUpdates("delivery"))
        assertEquals(false, IslandDisplayPolicy(listOf(live, live.copy(target = live.target.copy(foreground = "home"), presentation = Presentation.NORMAL))).excludesLiveUpdates("delivery"))
        assertEquals(false, IslandDisplayPolicy(listOf(live.copy(target = live.target.copy(group = "")))).excludesLiveUpdates("delivery"))
    }

    @Test fun oneRuleCanShowDifferentViewsAndOverrideOnlySelectedNotificationOptionsInsideItsApp() {
        val target = RuleTarget(ScreenMode.ALWAYS, group = "notifications", source = "chat")
        val base = DisplayRule(target, Presentation.LINE,
            grouping = NotificationGrouping.GROUP,
            options = NotificationOptions(icon = GroupIcon.APP, pulse = ArrivalPulse.ALL, carousel = NotificationLayout.GROUPED),
            ownerPresentation = Presentation.COMPACT_INLINE,
            ownerGrouping = NotificationGrouping.SEPARATE,
            ownerOptions = NotificationOptions(pulse = ArrivalPulse.OFF, panel = NotificationLayout.INDIVIDUAL))
        val defaults = IslandHiding(owner = true, notificationBubble = true)
        val policy = IslandDisplayPolicy(listOf(base))
        val content = NotificationContent("Chat", "Message")
        fun resolve(foreground: String?, hiding: IslandHiding = defaults) = policy.resolve("notifications", "chat", foreground, false, false, hiding, content)
        assertEquals(Presentation.LINE, resolve("other"))
        assertEquals(Presentation.LINE, resolve(null))
        assertEquals(Presentation.COMPACT_INLINE, resolve("chat"))
        assertEquals(false, policy.defersOwnerNotification("chat", "chat", false, false, defaults, content))
        assertEquals(Presentation.COMPACT_INLINE, policy.manualNotification("chat", "chat", false, false, defaults, content))
        assertEquals(NotificationGrouping.SEPARATE, policy.notificationGrouping("chat", "chat", false, false, content))
        assertEquals(NotificationGrouping.GROUP, policy.notificationGrouping("chat", "other", false, false, content))
        assertEquals(NotificationOptions(GroupIcon.APP, ArrivalPulse.OFF, NotificationLayout.INDIVIDUAL, NotificationLayout.GROUPED),
            policy.notificationOptions("chat", "chat", false, false, content))
        assertEquals(base.options, policy.notificationOptions("chat", "other", false, false, content))
        assertEquals(Presentation.COMPACT_INLINE, policy.preview(
            RulePreviewInput(PreviewSource("notifications", "chat", "chat"), PreviewScreen(false, false), "Chat", "Message"), defaults).style)
        assertEquals(Presentation.HIDDEN, policy.resolve("notifications", "chat", "chat", false, true, defaults.copy(fullscreen = true), content))
        assertEquals(listOf(base), DisplayRule.read(base.encode()))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read(base.encode() + "|HIDE_OWNER"))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read(base.encode() + "|OWNER_VIEW:LINE"))
    }

    @Test fun contextualViewRespectsPriorityAndSupportsHiddenBaseWithVisibleInside() {
        val specific = RuleTarget(ScreenMode.ALWAYS, group = "notifications", source = "chat")
        val general = RuleTarget(ScreenMode.ALWAYS, group = "notifications")
        val hiddenOutside = DisplayRule(specific, Presentation.HIDDEN, ownerPresentation = Presentation.EXPANDED)
        val defaults = IslandHiding(owner = true)
        fun resolve(rules: List<DisplayRule>, foreground: String?) =
            IslandDisplayPolicy(rules).resolve("notifications", "chat", foreground, false, false, defaults)
        assertEquals(Presentation.EXPANDED, resolve(listOf(hiddenOutside), "chat"))
        assertEquals(Presentation.HIDDEN, resolve(listOf(hiddenOutside), "other"))
        val lower = DisplayRule(general, Presentation.LINE, ownerPresentation = Presentation.COMPACT)
        assertEquals(Presentation.HIDDEN, resolve(listOf(lower, hiddenOutside.copy(ownerPresentation = null)), "chat"))
        val higherHideOwner = DisplayRule(specific.copy(foreground = "chat"), Presentation.NORMAL,
            inheritPresentation = true, hideInOwnerApp = true)
        assertEquals(Presentation.HIDDEN, resolve(listOf(higherHideOwner, hiddenOutside), "chat"))
        val inheritedOutside = hiddenOutside.copy(presentation = Presentation.NORMAL, inheritPresentation = true)
        assertEquals(Presentation.LINE, resolve(listOf(inheritedOutside, lower), "other"))
        val live = DisplayRule(RuleTarget(ScreenMode.ALWAYS, group = "live_updates", source = "chat"),
            Presentation.HIDDEN, ownerPresentation = Presentation.NORMAL)
        assertEquals(false, IslandDisplayPolicy(listOf(live)).excludesLiveUpdates("chat"))
    }

    @Test fun ownerOverrideFlagsRoundTripWithoutChangingLegacyOwnerExceptions() {
        val legacy = DisplayRule.read("ALWAYS|notifications|chat||LINE|SHOW_OWNER").single()
        assertEquals(OwnerVisibility.SHOW, legacy.ownerVisibility)
        assertEquals(false, legacy.inheritPresentation)
        assertEquals("ALWAYS|notifications|chat||LINE|SHOW_OWNER", legacy.encode())
        val inherited = legacy.copy(presentation = Presentation.NORMAL, inheritPresentation = true)
        val hidden = inherited.copy(exceptions = emptySet(), hideInOwnerApp = true)
        assertEquals(listOf(inherited), DisplayRule.read(inherited.encode()))
        assertEquals(listOf(hidden), DisplayRule.read(hidden.encode()))
        assertEquals(OwnerVisibility.HIDE, hidden.ownerVisibility)
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read("ALWAYS|notifications|chat||NORMAL|SHOW_OWNER|HIDE_OWNER"))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read("ALWAYS|notifications|chat||NORMAL|SHOW|HIDE_OWNER"))
    }

    @Test fun sourceAppContextSelectsPresentationAndOtherOverridesIndependently() {
        val target = RuleTarget(ScreenMode.ALWAYS, group = "notifications", source = "chat,mail")
        val inside = DisplayRule(target.copy(ownerAppCondition = OwnerAppCondition.INSIDE), Presentation.COMPACT_INLINE,
            exceptions = setOf(VisibilityException.OWNER), grouping = NotificationGrouping.SEPARATE,
            options = NotificationOptions(pulse = ArrivalPulse.OFF))
        val outside = DisplayRule(target.copy(ownerAppCondition = OwnerAppCondition.OUTSIDE), Presentation.LINE,
            grouping = NotificationGrouping.GROUP, options = NotificationOptions(icon = GroupIcon.APP))
        val fallback = DisplayRule(target, Presentation.EXPANDED, options = NotificationOptions(icon = GroupIcon.NOTIFICATION))
        val policy = IslandDisplayPolicy(listOf(fallback, outside, inside))
        val content = NotificationContent("Test", "Message")
        val hiding = IslandHiding(owner = true)
        for (source in listOf("chat", "mail")) {
            assertEquals(Presentation.COMPACT_INLINE, policy.resolve("notifications", source, source, false, false, hiding, content))
            assertEquals(Presentation.LINE, policy.resolve("notifications", source, "other", false, false, hiding, content))
            assertEquals(Presentation.EXPANDED, policy.resolve("notifications", source, null, false, false, hiding, content))
            assertEquals(NotificationGrouping.SEPARATE, policy.notificationGrouping(source, source, false, false, content))
            assertEquals(NotificationGrouping.GROUP, policy.notificationGrouping(source, "other", false, false, content))
            assertEquals(ArrivalPulse.OFF, policy.notificationOptions(source, source, false, false, content).pulse)
            assertEquals(GroupIcon.NOTIFICATION, policy.notificationOptions(source, source, false, false, content).icon)
            assertEquals(GroupIcon.APP, policy.notificationOptions(source, "other", false, false, content).icon)
            assertEquals(Presentation.COMPACT_INLINE, policy.manualNotification(source, source, false, false, hiding, content))
            assertEquals(Presentation.COMPACT_INLINE, policy.preview(RulePreviewInput(PreviewSource("notifications", source, source),
                PreviewScreen(false, false)), hiding).style)
            assertEquals(false, policy.defersOwnerNotification(source, source, false, false, hiding, content))
        }
        assertEquals(Presentation.NORMAL, policy.resolve("notifications", "other", "chat", false, false, hiding, content))
        assertEquals(Presentation.NORMAL, policy.resolve("notifications", null, "chat", false, false, hiding, content))
        assertEquals(Presentation.HIDDEN, policy.resolve("notifications", "chat", "chat", false, true, hiding.copy(fullscreen = true), content))
    }

    @Test fun ownerAppConditionRemainsSeparateFromExplicitVisibilityAndUnknownContext() {
        val target = RuleTarget(ScreenMode.ALWAYS, ownerAppCondition = OwnerAppCondition.INSIDE)
        val rule = DisplayRule(target, Presentation.LINE)
        val policy = IslandDisplayPolicy(listOf(rule))
        val hiding = IslandHiding(owner = true)
        assertEquals(Presentation.HIDDEN, policy.resolve("notifications", "chat", "chat", false, false, hiding))
        assertEquals(true, policy.defersOwnerNotification("chat", "chat", false, false, hiding))
        val hidden = IslandDisplayPolicy(listOf(rule.copy(presentation = Presentation.HIDDEN)))
        assertEquals(false, hidden.defersOwnerNotification("chat", "chat", false, false, hiding))
        val outside = IslandDisplayPolicy(listOf(rule.copy(target = target.copy(ownerAppCondition = OwnerAppCondition.OUTSIDE))))
        assertEquals(Presentation.NORMAL, outside.resolve("notifications", "chat", null, false, false))
        assertEquals(Presentation.NORMAL, outside.resolve("notifications", null, "chat", false, false))
    }

    @Test fun ownerAppConditionRoundTripsAndCoexistsWithUnconditionalRules() {
        val legacy = DisplayRule.read("ALWAYS|notifications|chat||LINE|SHOW_OWNER").single()
        assertEquals(OwnerAppCondition.ANY, legacy.target.ownerAppCondition)
        val inside = legacy.copy(target = legacy.target.copy(ownerAppCondition = OwnerAppCondition.INSIDE))
        val outside = legacy.copy(target = legacy.target.copy(ownerAppCondition = OwnerAppCondition.OUTSIDE))
        val all = listOf(legacy, inside, outside)
        assertEquals(all, DisplayRule.read(all.joinToString("\n") { it.encode() }))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read(inside.encode() + "|WHEN_OTHER_APP"))
        assertEquals(emptyList<DisplayRule>(), DisplayRule.read(inside.encode() + "|WHEN_OWNER"))
        val policy = IslandDisplayPolicy(listOf(inside.copy(exceptions = allVisibilityExceptions)))
        val hiding = IslandHiding(fullscreen = true)
        assertEquals(true, policy.canShowException("chat", false, true, hiding))
        assertEquals(false, policy.canShowException("mail", false, true, hiding))
        assertEquals(false, policy.canShowException(null, false, true, hiding))
    }
}
