package pl.nes0x.nesland.integration.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardDiagnosticsEngineTest {
    private val now = 1_700_000_000_000L

    private fun environment(
        islandEnabled: Boolean = true,
        accessibility: Boolean = true,
        connected: Boolean = true,
        briefEnabled: Boolean = true,
        allowOpen: Boolean = false,
        essentials: Boolean = false,
        essentialsAccessibility: Boolean = false,
        taskerIntegration: Boolean = false,
    ) = DiagnosticsEnvironment(
        now = now,
        islandEnabled = islandEnabled,
        islandAccessibilityEnabled = accessibility,
        islandServiceConnected = connected,
        briefEnabled = briefEnabled,
        allowOpen = allowOpen,
        essentialsInstalled = essentials,
        essentialsAccessibilityEnabled = essentialsAccessibility,
        taskerIntegrationInstalled = taskerIntegration,
    )

    private fun codes(report: DiagnosticsReport) = report.environment.map { it.code }

    @Test
    fun `connected item is live`() {
        val report = CardDiagnosticsEngine.analyze(
            environment(),
            mapOf("item" to listOf(mapOf("key" to "weather", "text" to "21\u00b0"))),
        )
        assertEquals(CardState.LIVE, report.cards.single().state)
        assertEquals(1, report.summary.live)
        assertTrue(report.environment.isEmpty())
    }

    @Test
    fun `disabled island blocks cards and reports environment error`() {
        val report = CardDiagnosticsEngine.analyze(
            environment(islandEnabled = false),
            mapOf("item" to listOf(mapOf("key" to "weather", "text" to "21\u00b0"))),
        )
        assertEquals(CardState.BLOCKED, report.cards.single().state)
        assertEquals(1, report.summary.blocked)
        assertTrue(DiagnosticCode.ISLAND_DISABLED in codes(report))
    }

    @Test
    fun `disconnected service stages saved cards`() {
        val report = CardDiagnosticsEngine.analyze(
            environment(connected = false),
            mapOf("brief" to listOf(mapOf("key" to "note", "title" to "Note"))),
        )
        assertEquals(CardState.STAGED, report.cards.single().state)
        assertTrue(DiagnosticCode.ISLAND_SERVICE_DISCONNECTED in codes(report))
    }

    @Test
    fun `brief disabled blocks brief cards but keeps items live`() {
        val report = CardDiagnosticsEngine.analyze(
            environment(briefEnabled = false),
            mapOf(
                "brief" to listOf(mapOf("key" to "note", "title" to "Note")),
                "item" to listOf(mapOf("key" to "weather", "text" to "21\u00b0")),
            ),
        )
        val brief = report.cards.first { it.kind == "brief" }
        val item = report.cards.first { it.kind == "item" }
        assertEquals(CardState.BLOCKED, brief.state)
        assertTrue(brief.diagnostics.any { it.code == DiagnosticCode.BRIEF_DISABLED && it.severity == DiagnosticSeverity.ERROR })
        assertEquals(CardState.LIVE, item.state)
        assertTrue(DiagnosticCode.BRIEF_DISABLED in codes(report))
    }

    @Test
    fun `expired card is reported separately`() {
        val report = CardDiagnosticsEngine.analyze(
            environment(),
            mapOf("item" to listOf(mapOf("key" to "old", "text" to "x", "_exp" to (now - 1).toString()))),
        )
        val card = report.cards.single()
        assertEquals(CardState.EXPIRED, card.state)
        assertEquals(1, report.summary.expired)
        assertEquals(listOf(DiagnosticCode.EXPIRED), card.diagnostics.map { it.code })
    }

    @Test
    fun `item without compact or line content is hidden`() {
        val report = CardDiagnosticsEngine.analyze(
            environment(),
            mapOf("item" to listOf(mapOf("key" to "ghost", "text" to "x", "compact_visible" to "false", "line_visible" to "false"))),
        )
        val card = report.cards.single()
        assertEquals(CardState.HIDDEN, card.state)
        assertTrue(card.diagnostics.any { it.code == DiagnosticCode.NO_VISIBLE_CONTENT })
    }

    @Test
    fun `item hidden in compact with expanded view explains the request-only access`() {
        val report = CardDiagnosticsEngine.analyze(
            environment(),
            mapOf(
                "item" to listOf(
                    mapOf(
                        "key" to "panel",
                        "text" to "x",
                        "compact_visible" to "false",
                        "line_visible" to "false",
                        "exp_title" to "Panel",
                    ),
                ),
            ),
        )
        val card = report.cards.single()
        assertEquals(CardState.HIDDEN, card.state)
        assertTrue(card.diagnostics.any { it.code == DiagnosticCode.HIDDEN_COMPACT_ONLY && it.severity == DiagnosticSeverity.INFO })
    }

    @Test
    fun `open app action is blocked by the safety switch unless allowed`() {
        val cards = mapOf(
            "item" to listOf(mapOf("key" to "app", "text" to "Open", "tap" to "open_app")),
        )
        val blocked = CardDiagnosticsEngine.analyze(environment(allowOpen = false), cards).cards.single()
        assertEquals(CardState.LIVE, blocked.state)
        assertTrue(blocked.diagnostics.any { it.code == DiagnosticCode.OPEN_APP_BLOCKED })
        val allowed = CardDiagnosticsEngine.analyze(environment(allowOpen = true), cards).cards.single()
        assertTrue(allowed.diagnostics.none { it.code == DiagnosticCode.OPEN_APP_BLOCKED })
    }

    @Test
    fun `disabled audio attachments are saved but hidden`() {
        val report = CardDiagnosticsEngine.analyze(
            environment(),
            mapOf("attach" to listOf(mapOf("key" to "music", "match_title" to "Track"))),
        )
        val card = report.cards.single()
        assertEquals(CardState.HIDDEN, card.state)
        assertTrue(card.diagnostics.any { it.code == DiagnosticCode.ATTACHMENT_NOT_DISPLAYED })
    }

    @Test
    fun `enabled audio attachment is eligible and expired siblings do not count as duplicates`() {
        val report = CardDiagnosticsEngine.analyze(environment().copy(attachmentsEnabled = true), mapOf(
            "attach" to listOf(mapOf("key" to "song")),
            "brief" to listOf(mapOf("key" to "song", "_exp" to now.toString())),
            "item" to listOf(mapOf("key" to "empty")),
        ))
        val attachment = report.cards.single { it.kind == "attach" }
        assertEquals(CardState.LIVE, attachment.state)
        assertTrue(attachment.diagnostics.isEmpty())
        assertEquals(CardState.HIDDEN, report.cards.single { it.kind == "item" }.state)
    }

    @Test
    fun `duplicate key across kinds is reported`() {
        val report = CardDiagnosticsEngine.analyze(
            environment(),
            mapOf(
                "item" to listOf(mapOf("key" to "shared", "text" to "A")),
                "option" to listOf(mapOf("key" to "shared", "title" to "Switch")),
            ),
        )
        assertEquals(2, report.cards.size)
        assertTrue(report.cards.all { card -> card.diagnostics.any { it.code == DiagnosticCode.DUPLICATE_KEY && it.arguments == listOf("shared") } })
    }

    @Test
    fun `side by side installs and active Essentials accessibility are detected`() {
        val report = CardDiagnosticsEngine.analyze(
            environment(essentials = true, essentialsAccessibility = true, taskerIntegration = true, accessibility = false),
            emptyMap(),
        )
        val environmentCodes = codes(report)
        assertTrue(DiagnosticCode.ESSENTIALS_SIDE_BY_SIDE in environmentCodes)
        assertTrue(DiagnosticCode.ESSENTIALS_ACCESSIBILITY_ACTIVE in environmentCodes)
        assertTrue(DiagnosticCode.TASKER_INTEGRATION_SIDE_BY_SIDE in environmentCodes)
        assertTrue(DiagnosticCode.ISLAND_ACCESSIBILITY_DISABLED in environmentCodes)
    }
}
