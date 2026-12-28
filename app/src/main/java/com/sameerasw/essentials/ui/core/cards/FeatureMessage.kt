package com.sameerasw.essentials.ui.core.cards

enum class MessageSeverity {
    Information,
    Warning,
    Error,
}

/** A temporary feature annotation, not a permanent description or an action. */
data class FeatureMessage(
    val text: String,
    val severity: MessageSeverity = MessageSeverity.Information,
    val replacesDescription: Boolean = false,
)

/**
 * Shared settings copy policy. Long explanations remain available in full via help;
 * a concise complete opening sentence is retained when possible, never truncated.
 * Authors can supply a short summary and separate details for more precise copy.
 */
internal data class SettingsExplanation(val summary: String?, val details: String?)

internal fun settingsExplanation(description: String?, details: String? = null): SettingsExplanation {
    val text = description?.trim()?.takeIf { it.isNotEmpty() }
    val help = details?.trim()?.takeIf { it.isNotEmpty() && it != text }
    if (text == null) return SettingsExplanation(null, help)
    val sentences = java.text.BreakIterator.getSentenceInstance(java.util.Locale.ROOT).apply { setText(text) }
    val first = text.substring(0, sentences.next().takeIf { it > 0 } ?: text.length).trim()
    val compact = text.length <= 100 && !text.contains('\n') && first == text
    if (compact) return SettingsExplanation(text, help)
    val summary = first.takeIf { it != text && it.length <= 100 && !it.contains('\n') }
    return SettingsExplanation(summary, listOfNotNull(text, help).distinct().joinToString("\n\n"))
}

internal fun featureSupportingText(
    description: String?,
    iconText: String?,
    status: FeatureMessage?,
): String? =
    description?.takeUnless {
        status?.replacesDescription == true || it.trim() == (status?.text ?: iconText)?.trim()
    }
