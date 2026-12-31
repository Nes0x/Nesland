package com.sameerasw.essentials.island.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.darkColorScheme
import com.sameerasw.essentials.island.model.IslandWallpaperTone
import org.junit.Assert.assertEquals
import org.junit.Test

class IslandWallpaperAccentTest {
    private val wallpaper = Color(0xFFA8DEB0)
    private val changedWallpaper = Color(0xFFFFC989)
    private val content = Color(0xFF80CDFF)
    private val fixed = Color(0xFFFFAABB)

    @Test fun explicitRolesFollowSystemPaletteAndPreserveAutomaticWallpaperSelection() {
        val theme = darkColorScheme(primary = Color.Red, secondary = Color.Green, tertiary = Color.Blue,
            onSurfaceVariant = Color.Gray)
        val sample = WallpaperColorSample(0xFFFFC989.toInt(), 0xFFA8DEB0.toInt(), 0xFF80CDFF.toInt())
        val palette = islandWallpaperPalette(sample, theme, hasDynamicTheme = true)
        assertEquals(changedWallpaper, palette.color(IslandWallpaperTone.Automatic))
        assertEquals(Color.Red, palette.color(IslandWallpaperTone.Primary))
        assertEquals(Color.Green, palette.color(IslandWallpaperTone.Secondary))
        assertEquals(Color.Blue, palette.color(IslandWallpaperTone.Tertiary))
        assertEquals(Color.Gray, palette.color(IslandWallpaperTone.Neutral))
        val next = islandWallpaperPalette(sample, theme.copy(secondary = Color.Yellow), hasDynamicTheme = true)
        assertEquals(Color.Yellow, next.color(IslandWallpaperTone.Secondary))
    }

    @Test fun olderAndroidUsesAvailableWallpaperRolesAndHonestFallbacks() {
        val theme = darkColorScheme(tertiary = Color.Blue)
        val sample = WallpaperColorSample(0xFFFFC989.toInt(), 0xFFA8DEB0.toInt(), null)
        val palette = islandWallpaperPalette(sample, theme, hasDynamicTheme = false)
        assertEquals(changedWallpaper, palette.color(IslandWallpaperTone.Primary))
        assertEquals(wallpaper, palette.color(IslandWallpaperTone.Secondary))
        assertEquals(Color.Blue, palette.color(IslandWallpaperTone.Tertiary))
        assertEquals(IslandWallpaperTone.Automatic, IslandWallpaperTone.fromStored("unknown"))
        assertEquals(IslandWallpaperTone.Automatic, IslandWallpaperTone.fromStored(null))
    }

    @Test fun wallpaperPaletteIgnoresActiveItemAndRespondsToNewColors() {
        val spec = IslandLayoutSpec(iconDynamic = false, iconMaterialYou = true)
        assertEquals(wallpaper, resolveIslandIconColor(spec, wallpaper, content))
        assertEquals(changedWallpaper, resolveIslandIconColor(spec, changedWallpaper, content))
        assertEquals(wallpaper, resolveIslandSourceAccent(spec.iconDynamic, content, wallpaper))
    }

    @Test fun dynamicModeRetainsContentAndItsSelectedFallback() {
        val spec = IslandLayoutSpec(iconDynamic = true, iconMaterialYou = true)
        assertEquals(content, resolveIslandIconColor(spec, wallpaper, content))
        assertEquals(wallpaper, resolveIslandIconColor(spec, wallpaper, null))
        assertEquals(Color.White, resolveIslandIconColor(spec.copy(iconMaterialYou = false), wallpaper, null))
        assertEquals(content, resolveIslandSourceAccent(spec.iconDynamic, content, wallpaper))
    }

    @Test fun customPaletteDoesNotFollowWallpaperOrContent() {
        val spec = IslandLayoutSpec(iconDynamic = false, iconMaterialYou = false, iconColorCustom = fixed)
        assertEquals(fixed, resolveIslandIconColor(spec, changedWallpaper, content))
        assertEquals(fixed, resolveIslandSourceAccent(spec.iconDynamic, content, fixed))
    }
}
