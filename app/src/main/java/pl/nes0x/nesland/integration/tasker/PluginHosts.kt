package pl.nes0x.nesland.integration.tasker

import android.content.Context
import pl.nes0x.taskerislandintegration.tasker.AutomationHosts

/**
 * Adapter for automation apps that host the Locale/Tasker plugin standard.
 * They share the same edit and execution intents, but do not have identical capabilities.
 * Capabilities describe the requests and outputs Nesland offers each host.
 */
object PluginHosts {
    const val TASKER = AutomationHosts.TASKER
    const val MACRODROID = AutomationHosts.MACRODROID
    const val AUTOMATE = AutomationHosts.AUTOMATE
    const val LOCALE = "com.twofortyfouram.locale"

    enum class Feature { ACTIONS, CONDITIONS, QUERIES, PLUGIN_EVENTS, EVENT_FILTERS, VARIABLES }

    data class Capabilities(
        val actions: Boolean,
        val conditions: Boolean,
        val queries: Boolean,
        val pluginEvents: Boolean,
        val eventFilters: Boolean,
        val variables: Boolean,
    ) {
        fun supports(feature: Feature): Boolean = when (feature) {
            Feature.ACTIONS -> actions
            Feature.CONDITIONS -> conditions
            Feature.QUERIES -> queries
            Feature.PLUGIN_EVENTS -> pluginEvents
            Feature.EVENT_FILTERS -> eventFilters
            Feature.VARIABLES -> variables
        }
    }

    data class Host(
        val packageName: String,
        val label: String,
        val capabilities: Capabilities,
    )

    private val taskerCompatible = Capabilities(
        actions = true, conditions = true, queries = true,
        pluginEvents = true, eventFilters = true, variables = true,
    )
    private val locale = Capabilities(
        actions = true, conditions = true, queries = false,
        pluginEvents = false, eventFilters = false, variables = false,
    )

    val hosts: List<Host> = listOf(
        Host(TASKER, "Tasker", taskerCompatible),
        Host(MACRODROID, "MacroDroid", taskerCompatible),
        Host(AUTOMATE, "Automate", taskerCompatible),
    )

    val queryPackages = AutomationHosts.packages

    internal fun forEachQueryHost(send: (String) -> Unit) = AutomationHosts.forEachQueryHost(send)

    // Keep existing Locale profiles editable without advertising another supported app.
    fun isEditorCaller(packageName: String?): Boolean = packageName == LOCALE || AutomationHosts.accepts(packageName)

    fun capabilities(packageName: String): Capabilities? =
        if (packageName == LOCALE) locale else hosts.firstOrNull { it.packageName == packageName }?.capabilities

    fun isInstalled(context: Context, packageName: String): Boolean = runCatching {
        val info = context.packageManager.getApplicationInfo(packageName, 0)
        info.enabled
    }.getOrDefault(false)

    /** Hosts known to the Locale/Tasker standard that are currently installed and enabled. */
    fun installedHosts(context: Context): List<Host> = hosts.filter { isInstalled(context, it.packageName) }
}
