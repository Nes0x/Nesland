package pl.nes0x.nesland.ui.onboarding

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import pl.nes0x.nesland.ui.design.rememberTemperatureFormatter
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandTokens

@Composable
internal fun TutorialElements(viewModel: MainViewModel) {
    val time = viewModel.isIslandShowTimeBattery.value
    val battery = viewModel.isIslandShowBattery.value
    val media = viewModel.isIslandShowMedia.value
    val overview = viewModel.isIslandBriefEnabled.value
    TutorialRuntimeIsland(TutorialIslandExample.Elements(time, battery, media, overview))
    TutorialCustomization {
        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_schedule_24,
                title = stringResource(R.string.island_show_time_title),
                titleRes = R.string.island_show_time_title,
                isChecked = time,
                onCheckedChange = viewModel::setIslandShowTimeBattery,
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_battery_android_0_24,
                title = stringResource(R.string.island_show_battery_title),
                titleRes = R.string.island_show_battery_title,
                isChecked = battery,
                onCheckedChange = viewModel::setIslandShowBattery,
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_motion_play_24,
                title = stringResource(R.string.duo_show_media_title),
                titleRes = R.string.duo_show_media_title,
                isChecked = media,
                onCheckedChange = viewModel::setIslandShowMedia,
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_widgets_24,
                title = stringResource(R.string.island_brief_title),
                titleRes = R.string.island_brief_title,
                description = stringResource(R.string.tutorial_overview_hint),
                descriptionRes = R.string.tutorial_overview_hint,
                isChecked = overview,
                onCheckedChange = viewModel::setIslandBriefEnabled,
            )
        }
        TranslatableText(stringResId = R.string.tutorial_element_rules_hint, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun TutorialNotifications(viewModel: MainViewModel) {
    val notifications = viewModel.isIslandShowNotifications.value
    TutorialRuntimeIsland(TutorialIslandExample.Notifications(notifications, viewModel.isIslandNotifSkipSilent.value))
    TutorialCustomization {
        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_notifications_unread_24,
                title = stringResource(R.string.island_notification_source_title),
                titleRes = R.string.island_notification_source_title,
                isChecked = notifications,
                onCheckedChange = viewModel::setIslandShowNotifications,
            )
            if (notifications) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_notifications_off_24,
                    title = stringResource(R.string.island_notif_skip_silent_title),
                    titleRes = R.string.island_notif_skip_silent_title,
                    isChecked = viewModel.isIslandNotifSkipSilent.value,
                    onCheckedChange = viewModel::setIslandNotifSkipSilent,
                )
            }
        }
        TranslatableText(stringResId = if (viewModel.isNotificationListenerEnabled.value) R.string.tutorial_notifications_permission_granted
                else R.string.tutorial_notifications_permission, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun TutorialCreator() {
    var temperature by rememberSaveable { mutableStateOf(21) }
    val temperatureFormatter = rememberTemperatureFormatter()
    var showLine by rememberSaveable { mutableStateOf(false) }
    TutorialRuntimeIsland(TutorialIslandExample.Creator(temperature, showLine))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NeslandTokens.CardCorner),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TranslatableText(stringResId = R.string.tutorial_sample_temperature_title, style = MaterialTheme.typography.titleSmall)
                Text(temperatureFormatter.format(temperature.toDouble(), decimalPlaces = 0), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            }
            Slider(value = temperature.toFloat(), onValueChange = { temperature = it.toInt() }, valueRange = 16f..28f, steps = 11)
            FilterChip(modifier = Modifier.translationEditTarget(R.string.tutorial_sample_show_line), selected = showLine, onClick = { showLine = !showLine }, label = { Text(stringResource(R.string.tutorial_sample_show_line)) })
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(painterResource(R.drawable.rounded_widgets_24), null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TranslatableText(stringResId = R.string.tutorial_creator_content_title, style = MaterialTheme.typography.titleSmall)
                    TranslatableText(stringResId = R.string.tutorial_creator_content_desc, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(painterResource(R.drawable.rounded_hub_24), null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TranslatableText(stringResId = R.string.tutorial_creator_automation_title, style = MaterialTheme.typography.titleSmall)
                    TranslatableText(stringResId = R.string.tutorial_creator_automation_desc, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
