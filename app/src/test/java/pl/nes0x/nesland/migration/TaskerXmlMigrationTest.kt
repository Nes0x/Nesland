package pl.nes0x.nesland.migration

import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element
import pl.nes0x.nesland.BuildConfig
import pl.nes0x.nesland.integration.tasker.NeslandTaskerProtocol
import pl.nes0x.taskerislandintegration.tasker.TaskerBlock
import pl.nes0x.taskerislandintegration.tasker.TaskerXmlRecord
import java.io.ByteArrayOutputStream
import javax.xml.parsers.DocumentBuilderFactory

class TaskerXmlMigrationTest {
    private val companionPackage = "pl.nes0x.taskerislandintergration"

    @Test fun pluginCodeMatchesActualExportIdentifiersForAllRecordTypes() {
        assertEquals(370415012, TaskerXmlRecord.ACTION.pluginCode(companionPackage, TaskerBlock.IslandAction.activity))
        assertEquals(1256900802, TaskerXmlRecord.ACTION.pluginCode("com.termux.tasker", "com.termux.tasker.EditConfigurationActivity"))
        // Independently checked against real exported third-party plugin State and Event records.
        assertEquals(563660487, TaskerXmlRecord.STATE.pluginCode("com.joaomgcd.autoshare",
            "com.joaomgcd.autoshare.activity.ActivityConfigReceiveShare"))
        assertEquals(1520257414, TaskerXmlRecord.EVENT.pluginCode("com.joaomgcd.autonotification",
            "com.joaomgcd.autonotification.activity.ActivityConfigNotificationInterceptTaskerEvent"))
    }

    @Test fun convertsOneProfileAndPreservesIdsVariablesAndOtherActions() {
        val profile = """<Profile sr="prof10" ve="2"><id>10</id><mid0>11</mid0><nme>My profile</nme>
            ${record("Event", TaskerBlock.AnyEvent, typed("ti_field_event_filter", "tap") +
            typed("net.dinglisch.android.tasker.extras.VARIABLE_REPLACE_KEYS", "ti_field_event_filter ti_field_token"))}
            ${record("State", TaskerBlock.ActiveState, typed("ti_field_key", "same"))}</Profile>"""
        val task = """<Task sr="task11"><id>11</id><nme>My task</nme>
            ${record("Action", TaskerBlock.IslandAction, typed("ti_field_text", "%BATT% &amp; %ti_value"))}
            ${record("Action", TaskerBlock.Json, typed("ti_field_json", "{&quot;text&quot;:&quot;%ti_value&quot;}"))}
            ${record("Action", TaskerBlock.IslandQuery, typed("ti_field_query_type", "Items"))}
            <Action sr="act4"><code>547</code><Str sr="arg1">%ti_delivery</Str></Action></Task>"""
        val original = document(profile + task)
        val plan = requireNotNull(TaskerXmlMigration.inspect(original))
        assertEquals(TaskerXmlMigration.ExportKind.PROFILE, plan.kind)
        assertEquals(3, plan.actions)
        assertEquals(1, plan.events)
        assertEquals(1, plan.states)
        assertEquals(0, plan.unsupported)
        val output = plan.copy("fresh-device-key")
        assertFalse(output.contains("obsolete-key"))
        val root = parse(output)
        assertEquals("10", root.element("Profile").element("id").textContent)
        assertEquals("11", root.element("Profile").element("mid0").textContent)
        assertEquals("My task", root.element("Task").element("nme").textContent)
        assertEquals("%BATT% & %ti_value", root.element("Action", 0).element("ti_field_text").textContent)
        assertEquals("{\"text\":\"%ti_value\"}", root.element("Action", 1).element("ti_field_json").textContent)
        assertEquals("Items", root.element("Action", 2).element("ti_field_query_type").textContent)
        assertEquals("%ti_delivery", root.element("Action", 3).element("Str").textContent)
        assertEquals("547", root.element("Action", 3).element("code").textContent)
        val event = root.element("Event")
        assertEquals("tap", event.element("ti_field_gesture").textContent)
        assertEquals(0, event.getElementsByTagName("ti_field_event_filter").length)
        assertEquals("ti_field_gesture", event.element("net.dinglisch.android.tasker.extras.VARIABLE_REPLACE_KEYS").textContent)
        val all = listOf(event, root.element("State")) + (0..2).map { root.element("Action", it) }
        val blocks = listOf(TaskerBlock.AnyEvent, TaskerBlock.ActiveState, TaskerBlock.IslandAction, TaskerBlock.Json, TaskerBlock.IslandQuery)
        all.zip(blocks).forEach { (node, block) ->
            assertEquals(BuildConfig.APPLICATION_ID, node.element("Str", 0).textContent)
            assertEquals(NeslandTaskerProtocol.activity(block), node.element("Str", 1).textContent)
            assertEquals(block.name, node.element("nesland_block").textContent)
            assertEquals("true", node.element("nesland_legacy_output").textContent)
            assertEquals("fresh-device-key", node.element("ti_field_token").textContent)
        }
        // A subsequent credential-free copy never reuses a key from earlier export.
        assertFalse(plan.copy(null).contains("fresh-device-key"))
        assertFalse(plan.copy(null).contains("ti_field_token"))
        assertTrue(original.contains("obsolete-key"))
    }

    @Test fun malformedCompanionRecordsAreReportedWithoutChangingTheirIdentityOrCopyingKey() {
        val wrongCode = record("Action", TaskerBlock.IslandAction).replace("<code>370415012</code>", "<code>1</code>")
        val plan = requireNotNull(TaskerXmlMigration.inspect(document("<Task>$wrongCode${record("Action", TaskerBlock.Json, typed("ti_field_json", "{}"))}</Task>")))
        assertEquals(1, plan.converted)
        assertEquals(1, plan.unsupported)
        val node = parse(plan.copy(null)).element("Action", 0)
        assertEquals("1", node.element("code").textContent)
        assertEquals(companionPackage, node.element("Str").textContent)
        assertEquals("IslandAction", node.element("ti_block").textContent)
        assertEquals(0, node.getElementsByTagName("ti_field_token").length)
    }

    @Test fun removesNestedCredentialAndReindexesDynamicJsonFields() {
        val fields = typed("ti_field_json", "{&quot;entries&quot;:[{&quot;key&quot;:&quot;x&quot;,&quot;token&quot;:&quot;batch-secret&quot;}],&quot;token&quot;:&quot;%keysecret&quot;,&quot;z&quot;:&quot;%visible&quot;}") +
            typed("ti_part_json_1", "%keysecret") + typed("ti_part_json_2", "%visible") +
            typed("net.dinglisch.android.tasker.extras.VARIABLE_REPLACE_KEYS", "ti_part_json_1 ti_part_json_2")
        val plan = requireNotNull(TaskerXmlMigration.inspect(document("<Task>${record("Action", TaskerBlock.Json, fields)}</Task>")))
        val output = plan.copy(null)
        assertFalse(output.contains("batch-secret"))
        assertFalse(output.contains("%keysecret"))
        val node = parse(output).element("Action")
        assertFalse(node.element("ti_field_json").textContent.contains("\"token\""))
        assertTrue(node.element("ti_field_json").textContent.contains("%visible"))
        assertEquals("%visible", node.element("ti_part_json_1").textContent)
        assertEquals(0, node.getElementsByTagName("ti_part_json_2").length)
        assertEquals("ti_part_json_1", node.element("net.dinglisch.android.tasker.extras.VARIABLE_REPLACE_KEYS").textContent)
    }

    @Test fun unknownQueryAndCommandAreNotSilentlyMigrated() {
        val query = record("Action", TaskerBlock.IslandQuery, typed("ti_field_query_type", "Unknown"))
        val command = record("Action", TaskerBlock.IslandAction, typed("ti_field_action", "unknown"))
        val plan = requireNotNull(TaskerXmlMigration.inspect(document("<Task>$query$command</Task>")))
        assertEquals(0, plan.converted)
        assertEquals(2, plan.unsupported)
    }

    @Test fun acceptsProjectExportsButNotFullBackupsOrUnboundedXml() {
        val task = "<Task>${record("Action", TaskerBlock.IslandAction)}</Task>"
        assertEquals(TaskerXmlMigration.ExportKind.TASK, TaskerXmlMigration.inspect(document(task))?.kind)
        assertEquals(TaskerXmlMigration.ExportKind.PROJECT, TaskerXmlMigration.inspect(document("<Project/>$task"))?.kind)
        assertNull(TaskerXmlMigration.inspect(document("<Project/><Project/>$task")))
        assertNull(TaskerXmlMigration.inspect(document("<Prefs/>$task")))
        assertNull(TaskerXmlMigration.inspect("<!DOCTYPE TaskerData [<!ENTITY x SYSTEM 'file:///private'>]>" + document(task)))
        assertNull(TaskerXmlMigration.inspect(document("<Task>" + "<deep>".repeat(70) + "</deep>".repeat(70) + "</Task>")))
        assertNull(TaskerXmlMigration.inspect("not xml"))
    }

    private fun record(tag: String, block: TaskerBlock, extra: String = ""): String =
        """<$tag><code>${block.type.record.pluginCode(companionPackage, block.activity)}</code>
            <Bundle sr="arg0"><Vals sr="val">
              ${typed("ti_block", block.name)}${typed("ti_builder_version", "1", "java.lang.Integer")}
              ${typed("net.dinglisch.android.tasker.subbundled", "true", "java.lang.Boolean")}
              ${typed("ti_field_token", "obsolete-key")}$extra
            </Vals></Bundle><Str sr="arg1" ve="3">$companionPackage</Str>
            <Str sr="arg2" ve="3">${block.activity}</Str><Int sr="arg3" val="5"/></$tag>"""

    private fun typed(key: String, value: String, type: String = "java.lang.String") =
        "<$key>$value</$key><$key-type>$type</$key-type>"

    private fun document(records: String): String = """<TaskerData sr="" dvi="1" tv="6.5.11">$records</TaskerData>"""
    private fun TaskerXmlMigration.Plan.copy(credential: String?): String =
        ByteArrayOutputStream().also { writeCopy(it, credential) }.toString("UTF-8")
    private fun parse(xml: String): Element =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml.byteInputStream()).documentElement
    private fun Element.element(tag: String, index: Int = 0): Element =
        getElementsByTagName(tag).item(index) as Element
}
