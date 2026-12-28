package com.sameerasw.essentials.ui.features.display

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import pl.nes0x.nesland.ui.design.NeslandDialog
import pl.nes0x.nesland.ui.design.NeslandDialogPrimaryButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.island.model.parseAppIconMinCount

@Composable
internal fun RuleAppIconThreshold(minCount: Int, onChange: (Int) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var input by rememberSaveable { mutableStateOf("") }
    val summary = LocalContext.current.resources.getQuantityString(R.plurals.island_rule_app_icon_from, minCount, minCount)
    OutlinedButton(onClick = {
        input = minCount.toString()
        editing = true
    }) {
        Text(summary)
    }

    if (!editing) return
    val valid = parseAppIconMinCount(input)
    NeslandDialog(
        onDismissRequest = { editing = false },
        title = { TranslatableText(stringResId = R.string.island_rule_app_icon_threshold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TranslatableText(stringResId = R.string.island_rule_app_icon_count_help, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = input,
                    onValueChange = { value -> if (value.length <= 10 && value.all { it in '0'..'9' }) input = value },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { TranslatableText(stringResId = R.string.island_rule_app_icon_count) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = valid == null,
                    supportingText = if (valid == null) {
                        { TranslatableText(stringResId = R.string.island_rule_app_icon_count_error) }
                    } else null,
                )
            }
        },
        confirmButton = {
            NeslandDialogPrimaryButton(
                modifier = Modifier.translationEditTarget(R.string.island_rule_selection_done),
                enabled = valid != null,
                onClick = {
                    valid?.let(onChange)
                    editing = false
                },
            ) { Text(stringResource(R.string.island_rule_selection_done)) }
        },
        dismissButton = {
            TextButton(onClick = { editing = false }) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}
