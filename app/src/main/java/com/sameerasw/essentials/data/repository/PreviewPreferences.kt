package com.sameerasw.essentials.data.repository

import android.content.SharedPreferences

/** Ephemeral preference storage; no file, system writer, or application preference listeners. */
internal class PreviewPreferences(initial: Map<String, *>) : SharedPreferences {
    private val baseline = initial.mapValues { copyValue(it.value) }
    private val values = baseline.toMutableMap()

    internal data class Change(val before: Any?, val after: Any?)

    internal fun changes(): Map<String, Change> = synchronized(this) {
        (baseline.keys + values.keys).mapNotNull { key ->
            val before = baseline[key]
            val after = values[key]
            if (before == after) null else key to Change(copyValue(before), copyValue(after))
        }.toMap()
    }
    private val listeners = linkedSetOf<SharedPreferences.OnSharedPreferenceChangeListener>()

    private fun copyValue(value: Any?): Any? = if (value is Set<*>) value.toSet() else value

    override fun getAll(): MutableMap<String, *> = synchronized(this) {
        values.mapValues { copyValue(it.value) }.toMutableMap()
    }
    override fun contains(key: String) = synchronized(this) { values.containsKey(key) }
    override fun getString(key: String, defValue: String?): String? = synchronized(this) {
        values[key] as? String ?: defValue
    }
    override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String>? = synchronized(this) {
        @Suppress("UNCHECKED_CAST")
        (values[key] as? Set<String> ?: defValues)?.toMutableSet()
    }
    override fun getInt(key: String, defValue: Int) = synchronized(this) { values[key] as? Int ?: defValue }
    override fun getLong(key: String, defValue: Long) = synchronized(this) { values[key] as? Long ?: defValue }
    override fun getFloat(key: String, defValue: Float) = synchronized(this) { values[key] as? Float ?: defValue }
    override fun getBoolean(key: String, defValue: Boolean) = synchronized(this) { values[key] as? Boolean ?: defValue }

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        if (listener != null) synchronized(this) { listeners.add(listener) }
    }
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        if (listener != null) synchronized(this) { listeners.remove(listener) }
    }

    override fun edit(): SharedPreferences.Editor = DraftEditor()

    private inner class DraftEditor : SharedPreferences.Editor {
        private val changes = linkedMapOf<String, Any?>()
        private var clear = false
        override fun putString(key: String, value: String?) = apply { changes[key] = value }
        override fun putStringSet(key: String, values: MutableSet<String>?) = apply { changes[key] = values?.toSet() }
        override fun putInt(key: String, value: Int) = apply { changes[key] = value }
        override fun putLong(key: String, value: Long) = apply { changes[key] = value }
        override fun putFloat(key: String, value: Float) = apply { changes[key] = value }
        override fun putBoolean(key: String, value: Boolean) = apply { changes[key] = value }
        override fun remove(key: String) = apply { changes[key] = null }
        override fun clear() = apply { clear = true }
        override fun apply() { commit() }
        override fun commit(): Boolean {
            val (changed, observers) = synchronized(this@PreviewPreferences) {
                val before = values.toMap()
                if (clear) values.clear()
                changes.forEach { (key, value) ->
                    if (value == null) values.remove(key) else values[key] = value
                }
                (before.keys + values.keys).filter { before[it] != values[it] } to listeners.toList()
            }
            changed.forEach { key -> observers.forEach { it.onSharedPreferenceChanged(this@PreviewPreferences, key) } }
            return true
        }
    }
}
