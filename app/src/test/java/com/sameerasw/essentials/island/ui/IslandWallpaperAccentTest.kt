package com.sameerasw.essentials.island.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class IslandWallpaperAccentTest {
    private val wallpaper = Color(0xFFA8DEB0)
    private val changedWallpaper = Color(0xFFFFC989)
    private val content = Color(0xFF80CDFF)
    private val fixed = Color(0xFFFFAABB)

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
