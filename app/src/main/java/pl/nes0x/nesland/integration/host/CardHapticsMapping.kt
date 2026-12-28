package pl.nes0x.nesland.integration.host

import pl.nes0x.islandkit.cards.configuration.CardHaptics
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.SurfaceButton
import pl.nes0x.nesland.haptics.IslandHapticOverride
import pl.nes0x.nesland.haptics.IslandHapticOverrideMode
import pl.nes0x.nesland.haptics.IslandHapticOverrides
import pl.nes0x.nesland.haptics.IslandHapticType

fun CardHaptics.Config.toIslandOverride(): IslandHapticOverride? = when (mode) {
    CardHaptics.OFF -> IslandHapticOverride(IslandHapticOverrideMode.DISABLED)
    "custom" -> IslandHapticOverride(
        IslandHapticOverrideMode.CUSTOM,
        IslandHapticType.fromWire(type),
        intensity / 100f,
    )
    else -> null
}

fun IslandConfiguration.cardHapticOverrides(): IslandHapticOverrides {
    fun field(key: String): IslandHapticOverride? =
        this[key]?.takeIf { it.isNotBlank() }?.let { CardHaptics.parse(it).toIslandOverride() }

    return IslandHapticOverrides(
        pill = field(CardHaptics.PILL),
        line = field(CardHaptics.LINE),
        card = field(CardHaptics.CARD),
        longPress = field(CardHaptics.LONG),
        background = field(CardHaptics.BACKGROUND),
        button = field(CardHaptics.BUTTON),
        switch = field(CardHaptics.SWITCH),
    )
}

/** Button-specific override wins; blank or explicit "default" falls back to the card button profile. */
fun buttonHapticOverride(button: SurfaceButton, cardDefault: IslandHapticOverride?): IslandHapticOverride? {
    val raw = button.haptic.trim()
    if (raw.isEmpty() || raw.equals(CardHaptics.DEFAULT, ignoreCase = true)) return cardDefault
    return CardHaptics.parse(raw).toIslandOverride() ?: cardDefault
}
