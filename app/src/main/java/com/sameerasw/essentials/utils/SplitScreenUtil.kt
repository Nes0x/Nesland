/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Utilities - Windowing
 * File: SplitScreenUtil.kt
 * Description: Toggles split screen for the foreground app through the WMShell shell command.
 */

package com.sameerasw.essentials.utils

import android.content.Context
import pl.nes0x.nesland.R

object SplitScreenUtil {
    private const val WM_SHELL = "dumpsys activity service SystemUIService WMShell"

    // The accessibility split screen global action is rejected on current Android, so this drives WMShell directly.
    private const val TOGGLE_SCRIPT =
        "t=\$(dumpsys activity activities | grep -m1 topResumedActivity | sed -E 's/.* t([0-9]+)\\}.*/\\1/'); " +
            "[ -n \"\$t\" ] || exit 0; " +
            "if $WM_SHELL | grep -q 'isSplitVisible=true'; " +
            "then $WM_SHELL splitscreen exitSplitScreen \$t; " +
            "else $WM_SHELL splitscreen moveToSideStage \$t 0; fi >/dev/null 2>&1"

    fun toggle(context: Context) {
        HapticUtil.performStrongDoubleHaptic(context)
        ShellUtils.runCommand(context, TOGGLE_SCRIPT, context.getString(R.string.diy_action_split_screen))
    }
}
