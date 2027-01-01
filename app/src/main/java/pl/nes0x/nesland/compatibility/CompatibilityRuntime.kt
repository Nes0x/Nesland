package pl.nes0x.nesland.compatibility

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import java.util.concurrent.CopyOnWriteArraySet

/** Explicit manual pause is separate from the per-app accessibility suspension session.
 * The latter never changes the notification or Island data-processing epoch.
 */
internal const val UNVERIFIED_FOREGROUND = "!unknown"

internal class AccessibilityEntryTrigger {
    private var lastApp: String? = null
    fun reset() { lastApp = null }
    fun isCurrent(packageName: String?) = lastApp == packageName

    /** Only an actual app transition may start a session. System dialogs and duplicate events do not. */
    fun onApp(packageName: String?, config: CompatibilityConfig): Boolean {
        if (packageName.isNullOrBlank() || packageName in CompatibilitySettings.excludedPackages) return false
        if (lastApp == packageName) return false
        lastApp = packageName
        return !config.manualPaused && !config.ownAccessibilityDisabled &&
            config.apps[packageName]?.let { it.enabled && it.suspendAccessibility } == true
    }
}

object CompatibilityRuntime {
    private val listeners = CopyOnWriteArraySet<(Boolean) -> Unit>()
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var application: Context? = null
    @Volatile private var config: CompatibilityConfig? = null
    private data class Snapshot(val paused: Boolean = false, val epoch: Long = 0, val resumedAt: Long = Long.MIN_VALUE)
    @Volatile private var snapshot = Snapshot()
    val epoch: Long get() = snapshot.epoch
    val isPaused: Boolean get() = snapshot.paused
    internal fun mayReportExpiry(deadline: Long): Boolean =
        snapshot.let { !it.paused && deadline > it.resumedAt }

    private val entry = AccessibilityEntryTrigger()
    private var owner: Any? = null
    private var onManualPause: ((Boolean) -> Unit)? = null
    private var observedPreferences: SharedPreferences? = null
    private val preferencesListener = SharedPreferences.OnSharedPreferenceChangeListener { source, _ ->
        fun update() {
            val app = application ?: return
            if (source !== observedPreferences) return
            val latest = CompatibilitySettings.read(app)
            if (latest == config) return
            if (latest.apps != config?.apps) entry.reset()
            config = latest
            updateManualPause(latest.manualPaused)
        }
        if (Looper.myLooper() == main.looper) update() else main.post { update() }
    }

    @Synchronized
    private fun initialize(context: Context) {
        val app = context.applicationContext
        val preferences = app.getSharedPreferences(CompatibilitySettings.preferencesName, Context.MODE_PRIVATE)
        if (application === app && observedPreferences === preferences) return

        // Reconnecting must observe the current store, even if a previous owner initialized the runtime.
        observedPreferences?.unregisterOnSharedPreferenceChangeListener(preferencesListener)
        observedPreferences = preferences
        entry.reset()
        owner = null
        onManualPause = null
        preferences.registerOnSharedPreferenceChangeListener(preferencesListener)
        config = CompatibilitySettings.read(app)
        snapshot = Snapshot(paused = config?.manualPaused == true)
        application = app
    }

    fun isPaused(context: Context): Boolean {
        if (application !== context.applicationContext) initialize(context)
        return isPaused
    }

    fun addListener(listener: (Boolean) -> Unit) { listeners.add(listener) }
    fun removeListener(listener: (Boolean) -> Unit) { listeners.remove(listener) }

    internal fun isProtectedPackage(context: Context, packageName: String?): Boolean {
        if (application !== context.applicationContext) initialize(context)
        return packageName != null && config?.apps?.get(packageName)?.let { it.enabled && it.suspendAccessibility } == true
    }

    internal fun connect(context: Context, owner: Any, onTransition: (Boolean) -> Unit) {
        initialize(context)
        config = CompatibilitySettings.read(context)
        entry.reset()
        this.owner = owner
        onManualPause = onTransition
        val previous = isPaused
        updateManualPause(config?.manualPaused == true)
        if (previous == isPaused) notifyListener(onTransition, isPaused)
    }

    internal fun disconnect(owner: Any) {
        if (this.owner !== owner) return
        this.owner = null
        onManualPause = null
        entry.reset()
    }

    /** Window events are hints only. The independent recovery service verifies live task visibility
     * before it requests disableSelf, and never starts a second session while one is active.
     */
    internal fun onAppChanged(owner: Any, packageName: String?) {
        if (this.owner !== owner) return
        val current = config ?: return
        val pkg = packageName ?: return
        if (entry.onApp(pkg, current) && !CompatibilityRecoveryService.active) {
            // Return from the accessibility callback before starting the foreground service.
            main.post {
                val app = application ?: return@post
                val latest = config ?: return@post
                if (this.owner === owner && entry.isCurrent(pkg) &&
                    !latest.manualPaused && !latest.ownAccessibilityDisabled &&
                    latest.apps[pkg]?.let { it.enabled && it.suspendAccessibility } == true &&
                    !CompatibilityRecoveryService.active
                ) CompatibilityRecoveryService.start(app)
            }
        }
    }

    private fun updateManualPause(paused: Boolean) {
        val old = snapshot
        if (old.paused == paused) return
        snapshot = Snapshot(paused, old.epoch + 1, if (paused) old.resumedAt else System.currentTimeMillis())
        onManualPause?.let { notifyListener(it, paused) }
        listeners.forEach { if (snapshot.epoch == old.epoch + 1) notifyListener(it, paused) }
    }

    private fun notifyListener(listener: (Boolean) -> Unit, paused: Boolean) {
        runCatching { listener(paused) }.onFailure {
            android.util.Log.e("CompatibilityRuntime", "Manual pause listener failed", it)
        }
    }
}
