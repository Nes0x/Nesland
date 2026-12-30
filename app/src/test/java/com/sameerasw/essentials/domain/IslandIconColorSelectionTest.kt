package com.sameerasw.essentials.domain

import android.app.Application
import android.content.Context
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandIconColorMode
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
    @Test fun legacyChoicesRemainIntactAndWallpaperSelectionWritesBothFields() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        val repo = SettingsRepository(app)
        val mode = SettingsRepository.KEY_ISLAND_ICON_COLOR_MODE
        val material = SettingsRepository.KEY_ISLAND_ICON_MATERIAL_YOU
        assertEquals(IslandIconColorMode.Dynamic.wire, repo.getIslandIconColorSelection())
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
