package com.sameerasw.essentials.domain.registry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingSearchTextTest {
    @Test fun `Polish setting names match searches without diacritics`() {
        assertEquals("pokaż ładowanie".let(::normalizeSettingSearch), normalizeSettingSearch(" POKAZ LADOWANIE "))
        assertTrue(normalizeSettingSearch("Włącz wyspę").contains(normalizeSettingSearch("wlacz")))
    }
}
