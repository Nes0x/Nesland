package com.sameerasw.essentials.domain.registry

import com.sameerasw.essentials.ui.features.consciousgate.CONSCIOUS_GATE_FEATURE_ID
import com.sameerasw.essentials.viewmodels.MainViewModel

/**
 * Shared dependency map between island elements and their controlling tools.
 * Tool state is independent from dock visibility (showTools).
 */
object FeatureDependencies {
    val islandEntryToFeature: Map<String, String> =
        mapOf(
            "travel" to "Location reached",
            "caffeinate" to "Caffeinate",
            "conscious_gate" to CONSCIOUS_GATE_FEATURE_ID,
        )

    fun featureIdForIslandEntry(entryId: String): String? = islandEntryToFeature[entryId]

    fun isFeatureEnabled(
        featureId: String,
        viewModel: MainViewModel,
    ): Boolean = FeatureRegistry.ALL_FEATURES.firstOrNull { it.id == featureId }?.isEnabled(viewModel) ?: false

    fun isIslandEntryAvailable(
        entryId: String,
        viewModel: MainViewModel,
    ): Boolean {
        val featureId = featureIdForIslandEntry(entryId) ?: return true
        return isFeatureEnabled(featureId, viewModel)
    }
}
