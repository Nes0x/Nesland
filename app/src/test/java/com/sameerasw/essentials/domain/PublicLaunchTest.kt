package com.sameerasw.essentials.domain

import android.content.Context
import android.net.Uri
import com.sameerasw.essentials.ui.activities.BubbleWebActivity
import android.content.pm.PackageManager
import org.xmlpull.v1.XmlPullParser
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.ui.state.WhatsNewState
import com.sameerasw.essentials.domain.registry.WhatsNewRegistry
import com.sameerasw.essentials.domain.registry.WhatsNewSummaryKind
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PublicLaunchTest {
    @Test fun firstLaunchWaitsForDismissalAndDoesNotPaintPrivateRevisions() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = app.getSharedPreferences("nesland_whats_new", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        WhatsNewState.init(app)
        assertFalse(WhatsNewState.enabled)
        val welcome = WhatsNewState.pendingSummary(app)
        assertEquals(WhatsNewSummaryKind.WELCOME, welcome.kind)
        assertEquals(WhatsNewRegistry.launchSummary, welcome.notes)
        assertTrue(welcome.notes.any { it.title == R.string.welcome_customization_title })
        assertTrue(welcome.notes.any { it.title == R.string.welcome_feature_migration_title })
        assertTrue(welcome.notes.any { it.title == R.string.launch_automation_title })
        assertFalse(welcome.notes.any { it.title == R.string.welcome_update_title })
        WhatsNewState.clearAll(app)
        WhatsNewState.init(app)
        assertEquals(welcome, WhatsNewState.pendingSummary(app))
        val replay = WhatsNewState.replaySummary(app)
        assertEquals(WhatsNewSummaryKind.UPDATE, replay.kind)
        assertEquals(WhatsNewRegistry.latestSummary, replay.notes)
        assertEquals(welcome, WhatsNewState.pendingSummary(app))
        WhatsNewState.markSummaryRead(app)
        WhatsNewState.init(app)
        assertEquals(WhatsNewSummaryKind.UPDATE, WhatsNewState.pendingSummary(app).kind)
        assertTrue(WhatsNewState.pendingSummary(app).notes.isEmpty())
    }

    @Test fun upgradingBeforeDismissingTheFirstSheetShowsTheCurrentRelease() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = app.getSharedPreferences("nesland_whats_new", Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("acknowledged_revision", 56).commit()
        WhatsNewState.init(app)
        WhatsNewState.clearAll(app)
        val update = WhatsNewState.pendingSummary(app)
        assertEquals(WhatsNewSummaryKind.UPDATE, update.kind)
        assertEquals(WhatsNewRegistry.latestSummary, update.notes)
        WhatsNewState.markSummaryRead(app)
        assertTrue(WhatsNewState.pendingSummary(app).notes.isEmpty())
    }

    @Test fun upgradeFromBaselineKeepsHighlightsSeparateFromSummaryDismissal() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = app.getSharedPreferences("nesland_whats_new", Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("summary_read_revision", 52).apply()
        WhatsNewState.init(app)
        assertTrue(WhatsNewState.isNewSetting("Island", "island_show_notifications"))
        assertTrue(WhatsNewState.isNewFeature("Tools"))
        val update = WhatsNewState.pendingSummary(app)
        assertEquals(WhatsNewSummaryKind.UPDATE, update.kind)
        assertEquals(WhatsNewRegistry.latestSummary, update.notes)
        assertFalse(update.notes.any { it.title == R.string.welcome_update_title })
        assertFalse(update.notes.any { it.title == R.string.welcome_customization_title })
        WhatsNewState.markSummaryRead(app)
        assertTrue(WhatsNewState.enabled)
        WhatsNewState.clearAll(app)
        assertFalse(WhatsNewState.enabled)
    }

    @Test fun showHighlightsPreferenceHidesDockAndRowsWithoutAcknowledgingChanges() {
        val app = RuntimeEnvironment.getApplication()
        val prefs = app.getSharedPreferences("nesland_whats_new", Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("acknowledged_revision", 57).putInt("summary_read_revision", 57).commit()
        WhatsNewState.init(app)
        val unread = WhatsNewState.pendingSummary(app)
        assertTrue(WhatsNewState.isNewFeature("Island"))
        assertTrue(WhatsNewState.isNewSetting("Island visuals", "island_animation_style"))
        WhatsNewState.setShowHighlights(app, false)
        assertFalse(WhatsNewState.enabled)
        assertFalse(WhatsNewState.isNewFeature("Island"))
        assertFalse(WhatsNewState.isNewSetting("Island visuals", "island_animation_style"))
        assertEquals(unread, WhatsNewState.pendingSummary(app))
        WhatsNewState.init(app)
        assertFalse(WhatsNewState.showHighlights)
        WhatsNewState.setShowHighlights(app, true)
        assertTrue(WhatsNewState.isNewFeature("Island"))
        WhatsNewState.clearAll(app)
        assertFalse(WhatsNewState.enabled)
    }

    @Test fun retiredPreferencesStayOutOfBackupsWhileIslandVisualsRemain() {
        listOf("use_blur", "app_blur_scale", "app_light_edge_effect", "whats_new_defaulted_release").forEach {
            assertFalse(SettingsRepository.isBackupKey(it))
        }
        assertTrue(SettingsRepository.isBackupKey(SettingsRepository.KEY_ISLAND_PROGRESSIVE_BLUR_STRENGTH))
        assertTrue(SettingsRepository.isBackupKey(SettingsRepository.KEY_ISLAND_BACKDROP_BLUR))
    }

    @Test fun webPreviewOnlyForwardsBrowsableDestinations() {
        for (scheme in listOf("content", "file", "javascript", "data", "android.resource")) {
            assertNull(BubbleWebActivity.externalLink(Uri.parse("$scheme://example")))
        }
        val link = requireNotNull(BubbleWebActivity.externalLink(Uri.parse("mailto:hello@example.org")))
        assertNull(link.component)
        assertNull(link.extras)
        assertEquals(0, link.flags)
        assertTrue(link.hasCategory(android.content.Intent.CATEGORY_BROWSABLE))
    }

    @Test fun rejectedDownloadsDoNotStartWorkOrChangeProgress() {
        val app = RuntimeEnvironment.getApplication()
        val downloader = com.sameerasw.essentials.utils.ApkDownload
        assertNull(downloader.start(app, "https://example.org/Nesland-2.0.0.apk", "2.0.0"))
        assertNull(downloader.start(app, "https://github.com/Nes0x/Nesland/releases/download/v0.1.0/Nesland-0.1.0.apk", "0.1.0"))
        assertNull(downloader.progress.value)
    }

    @Test fun fileProviderDeclaresOnlyDedicatedShareDirectories() {
        val app = RuntimeEnvironment.getApplication()
        val provider = requireNotNull(app.packageManager.resolveContentProvider(
            app.packageName + ".fileprovider", PackageManager.GET_META_DATA,
        ))
        assertFalse(provider.exported)
        assertTrue(provider.grantUriPermissions)
        assertEquals(R.xml.file_paths, provider.metaData.getInt("android.support.FILE_PROVIDER_PATHS"))

        val paths = mutableMapOf<String, String>()
        app.resources.getXml(R.xml.file_paths).use { xml ->
            while (xml.next() != XmlPullParser.END_DOCUMENT) {
                if (xml.eventType != XmlPullParser.START_TAG || xml.name == "paths") continue
                assertEquals("cache-path", xml.name)
                val name = requireNotNull(xml.getAttributeValue(null, "name"))
                val path = requireNotNull(xml.getAttributeValue(null, "path"))
                assertNull(paths.put(name, path))
            }
        }
        assertEquals(mapOf(
            "configs" to "configs/", "reports" to "crash_report_shares/",
            "tasker" to "tasker-migration/", "updates" to "updates/",
        ), paths)
    }
}
