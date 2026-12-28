package pl.nes0x.nesland.integration.tasker

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.joaomgcd.taskerpluginlibrary.TaskerPluginConstants
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.integration.api.IslandApiAccess
import pl.nes0x.nesland.integration.automation.app.AppAutomationCatalog

@RunWith(AndroidJUnit4::class)
class AppTaskerProtocolAndroidTest {
    @Test
    fun appGrantIsSeparateAndRealCommandsStatesAndChangeQueriesUseTheCatalog() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext
        val names = mutableSetOf<String>()
        val requests = mutableListOf<Intent>()
        val context = object : ContextWrapper(app) {
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(name: String, mode: Int) =
                app.getSharedPreferences("app_tasker_protocol_test_$name".also { names.add(it) }, mode)
            // Never send a synthetic test query to a real Tasker installation.
            override fun sendBroadcast(intent: Intent) { requests += Intent(intent) }
        }
        val setting = requireNotNull(AppAutomationCatalog.find("island_timeout_ms"))
        try {
            instrumentation.runOnMainSync {
                AppAutomationAccess.setEnabled(context, false)
                val islandToken = IslandApiAccess.token(context)
                val change = mapOf(
                    AppTaskerFields.SETTING to setting.id,
                    AppTaskerFields.OPERATION to AppTaskerOperation.SET.wire,
                    AppTaskerFields.VALUE to "4500",
                )
                fun intent(block: AppTaskerBlock, fields: Map<String, String>, authorization: String): Intent =
                    AppTaskerProtocol.createIntent(context, block, fields, authorization).apply {
                        action = if (block.isCondition) TaskerPluginConstants.ACTION_QUERY_CONDITION
                            else TaskerPluginConstants.ACTION_FIRE_SETTING
                    }

                assertFalse(AppAutomationAccess.isEnabled(context))
                assertTrue(runCatching { AppTaskerProtocol.execute(context, intent(AppTaskerBlock.ACTION, change, islandToken)) }.isFailure)
                AppAutomationAccess.setEnabled(context, true)
                val appToken = AppAutomationAccess.tokenForEditor(context)
                assertNotEquals(islandToken, appToken)
                assertTrue(runCatching { AppTaskerProtocol.execute(context, intent(AppTaskerBlock.ACTION, change, islandToken)) }.isFailure)

                setting.write(context, "3000")
                val set = intent(AppTaskerBlock.ACTION, change, appToken)
                assertTrue(AppTaskerProtocol.isAppBlock(set))
                val output = AppTaskerProtocol.execute(context, set)
                assertEquals("4500", output?.getString("%nesland_app_value"))
                assertEquals("4500", setting.read(context))

                val state = change + (AppTaskerFields.OPERATION to AppTaskerOperation.EQUALS.wire)
                assertNotNull(AppTaskerProtocol.execute(context, intent(AppTaskerBlock.STATE, state, appToken)))
                val mismatch = state + (AppTaskerFields.VALUE to "5000")
                assertNull(AppTaskerProtocol.execute(context, intent(AppTaskerBlock.STATE, mismatch, appToken)))
                val badSetting = change + (AppTaskerFields.SETTING to "token")
                assertTrue(runCatching { AppTaskerProtocol.execute(context, intent(AppTaskerBlock.ACTION, badSetting, appToken)) }.isFailure)
                val badValue = change + (AppTaskerFields.VALUE to "-1")
                assertTrue(runCatching { AppTaskerProtocol.execute(context, intent(AppTaskerBlock.ACTION, badValue, appToken)) }.isFailure)

                // Let the main-loop listener drain after the repository caches have been updated.
            }
            instrumentation.waitForIdleSync()
            instrumentation.runOnMainSync {
                assertTrue(requests.any { it.getStringExtra(TaskerPluginConstants.EXTRA_ACTIVITY) == AppTaskerBlock.EVENT.activity })
                assertTrue(requests.any { it.getStringExtra(TaskerPluginConstants.EXTRA_ACTIVITY) == AppTaskerBlock.STATE.activity })
                val appToken = AppAutomationAccess.tokenForEditor(context)
                AppAutomationAccess.setEnabled(context, false)
                AppAutomationAccess.setEnabled(context, true)
                assertNotEquals(appToken, AppAutomationAccess.tokenForEditor(context))
            }
        } finally {
            instrumentation.runOnMainSync {
                AppAutomationAccess.setEnabled(context, false)
                names.forEach { app.deleteSharedPreferences(it) }
            }
        }
    }
}
