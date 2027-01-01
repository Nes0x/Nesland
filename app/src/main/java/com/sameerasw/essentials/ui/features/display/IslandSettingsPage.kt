package com.sameerasw.essentials.ui.features.display

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import pl.nes0x.nesland.R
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
    ) {
        val playground by pl.nes0x.nesland.playground.IslandPlayground.active.collectAsState()
        if (playground) {
            Text(stringResource(R.string.playground_mode_active), color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge)
        }
        content()
    }
}
