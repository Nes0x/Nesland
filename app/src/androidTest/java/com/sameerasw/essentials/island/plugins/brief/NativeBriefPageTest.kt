package com.sameerasw.essentials.island.plugins.brief

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeBriefPageTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun pageTracksContentHeightAndRespectsAvailableSpace() {
        val contentHeight = mutableStateOf(80.dp)
        compose.setContent {
            Box(Modifier.height(300.dp)) {
                NativeBriefPage(Modifier.testTag("page")) {
                    Box(Modifier.verticalScroll(rememberScrollState())) {
                        Box(Modifier.height(contentHeight.value))
                    }
                }
            }
        }

        compose.onNodeWithTag("page").assertHeightIsEqualTo(80.dp)
        compose.runOnIdle { contentHeight.value = 140.dp }
        compose.onNodeWithTag("page").assertHeightIsEqualTo(140.dp)
        compose.runOnIdle { contentHeight.value = 600.dp }
        compose.onNodeWithTag("page").assertHeightIsEqualTo(300.dp)
        compose.runOnIdle { contentHeight.value = 80.dp }
        compose.onNodeWithTag("page").assertHeightIsEqualTo(80.dp)
    }
}
