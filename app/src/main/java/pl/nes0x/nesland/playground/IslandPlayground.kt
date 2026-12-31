package pl.nes0x.nesland.playground

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.sameerasw.essentials.data.repository.SettingsRepository

/**
 * One process-local test session. Ordinary persistence, backups, native source services and
 * the public automation API continue using their original SharedPreferences.
 */
internal object IslandPlayground {
    private val lock = Any()
    private val _active = MutableStateFlow(false)
    val active = _active.asStateFlow()
    private val _revision = MutableStateFlow(0)
    val revision = _revision.asStateFlow()
    private var generation = 0L
    private var requestedSource: String? = null
    private val overrides = linkedMapOf<String, Any?>()
    private val views = mutableListOf<View>()
    private var backing: SharedPreferences? = null
    private var uiView: View? = null
    private var rendererView: View? = null

    fun start() = synchronized(lock) {
        if (!_active.value) {
            overrides.clear()
            requestedSource = null
            generation++
            _active.value = true
            _revision.value++
        }
    }

    /** Discard, never restore an old disk snapshot or write test values to disk. */
    fun stop() {
        val changed = synchronized(lock) {
            if (!_active.value) return
            val keys = overrides.keys.toList()
            overrides.clear()
            requestedSource = null
            generation++
            _active.value = false
            _revision.value++
            keys
        }
        notifyDraft(changed)
    }

    fun reveal(source: String) = synchronized(lock) {
        if (_active.value) {
            requestedSource = source
            _revision.value++
        }
    }

    fun takeReveal(): String? = synchronized(lock) {
        requestedSource.also { requestedSource = null }
    }

    fun editor(context: Context): SharedPreferences = synchronized(lock) {
        initialize(context)
        uiView ?: View(requireNotNull(backing), { true }).also { uiView = it; views += it }
    }

    fun renderer(context: Context, accepts: (String) -> Boolean): SharedPreferences = synchronized(lock) {
        initialize(context)
        rendererView ?: View(requireNotNull(backing), accepts).also { rendererView = it; views += it }
    }

    private fun initialize(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
        if (backing === prefs) return
        // Normally one Android application. This additionally isolates separate test applications.
        if (backing != null) {
            views.forEach(View::close)
            views.clear()
            overrides.clear()
            uiView = null
            rendererView = null
            generation++
            _active.value = false
        }
        backing = prefs
    }

    private fun copy(value: Any?): Any? = if (value is Set<*>) value.toSet() else value

    private fun notifyDraft(keys: List<String>) {
        if (keys.isEmpty()) return
        val current = synchronized(lock) { views.toList() }
        val dispatch = Runnable { current.forEach { view -> keys.forEach(view::notifyDraft) } }
        if (Looper.myLooper() == Looper.getMainLooper()) dispatch.run()
        else Handler(Looper.getMainLooper()).post(dispatch)
    }

    private class View(
        private val real: SharedPreferences,
        private val accepts: (String) -> Boolean,
    ) : SharedPreferences by real {
        private val listeners = linkedSetOf<SharedPreferences.OnSharedPreferenceChangeListener>()
        private val diskListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            val hidden = key != null && synchronized(lock) { _active.value && accepts(key) && overrides.containsKey(key) }
            if (!hidden) notify(key)
        }
        init { real.registerOnSharedPreferenceChangeListener(diskListener) }
        fun close() { real.unregisterOnSharedPreferenceChangeListener(diskListener) }
        private fun notify(key: String?) {
            val snapshot = synchronized(lock) { listeners.toList() }
            snapshot.forEach { it.onSharedPreferenceChanged(this, key) }
        }
        fun notifyDraft(key: String) { if (accepts(key)) notify(key) }

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
            if (listener != null) synchronized(lock) { listeners.add(listener) }
        }
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
            if (listener != null) synchronized(lock) { listeners.remove(listener) }
        }
        private fun value(key: String): Pair<Boolean, Any?> = synchronized(lock) {
            if (_active.value && accepts(key) && key in overrides) true to copy(overrides[key]) else false to null
        }
        override fun getAll(): MutableMap<String, *> = synchronized(lock) {
            val result = real.all.toMutableMap()
            if (_active.value) overrides.forEach { (key, value) ->
                if (accepts(key)) {
                    if (value == null) result.remove(key) else result[key] = copy(value)
                }
            }
            result
        }
        override fun contains(key: String): Boolean {
            val (has, v) = value(key)
            return if (has) v != null else real.contains(key)
        }
        override fun getString(key: String, defValue: String?): String? {
            val (has, v) = value(key)
            return if (has) v as? String ?: defValue else real.getString(key, defValue)
        }
        override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String>? {
            val (has, v) = value(key)
            @Suppress("UNCHECKED_CAST")
            return if (has) (v as? Set<String> ?: defValues)?.toMutableSet() else real.getStringSet(key, defValues)?.toMutableSet()
        }
        override fun getBoolean(key: String, defValue: Boolean): Boolean {
            val (has, v) = value(key)
            return if (has) v as? Boolean ?: defValue else real.getBoolean(key, defValue)
        }
        override fun getFloat(key: String, defValue: Float): Float {
            val (has, v) = value(key)
            return if (has) v as? Float ?: defValue else real.getFloat(key, defValue)
        }
        override fun getInt(key: String, defValue: Int): Int {
            val (has, v) = value(key)
            return if (has) v as? Int ?: defValue else real.getInt(key, defValue)
        }
        override fun getLong(key: String, defValue: Long): Long {
            val (has, v) = value(key)
            return if (has) v as? Long ?: defValue else real.getLong(key, defValue)
        }

        override fun edit(): SharedPreferences.Editor {
            val token = synchronized(lock) { generation to _active.value }
            return DraftEditor(real, token.first, token.second)
        }
    }

    private class DraftEditor(
        private val real: SharedPreferences,
        private val token: Long,
        private val testing: Boolean,
    ) : SharedPreferences.Editor {
        private val values = linkedMapOf<String, Any?>()
        private var clear = false
        override fun putString(key: String, value: String?) = apply { values[key] = value }
        override fun putStringSet(key: String, values: MutableSet<String>?) = apply { this.values[key] = copy(values) }
        override fun putBoolean(key: String, value: Boolean) = apply { values[key] = value }
        override fun putFloat(key: String, value: Float) = apply { values[key] = value }
        override fun putInt(key: String, value: Int) = apply { values[key] = value }
        override fun putLong(key: String, value: Long) = apply { values[key] = value }
        override fun remove(key: String) = apply { values[key] = null }
        override fun clear() = apply { clear = true }
        override fun apply() { write(false) }
        override fun commit(): Boolean = write(true)
        private fun write(sync: Boolean): Boolean {
            val changed = synchronized(lock) {
                // An editor awaiting a callback must never replay its draft after test mode ends.
                if (generation != token || _active.value != testing) return false
                if (!testing) {
                    val editor = real.edit()
                    if (clear) editor.clear()
                    values.forEach { (key, value) ->
                        when (value) {
                            null -> editor.remove(key)
                            is String -> editor.putString(key, value)
                            is Boolean -> editor.putBoolean(key, value)
                            is Float -> editor.putFloat(key, value)
                            is Int -> editor.putInt(key, value)
                            is Long -> editor.putLong(key, value)
                            is Set<*> -> {
                                @Suppress("UNCHECKED_CAST")
                                editor.putStringSet(key, (value as Set<String>).toMutableSet())
                            }
                        }
                    }
                    return if (sync) editor.commit() else { editor.apply(); true }
                }
                val disk = real.all
                val proposed = if (clear) ((disk.keys + overrides.keys).associateWith { null as Any? } + values) else values
                val modified = proposed.filter { (k, v) -> (if (k in overrides) overrides[k] else disk[k]) != v }
                modified.forEach { (key, value) ->
                    if (disk[key] == value) overrides.remove(key) else overrides[key] = copy(value)
                }
                if (modified.isNotEmpty()) _revision.value++
                modified.keys.toList()
            }
            notifyDraft(changed)
            return true
        }
    }
}
