package com.sameerasw.essentials.ui.features.display.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheet
import com.sameerasw.essentials.viewmodels.MainViewModel
import androidx.compose.foundation.rememberScrollState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslandBatteryOptionsBottomSheet(
    viewModel: MainViewModel,
    onDismissRequest: () -> Unit,
) {

    EssentialsBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BatteryVisibilityOptions()
            RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                IslandPrefToggle(
                    settingKey = SettingsRepository.KEY_ISLAND_BATTERY_CHARGING_ANIM,
                    iconRes = R.drawable.rounded_battery_charging_60_24,
                    title = stringResource(R.string.island_battery_charging_anim_title),
                    defaultValue = false,
                )
                IslandPrefToggle(
                    settingKey = SettingsRepository.KEY_ISLAND_BATTERY_CRITICAL_ANIM,
                    iconRes = R.drawable.rounded_battery_alert_24,
                    title = stringResource(R.string.island_battery_critical_anim_title),
                    defaultValue = false,
                )
            }

            IslandBatteryOptions(
                viewModel = viewModel,
            )
        }
    }
}
