package com.sameerasw.essentials.domain

import android.app.Application
import android.content.Context
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandIconColorMode
import com.sameerasw.essentials.island.model.IslandWallpaperTone
import pl.nes0x.nesland.playground.IslandRenderSettings
import pl.nes0x.nesland.playground.IslandPlayground
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pl.nes0x.nesland.integration.automation.app.AppAutomationCatalog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class IslandIconColorSelectionTest {
    @Test fun wallpaperRoleIsIndependentOfModeAndAvailableToAutomationAndPlayground() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        val repo = SettingsRepository(app)
        val key = SettingsRepository.KEY_ISLAND_WALLPAPER_TONE
        assertEquals(IslandWallpaperTone.Primary, repo.getIslandWallpaperTone())
        val setting = requireNotNull(AppAutomationCatalog.find(key))
        assertEquals("secondary", setting.write(app, "secondary"))
        repo.setIslandIconColorSelection("wallpaper")
        repo.setIslandIconColorSelection("custom")
        repo.setIslandIconColorSelection("dynamic")
        assertEquals(IslandWallpaperTone.Secondary, SettingsRepository(app).getIslandWallpaperTone())
        assertTrue(SettingsRepository.isBackupKey(key))
        assertTrue(IslandRenderSettings.accepts(key))
        val editor = SettingsRepository.islandEditor(app)
        val renderer = SettingsRepository.islandRenderer(app, IslandRenderSettings::accepts)
        IslandPlayground.start()
        try {
            editor.setIslandWallpaperTone("tertiary")
            assertEquals(IslandWallpaperTone.Tertiary, renderer.getIslandWallpaperTone())
            assertEquals(IslandWallpaperTone.Secondary, repo.getIslandWallpaperTone())
        } finally {
            IslandPlayground.stop()
        }
        assertEquals(IslandWallpaperTone.Secondary, renderer.getIslandWallpaperTone())
    }

    @Test fun bothContentFallbacksSurviveAutomationAndReopeningBetweenFixedPalettes() {
        val app = RuntimeEnvironment.getApplication()
        val repo = SettingsRepository(app)
        val setting = requireNotNull(AppAutomationCatalog.find(SettingsRepository.KEY_ISLAND_ICON_COLOR_MODE))
        for (fallback in listOf(false, true)) {
            app.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
            repo.putBoolean(SettingsRepository.KEY_ISLAND_ICON_MATERIAL_YOU, fallback)
            setting.write(app, if (fallback) "wallpaper" else "custom")
            setting.write(app, if (fallback) "custom" else "wallpaper")
            val reopened = SettingsRepository(app)
            assertEquals(fallback, reopened.getBoolean(SettingsRepository.KEY_ISLAND_ICON_COLOR_FALLBACK, !fallback))
            setting.write(app, "dynamic")
            assertEquals(fallback, reopened.getBoolean(SettingsRepository.KEY_ISLAND_ICON_MATERIAL_YOU, !fallback))
        }
        assertTrue(SettingsRepository.isBackupKey(SettingsRepository.KEY_ISLAND_ICON_COLOR_FALLBACK))
    }

    @Test fun legacyChoicesRemainIntactAndWallpaperSelectionWritesBothFields() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        val repo = SettingsRepository(app)
        val mode = SettingsRepository.KEY_ISLAND_ICON_COLOR_MODE
        val material = SettingsRepository.KEY_ISLAND_ICON_MATERIAL_YOU
        assertEquals(IslandIconColorMode.Wallpaper.wire, repo.getIslandIconColorSelection())
        repo.putBoolean(material, true)
        assertEquals(IslandIconColorMode.Dynamic.wire, repo.getIslandIconColorSelection())
        repo.setIslandWallpaperTone("automatic")
        assertEquals(IslandWallpaperTone.Automatic, repo.getIslandWallpaperTone())
        repo.putString(mode, "custom")
        repo.putBoolean(material, true)
        assertEquals("wallpaper", repo.getIslandIconColorSelection())
        repo.putBoolean(material, false)
        assertEquals("custom", repo.getIslandIconColorSelection())
        repo.setIslandIconColorSelection("wallpaper")
        assertEquals("custom", repo.getString(mode))
        assertTrue(repo.getBoolean(material))
        repo.setIslandIconColorSelection("dynamic")
        assertEquals("dynamic", repo.getIslandIconColorSelection())
        repo.setIslandIconColorSelection("custom")
        assertFalse(repo.getBoolean(material))
        assertEquals("custom", repo.getIslandIconColorSelection())
        val setting = requireNotNull(AppAutomationCatalog.find(mode))
        assertTrue(material in setting.preferenceKeys)
        assertEquals("wallpaper", setting.write(app, "wallpaper"))
        assertEquals("custom", setting.write(app, "custom"))
        assertTrue(AppAutomationCatalog.changedByPreference(material).any { it.id == mode })
    }
}
