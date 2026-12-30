package pl.nes0x.nesland.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.core.cards.ConfigPickerItem
import com.sameerasw.essentials.ui.features.display.ProviderAppIcon
import com.sameerasw.essentials.utils.ClockAppPreference
import com.sameerasw.essentials.utils.ClockLauncher
import com.sameerasw.essentials.utils.ClockLauncher.ClockApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.R

@Composable
internal fun ClockAppPicker(settings: SettingsRepository, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val selected by produceState(settings.getIslandClockApp(), settings) {
        value = settings.getIslandClockApp()
        settings.observeKeyChanges().collect { key ->
            if (key == null || key == ClockAppPreference.KEY) value = settings.getIslandClockApp()
        }
    }
    var refresh by remember(context) { mutableIntStateOf(0) }
    LifecycleResumeEffect(context) {
        refresh++
        onPauseOrDispose {}
    }
    val apps by produceState<List<ClockApp>?>(null, context, refresh) {
        value = withContext(Dispatchers.IO) { ClockLauncher.availableApps(context) }
    }
    var open by remember { mutableStateOf(false) }
    val title = stringResource(R.string.island_clock_app_title)
    val system = stringResource(R.string.island_clock_app_system)
    val chosen = apps?.find { it.packageName == selected }
    val unavailable = apps != null && selected != ClockAppPreference.SYSTEM && chosen == null
    ConfigPickerItem(
        title = title,
        titleRes = R.string.island_clock_app_title,
        selectedValue = when {
            unavailable -> stringResource(R.string.island_clock_app_unavailable)
            chosen != null -> chosen.label
            selected != ClockAppPreference.SYSTEM -> selected
            else -> system
        },
        description = stringResource(if (unavailable) R.string.island_clock_app_missing else R.string.island_clock_app_summary),
        descriptionRes = if (unavailable) R.string.island_clock_app_missing else R.string.island_clock_app_summary,
        iconRes = R.drawable.rounded_alarm_24,
        onOpenPicker = {
            refresh++
            open = true
        },
        modifier = modifier,
    ) {}
    if (open) {
        NeslandChoiceSheet(
            title = title,
            titleRes = R.string.island_clock_app_title,
            options = listOf(resourceSelectionOption(ClockAppPreference.SYSTEM, R.string.island_clock_app_system)) +
                apps.orEmpty().map { SelectionOption(it.packageName, it.label, description = it.packageName) },
            selected = setOf(selected),
            style = SelectionStyle.SINGLE,
            onDismissRequest = { open = false },
            onChoose = { value ->
                if (ClockLauncher.isAvailable(context, value)) settings.setIslandClockApp(value)
                refresh++
                open = false
            },
            leadingContent = { packageName ->
                val appIcon = if (packageName != ClockAppPreference.SYSTEM) ProviderAppIcon(packageName) else null
                if (appIcon != null) appIcon() else NeslandSelectionIcon(R.drawable.rounded_alarm_24)
            },
        )
    }
}
