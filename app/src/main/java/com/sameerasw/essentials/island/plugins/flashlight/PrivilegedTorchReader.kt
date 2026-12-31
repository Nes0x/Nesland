package com.sameerasw.essentials.island.plugins.flashlight

import android.content.Context
import com.sameerasw.essentials.utils.ShizukuServiceDump
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class TorchSnapshot(val cameraId: String, val enabled: Boolean)

/** Only a verified, current SystemUI observation is shown; never query or control the camera here. */
internal object PrivilegedTorchReader {
    private const val SYSTEM_UI_SERVICE = "com.android.systemui/.SystemUIService"
    private const val CONTROLLER = "FlashlightControllerImpl"
    private const val HEADER = "FlashlightController state:"

    fun hasAccess(context: Context): Boolean = ShizukuServiceDump.hasAccess(context)

    suspend fun read(context: Context): Boolean? = snapshot(context)?.enabled

    suspend fun snapshot(context: Context): TorchSnapshot? = withContext(Dispatchers.IO) {
        // AOSP SystemUI's targeted DumpHandler supports a named Dumpable. Unlike
        // logcat this is a current state snapshot, contains no notification history,
        // and does not initialize CameraManager in our process.
        val dump = ShizukuServiceDump.read(
            context, Context.ACTIVITY_SERVICE,
            arrayOf("service", SYSTEM_UI_SERVICE, CONTROLLER),
            maxBytes = 16_384, timeoutMs = 2_000L,
        ) ?: return@withContext null
        if (!hasAccess(context)) return@withContext null
        parseSnapshot(dump)
    }

    /** Android vendor differences or unavailable/ambiguous state must stay unknown. */
    fun parse(dump: String): Boolean? = parseSnapshot(dump)?.enabled

    fun parseSnapshot(dump: String): TorchSnapshot? {
        val lines = dump.lineSequence().map(String::trim).toList()
        if (lines.count { it == HEADER } != 1) return null
        val body = lines.dropWhile { it != HEADER }.drop(1)
        fun field(name: String): String? =
            body.filter { it.startsWith("$name=") }.singleOrNull()?.substringAfter('=')
        val cameraId = field("mCameraId") ?: return null
        if (cameraId.isBlank() || cameraId.equals("null", true) || cameraId.length > 128 ||
            cameraId.any { it.isISOControl() || it.isWhitespace() }) return null
        if (field("mTorchAvailable") != "true") return null
        val enabled = when (field("mFlashlightEnabled")) {
            "true" -> true
            "false" -> false
            else -> return null
        }
        return TorchSnapshot(cameraId, enabled)
    }
}
