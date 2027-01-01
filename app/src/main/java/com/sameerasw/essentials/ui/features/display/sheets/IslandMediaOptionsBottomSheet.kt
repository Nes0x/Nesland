package com.sameerasw.essentials.ui.features.display.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheet
import com.sameerasw.essentials.ui.features.display.ISLAND_MEDIA_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.IslandMediaSettingsUI
import com.sameerasw.essentials.ui.modifiers.LocalCopyLinkPage
import com.sameerasw.essentials.ui.modifiers.LocalHighlightSetting
import com.sameerasw.essentials.ui.modifiers.LocalWhatsNewScope
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.R

/** The media source uses the same swipe-dismissable panel as the other source options. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IslandMediaOptionsBottomSheet(
    viewModel: MainViewModel,
    highlightSetting: String?,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    CompositionLocalProvider(
        LocalCopyLinkPage provides DeepLinkTarget.Feature(ISLAND_MEDIA_FEATURE_ID),
        LocalWhatsNewScope provides ISLAND_MEDIA_FEATURE_ID,
        LocalHighlightSetting provides highlightSetting,
    ) {
        EssentialsBottomSheet(onDismissRequest = onDismissRequest, scrollState = rememberScrollState()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TranslatableText(
                        stringResId = R.string.duo_show_media_title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                    IconButton(onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        if (pl.nes0x.nesland.playground.IslandPlayground.active.value) {
                            pl.nes0x.nesland.playground.IslandPlayground.reveal("media")
                        } else viewModel.triggerIslandPreview(context)
                    }) {
                        Icon(painterResource(R.drawable.rounded_play_arrow_24),
                            contentDescription = stringResource(R.string.action_preview),
                            tint = MaterialTheme.colorScheme.primary)
                    }
                }
                IslandMediaSettingsUI(
                    viewModel = viewModel,
                    highlightSetting = highlightSetting,
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }
    }
}
