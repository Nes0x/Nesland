package pl.nes0x.nesland.integration.tasker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.joaomgcd.taskerpluginlibrary.TaskerPluginConstants
import net.dinglisch.android.tasker.TaskerPlugin
import pl.nes0x.islandkit.cards.configuration.configurationMessage
import pl.nes0x.nesland.R

/** Synchronous Locale/Tasker receiver for independent Island and App automation blocks. */
class NeslandPluginReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TaskerPluginConstants.ACTION_FIRE_SETTING &&
            intent.action != TaskerPluginConstants.ACTION_QUERY_CONDITION
        ) return
        val condition = intent.action == TaskerPluginConstants.ACTION_QUERY_CONDITION
        val output = Bundle()
        val code = try {
            val variables = if (AppTaskerProtocol.isAppBlock(intent)) {
                AppTaskerProtocol.execute(context, intent)
            } else {
                NeslandTaskerProtocol.execute(context, intent)
            }
            if (variables != null) TaskerPlugin.addVariableBundle(output, variables)
            when {
                !condition -> TaskerPlugin.Setting.RESULT_CODE_OK
                variables != null -> TaskerPluginConstants.RESULT_CONDITION_SATISFIED
                else -> TaskerPluginConstants.RESULT_CONDITION_UNSATISFIED
            }
        } catch (exception: Exception) {
            TaskerPlugin.addVariableBundle(
                output,
                Bundle().apply {
                    putString("%err", "1")
                    putString("%errmsg", exception.configurationMessage(context, R.string.island_tasker_err_configuration))
                },
            )
            if (condition) TaskerPluginConstants.RESULT_CONDITION_UNSATISFIED else TaskerPlugin.Setting.RESULT_CODE_FAILED
        }
        if (isOrderedBroadcast) setResult(code, null, output)
    }
}
