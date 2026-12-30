package com.sameerasw.essentials.island

import android.accessibilityservice.AccessibilityService
import android.app.Application
import android.app.KeyguardManager
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.nfc.NfcManager
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserManager
import android.view.accessibility.AccessibilityEvent
import com.google.gson.JsonPrimitive
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.configshare.SharedSettingSchema
import com.sameerasw.essentials.domain.model.NfcTap
import com.sameerasw.essentials.island.model.IslandPluginContext
import com.sameerasw.essentials.island.model.IslandPriorityEntries
import com.sameerasw.essentials.island.model.IslandStage
import com.sameerasw.essentials.island.plugins.indicators.NfcPlugin
import com.sameerasw.essentials.island.plugins.indicators.OtherProfileLookup
import com.sameerasw.essentials.ui.features.display.IslandSourceAvailability
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNfcAdapter
import org.robolectric.shadows.ShadowUserManager.UserState
import pl.nes0x.nesland.integration.automation.app.AppAutomationCatalog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class IslandIndicatorsTest {
    private val app get() = RuntimeEnvironment.getApplication()

    class Host : AccessibilityService() {
        override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
        override fun onInterrupt() {}
    }

    @Test fun nfcFollowsActualStateAtStartAndOnEveryBroadcastOnlyWhileEnabled() {
        shadowOf(app.packageManager).setSystemFeature(PackageManager.FEATURE_NFC, true)
        ShadowNfcAdapter.setNfcHardwareExists(true)
        val service = Robolectric.buildService(Host::class.java).create()
        val adapter = requireNotNull(service.get().getSystemService(NfcManager::class.java)?.defaultAdapter)
        val prefs = SettingsRepository(app)
        val scope = MainScope()
        val plugin = NfcPlugin()
        fun broadcast() {
            app.sendBroadcast(Intent(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED)
                .putExtra(NfcAdapter.EXTRA_ADAPTER_STATE, NfcAdapter.STATE_ON))
            shadowOf(Looper.getMainLooper()).idle()
        }
        try {
            shadowOf(adapter).setEnabled(true)
            plugin.start(IslandPluginContext(service.get(), prefs, scope, Handler(Looper.getMainLooper()),
                {}, { false }, { IslandStage.Compact }, { null }))
            assertTrue(plugin.items.value.isEmpty())
            prefs.setIslandShowNfcEnabled(true)
            plugin.refresh()
            assertEquals("nfc", plugin.items.value.single().key)
            shadowOf(adapter).setEnabled(false)
            broadcast()
            assertTrue(plugin.items.value.isEmpty())
            shadowOf(adapter).setEnabled(true)
            broadcast()
            assertNotNull(plugin.items.value.single().onOpen)
            assertTrue(plugin.items.value.single().interactions.openOnTap)
            assertEquals(NfcTap.SETTINGS, prefs.nfcTap())
            prefs.setNfcTap(NfcTap.DISABLE)
            plugin.refresh()
            val item = plugin.items.value.single()
            assertFalse(item.interactions.openOnTap)
            val keyguard = shadowOf(requireNotNull(app.getSystemService(KeyguardManager::class.java)))
            keyguard.setKeyguardLocked(true)
            assertEquals(true, item.interactions.onTap?.invoke())
            assertNull(shadowOf(app).nextStartedActivity)
            assertTrue(adapter.isEnabled)
            keyguard.setKeyguardLocked(false)
            item.onOpen?.invoke()
            assertEquals(android.provider.Settings.ACTION_NFC_SETTINGS, shadowOf(app).nextStartedActivity.action)
            assertTrue(adapter.isEnabled)
            assertFalse(SettingsRepository.isBackupKey(NfcTap.KEY))
            assertNull(AppAutomationCatalog.find(NfcTap.KEY))
            prefs.setIslandShowNfcEnabled(false)
            plugin.refresh()
            broadcast()
            assertTrue(plugin.items.value.isEmpty())
        } finally {
            plugin.stop()
            scope.cancel()
            service.destroy()
        }
    }

    @Test fun profileNeedsAnActiveOtherCopyAndNoCurrentCopy() {
        val users = requireNotNull(app.getSystemService(UserManager::class.java))
        val apps = requireNotNull(app.getSystemService(LauncherApps::class.java))
        val remote = "example.only.in.work"
        assertFalse(OtherProfileLookup.matches(app, remote))
        shadowOf(users).addProfile(0, 10, "Other", 0)
        val profile = users.userProfiles.first { it != Process.myUserHandle() }
        shadowOf(apps).addEnabledPackage(profile, remote)
        shadowOf(apps).addEnabledPackage(profile, app.packageName)
        shadowOf(users).setUserState(profile, UserState.STATE_RUNNING_LOCKED)
        assertFalse(OtherProfileLookup.matches(app, remote))
        shadowOf(users).setUserState(profile, UserState.STATE_RUNNING_UNLOCKED)
        assertTrue(OtherProfileLookup.matches(app, remote))
        assertFalse(OtherProfileLookup.matches(app, app.packageName))
        assertFalse(OtherProfileLookup.matches(app, "missing.app"))
    }

    @Test fun optionalSourcesStayOffAndCanBeSavedAndReorderedIndependently() {
        val prefs = SettingsRepository(app)
        val ids = listOf("nfc", "other_profile", "google_sports")
        assertTrue(IslandSourceAvailability.configured(prefs).intersect(ids.toSet()).isEmpty())
        ids.forEach { id ->
            val key = "island_show_$id"
            assertNotNull(AppAutomationCatalog.find(key))
            assertEquals(true, SharedSettingSchema.clean(key, JsonPrimitive(true)))
            assertEquals(false, SharedSettingSchema.clean("island_bubble_$id", JsonPrimitive(false)))
        }
        assertEquals(SettingsRepository.ISLAND_LOCK_UNLOCKED, prefs.getIslandLockMode("google_sports"))
        val order = IslandPriorityEntries.normalize(listOf("timer", "media", "time"))
        assertTrue(order.containsAll(ids))
        assertEquals(listOf("timer", "media", "time"), order.filter { it in setOf("timer", "media", "time") })
        prefs.setIslandShowOtherProfileEnabled(true)
        prefs.setIslandShowGoogleSportsEnabled(true)
        val configured = IslandSourceAvailability.configured(SettingsRepository(app))
        assertEquals(setOf("other_profile", "google_sports"), configured.intersect(ids.toSet()))
        val unavailable = IslandSourceAvailability.prerequisites(app, prefs, false).copy(notificationAccess = false)
        assertFalse("google_sports" in IslandSourceAvailability.active(configured, unavailable))
        assertTrue("google_sports" in IslandSourceAvailability.active(configured, unavailable.copy(notificationAccess = true)))
    }
}
