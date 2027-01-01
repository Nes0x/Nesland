package com.sameerasw.essentials.ui.features.display

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandSettingsCategoryGate

@RunWith(AndroidJUnit4::class)
class IslandHapticsCategoryGateTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun masterRemainsOnIndexAndChildAccessRemainsGated() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        var route by mutableStateOf<String?>(null)
        var available by mutableStateOf(true)
        compose.setContent {
            MaterialTheme {
                NeslandSettingsCategoryGate(
                    categories = IslandHapticsCategory.entries,
                    featureId = ISLAND_HAPTICS_FEATURE_ID,
                    highlightSetting = route,
                    canConfigure = available,
                    master = { Text("Master") },
                ) { Text("Haptic controls") }
            }
        }
        compose.onNodeWithText("Master").assertExists()
        compose.onNodeWithText("Haptic controls").assertExists()
        compose.runOnIdle { route = IslandHapticsCategory.Elements.key }
        compose.onNodeWithText("Master").assertDoesNotExist()
        compose.onNodeWithText("Haptic controls").assertExists()
        compose.runOnIdle { available = false }
        compose.onNodeWithText("Master").assertDoesNotExist()
        compose.onNodeWithText("Haptic controls").assertDoesNotExist()
        compose.onNodeWithText(app.getString(R.string.settings_category_open_parent)).assertExists()
    }
}
