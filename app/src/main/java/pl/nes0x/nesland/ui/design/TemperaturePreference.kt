package pl.nes0x.nesland.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.core.app.LocaleManagerCompat
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.core.cards.ConfigPickerItem
import com.sameerasw.essentials.utils.TemperatureFormatter
import com.sameerasw.essentials.utils.TemperatureUnit
import pl.nes0x.nesland.R
import java.util.Locale
import kotlinx.coroutines.flow.collect

@Composable
private fun rememberTemperatureUnit(settings: SettingsRepository): TemperatureUnit {
    val unit by produceState(settings.getTemperatureUnit(), settings) {
        value = settings.getTemperatureUnit()
        settings.observeKeyChanges().collect { key ->
            if (key == null || key == TemperatureUnit.KEY) value = settings.getTemperatureUnit()
        }
    }
    return unit
}

@Composable
internal fun rememberTemperatureFormatter(): TemperatureFormatter {
    val context = LocalContext.current
    val settings = remember(context) { SettingsRepository(context) }
    val unit = rememberTemperatureUnit(settings)
    // Read configuration to refresh when Android regional preferences change.
    val configuration = LocalConfiguration.current
    val systemLocale = remember(context, configuration) {
        LocaleManagerCompat.getSystemLocales(context)[0] ?: Locale.getDefault()
    }
    val displayLocale = LocalLocale.current.platformLocale
    return remember(unit, systemLocale, displayLocale) { TemperatureFormatter(unit, systemLocale, displayLocale) }
}

@Composable
internal fun TemperatureUnitPicker(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val settings = remember(context) { SettingsRepository(context) }
    val unit = rememberTemperatureUnit(settings)
    var showChoices by remember { mutableStateOf(false) }
    val title = stringResource(R.string.temperature_unit_title)

    ConfigPickerItem(
        title = title,
        titleRes = R.string.temperature_unit_title,
        selectedValue = stringResource(unit.titleRes),
        iconRes = R.drawable.rounded_device_thermostat_24,
        pastelIcon = true,
        onOpenPicker = { showChoices = true },
        modifier = modifier,
    ) {}
    if (showChoices) {
        NeslandChoiceSheet(
            title = title,
            titleRes = R.string.temperature_unit_title,
            options = TemperatureUnit.entries.map { resourceSelectionOption(it, it.titleRes) },
            selected = setOf(unit),
            style = SelectionStyle.SINGLE,
            onDismissRequest = { showChoices = false },
            onChoose = {
                settings.setTemperatureUnit(it)
                showChoices = false
            },
        )
    }
}
