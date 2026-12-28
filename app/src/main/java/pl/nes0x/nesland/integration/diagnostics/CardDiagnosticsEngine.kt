package pl.nes0x.nesland.integration.diagnostics

import pl.nes0x.islandkit.cards.configuration.CardEvent
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.Gestures
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.SurfaceButton
import pl.nes0x.islandkit.cards.configuration.fieldValueOrAlias
import pl.nes0x.islandkit.cards.configuration.stringValue
import pl.nes0x.islandkit.cards.configuration.targetKey
import pl.nes0x.islandkit.cards.model.Pill
import pl.nes0x.nesland.integration.cards.CardEntries
import pl.nes0x.taskerislandintegration.builder.hasLineContent

enum class DiagnosticSeverity { INFO, WARNING, ERROR }

enum class DiagnosticCode {
    ISLAND_DISABLED,
    ISLAND_ACCESSIBILITY_DISABLED,
    ISLAND_SERVICE_DISCONNECTED,
    BRIEF_DISABLED,
    EXPIRED,
    NO_VISIBLE_CONTENT,
    HIDDEN_COMPACT_ONLY,
    OPEN_APP_BLOCKED,
    ATTACHMENT_NOT_DISPLAYED,
    DUPLICATE_KEY,
    ESSENTIALS_SIDE_BY_SIDE,
    ESSENTIALS_ACCESSIBILITY_ACTIVE,
    TASKER_INTEGRATION_SIDE_BY_SIDE,
}

data class CardDiagnostic(
    val code: DiagnosticCode,
    val severity: DiagnosticSeverity,
    val arguments: List<String> = emptyList(),
)

enum class CardState { LIVE, STAGED, HIDDEN, BLOCKED, EXPIRED }

data class CardHealth(
    val key: String,
    val kind: String,
    val name: String,
    val state: CardState,
    val diagnostics: List<CardDiagnostic>,
)

data class DiagnosticsEnvironment(
    val now: Long,
    val islandEnabled: Boolean,
    val islandAccessibilityEnabled: Boolean,
    val islandServiceConnected: Boolean,
    val briefEnabled: Boolean,
    val allowOpen: Boolean,
    val essentialsInstalled: Boolean,
    val essentialsAccessibilityEnabled: Boolean,
    val taskerIntegrationInstalled: Boolean,
    val attachmentsEnabled: Boolean = false,
)

data class DiagnosticsSummary(
    val live: Int,
    val staged: Int,
    val hidden: Int,
    val blocked: Int,
    val expired: Int,
)

data class DiagnosticsReport(
    val environment: List<CardDiagnostic>,
    val cards: List<CardHealth>,
    val summary: DiagnosticsSummary,
    val state: DiagnosticsEnvironment,
)

/** Explains card visibility, blocked entries and side-by-side conflicts without Android dependencies. */
object CardDiagnosticsEngine {
    private val actionFields = CardEvent.entries.mapNotNullTo(mutableSetOf()) { it.field } + "brief_tap"

    fun analyze(
        environment: DiagnosticsEnvironment,
        saved: Map<String, List<IslandConfiguration>>,
    ): DiagnosticsReport {
        val environmentDiagnostics = environmentDiagnostics(environment)
        val cards = CardEntries.kinds.flatMap { kind -> saved[kind].orEmpty().map { kind to it } }
        val keyKinds = HashMap<String, MutableSet<String>>()
        cards.forEach { (kind, config) ->
            if (CardEntries.isLive(config, environment.now)) keyKinds.getOrPut(targetKey(config)) { HashSet() }.add(kind)
        }
        val health = cards.map { (kind, config) -> analyzeCard(environment, kind, config, keyKinds) }
        val summary = DiagnosticsSummary(
            live = health.count { it.state == CardState.LIVE },
            staged = health.count { it.state == CardState.STAGED },
            hidden = health.count { it.state == CardState.HIDDEN },
            blocked = health.count { it.state == CardState.BLOCKED },
            expired = health.count { it.state == CardState.EXPIRED },
        )
        return DiagnosticsReport(environmentDiagnostics, health, summary, environment)
    }

    private fun environmentDiagnostics(environment: DiagnosticsEnvironment): List<CardDiagnostic> = buildList {
        if (!environment.islandEnabled) {
            add(CardDiagnostic(DiagnosticCode.ISLAND_DISABLED, DiagnosticSeverity.ERROR))
        } else {
            if (!environment.islandAccessibilityEnabled) {
                add(CardDiagnostic(DiagnosticCode.ISLAND_ACCESSIBILITY_DISABLED, DiagnosticSeverity.WARNING))
            }
            if (!environment.islandServiceConnected) {
                add(CardDiagnostic(DiagnosticCode.ISLAND_SERVICE_DISCONNECTED, DiagnosticSeverity.WARNING))
            }
        }
        if (!environment.briefEnabled) {
            add(CardDiagnostic(DiagnosticCode.BRIEF_DISABLED, DiagnosticSeverity.INFO))
        }
        if (environment.essentialsInstalled) {
            add(CardDiagnostic(DiagnosticCode.ESSENTIALS_SIDE_BY_SIDE, DiagnosticSeverity.WARNING))
        }
        if (environment.essentialsAccessibilityEnabled) {
            add(CardDiagnostic(DiagnosticCode.ESSENTIALS_ACCESSIBILITY_ACTIVE, DiagnosticSeverity.WARNING))
        }
        if (environment.taskerIntegrationInstalled) {
            add(CardDiagnostic(DiagnosticCode.TASKER_INTEGRATION_SIDE_BY_SIDE, DiagnosticSeverity.INFO))
        }
    }

    private fun analyzeCard(
        environment: DiagnosticsEnvironment,
        kind: String,
        configuration: IslandConfiguration,
        keyKinds: Map<String, Set<String>>,
    ): CardHealth {
        val key = targetKey(configuration)
        val name = configuration.fieldValueOrAlias(kind, "title")
            .ifBlank { configuration.stringValue("subtitle") }
            .ifBlank { configuration.stringValue("text") }
            .ifBlank { key }
        val diagnostics = mutableListOf<CardDiagnostic>()
        val deadline = CardEntries.expiry(configuration)
        if (deadline <= environment.now) {
            diagnostics.add(CardDiagnostic(DiagnosticCode.EXPIRED, DiagnosticSeverity.WARNING))
            return CardHealth(key, kind, name, CardState.EXPIRED, diagnostics)
        }
        val otherKinds = keyKinds[key].orEmpty() - kind
        if (otherKinds.isNotEmpty()) {
            diagnostics.add(
                CardDiagnostic(DiagnosticCode.DUPLICATE_KEY, DiagnosticSeverity.INFO, listOf(key)),
            )
        }
        if (usesOpenApp(configuration) && !environment.allowOpen) {
            diagnostics.add(CardDiagnostic(DiagnosticCode.OPEN_APP_BLOCKED, DiagnosticSeverity.WARNING))
        }
        val cardKind = CardKind.fromWire(kind)
        val expandedHidden = when (cardKind) {
            CardKind.ITEM -> analyzeItem(configuration, diagnostics)
            CardKind.BRIEF -> {
                if (!environment.briefEnabled) {
                    diagnostics.add(CardDiagnostic(DiagnosticCode.BRIEF_DISABLED, DiagnosticSeverity.ERROR))
                }
                false
            }
            CardKind.ATTACH -> {
                if (!environment.attachmentsEnabled) {
                    diagnostics.add(CardDiagnostic(DiagnosticCode.ATTACHMENT_NOT_DISPLAYED, DiagnosticSeverity.WARNING))
                }
                !environment.attachmentsEnabled
            }
            else -> false
        }
        val blocked = !environment.islandEnabled || (cardKind == CardKind.BRIEF && !environment.briefEnabled)
        val state = when {
            blocked -> CardState.BLOCKED
            expandedHidden -> CardState.HIDDEN
            !environment.islandServiceConnected -> CardState.STAGED
            else -> CardState.LIVE
        }
        return CardHealth(key, kind, name, state, diagnostics)
    }

    /** Returns true when the item has no content that the Island can show on its own. */
    private fun analyzeItem(configuration: IslandConfiguration, diagnostics: MutableList<CardDiagnostic>): Boolean {
        val pill = Pill.Builder(configuration + ("key" to targetKey(configuration))).build()
        val compactHidden = !pill.compactVisible || (pill.cells + pill.fallbackCells).none { cell ->
            !cell.text.isNullOrBlank() || !cell.icon?.emoji.isNullOrBlank() || !cell.icon?.image.isNullOrBlank()
        }
        val noLine = pill.line == null || !configuration.hasLineContent()
        if (compactHidden && noLine) {
            if (pill.expanded == null) {
                diagnostics.add(CardDiagnostic(DiagnosticCode.NO_VISIBLE_CONTENT, DiagnosticSeverity.WARNING))
            } else {
                diagnostics.add(CardDiagnostic(DiagnosticCode.HIDDEN_COMPACT_ONLY, DiagnosticSeverity.INFO))
            }
            return true
        }
        return false
    }

    private fun usesOpenApp(configuration: IslandConfiguration): Boolean {
        val fields = actionFields.any { field ->
            val value = configuration.stringValue(field)
            value.isNotBlank() && Gestures.tokens(value, allowOpen = true).any { it == "open_app" }
        }
        if (fields) return true
        return SurfaceButton.parse(configuration.stringValue("exp_buttons")).any { button ->
            button.actions.isNotBlank() && Gestures.tokens(button.actions, allowOpen = true).any { it == "open_app" }
        }
    }
}
