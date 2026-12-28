package pl.nes0x.nesland.integration.tasker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PluginHostsCapabilitiesTest {
    @Test
    fun allThreeAutomationAppsReceiveTheSamePluginRequests() {
        val expected = listOf(PluginHosts.TASKER, PluginHosts.MACRODROID, PluginHosts.AUTOMATE)
        assertEquals(expected, PluginHosts.hosts.map { it.packageName })
        assertEquals(expected, PluginHosts.queryPackages)
        expected.forEach { packageName ->
            val host = requireNotNull(PluginHosts.capabilities(packageName))
            PluginHosts.Feature.entries.forEach { assertTrue(host.supports(it)) }
        }
        val locale = requireNotNull(PluginHosts.capabilities(PluginHosts.LOCALE))
        assertTrue(locale.actions && locale.conditions)
        assertFalse(locale.queries || locale.pluginEvents || locale.eventFilters || locale.variables)
    }

    @Test
    fun blockedHostDoesNotPreventDeliveryToTheNextHost() {
        val delivered = mutableListOf<String>()
        PluginHosts.forEachQueryHost {
            if (it == PluginHosts.MACRODROID) throw SecurityException()
            delivered += it
        }
        assertEquals(listOf(PluginHosts.TASKER, PluginHosts.AUTOMATE), delivered)
    }

    @Test
    fun unknownPackagesHaveNoCapabilitiesAndCannotEditCredentials() {
        assertEquals(null, PluginHosts.capabilities("com.example.other"))
        assertFalse(PluginHosts.isEditorCaller("com.example.other"))
        assertTrue(PluginHosts.hosts.all { PluginHosts.isEditorCaller(it.packageName) })
    }
}
