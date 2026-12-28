package com.sameerasw.essentials.ui.features.display

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.integration.preview.NeslandCompactPreview

@RunWith(AndroidJUnit4::class)
class NativeEmptyCompactPreviewTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun onlyAnEmptyEnabledCompactDraftUsesThePlaceholder() {
        val fields = mutableStateOf(mapOf("line_visible" to "false"))
        compose.setContent {
            EssentialsTheme(darkTheme = false) {
                Box(Modifier.width(320.dp)) {
                    NeslandCompactPreview("item", fields.value)
                }
            }
        }
        val dot = compose.onNodeWithTag("empty_compact_preview_dot")
        dot.assertIsDisplayed()
        compose.runOnIdle { fields.value = fields.value + ("text" to "Test") }
        dot.assertDoesNotExist()
        compose.runOnIdle { fields.value = mapOf("line_visible" to "false", "compact_visible" to "false") }
        dot.assertDoesNotExist()
    }
}
