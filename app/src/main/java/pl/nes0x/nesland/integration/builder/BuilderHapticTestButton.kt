package pl.nes0x.nesland.integration.builder

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.sameerasw.essentials.ui.core.cards.MessageIcon
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import pl.nes0x.islandkit.cards.configuration.CardHaptics
import pl.nes0x.islandkit.cards.configuration.SurfaceButton
import pl.nes0x.nesland.R
import pl.nes0x.nesland.haptics.IslandHapticCapabilitiesReader
import pl.nes0x.nesland.haptics.islandHapticUnavailableReason
import pl.nes0x.nesland.haptics.IslandHapticResolver
import pl.nes0x.nesland.haptics.IslandHapticSettingsStore
import pl.nes0x.nesland.haptics.IslandHapticTarget
import pl.nes0x.nesland.haptics.IslandHapticType
import pl.nes0x.nesland.haptics.IslandHapticsTestSupport
import pl.nes0x.nesland.integration.host.buttonHapticOverride
import pl.nes0x.nesland.integration.host.toIslandOverride
import pl.nes0x.taskerislandintegration.builder.BuilderHapticTestRequest

@Composable
internal fun BuilderHapticTestButton(request: BuilderHapticTestRequest) {
    val context = LocalContext.current
    val target = when (request.key) {
        CardHaptics.PILL -> IslandHapticTarget.PILL
        CardHaptics.LINE -> IslandHapticTarget.LINE
        CardHaptics.CARD, CardHaptics.BACKGROUND -> IslandHapticTarget.CARD
        CardHaptics.LONG -> IslandHapticTarget.HOLD
        CardHaptics.BUTTON, CardHaptics.BUTTON_FIELD -> IslandHapticTarget.BUTTON
        CardHaptics.SWITCH -> IslandHapticTarget.SWITCH
        else -> return
    }
    val raw = request.value.trim()
    val inheritsButton = request.key == CardHaptics.BUTTON_FIELD && (raw.isEmpty() || raw == CardHaptics.DEFAULT)
    val resolvedValue = if (inheritsButton) request.inheritedButtonVibration else raw
    val override = if (request.key == CardHaptics.BUTTON_FIELD) {
        buttonHapticOverride(
            SurfaceButton(haptic = raw),
            CardHaptics.parse(request.inheritedButtonVibration).toIslandOverride(),
        )
    } else {
        CardHaptics.parse(raw).toIslandOverride()
    }
    val settings = IslandHapticSettingsStore.get(context)
    val capabilities = IslandHapticCapabilitiesReader.read(context)
    val resolution = IslandHapticResolver.resolve(
        settings, target, IslandHapticType.CLICK, 1f, override, capabilities,
    )
    val reason = islandHapticUnavailableReason(capabilities) ?: when {
        !settings.enabled -> R.string.builder_vibration_global_off
        !CardHaptics.isValid(resolvedValue) -> R.string.builder_vibration_value_unavailable
        !resolution.play -> R.string.island_haptics_disabled_hint
        else -> null
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(
            modifier = Modifier.translationEditTarget(R.string.builder_test_vibration),
            enabled = reason == null,
            onClick = { IslandHapticsTestSupport.testTarget(context, target, override) },
        ) {
            Icon(painterResource(R.drawable.rounded_mobile_vibrate_24), contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(6.dp))
            Text(stringResource(R.string.builder_test_vibration))
        }
        if (reason != null) MessageIcon(
            message = stringResource(reason),
            severity = MessageSeverity.Warning,
        )
    }
}
