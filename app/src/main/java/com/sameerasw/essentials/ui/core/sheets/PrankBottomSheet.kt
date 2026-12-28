/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Core Components
 * File: PrankBottomSheet.kt
 * Description: Reusable core UI component for PrankBottomSheet.kt.
 */

package com.sameerasw.essentials.ui.core.sheets

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import com.sameerasw.essentials.translation.translatedStringResource
import androidx.compose.material3.Text
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.viewmodels.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrankBottomSheet(
    viewModel: MainViewModel,
    sheetState: SheetState,
    onDismissRequest: () -> Unit,
) {
    var isRevealed by remember { mutableStateOf(false) }
    val view = LocalView.current

    EssentialsBottomSheet(
        onDismissRequest = {
            if (isRevealed) {
                onDismissRequest()
            }
        },
        sheetState = sheetState,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // App Logo
            AsyncImage(
                model = R.mipmap.ic_launcher_round,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
            )

            if (!isRevealed) {
                // Prank Phase
                TranslatableText(
                    stringResId = R.string.prank_trial_expired_title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )

                TranslatableText(
                    stringResId = R.string.prank_trial_expired_desc,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        HapticUtil.performHeavyHaptic(view)
                        isRevealed = true
                    },
                    modifier = Modifier.translationEditTarget(R.string.prank_button_premium).fillMaxWidth(),
                ) { Text(translatedStringResource(R.string.prank_button_premium)) }
            } else {
                // Reveal Phase
                TranslatableText(
                    stringResId = R.string.prank_reveal_title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary,
                )

                TranslatableText(
                    stringResId = R.string.prank_reveal_desc,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(8.dp))

                val editing = pl.nes0x.taskerislandintegration.translation.TranslationStore.get(view.context).editing
                Button(
                    onClick = {
                        onDismissRequest()
                    },
                    modifier =
                        Modifier.translationEditTarget(R.string.action_continue)
                            .fillMaxWidth()
                            .pointerInput(editing) {
                                if (editing) return@pointerInput
                                detectTapGestures(
                                    onLongPress = {
                                        // Debug reset
                                        viewModel.settingsRepository.putBoolean(
                                            SettingsRepository.KEY_APRIL_FOOLS_SHOWN,
                                            false,
                                        )
                                        HapticUtil.performHeavyHaptic(view)
                                        android.widget.Toast
                                            .makeText(
                                                view.context,
                                                view.context.getString(R.string.prank_reset_toast),
                                                android.widget.Toast.LENGTH_SHORT,
                                            ).show()
                                    },
                                    onTap = {
                                        HapticUtil.performUIHaptic(view)
                                        onDismissRequest()
                                    },
                                )
                            },
                ) { Text(translatedStringResource(R.string.action_continue)) }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
