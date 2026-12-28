package pl.nes0x.nesland.integration.builder

import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.taskerislandintegration.builder.BuilderState
import pl.nes0x.islandkit.cards.configuration.CardActionKind
import pl.nes0x.islandkit.cards.configuration.CardEvent
import pl.nes0x.islandkit.cards.configuration.CardGesture
import pl.nes0x.islandkit.cards.configuration.SurfaceButton
import pl.nes0x.islandkit.cards.configuration.canBeEnabled

/** Native draft defaults only. Existing documents and the shared SDK keep their wire semantics. */
internal object NeslandBuilderDefaults {
    fun freshFields(mode: String): Map<String, String> =
        if (mode == CardKind.ITEM.wire) mapOf("line_visible" to "false") else emptyMap()

    fun reset(state: BuilderState, mode: String) {
        state.reset(mode)
        state.values.putAll(freshFields(mode))
    }

    /** Templates that intentionally demonstrate a line must retain it. */
    fun missingTemplateFields(mode: String, fields: Map<String, String>): Map<String, String> {
        if (mode != CardKind.ITEM.wire || "line_visible" in fields) return emptyMap()
        if (fields.canBeEnabled("peek") || fields.any { (key, value) -> key.startsWith("line_") && value.isNotBlank() }) return emptyMap()
        fun peeks(actions: String) = CardGesture.steps(actions, allowOpen = false).any { it.kind == CardActionKind.PEEK }
        if (CardEvent.entries.any { event -> event.field?.let(fields::get)?.let(::peeks) == true } ||
            SurfaceButton.parse(fields["exp_buttons"].orEmpty()).any { peeks(it.actions) }
        ) return emptyMap()
        return freshFields(mode)
    }
}
