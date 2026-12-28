package com.sameerasw.essentials.ui.core.sheets

import com.sameerasw.essentials.domain.model.AppSelection
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSelectionPolicyTest {
    @Test
    fun inversionChangesOnlyVisibleEligibleRows() {
        val apps = listOf(AppSelection("shown.on", true), AppSelection("shown.off", false),
            AppSelection("hidden.system", false), AppSelection("excluded", true))
        assertEquals(
            listOf(AppSelection("shown.on", false), AppSelection("shown.off", true),
                AppSelection("hidden.system", false), AppSelection("excluded", true)),
            invertVisibleAppSelections(apps, setOf("shown.on", "shown.off")),
        )
    }
}
