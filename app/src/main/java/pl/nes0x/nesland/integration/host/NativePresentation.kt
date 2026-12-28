package pl.nes0x.nesland.integration.host

import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.NativePlacementChoices

/** Explicit native element choices; a missing or inherited choice follows the current source default. */
data class NativePresentation(val capsuleOverride: Boolean?, val bubbleOverride: Boolean?) {
    data class Resolved(val capsule: Boolean, val bubble: Boolean)

    fun resolve(
        sourceCapsule: Boolean,
        sourceBubble: Boolean,
        chipsEnabled: Boolean,
        bubbleEnabled: Boolean,
    ): Resolved = Resolved(
        capsule = chipsEnabled && (capsuleOverride ?: sourceCapsule),
        bubble = bubbleEnabled && (bubbleOverride ?: sourceBubble),
    )

    companion object {
        const val CAPSULE = "nesland_capsule"
        const val BUBBLE = "nesland_bubble"

        fun fromConfiguration(configuration: IslandConfiguration): NativePresentation =
            NativePresentation(NativePlacementChoices.overrideValue(configuration[CAPSULE]), NativePlacementChoices.overrideValue(configuration[BUBBLE]))
    }
}
