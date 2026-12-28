package pl.nes0x.nesland.integration.automation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.nes0x.nesland.integration.tasker.PluginHosts

class AutomationPluginTest {
    @Test
    fun `plugin hosts recognize Locale compatible editors`() {
        assertTrue(PluginHosts.isEditorCaller(PluginHosts.TASKER))
        assertTrue(PluginHosts.isEditorCaller(PluginHosts.MACRODROID))
        assertTrue(PluginHosts.isEditorCaller(PluginHosts.AUTOMATE))
        assertTrue(PluginHosts.isEditorCaller(PluginHosts.LOCALE))
        assertFalse(PluginHosts.isEditorCaller("com.example.other"))
        assertFalse(PluginHosts.isEditorCaller(null))
    }
}
