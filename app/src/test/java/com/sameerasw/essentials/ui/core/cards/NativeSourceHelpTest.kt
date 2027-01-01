package com.sameerasw.essentials.ui.core.cards

import com.sameerasw.essentials.domain.registry.islandSourceLabels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeSourceHelpTest {
    @Test
    fun builtinSourcesHaveDistinctHelpResources() {
        assertTrue(islandSourceLabels.size > 20)
        assertTrue(islandSourceLabels.values.all { it.help != 0 && it.help != it.title })
        assertEquals(islandSourceLabels.size, islandSourceLabels.values.map { it.help }.distinct().size)
    }
}
