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
    private val _hasDraft = MutableStateFlow(false)
    val hasDraft = _hasDraft.asStateFlow()
    private val _revision = MutableStateFlow(0)
    val revision = _revision.asStateFlow()
    const val SETTING = "island_playground_mode"
    @Volatile var generation = 0L
        private set
    val sessionId: Long? get() = synchronized(lock) { generation.takeIf { _active.value } }
    private var sessionView: View? = null
    private var requestedSource: String? = null
    private val overrides = linkedMapOf<String, Any?>()
    private val baseline = linkedMapOf<String, Any?>()
    private val views = mutableListOf<View>()
    private var backing: SharedPreferences? = null
    private var uiView: View? = null
    private var rendererView: View? = null

    fun start() = synchronized(lock) {
        if (!_active.value) {
            overrides.clear()
            baseline.clear()
            requestedSource = null
            generation++
            _active.value = true
            _revision.value++
        }
    }

    /** Discard, never restore an old disk snapshot or write test values to disk. */
    fun stop() {
        val (token, changed) = synchronized(lock) {
            if (!_active.value) return
            val keys = overrides.keys.toList()
            sessionView?.let { it.close(); views.remove(it) }
            sessionView = null
            overrides.clear()
            _hasDraft.value = false
            baseline.clear()
            requestedSource = null
            generation++
            _active.value = false
            _revision.value++
            generation to keys
        }
        notifyDraft(token, changed)
    }

    fun review(context: Context): PlaygroundReview? = synchronized(lock) {
        if (!_active.value) return null
        initialize(context)
        reviewLocked(context)
    }

    private fun reviewLocked(context: Context) = PlaygroundChanges.review(
        context, generation, _revision.value, overrides, baseline, requireNotNull(backing).all,
    )

    /** Persist only an explicitly reviewed selection. The review must still match current state. */
    fun applyChanges(context: Context, review: PlaygroundReview, selected: Set<String>): Boolean {
        synchronized(lock) {
            if (!_active.value || selected.isEmpty() || !review.ids.containsAll(selected) ||
                generation != review.session || reviewLocked(context) != review) return false
            val values = review.changes.filter { it.id in selected }.flatMap { it.values.entries }
                .associate { it.key to it.value }
            val editor = requireNotNull(backing).edit()
            values.forEach { (key, value) -> editor.putValue(key, value) }
            // Remove selected overrides before disk notifications. Other draft edits stay isolated.
            values.keys.forEach { key -> overrides.remove(key) }
            values.keys.flatMap(PlaygroundChanges::coupledKeys).toSet().forEach { key ->
                if (PlaygroundChanges.coupledKeys(key).none { it in overrides }) baseline.remove(key)
            }
            if (values.keys.any { it.startsWith("island_haptics_") }) {
                pl.nes0x.nesland.haptics.IslandHapticSettingsStore.invalidate()
            }
            _hasDraft.value = overrides.isNotEmpty()
            editor.apply()
            // Disk listeners already publish the changed keys; do not send a second notification.
            _revision.value++
        }
        return true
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
        // An async save can obtain its Editor only after the screen has been stopped.
        // Bind views opened in a draft to that generation as well as individual edits.
        if (_active.value) {
            sessionView ?: View(requireNotNull(backing), { true }, generation).also { sessionView = it; views += it }
        } else {
            uiView ?: View(requireNotNull(backing), { true }).also { uiView = it; views += it }
        }
    }

    fun isDraft(prefs: SharedPreferences) = _active.value || (prefs is View && prefs.session != null)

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
            _hasDraft.value = false
            baseline.clear()
            uiView = null
            sessionView = null
            rendererView = null
            generation++
            _active.value = false
        }
        backing = prefs
    }

    private fun SharedPreferences.Editor.putValue(key: String, value: Any?) {
        when (value) {
            null -> remove(key)
            is String -> putString(key, value)
            is Boolean -> putBoolean(key, value)
            is Float -> putFloat(key, value)
            is Int -> putInt(key, value)
            is Long -> putLong(key, value)
            is Set<*> -> {
                @Suppress("UNCHECKED_CAST")
                putStringSet(key, (value as Set<String>).toMutableSet())
            }
        }
    }

    private fun copy(value: Any?): Any? = if (value is Set<*>) value.toSet() else value

    private fun notifyDraft(token: Long, keys: List<String>) {
        if (keys.isEmpty()) return
        val current = synchronized(lock) {
            if (generation != token) return
            views.toList()
        }
        val dispatch = Runnable {
            if (generation == token) current.forEach { view -> keys.forEach(view::notifyDraft) }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) dispatch.run()
        else Handler(Looper.getMainLooper()).post(dispatch)
    }

    private class View(
        private val real: SharedPreferences,
        private val accepts: (String) -> Boolean,
        val session: Long? = null,
    ) : SharedPreferences by real {
        private val listeners = linkedSetOf<SharedPreferences.OnSharedPreferenceChangeListener>()
        private val diskListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            val hidden = key != null && synchronized(lock) { _active.value && accepts(key) && overrides.containsKey(key) }
            if (!hidden) notify(key)
        }
        init { real.registerOnSharedPreferenceChangeListener(diskListener) }
        fun close() {
            real.unregisterOnSharedPreferenceChangeListener(diskListener)
            listeners.clear()
        }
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
        private inline fun <T> read(key: String, fromDisk: () -> T, fromDraft: (Any?) -> T): T {
            synchronized(lock) {
                if (_active.value && accepts(key) && key in overrides) return fromDraft(overrides[key])
            }
            return fromDisk()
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
        override fun contains(key: String) = read(key, { real.contains(key) }) { it != null }
        override fun getString(key: String, defValue: String?) =
            read(key, { real.getString(key, defValue) }) { it as? String ?: defValue }
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String>? =
            read(key, { real.getStringSet(key, defValues)?.toMutableSet() }) {
                (it as? Set<String> ?: defValues)?.toMutableSet()
            }
        override fun getBoolean(key: String, defValue: Boolean) =
            read(key, { real.getBoolean(key, defValue) }) { it as? Boolean ?: defValue }
        override fun getFloat(key: String, defValue: Float) =
            read(key, { real.getFloat(key, defValue) }) { it as? Float ?: defValue }
        override fun getInt(key: String, defValue: Int) =
            read(key, { real.getInt(key, defValue) }) { it as? Int ?: defValue }
        override fun getLong(key: String, defValue: Long) =
            read(key, { real.getLong(key, defValue) }) { it as? Long ?: defValue }

        override fun edit(): SharedPreferences.Editor {
            return synchronized(lock) { DraftEditor(real, session ?: generation, _active.value) }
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
        // Slider edits usually touch a single scalar. Avoid copying all preferences on
        // every drag step. A removal or a type change needs the original untyped value.
        private fun diskValue(key: String, value: Any?): Any? {
            if (!real.contains(key)) return null
            return try {
                when (value) {
                    is Boolean -> real.getBoolean(key, false)
                    is Float -> real.getFloat(key, 0f)
                    is Int -> real.getInt(key, 0)
                    is Long -> real.getLong(key, 0L)
                    is String -> real.getString(key, null)
                    is Set<*> -> real.getStringSet(key, null)
                    else -> real.all[key]
                }
            } catch (_: ClassCastException) {
                real.all[key]
            }
        }

        private fun write(sync: Boolean): Boolean {
            val changed = synchronized(lock) {
                // An editor awaiting a callback must never replay its draft after test mode ends.
                if (generation != token || _active.value != testing) return false
                if (!testing) {
                    val editor = real.edit()
                    if (clear) editor.clear()
                    values.forEach { (key, value) -> editor.putValue(key, value) }
                    // SharedPreferences editors are reusable. Consume this batch before
                    // apply/commit dispatches synchronous listeners that may edit again.
                    values.clear()
                    clear = false
                    return if (sync) editor.commit() else { editor.apply(); true }
                }
                val disk = if (clear) real.all else values.mapValues { (key, value) -> diskValue(key, value) }
                val proposed = if (clear) ((disk.keys + overrides.keys).associateWith { null as Any? } + values) else values
                val modified = proposed.filter { (k, v) -> (if (k in overrides) overrides[k] else disk[k]) != v }
                modified.forEach { (key, value) ->
                    if (disk[key] == value) {
                        overrides.remove(key)
                        if (PlaygroundChanges.coupledKeys(key).none { it in overrides }) {
                            PlaygroundChanges.coupledKeys(key).forEach(baseline::remove)
                        }
                    } else {
                        PlaygroundChanges.coupledKeys(key).forEach { sibling ->
                            if (!baseline.containsKey(sibling)) baseline[sibling] = copy(
                                if (sibling in disk) disk[sibling] else diskValue(sibling, null),
                            )
                        }
                        overrides[key] = copy(value)
                    }
                }
                values.clear()
                clear = false
                if (modified.isNotEmpty()) {
                    _hasDraft.value = overrides.isNotEmpty()
                    _revision.value++
                }
                modified.keys.toList()
            }
            notifyDraft(token, changed)
            return true
        }
    }
}
