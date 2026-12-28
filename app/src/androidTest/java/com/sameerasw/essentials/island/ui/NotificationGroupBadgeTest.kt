package com.sameerasw.essentials.island.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.plugins.notifications.NotificationGroupedIcon
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.R

@RunWith(AndroidJUnit4::class)
class NotificationGroupBadgeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun countDoesNotExpandIconAndRespectsStyleAndPrivacy() {
        val count = mutableIntStateOf(3)
        val allowed = mutableStateOf(true)
        val style = mutableStateOf(SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_CONTRAST)
        val position = mutableStateOf(SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_BOTTOM)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val description = context.resources.getQuantityString(R.plurals.island_notif_group_badge_count, 3, 3)
        compose.setContent {
            MaterialTheme {
                Box(Modifier.testTag("grouped_icon")) {
                    NotificationGroupedIcon(22.dp, count.intValue, style.value, position.value, allowed.value) {
                        Box(Modifier.size(22.dp))
                    }
                }
            }
        }
        compose.onNodeWithTag("grouped_icon").assertWidthIsEqualTo(22.dp)
        compose.onNodeWithContentDescription(description).assertExists()
        compose.runOnIdle {
            position.value = SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_TOP
            style.value = SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_ACCENT
        }
        compose.onNodeWithContentDescription(description).assertExists()
        compose.onNodeWithTag("grouped_icon").assertWidthIsEqualTo(22.dp)
        compose.runOnIdle { allowed.value = false }
        compose.onNodeWithContentDescription(description).assertDoesNotExist()
        compose.runOnIdle {
            allowed.value = true
            style.value = SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_OFF
        }
        compose.onNodeWithContentDescription(description).assertDoesNotExist()
        compose.runOnIdle {
            style.value = SettingsRepository.ISLAND_NOTIF_GROUP_BADGE_ACCENT
            count.intValue = 1
        }
        compose.onNodeWithContentDescription(description).assertDoesNotExist()
        compose.onNodeWithTag("grouped_icon").assertWidthIsEqualTo(22.dp)
    }
}
