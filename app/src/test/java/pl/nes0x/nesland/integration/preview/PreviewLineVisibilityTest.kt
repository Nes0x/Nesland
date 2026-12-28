package pl.nes0x.nesland.integration.preview

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewLineVisibilityTest {
    @Test
    fun lineIsHiddenOnlyWhenDisabled() {
        assertFalse(previewLineVisible(mapOf("line_visible" to "false")))
        assertTrue(previewLineVisible(mapOf("line_visible" to "true")))
        assertTrue(previewLineVisible(emptyMap()))
    }
}
