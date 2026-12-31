package com.sameerasw.essentials.island.model

import android.content.Context
import android.content.pm.PackageManager
import com.sameerasw.essentials.utils.DeviceUtils
import com.sameerasw.essentials.utils.ShizukuServiceDump

/** Only definitive platform absence or an existing safety restriction blocks activation. */
enum class IslandHardwareBlock {
    FlashlightSafetyRestriction, NoFlash, NoBluetooth, NoNfc,
}

data class IslandHardwareSupport(
    val flashlightRestricted: Boolean,
    val flashAvailable: Boolean?,
    val bluetoothAvailable: Boolean?,
    val nfcAvailable: Boolean? = null,
    val flashlightReadOnlyAvailable: Boolean = false,
) {
    fun block(entryId: String): IslandHardwareBlock? = when (entryId) {
        "flashlight" -> when {
            flashAvailable == false -> IslandHardwareBlock.NoFlash
            flashlightRestricted && !flashlightReadOnlyAvailable -> IslandHardwareBlock.FlashlightSafetyRestriction
            else -> null
        }
        "nfc" -> IslandHardwareBlock.NoNfc.takeIf { nfcAvailable == false }
        "devices" -> IslandHardwareBlock.NoBluetooth.takeIf { bluetoothAvailable == false }
        else -> null
    }

    fun effectiveEnabled(entryId: String, requested: Boolean): Boolean = requested && block(entryId) == null

    companion object {
        fun detect(context: Context): IslandHardwareSupport {
            // Uncertain platform queries do not permanently disable a source.
            val pm = runCatching { context.packageManager }.getOrNull()
            val flash = runCatching { pm?.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH) }.getOrNull()
            val bluetooth = runCatching {
                pm?.let {
                    it.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) ||
                        it.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
                }
            }.getOrNull()
            val nfc = runCatching { pm?.hasSystemFeature(PackageManager.FEATURE_NFC) }.getOrNull()
            val restricted = DeviceUtils.isTorchRestrictedDevice()
            return IslandHardwareSupport(restricted, flash, bluetooth, nfc,
                restricted && flash != false && ShizukuServiceDump.hasAccess(context))
        }
    }
}
