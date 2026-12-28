package com.sameerasw.essentials.ui.features.display

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal val IslandSettingsPagePadding = PaddingValues(16.dp)
internal val IslandSettingsPageSpacing = 16.dp

/**
 * Shared layout for Island settings pages.
 *
 * Pages hosted directly in [com.sameerasw.essentials.FeatureSettingsActivity] use
 * [IslandSettingsPagePadding]. Pages hosted inside [RulePage] pass
 * [PaddingValues] with zero values because [RulePage] already applies the page insets.
 */
@Composable
internal fun IslandSettingsPage(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = IslandSettingsPagePadding,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(IslandSettingsPageSpacing),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}
