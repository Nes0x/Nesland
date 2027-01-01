package pl.nes0x.nesland.learning

import android.app.Application
import android.app.Notification
import android.os.Process
import android.os.UserHandle
import android.service.notification.StatusBarNotification
import com.sameerasw.essentials.data.repository.SettingsRepository
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class LearnedSourcesTest {
    private val pattern = LearnedPattern("com.google.android.googlequicksearchbox", "updates", null)
    private val rule = LearnedRule(LearnedSource.SPORTS, pattern)
    private fun sample(title: String = "Paris 2 – 1 London", body: String = "70'", key: String = "a") =
        LearnedSample(key, pattern, title, body, 1)
    private fun post(
        ongoing: Boolean = true,
        pkg: String = pattern.packageName,
        user: UserHandle = Process.myUserHandle(),
        setup: Notification.Builder.() -> Unit = {},
    ): StatusBarNotification {
        val n = Notification.Builder(RuntimeEnvironment.getApplication(), pattern.channel)
            .setContentTitle("Paris").setContentText("2-1").setOngoing(ongoing).apply(setup).build()
        return StatusBarNotification(pkg, pkg, 1, null, 1000, 0, 0, n, user, 1)
    }

    @Test fun editingRejectsStaleSourcesAndUnseenReplacementTargetsButPreservesIndependentChanges() {
        val existing = LearnedRule(LearnedSource.CUSTOM, pattern, matchingText = "Paris")
        val edited = existing.copy(matchingText = "London")
        val unrelated = existing.copy(matchingText = "Berlin")
        val shown = listOf(existing)
        assertTrue(LearnedSources.targetsUnchanged(shown, shown + unrelated, existing, edited))
        assertFalse(LearnedSources.targetsUnchanged(shown, emptyList(), existing, edited))
        assertFalse(LearnedSources.targetsUnchanged(shown, listOf(existing.copy(enabled = false)), existing, edited))
        assertFalse(LearnedSources.targetsUnchanged(shown, shown + edited, existing, edited))
        assertFalse(LearnedSources.targetsUnchanged(shown, shown + edited, null, edited))
        assertTrue(LearnedSources.targetsUnchanged(shown + edited, shown + edited, existing, edited))
    }

    @Test fun runtimeInvalidationsFilterBeforeConflationAndLifecycleChangesReachEveryone() = runBlocking {
        val changes = LearnedNotificationChanges()
        withTimeout(5_000) {
            val runtime = changes.observe(setOf("clock")).produceIn(this)
            val editor = changes.observe().produceIn(this)
            try {
                runtime.receive()
                editor.receive()
                changes.invalidate("mail")
                editor.receive()
                assertFalse(runtime.tryReceive().isSuccess)
                changes.invalidate("clock")
                changes.invalidate("mail")
                runtime.receive()
                editor.receive()
                changes.invalidate()
                runtime.receive()
                editor.receive()
            } finally {
                runtime.cancel()
                editor.cancel()
            }
        }
    }

    @Test fun exactMetadataOnlyNoBroadeningOrContentPersistence() {
        assertEquals(1, LearnedSources.match(listOf(sample()), listOf(rule)).size)
        for (wrong in listOf(
            pattern.copy(packageName = "another.app"), pattern.copy(channel = "news"),
            pattern.copy(category = Notification.CATEGORY_MESSAGE),
        )) assertTrue(LearnedSources.match(listOf(sample().copy(pattern = wrong)), listOf(rule)).isEmpty())
        val encoded = LearnedSources.encode(listOf(rule))
        assertFalse(encoded.contains("Paris"))
        assertFalse(encoded.contains("2-1"))
        assertEquals(listOf(rule), LearnedSources.decode(encoded))
        assertTrue(LearnedSources.decode("broken").isEmpty())
        assertFalse(SettingsRepository.isBackupKey(LearnedSources.KEY))
    }

    @Test fun oversizedEncodedRulesCannotReplaceThePreviouslySavedConfiguration() {
        val settings = SettingsRepository(RuntimeEnvironment.getApplication())
        assertTrue(LearnedSources.save(settings, listOf(rule)))
        val escaped = "\\".repeat(LearnedTransform.MAX_REGEX)
        val large = List(LearnedSources.MAX_RULES) { index ->
            LearnedRule(LearnedSource.CUSTOM, LearnedPattern("com.example.app$index", escaped, null),
                name = escaped.take(80), matchingText = escaped,
                transform = LearnedTransform(escaped, escaped.take(160)))
        }
        assertTrue(large.all(LearnedRule::valid))
        assertTrue(LearnedSources.encode(large).length > 65_536)
        assertFalse(LearnedSources.save(settings, large))
        assertEquals(listOf(rule), LearnedSources.rules(settings))
    }

    @Test fun changedTextUpdatesAndDisabledOrRemovedRulesDoNotShow() {
        val next = sample("Paris 3-2 London")
        assertEquals(next, LearnedSources.match(listOf(next), listOf(rule)).single().sample)
        assertTrue(LearnedSources.match(listOf(next), listOf(rule.copy(enabled = false))).isEmpty())
        assertTrue(LearnedSources.match(emptyList(), listOf(rule)).isEmpty())
        assertTrue(LearnedSources.match(listOf(next.copy(title = "", body = "")), listOf(rule)).isEmpty())
        assertEquals("70'", next.compact(LearnedField.BODY))
    }

    @Test fun rejectsSecretOtherProfileAndGroupSummaryButAllowsExplicitTracking() {
        val own = "pl.nes0x.nesland"
        assertNotNull(LearnedSample.read(post(), own))
        assertNotNull(LearnedSample.read(post(ongoing = false), own))
        assertNull(LearnedSample.read(post(pkg = own), own))
        assertNull(LearnedSample.read(post(user = UserHandle.getUserHandleForUid(1_000_001)), own))
        assertNull(LearnedSample.read(post { setVisibility(Notification.VISIBILITY_SECRET) }, own))
        assertNotNull(LearnedSample.read(post { setCategory(Notification.CATEGORY_MESSAGE) }, own))
        assertNull(LearnedSample.read(post { setGroup("group").setGroupSummary(true) }, own))
    }

    @Test fun onlyExplicitGoogleSportsLiveUpdatesMayLackOngoingFlag() {
        val n = post(ongoing = false) {
            setContentTitle("Football")
            setContentText("Paris 2-1 London • Live")
        }
        val s = requireNotNull(LearnedSample.read(n, "pl.nes0x.nesland"))
        assertFalse(s.ongoing)
        assertTrue(LearnedSource.SPORTS.accepts(s))
        assertFalse(LearnedSource.PROGRESS.accepts(s))
        val news = requireNotNull(LearnedSample.read(post(ongoing = false) { setContentTitle("News") }, "pl.nes0x.nesland"))
        assertFalse(LearnedSource.SPORTS.accepts(news))
        assertTrue(LearnedSource.CUSTOM.accepts(news))
    }

    @Test fun safeRegexExtractionAndTemplates() {
        val extract = LearnedTransform("([0-9]+) s", "Remaining {1} s")
        assertTrue(extract.valid())
        assertEquals("Remaining 42 s", extract.render("Time 42 s"))
        assertNull(extract.render("No timer"))
        assertFalse(LearnedTransform("(", "{0}").valid())
        assertFalse(LearnedTransform("a", "{2}").valid())
        assertFalse(LearnedTransform("(a)\\1", "{0}").valid())
        val configured = rule.copy(transform = extract)
        assertEquals(listOf(configured), LearnedSources.decode(LearnedSources.encode(listOf(configured))))
        assertTrue(LearnedSources.match(listOf(sample()), listOf(configured)).isEmpty())
    }

    @Test fun presetsOnlyExtractActualNotificationValues() {
        assertTrue(LearnedPreset.entries.all { it.transform.valid() })
        assertEquals("02 s", LearnedPreset.TIMER_SECONDS.transform.render("1:05:02 left"))
        assertEquals("72%", LearnedPreset.PERCENT.transform.render("Uploaded 72%"))
        assertEquals("4.1 km", LearnedPreset.DISTANCE.transform.render("Run 4.1 km"))
        assertNull(LearnedPreset.HEART_RATE.transform.render("Waiting"))
        assertEquals("37 °C", LearnedPreset.TEMPERATURE.transform.render("Battery 37 °C"))
    }

    @Test fun aNativeSourceSuppressesOnlyItsOwnFallback() {
        assertTrue(LearnedSources.fallbackAllowed("google_sports", setOf("timer")))
        assertFalse(LearnedSources.fallbackAllowed("timer", setOf("timer")))
        assertFalse(LearnedSources.fallbackAllowed("untrusted", emptySet()))
        assertFalse(LearnedSources.fallbackAllowed(null, emptySet()))
    }

    @Test fun oneOwnerPerPatternAndBoundedStorage() {
        val replacement = rule.copy(source = LearnedSource.PROGRESS, field = LearnedField.TITLE)
        assertEquals(listOf(replacement), LearnedSources.upsert(listOf(rule), replacement))
        assertNull(LearnedSources.upsert(emptyList(), rule.copy(pattern = pattern.copy(packageName = "not.google"))))
        val full = (1..LearnedSources.MAX_RULES).map { rule.copy(pattern = pattern.copy(channel = "channel$it")) }
        assertNull(LearnedSources.upsert(full, rule))
    }
    @Test fun customTrackingAllowsNonOngoingAndOptionalTextFilter() {
        val message = sample("Order is ready").copy(ongoing = false, pattern = pattern.copy(category = Notification.CATEGORY_MESSAGE))
        val custom = LearnedRule(LearnedSource.CUSTOM, message.pattern, matchingText = "order", name = "Delivery")
        assertTrue(custom.accepts(message))
        assertFalse(custom.accepts(message.copy(title = "Other")))
        assertFalse(custom.copy(ongoingOnly = true).accepts(message))
        assertTrue(LearnedSources.match(listOf(message), listOf(custom)).isNotEmpty())
        assertEquals(listOf(custom), LearnedSources.decode(LearnedSources.encode(listOf(custom))))
        assertTrue(LearnedSources.fallbackAllowed("notifications", setOf("notifications", "timer")))
    }

    @Test fun existingSpecializedRulesDoNotBroadenUntilExplicitSelection() {
        val ordinary = sample().copy(ongoing = false)
        val progress = rule.copy(source = LearnedSource.PROGRESS)
        assertFalse(progress.accepts(ordinary))
        assertTrue(progress.copy(allowOtherNotifications = true).accepts(ordinary))
        assertFalse(progress.copy(allowOtherNotifications = true).accepts(ordinary.copy(
            pattern = pattern.copy(channel = "other"))))
    }

    @Test fun suggestionsUseNotificationMetadata() {
        assertTrue(LearnedSource.PROGRESS.recommends(sample().copy(hasProgress = true)))
        assertFalse(LearnedSource.NAVIGATION.recommends(sample()))
        assertTrue(LearnedSource.NAVIGATION.recommends(sample().copy(
            pattern = pattern.copy(category = Notification.CATEGORY_NAVIGATION))))
    }
    @Test fun customFiltersDoNotReplaceEachOtherOrNativeFallbacks() {
        val any = LearnedRule(LearnedSource.CUSTOM, pattern)
        val match = any.copy(matchingText = "Paris")
        val other = any.copy(matchingText = "London")
        val rules = requireNotNull(LearnedSources.upsert(listOf(rule, any, match), other))
        assertEquals(4, rules.size)
        assertEquals(rules, LearnedSources.decode(LearnedSources.encode(rules)))
        assertEquals(listOf(rule, match), LearnedSources.match(listOf(sample("Paris")), rules).map { it.rule })
        assertEquals(listOf(rule, other), LearnedSources.match(listOf(sample("London")), rules).map { it.rule })
        assertEquals(4, LearnedSources.upsert(rules, match.copy(matchingText = "PARIS"))?.size)
    }

    @Test fun customAppearanceRoundTripsAndExistingRulesKeepDefaultTap() {
        val custom = LearnedRule(LearnedSource.CUSTOM, pattern)
        assertFalse(custom.opensNotification)
        assertEquals(LearnedIcon.DEFAULT.drawable, custom.iconRes)
        val configured = custom.copy(customIcon = LearnedIcon.SPORTS, openNotificationOnTap = true)
        val restored = LearnedSources.decode(LearnedSources.encode(listOf(configured))).single()
        assertEquals(configured, restored)
        assertEquals(LearnedIcon.SPORTS.drawable, restored.iconRes)
        assertTrue(restored.canOpen(sample()))
        assertFalse(restored.copy(enabled = false).canOpen(sample()))
        assertFalse(restored.copy(matchingText = "unmatched").canOpen(sample()))
        assertFalse(restored.canOpen(sample().copy(pattern = pattern.copy(channel = "other"))))
        val legacy = LearnedSources.encode(listOf(custom))
            .replace(",\"customIcon\":\"DEFAULT\"", "")
            .replace(",\"openNotificationOnTap\":false", "")
        assertEquals(custom, LearnedSources.decode(legacy).single())
        assertEquals(LearnedIcon.DEFAULT, LearnedSources.decode(
            LearnedSources.encode(listOf(configured)).replace("SPORTS", "UNKNOWN_ICON")
        ).single().customIcon)
    }

    @Test fun nativeFallbacksCannotAcquireCustomAppearanceOrTapThroughStorage() {
        val altered = rule.copy(customIcon = LearnedIcon.MUSIC, openNotificationOnTap = true)
        assertFalse(altered.valid())
        assertFalse(altered.opensNotification)
        assertFalse(altered.canOpen(sample()))
        assertEquals(rule.source.icon, altered.iconRes)
        val raw = LearnedSources.encode(listOf(rule)).replace("\"enabled\":true",
            "\"enabled\":true,\"customIcon\":\"MUSIC\",\"openNotificationOnTap\":true")
        assertEquals(rule, LearnedSources.decode(raw).single())
    }

    @Test fun previewUsesTheMatchingExampleAndNeverSubstitutesAnExplicitSelection() {
        val edited = LearnedRule(LearnedSource.CUSTOM, pattern, matchingText = "order",
            transform = LearnedTransform("([0-9]+) s", "{1}"))
        val selected = sample("Order", "ready in 15 s", "older")
        val unrelated = sample("Order", "accepted", "newer")
        val samples = listOf(unrelated, selected)
        assertEquals(selected, LearnedSources.previewSample(samples, edited, null))
        assertEquals(unrelated, LearnedSources.previewSample(samples, edited, "newer"))
        assertNull(LearnedSources.previewSample(samples, edited, "removed"))
    }

    @Test fun latestEligibleNotificationWinsPerRuleWithSpecificFiltersFirst() {
        val custom = LearnedRule(LearnedSource.CUSTOM, pattern, customIcon = LearnedIcon.DOWNLOAD)
        val specific = custom.copy(matchingText = "London", transform = LearnedPreset.PERCENT.transform)
        val older = sample("London", "41%", "older")
        val current = sample("London", "75%", "current").copy(postTime = 3)
        val another = sample("London", "Finished", "missing").copy(postTime = 2)
        val matches = LearnedSources.visibleMatches(listOf(older, current, another), listOf(custom, specific), false)
        assertEquals(listOf(current, another), matches.map { it.sample })
        assertEquals(listOf("75%", "London · Finished"), matches.map { it.text })
        assertEquals(listOf(specific, custom), matches.map { it.rule })
        assertEquals(LearnedIcon.DOWNLOAD.drawable, matches.first().rule.iconRes)
    }

    @Test fun recorderPreferenceReevaluatesTheSameRuleWithoutAnotherNotification() {
        val timer = rule.copy(source = LearnedSource.TIMER)
        val recorder = sample(key = "recorder").copy(screenRecording = true, postTime = 2)
        val clock = sample(key = "clock")
        val samples = listOf(clock, recorder)
        assertEquals(recorder, LearnedSources.visibleMatches(samples, listOf(timer), true).single().sample)
        assertEquals(clock, LearnedSources.visibleMatches(samples, listOf(timer), false).single().sample)
    }

    @Test fun oversizedCaptureReferencesAreInvalidAndCapturedTextRemainsLiteral() {
        assertFalse(LearnedTransform("(a)", "{1000}").valid())
        assertFalse(LearnedTransform("(a)", "{999999999999999999999}").valid())
        assertEquals("$1 {0}", LearnedTransform("(.+)", "{1}").render("$1 {0}"))
        assertEquals("12", LearnedTransform("([0-9]+)( s)?", "{1}{2}").render("12"))
    }
}
