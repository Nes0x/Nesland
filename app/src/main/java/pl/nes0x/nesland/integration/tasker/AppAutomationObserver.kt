package pl.nes0x.nesland.integration.tasker

import android.content.Context
import pl.nes0x.nesland.compatibility.CompatibilityRuntime
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import com.sameerasw.essentials.data.repository.SettingsRepository
import pl.nes0x.nesland.integration.automation.app.AppAutomationCatalog

/**
 * Observe actual catalog value changes in the existing application process.
 * No continuous polling or service, no broadcasts for unchanged writes or startup snapshot.
 */
internal object AppAutomationObserver {
    private var registered: SharedPreferences? = null
    private val snapshot = mutableMapOf<String, String>()
    private val main by lazy { Handler(Looper.getMainLooper()) }
    private val pendingKeys = linkedSetOf<String?>()
    private var session = 0L
    private var scheduled = false

    private var listener: SharedPreferences.OnSharedPreferenceChangeListener? = null
    private var compatibilityListener: ((Boolean) -> Unit)? = null

    @Synchronized
    fun configure(context: Context) {
        val app = context.applicationContext
        if (compatibilityListener == null) {
            compatibilityListener = { resetCompatibilityBaseline(app) }
            CompatibilityRuntime.addListener(requireNotNull(compatibilityListener))
        }
        val enabled = AppAutomationAccess.isEnabled(app)
        if (enabled == (registered != null)) return
        session += 1
        pendingKeys.clear()
        scheduled = false
        if (!enabled) {
            listener?.let { registered?.unregisterOnSharedPreferenceChangeListener(it) }
            registered = null
            listener = null
            snapshot.clear()
            // An already true automation condition must be reevaluated after access is revoked.
            AppTaskerProtocol.refreshStates(app)
            return
        }
        val preferences = app.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
        if (!CompatibilityRuntime.isPaused(app)) readBaseline(app)
        val registration = session
        val callback = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> enqueue(app, registration, key) }
        listener = callback
        registered = preferences
        preferences.registerOnSharedPreferenceChangeListener(callback)
    }

    @Synchronized
    private fun resetCompatibilityBaseline(context: Context) {
        pendingKeys.clear()
        scheduled = false
        AppTaskerProtocol.resetEvents()
        if (registered != null && !CompatibilityRuntime.isPaused(context)) readBaseline(context)
        else snapshot.clear()
    }

    private fun readBaseline(context: Context) {
        snapshot.clear()
        AppAutomationCatalog.entries.forEach { setting ->
            runCatching { setting.normalize(setting.read(context)) }.getOrNull()?.let { snapshot[setting.id] = it }
        }
    }

    /** SettingsRepository setters may update in-memory caches just after apply() notifies. */
    @Synchronized
    private fun enqueue(context: Context, registration: Long, key: String?) {
        if (registration != session || registered == null || !AppAutomationAccess.isEnabled(context) || CompatibilityRuntime.isPaused(context)) return
        val epoch = CompatibilityRuntime.epoch
        pendingKeys += key
        if (scheduled) return
        scheduled = true
        main.post { drain(context, registration, epoch) }
    }

    @Synchronized
    private fun drain(context: Context, registration: Long, epoch: Long) {
        if (epoch != CompatibilityRuntime.epoch || CompatibilityRuntime.isPaused(context)) return
        if (registration != session || registered == null || !AppAutomationAccess.isEnabled(context)) return
        val keys = pendingKeys.toList()
        pendingKeys.clear()
        scheduled = false
        val affected = if (null in keys) AppAutomationCatalog.entries
            else keys.filterNotNull().flatMap(AppAutomationCatalog::changedByPreference).distinctBy { it.id }
        val changes = affected.mapNotNull { setting ->
            val next = runCatching { setting.normalize(setting.read(context)) }.getOrNull()
                ?: return@mapNotNull null
            val previous = snapshot.put(setting.id, next) ?: return@mapNotNull null
            if (previous == next) null else AppSettingChange(setting.id, previous, next)
        }
        AppTaskerProtocol.emit(context, changes)
    }
}
