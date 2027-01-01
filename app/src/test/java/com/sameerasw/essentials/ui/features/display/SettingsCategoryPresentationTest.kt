package com.sameerasw.essentials.ui.features.display

import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.SettingsCategoryPresentation

class SettingsCategoryPresentationTest {
    @Test
    fun pageAndSheetUseDifferentDirectionAndAccessibilityIndicators() {
        assertEquals(R.drawable.rounded_keyboard_arrow_up_24, SettingsCategoryPresentation.Sheet.indicatorIconRes)
        assertEquals(R.drawable.rounded_chevron_right_24, SettingsCategoryPresentation.Page.indicatorIconRes)
        assertNotEquals(SettingsCategoryPresentation.Sheet.indicatorDescriptionRes, SettingsCategoryPresentation.Page.indicatorDescriptionRes)
        assertEquals(SettingsCategoryPresentation.Sheet, IslandPlacementCategory.Size.presentation)
        assertEquals(SettingsCategoryPresentation.Page, IslandBriefCategory.Header.presentation)
    }
}
