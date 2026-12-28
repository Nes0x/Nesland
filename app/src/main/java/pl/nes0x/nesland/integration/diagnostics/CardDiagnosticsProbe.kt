package pl.nes0x.nesland.integration.diagnostics

import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.nesland.integration.api.IslandApiAccess

import android.content.Context
import android.provider.Settings
import com.sameerasw.essentials.data.repository.SettingsRepository
import pl.nes0x.nesland.integration.cards.CardEntries
import pl.nes0x.nesland.integration.cards.CardStore
import pl.nes0x.nesland.integration.host.IslandApiRuntime
import pl.nes0x.nesland.integration.host.NeslandInProcessHostAdapter
import pl.nes0x.nesland.migration.TaskerXmlMigration

/** Reads device state for the pure diagnostics engine. */
object CardDiagnosticsProbe {
    const val ESSENTIALS_PACKAGE = "com.sameerasw.essentials"
    const val TASKER_INTEGRATION_PACKAGE = TaskerXmlMigration.OLD_PACKAGE

    fun report(context: Context, now: Long = System.currentTimeMillis()): DiagnosticsReport {
        val app = context.applicationContext
        val settings = SettingsRepository(app)
        val enabledServices = runCatching {
            Settings.Secure.getString(app.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        }.getOrDefault("")
        val environment = DiagnosticsEnvironment(
            now = now,
            islandEnabled = settings.isIslandEnabled(),
            islandAccessibilityEnabled = enabledServices.split(':').any { it.startsWith("${app.packageName}/") },
            islandServiceConnected = IslandApiRuntime.connected,
            briefEnabled = settings.isIslandBriefEnabled(),
            allowOpen = IslandApiAccess.allowOpen(app),
            essentialsInstalled = installed(app, ESSENTIALS_PACKAGE),
            essentialsAccessibilityEnabled = enabledServices.split(':').any { it.startsWith("$ESSENTIALS_PACKAGE/") },
            taskerIntegrationInstalled = installed(app, TASKER_INTEGRATION_PACKAGE),
            attachmentsEnabled = settings.isIslandAttachmentsEnabled(),
        )
        val saved = CardEntries.kinds.associateWith { kind -> CardStore.load(app, kind) }
        return CardDiagnosticsEngine.analyze(environment, saved)
    }

    /** Removes one saved item from the store and republishes the Island without it. */
    fun remove(context: Context, kind: String, key: String): Boolean = runCatching {
        val result = NeslandInProcessHostAdapter.handle(
            context.applicationContext,
            mapOf(CardCommand.FIELD to CardCommand.REMOVE.wire, "kind" to kind, "key" to key),
        )
        (result.removed ?: 0) > 0
    }.getOrDefault(false)

    private fun installed(context: Context, packageName: String): Boolean {
        if (packageName == context.packageName) return true
        return runCatching { context.packageManager.getPackageInfo(packageName, 0) }.isSuccess
    }
}
