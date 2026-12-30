package com.sameerasw.essentials.utils

import android.app.Application
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.provider.AlarmClock
import com.google.gson.JsonPrimitive
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.configshare.SharedSettingSchema
import com.sameerasw.essentials.domain.registry.WhatsNewRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import pl.nes0x.nesland.integration.automation.app.AppAutomationCatalog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ClockLauncherTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val google = "com.google.android.deskclock"
    private val samsung = "com.sec.android.app.clockpackage"

    private fun registerClock(pkg: String, exported: Boolean = true) {
        val resolveInfo = ResolveInfo().apply {
            isDefault = true
            activityInfo = ActivityInfo().apply {
                packageName = pkg
                name = "$pkg.Clock"
                this.exported = exported
                enabled = true
                applicationInfo = ApplicationInfo().apply {
                    packageName = pkg
                    enabled = true
                    nonLocalizedLabel = pkg
                }
            }
        }
        val pm = shadowOf(context.packageManager)
        pm.addResolveInfoForIntent(Intent(AlarmClock.ACTION_SHOW_ALARMS), resolveInfo)
        pm.addResolveInfoForIntent(Intent(AlarmClock.ACTION_SHOW_ALARMS).setPackage(pkg), resolveInfo)
    }

    @Test fun defaultDoesNotForceSamsungAndExplicitGoogleWorks() {
        registerClock(samsung)
        registerClock(google)
        assertEquals(setOf(samsung, google), ClockLauncher.availableApps(context).map { it.packageName }.toSet())
        assertNull(ClockLauncher.intent(context).`package`)
        val settings = SettingsRepository(context)
        settings.setIslandClockApp(google)
        val chosen = ClockLauncher.intent(context)
        assertEquals(AlarmClock.ACTION_SHOW_ALARMS, chosen.action)
        assertEquals(google, chosen.`package`)
        assertEquals(google, SettingsRepository(context).getIslandClockApp())
        settings.setIslandClockApp(ClockAppPreference.SYSTEM)
        assertNull(ClockLauncher.intent(context).`package`)
    }

    @Test fun missingOrNonExportedClockFallsBackWithoutLosingPreference() {
        val settings = SettingsRepository(context)
        settings.setIslandClockApp(google)
        assertNull(ClockLauncher.intent(context).`package`)
        assertEquals(google, settings.getIslandClockApp())
        registerClock(google, exported = false)
        assertFalse(ClockLauncher.isAvailable(context, google))
        assertTrue(ClockLauncher.availableApps(context).none { it.packageName == google })
        assertNull(ClockLauncher.intent(context).`package`)
    }

    @Test fun inputIsBoundedAndSharedSettingsAndAutomationUseSameValidation() {
        val key = ClockAppPreference.KEY
        assertEquals(google, SharedSettingSchema.clean(key, JsonPrimitive(google)))
        assertEquals("system", SharedSettingSchema.clean(key, JsonPrimitive("system")))
        assertNull(SharedSettingSchema.clean(key, JsonPrimitive("https://example.com")))
        assertNull(SharedSettingSchema.clean(key, JsonPrimitive("%clock")))
        assertEquals(ClockAppPreference.SYSTEM, ClockAppPreference.normalize("invalid value"))
        val automation = AppAutomationCatalog.find(key)!!
        assertEquals(google, automation.normalize(google))
        assertTrue(SettingsRepository.isBackupKey(key))
        assertTrue(WhatsNewRegistry.matchesSetting(WhatsNewRegistry.highlightsAfter(63), WhatsNewRegistry.ISLAND, ClockAppPreference.HIGHLIGHT))
    }
}
