/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 */

package com.sameerasw.essentials.ui.core.cards

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.Dp
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandDialog
import pl.nes0x.nesland.ui.design.NeslandDialogPrimaryButton
import com.sameerasw.essentials.utils.HapticUtil

private data class MessagePresentation(val icon: Int, val label: Int, val title: Int, val tint: Color)

@Composable
private fun messagePresentation(severity: MessageSeverity): MessagePresentation = when (severity) {
    MessageSeverity.Information -> MessagePresentation(
        R.drawable.rounded_help_24, R.string.message_show_information, R.string.message_information_title,
        MaterialTheme.colorScheme.primary,
    )
    MessageSeverity.Warning -> MessagePresentation(
        R.drawable.rounded_warning_24, R.string.message_show_warning, R.string.message_warning_title,
        MaterialTheme.colorScheme.tertiary,
    )
    MessageSeverity.Error -> MessagePresentation(
        R.drawable.rounded_dangerous_24, R.string.message_show_error, R.string.message_error_title,
        MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun MessageGlyph(presentation: MessagePresentation, iconSize: Dp, label: String?) {
    Icon(painterResource(presentation.icon), label, Modifier.size(iconSize), tint = presentation.tint)
}

@Composable
internal fun MessageSeverityIcon(severity: MessageSeverity) {
    MessageGlyph(messagePresentation(severity), 24.dp, null)
}

@Composable
fun MessageIcon(
    message: String?,
    modifier: Modifier = Modifier,
    severity: MessageSeverity = MessageSeverity.Information,
    onClick: (() -> Unit)? = null,
    buttonSize: Dp = 48.dp,
    iconSize: Dp = 20.dp,
    messageRes: Int? = null,
    subject: String? = null,
    additionalParagraphs: List<MessageParagraph> = emptyList(),
) {
    val view = LocalView.current
    var showDialog by remember { mutableStateOf(false) }
    val presentation = messagePresentation(severity)
    IconButton(
        onClick = {
            HapticUtil.performVirtualKeyHaptic(view)
            if (onClick != null) onClick() else if (message != null) showDialog = true
        },
        modifier = modifier.size(buttonSize),
        enabled = onClick != null || message != null,
    ) {
        MessageGlyph(presentation, iconSize, stringResource(presentation.label).let { label ->
            subject?.let { "$label: $it" } ?: label
        })
    }
    if (showDialog && message != null) {
        MessageDialog(message, severity, messageRes = messageRes, subject = subject, additionalParagraphs = additionalParagraphs) { showDialog = false }
    }
}

/** The same neutral severity dialog is used for help and blocked activation. */
@Composable
fun MessageDialog(
    message: String,
    severity: MessageSeverity = MessageSeverity.Information,
    onOpenSettings: (() -> Unit)? = null,
    messageRes: Int? = null,
    subject: String? = null,
    additionalParagraphs: List<MessageParagraph> = emptyList(),
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    val presentation = messagePresentation(severity)
    NeslandDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(presentation.title), Modifier.translationEditTarget(presentation.title, onDismiss)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                subject?.let { Text(it, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface) }
                (listOf(MessageParagraph(message, messageRes)) + additionalParagraphs).forEach { paragraph ->
                    val textModifier = paragraph.resourceId?.let { Modifier.translationEditTarget(it, onDismiss) } ?: Modifier
                    Text(paragraph.text, textModifier)
                }
            }
        },
        severity = severity,
        dismissButton = if (onOpenSettings == null) null else ({
            TextButton(onClick = onDismiss, modifier = Modifier.translationEditTarget(R.string.action_ok, onDismiss)) { Text(stringResource(R.string.action_ok)) }
        }),
        confirmButton = {
            val actionRes = if (onOpenSettings == null) R.string.action_ok else R.string.builder_dependency_open_settings
            NeslandDialogPrimaryButton(modifier = Modifier.translationEditTarget(actionRes, onDismiss), onClick = {
                HapticUtil.performVirtualKeyHaptic(view)
                onDismiss()
                onOpenSettings?.invoke()
            }) {
                Text(stringResource(actionRes))
            }
        },
    )
}

/** All ordinary in-row explanations use the same accessible contextual dialog. */
@Composable
internal fun SettingsHelpIcon(title: String?, message: SettingsRowMessage?) {
    if (message == null) return
    val first = message.paragraphs.firstOrNull() ?: return
    MessageIcon(
        message = first.text,
        severity = message.severity,
        messageRes = first.resourceId,
        subject = title,
        additionalParagraphs = message.paragraphs.drop(1),
    )
}

/** One feedback channel for a genuinely unavailable action. Keep its saved state intact. */
internal const val UnavailableFeatureContentAlpha = 0.38f

@Composable
internal fun rememberUnavailableFeatureFeedback(
    reason: String?,
    onOpenSettings: (() -> Unit)? = null,
    subject: String? = null,
    explanatoryParagraphs: List<MessageParagraph> = emptyList(),
): (() -> Unit)? {
    var show by remember(reason) { mutableStateOf(false) }
    if (reason != null && show) {
        MessageDialog(
            reason,
            MessageSeverity.Warning,
            onOpenSettings,
            subject = subject,
            additionalParagraphs = explanatoryParagraphs.filterNot { it.text.trim() == reason.trim() }.distinctBy { it.text },
        ) { show = false }
    }
    return if (reason == null) null else ({ show = true })
}