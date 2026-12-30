package pl.nes0x.nesland.integration.automation.app

import android.content.Context
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.IslandHardwareSupport
import com.sameerasw.essentials.utils.PermissionUtils

internal object AppAutomationGuards {
    fun island(context: Context): Boolean = PermissionUtils.isAccessibilityServiceEnabled(context) &&
        PermissionUtils.hasNotificationListenerPermission(context)

    fun nfc(context: Context): Boolean = IslandHardwareSupport.detect(context).block("nfc") == null

    fun flashlight(context: Context): Boolean = IslandHardwareSupport.detect(context).block("flashlight") == null

    fun devices(context: Context): Boolean = IslandHardwareSupport.detect(context).block("devices") == null &&
        PermissionUtils.hasBluetoothPermission(context)

    fun notificationFeature(context: Context): Boolean =
        PermissionUtils.hasNotificationListenerPermission(context) && SettingsRepository(context).isIslandShowNotificationsEnabled()

    fun hubDisabled(context: Context): Boolean = !SettingsRepository(context).isIslandNotifHubEnabled()
}
