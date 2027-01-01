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

/** A single contextual help entry. Resource identities belong to individual paragraphs. */
data class MessageParagraph(val text: String, val resourceId: Int? = null)

internal data class SettingsRowMessage(
    val severity: MessageSeverity,
    val paragraphs: List<MessageParagraph>,
)

internal data class SettingsRowHelp(val summary: String?, val message: SettingsRowMessage?)

/**
 * The same policy governs toggles, pickers, sliders and section/feature explanations.
 * Show a concise summary inline. Only additional explanation or a real status needs an icon.
 * Merge concurrent notices into one dialog, with the most important severity first.
 */
internal fun settingsRowHelp(
    description: MessageParagraph?,
    details: MessageParagraph? = null,
    information: MessageParagraph? = null,
    informationSeverity: MessageSeverity = MessageSeverity.Information,
    status: FeatureMessage? = null,
): SettingsRowHelp {
    fun MessageParagraph.normalized() = copy(text = text.trim()).takeIf { it.text.isNotEmpty() }

    val descriptionPart = description?.normalized()
    val detailsPart = details?.normalized()
    val informationPart = information?.normalized()
    val statusPart = status?.let { MessageParagraph(it.text).normalized() }
    val supporting = featureSupportingText(descriptionPart?.text, informationPart?.text, status)
    val explanation = settingsExplanation(supporting, detailsPart?.text)
    val hasNotice = statusPart != null || informationPart != null
    if (!hasNotice && explanation.details == null) return SettingsRowHelp(explanation.summary, null)

    // Preserve all original explanation text, including a replaced summary, but never
    // render the same sentence twice or attach a translation ID to concatenated strings.
    val notices = listOfNotNull(
        statusPart?.let { (status?.severity ?: MessageSeverity.Information) to it },
        informationPart?.let { informationSeverity to it },
    ).sortedByDescending { (severity, _) -> severity.ordinal }
    val paragraphs = (notices.map { it.second } + listOfNotNull(descriptionPart, detailsPart))
        .groupBy { it.text }
        .values.map { matches -> matches.firstOrNull { it.resourceId != null } ?: matches.first() }
    return SettingsRowHelp(
        explanation.summary,
        SettingsRowMessage(notices.firstOrNull()?.first ?: MessageSeverity.Information, paragraphs),
    )
}
