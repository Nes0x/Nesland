package pl.nes0x.nesland.compatibility

import android.content.ComponentName
import android.os.Binder
import android.os.IBinder
import android.os.Parcel
import android.os.Process
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper

/** Event-only task visibility monitor. No task contents, screenshot or event data is retained. */
internal class CompatibilityTaskMonitor private constructor(
    private val manager: Any,
    private val contract: Class<*>,
    private val listener: Any,
    private val listenerType: Class<*>,
) {
    fun visiblePackages(): Set<String>? = runCatching {
        val roots = contract.getMethod("getAllRootTaskInfos").invoke(manager) as? List<*> ?: return null
        buildSet {
            for (root in roots) {
                if (root == null) return null
                if (!root.javaClass.getField("visible").getBoolean(root)) continue
                val top = root.javaClass.getField("topActivity").get(root) as? ComponentName ?: return null
                add(top.packageName)
                // Include every child of a visible root conservatively (e.g. split-screen).
                val children = root.javaClass.getField("childTaskNames").get(root) as? Array<*> ?: return null
                for (child in children) {
                    val component = (child as? String)?.let(ComponentName::unflattenFromString) ?: return null
                    add(component.packageName)
                }
            }
        }.takeIf { packages -> packages.any { it !in CompatibilitySettings.excludedPackages } }
    }.getOrNull()

    fun close() {
        runCatching { contract.getMethod("unregisterTaskStackListener", listenerType).invoke(manager, listener) }
    }

    companion object {
        private const val MANAGER = "android.app.IActivityTaskManager"
        private const val LISTENER = "android.app.ITaskStackListener"

        fun open(onChanged: () -> Unit): CompatibilityTaskMonitor? = runCatching {
            val binder = requireNotNull(SystemServiceHelper.getSystemService("activity_task"))
            val contract = Class.forName(MANAGER)
            val manager = Class.forName("$MANAGER\$Stub").getMethod("asInterface", IBinder::class.java)
                .invoke(null, ShizukuBinderWrapper(binder)) ?: return null
            val listenerType = Class.forName(LISTENER)
            val callback = object : Binder() {
                init { attachInterface(null, LISTENER) }
                override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
                    if (code !in FIRST_CALL_TRANSACTION..LAST_CALL_TRANSACTION) {
                        return super.onTransact(code, data, reply, flags)
                    }
                    if (Binder.getCallingUid() != Process.SYSTEM_UID) return false
                    data.enforceInterface(LISTENER)
                    // We only use the callback as a change signal. Never decode its payload.
                    onChanged()
                    return true
                }
            }
            val listener = Class.forName("$LISTENER\$Stub").getMethod("asInterface", IBinder::class.java)
                .invoke(null, callback) ?: return null
            contract.getMethod("registerTaskStackListener", listenerType).invoke(manager, listener)
            CompatibilityTaskMonitor(manager, contract, listener, listenerType)
        }.getOrNull()
    }
}
