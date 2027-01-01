package com.sameerasw.essentials.island.plugins.flashlight

import android.content.Context
import android.os.Binder
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper
import java.lang.reflect.Method

internal enum class TorchOffResult { Disabled, Failed, Cancelled }

/** A single OFF-only request, never a camera connection or a guessed transaction code. */
internal object PrivilegedTorchOffController {
    private const val INTERFACE = "android.hardware.ICameraService"
    private const val CAMERA_SERVICE = "media.camera"
    private const val ATTRIBUTION_STATE = "android.content.AttributionSourceState"
    private const val DEFAULT_DEVICE = 0
    private const val DEFAULT_POLICY = 0
    private const val SHELL_UID = 2000
    private const val SHELL_PACKAGE = "com.android.shell"

    // AOSP Android 14 uses 3 parameters, Android 15 release uses device ID and
    // policy, Android 15 QPR2+ uses AttributionSourceState and policy. Resolve
    // the exact interface exposed by the device; never try a second signature
    // after dispatch. Only the default physical device context is supported.
    private data class OffRequest(val method: Method, val proxy: Any, val args: Array<Any>)

    private fun prepare(context: Context, cameraId: String): OffRequest? = runCatching {
        if (!PrivilegedTorchReader.hasAccess(context)) return null
        if (Build.VERSION.SDK_INT >= 34 && context.deviceId != DEFAULT_DEVICE) return null
        val binder = SystemServiceHelper.getSystemService(CAMERA_SERVICE) ?: return null
        if (binder.interfaceDescriptor != INTERFACE) return null
        val service = Class.forName(INTERFACE)
        val proxy = Class.forName("$INTERFACE\$Stub").getMethod("asInterface", IBinder::class.java)
            .invoke(null, ShizukuBinderWrapper(binder)) ?: return null
        val methods = service.methods.filter { method ->
            method.name == "setTorchMode" && method.returnType == Void.TYPE &&
                method.parameterTypes.map { it.name } in setOf(
                    listOf("java.lang.String", "boolean", "android.os.IBinder"),
                    listOf("java.lang.String", "boolean", "android.os.IBinder", "int", "int"),
                    listOf("java.lang.String", "boolean", "android.os.IBinder", ATTRIBUTION_STATE, "int"),
                )
        }
        val method = methods.singleOrNull() ?: return null
        val tail: List<Any> = when {
            method.parameterCount == 3 -> emptyList()
            method.parameterTypes[3] == Int::class.javaPrimitiveType -> listOf(DEFAULT_DEVICE, DEFAULT_POLICY)
            else -> {
                // Use the actually authorized Shizuku shell identity. Do not invent
                // another app attribution or a root package if the identity differs.
                val uid = Shizuku.getUid()
                if (uid != SHELL_UID || context.packageManager.getPackageUid(SHELL_PACKAGE, 0) != uid) return null
                val type = method.parameterTypes[3]
                val state = type.getDeclaredConstructor().newInstance()
                type.getField("uid").setInt(state, uid)
                type.getField("pid").setInt(state, -1) // AOSP USE_CALLING_PID
                type.getField("packageName").set(state, SHELL_PACKAGE)
                type.getField("deviceId").setInt(state, DEFAULT_DEVICE)
                type.getField("next").set(state, java.lang.reflect.Array.newInstance(type, 0))
                listOf(state, DEFAULT_POLICY)
            }
        }
        OffRequest(method, proxy, (listOf(cameraId, false, Binder()) + tail).toTypedArray())
    }.getOrNull()

    suspend fun disable(context: Context, expectedCamera: String, mayContinue: () -> Boolean): TorchOffResult =
        disable(
            expectedCamera,
            read = { PrivilegedTorchReader.snapshot(context) },
            mayContinue = { mayContinue() && PrivilegedTorchReader.hasAccess(context) },
            request = request@ { cameraId ->
                val request = withContext(Dispatchers.IO) { prepare(context, cameraId) } ?: return@request false
                // The interface lookup can take time; confirm ON and the same camera
                // again immediately before dispatch. A thrown invocation may already
                // have dispatched, so never try another variant or resend.
                val current = PrivilegedTorchReader.snapshot(context)
                if (current == null || current.cameraId != cameraId || !current.enabled || !mayContinue()) return@request false
                withContext(Dispatchers.IO) {
                    if (!withContext(Dispatchers.Main.immediate) { mayContinue() && PrivilegedTorchReader.hasAccess(context) })
                        false
                    else if (!PrivilegedTorchReader.hasAccess(context)) false
                    else {
                        currentCoroutineContext().ensureActive()
                        runCatching { request.method.invoke(request.proxy, *request.args) }
                        true
                    }
                }
            },
        )

    /** Verification is also required after an ambiguous response; never retry the write. */
    internal suspend fun disable(
        expectedCamera: String,
        read: suspend () -> TorchSnapshot?,
        mayContinue: () -> Boolean,
        request: suspend (String) -> Boolean,
        pause: suspend (Long) -> Unit = { delay(it) },
    ): TorchOffResult {
        currentCoroutineContext().ensureActive()
        if (!mayContinue()) return TorchOffResult.Cancelled
        val before = read()
        currentCoroutineContext().ensureActive()
        if (!mayContinue()) return TorchOffResult.Cancelled
        if (before == null || before.cameraId != expectedCamera) return TorchOffResult.Failed
        if (!before.enabled) return TorchOffResult.Disabled
        if (!request(before.cameraId)) return if (!mayContinue()) TorchOffResult.Cancelled else TorchOffResult.Failed
        repeat(3) {
            currentCoroutineContext().ensureActive()
            if (!mayContinue()) return TorchOffResult.Cancelled
            val after = read()
            currentCoroutineContext().ensureActive()
            if (!mayContinue()) return TorchOffResult.Cancelled
            if (after != null && after.cameraId != expectedCamera) return TorchOffResult.Failed
            if (after?.enabled == false) return TorchOffResult.Disabled
            if (it < 2) pause(300)
        }
        return TorchOffResult.Failed
    }
}
