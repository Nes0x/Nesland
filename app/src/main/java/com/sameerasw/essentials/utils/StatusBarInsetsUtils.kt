package com.sameerasw.essentials.utils

import android.content.Context
import com.sameerasw.essentials.data.repository.SettingsRepository
import pl.nes0x.nesland.R

object StatusBarInsetsUtils {
    private const val HIDDEN_MARGIN = 100
    private const val SHOWN_MARGIN = -1
    private val lock = Any()

    private fun insetCommand(hidden: Boolean): String =
        "cmd statusbar status-bar-insets bottom-margin -r 0 -m ${if (hidden) HIDDEN_MARGIN else SHOWN_MARGIN}"

    /** Restore the selected static setting when SystemUI rebuilds, without changing density. */
    fun reassertHidden(context: Context, stillEligible: () -> Boolean) {
        synchronized(lock) {
            if (stillEligible() && SettingsRepository(context).isIslandHideStatusBarInsetsEnabled() &&
                ShellUtils.hasPermission(context)
            ) {
                ShellUtils.runCommand(
                    context, insetCommand(true), context.getString(R.string.island_hide_status_bar_title), notifyOnError = false,
                )
            }
        }
    }

    fun apply(
        context: Context,
        hidden: Boolean,
    ) = synchronized(lock) {
        // The density bump forces SystemUI to relayout so the inset applies without a rotation
        val command =
            "o=\$(wm density); " +
                "b=\$(echo \"\$o\" | grep Override | grep -o '[0-9]*'); " +
                "p=\$(echo \"\$o\" | grep Physical | grep -o '[0-9]*'); " +
                "d=\${b:-\$p}; " +
                insetCommand(hidden) + "; " +
                "wm density \$((d+5)); " +
                "if [ -n \"\$b\" ]; then wm density \$b; else wm density reset; fi"
        ShellUtils.runCommand(context, command, context.getString(R.string.island_hide_status_bar_title))
    }
}
