package com.sameerasw.essentials.ui.features.display

import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.modifiers.LocalHighlightSetting
import pl.nes0x.nesland.ui.design.NeslandDisclosure
import pl.nes0x.nesland.ui.design.NeslandDisclosureChevron
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.remote.KnownProviders
import com.sameerasw.essentials.island.remote.ProviderDiscovery
import com.sameerasw.essentials.island.remote.ProviderInfo
import com.sameerasw.essentials.island.remote.PairingResult
import com.sameerasw.essentials.island.remote.ProviderPairing
import com.sameerasw.essentials.island.remote.ProviderTrustStore
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.features.display.sheets.IslandProviderPairingSheet
import com.sameerasw.essentials.utils.HapticUtil

internal const val ISLAND_PROVIDERS_LINK = "island_apps_section"

@Composable
fun IslandProvidersSection(onChanged: () -> Unit = {}) {
    val context = LocalContext.current
    val view = LocalView.current
    val trust = remember { ProviderTrustStore(SettingsRepository.islandEditor(context)) }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose {}
    }
    val providers = remember(refresh) {
        ProviderDiscovery.query(context).filterNot { it.packageName in KnownProviders.hiddenPackages }
    }
    val suggested = KnownProviders.all.filter { known -> providers.none { it.packageName == known.packageName } }
    var pending by remember { mutableStateOf<ProviderInfo?>(null) }
    val scope = rememberCoroutineScope()

    val settings = remember { SettingsRepository.islandEditor(context) }
    val targeted = LocalHighlightSetting.current == ISLAND_PROVIDERS_LINK
    var expanded by remember(targeted) { mutableStateOf(targeted || settings.getBoolean(SettingsRepository.KEY_ISLAND_APPS_EXPANDED, true)) }
    val installed = providers.map { it.packageName }.toSet()
    var seen by remember {
        mutableStateOf(settings.getString(SettingsRepository.KEY_ISLAND_APPS_SEEN, null)?.split(",")?.toSet())
    }
    // Apps count as seen once the list has been open, and everything on the very first visit
    LaunchedEffect(installed, expanded) {
        if (expanded || seen == null) {
            seen = installed
            settings.putString(SettingsRepository.KEY_ISLAND_APPS_SEEN, installed.joinToString(","))
        }
    }
    val hasNew = !expanded && seen?.let { known -> installed.any { it !in known } } == true

    RoundedCardContainer(spacing = 0.dp, cornerRadius = 24.dp) {
        IconToggleItem(
            iconRes = R.drawable.rounded_apps_24,
            title = stringResource(R.string.island_providers_title),
            titleRes = R.string.island_providers_title,
            showToggle = false,
            modifier = Modifier.highlight(ISLAND_PROVIDERS_LINK).whatsNewSetting(ISLAND_PROVIDERS_LINK, "Island"),
            onClick = {
                HapticUtil.performVirtualKeyHaptic(view)
                expanded = !expanded
                settings.putBoolean(SettingsRepository.KEY_ISLAND_APPS_EXPANDED, expanded)
            },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasNew) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) {
                            TranslatableText(stringResId = R.string.island_providers_new,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    NeslandDisclosureChevron(expanded)
                }
            },
        )
        NeslandDisclosure(expanded = expanded, topGap = 2.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                providers.forEach { provider ->
                    val canOpen = remember(provider, refresh) { ProviderDiscovery.canOpenSettings(context, provider) }
                    IconToggleItem(
                        leadingIcon = ProviderAppIcon(provider.packageName),
                        title = provider.label,
                        isChecked = remember(refresh, provider.packageName) { trust.isEnabled(provider.packageName) },
                        onCheckedChange = { checked ->
                            HapticUtil.performVirtualKeyHaptic(view)
                            if (checked) {
                                pending = provider
                            } else {
                                trust.disable(provider.packageName)
                                scope.launch { ProviderPairing.revoke(context, provider) }
                            }
                            refresh++
                            onChanged()
                        },
                        onSettingsClick = if (canOpen) ({ ProviderDiscovery.openSettings(context, provider) }) else null,
                        modifier = Modifier.whatsNewSetting("island_app_${provider.packageName}", "Island"),
                    )
                }
                suggested.forEach { known ->
                    IconToggleItem(
                        iconRes = known.iconRes,
                        title = stringResource(known.nameRes),
                        description = stringResource(R.string.island_provider_compatibility_unknown),
                        descriptionRes = R.string.island_provider_compatibility_unknown,
                        showToggle = false,
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            known.open(context)
                        },
                        modifier = Modifier.whatsNewSetting("island_app_${known.packageName}", "Island"),
                    )
                }
            }
        }
    }

    pending?.let { provider ->
        ProviderPairingFlow(
            provider = provider,
            onChanged = {
                refresh++
                onChanged()
            },
            onDismissRequest = { pending = null },
        )
    }
}

@Composable
fun ProviderPairingFlow(provider: ProviderInfo, onChanged: () -> Unit, onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    val trust = remember { ProviderTrustStore(SettingsRepository.islandEditor(context)) }
    var attempt by remember(provider.packageName) { mutableStateOf<Job?>(null) }
    var failure by remember(provider.packageName) { mutableStateOf<PairingResult?>(null) }
    val scope = rememberCoroutineScope()

    IslandProviderPairingSheet(
        provider = provider,
        busy = attempt != null,
        failure = failure,
        onAllow = {
            failure = null
            attempt = scope.launch(start = CoroutineStart.LAZY) {
                try {
                    val result = ProviderPairing.grant(context, provider, trust)
                    if (result == PairingResult.Granted) {
                        onChanged()
                        onDismissRequest()
                    } else {
                        failure = result
                    }
                } finally {
                    attempt = null
                }
            }
            attempt?.start()
        },
        onDismissRequest = {
            attempt?.cancel()
            onDismissRequest()
        },
    )
}
