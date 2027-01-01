/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Core Application Entrypoint
 * File: EssentialsApp.kt
 * Description: Main application entrypoint for EssentialsApp.kt.
 */

package com.sameerasw.essentials

import com.sameerasw.essentials.ui.state.MarqueeSpeed
import com.sameerasw.essentials.ui.theme.UiDesignState
import android.app.Application
import android.content.Context
import com.sameerasw.essentials.utils.ShizukuUtils
import eu.darken.porter.bridge.PorterShizukuBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.lsposed.hiddenapibypass.HiddenApiBypass

class EssentialsApp : Application() {
    companion object {
        lateinit var context: Context
            private set
    }

    override fun onCreate() {
        super.onCreate()
        context = applicationContext
        com.sameerasw.essentials.utils.LogManager.init(this)
        com.sameerasw.essentials.utils.OwnAppForeground.register(this)
        val settings = com.sameerasw.essentials.data.repository.SettingsRepository(this)
        settings.syncTorchRestriction()
        com.sameerasw.essentials.island.ui.IslandMotion.bind(com.sameerasw.essentials.data.repository.SettingsRepository.islandRenderer(this, pl.nes0x.nesland.playground.IslandRenderSettings::accepts))
        UiDesignState.applyFirstRunDefaults(this)
        com.sameerasw.essentials.ui.theme.SystemFontState.init(this)
        MarqueeSpeed.init(this)
        com.sameerasw.essentials.ui.state.WhatsNewState.init(this)
        pl.nes0x.nesland.integration.tasker.AppAutomationObserver.configure(this)

        try {
            resources?.configuration
        } catch (e: Exception) {
        }

        try {
            HiddenApiBypass.addHiddenApiExemptions("")
        } catch (_: Throwable) {
        }

        PorterShizukuBridge.start(CoroutineScope(SupervisorJob() + Dispatchers.Default))
        ShizukuUtils.initialize()
        com.sameerasw.essentials.utils.CarConnectionMonitor
            .initialize(this)

        com.sameerasw.essentials.utils.ServiceUtils
            .startRequiredServices(this)

        CoroutineScope(Dispatchers.IO).launch {
            if (com.sameerasw.essentials.utils.ShellUtils.isRootEnabled(this@EssentialsApp)) {
                com.sameerasw.essentials.utils.RootUtils
                    .isRootPermissionGranted()
            }
        }
    }
}
