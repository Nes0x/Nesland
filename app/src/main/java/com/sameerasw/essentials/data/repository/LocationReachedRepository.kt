/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Data & Repository Layer
 * File: LocationReachedRepository.kt
 * Description: Data repository and storage component for LocationReachedRepository.kt.
 */

package com.sameerasw.essentials.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sameerasw.essentials.domain.model.LocationAlarm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

@androidx.annotation.Keep
class LocationReachedRepository(
    context: Context,
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("essentials_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    companion object {
        const val KEY_ACTIVE_ALARM_ID = "location_reached_active_id"
        const val KEY_TRAVEL_ACTIVE = "travel_active"
        const val KEY_TRAVEL_ARRIVED = "travel_arrived"
        private val _isProcessing = MutableStateFlow(false)
        val isProcessing = _isProcessing.asStateFlow()

        private val _alarmsFlow = MutableStateFlow<List<LocationAlarm>>(emptyList())
        val alarmsFlow = _alarmsFlow.asStateFlow()

        private val _activeAlarmId = MutableStateFlow<String?>(null)
        val activeAlarmId = _activeAlarmId.asStateFlow()

        private val _tempAlarm = MutableStateFlow<LocationAlarm?>(null)
        val tempAlarm = _tempAlarm.asStateFlow()

        private val _showBottomSheet = MutableStateFlow(false)
        val showBottomSheet = _showBottomSheet.asStateFlow()
    }

    fun setTempAlarm(alarm: LocationAlarm?) {
        _tempAlarm.value = alarm
    }

    fun setShowBottomSheet(show: Boolean) {
        _showBottomSheet.value = show
    }

    init {
        migrateIfNeeded()
        _alarmsFlow.value = getAlarms()
        _activeAlarmId.value = getActiveAlarmId()
    }

    private fun migrateIfNeeded() {
        if (prefs.contains("location_reached_lat") && !prefs.contains("location_reached_alarms_json")) {
            val lat = java.lang.Double.longBitsToDouble(prefs.getLong("location_reached_lat", 0L))
            val lng = java.lang.Double.longBitsToDouble(prefs.getLong("location_reached_lng", 0L))
            val radius = prefs.getInt("location_reached_radius", 1000)
            val enabled = prefs.getBoolean("location_reached_enabled", false)

            if (lat != 0.0 || lng != 0.0) {
                val migratedAlarm =
                    LocationAlarm(
                        id = UUID.randomUUID().toString(),
                        name = "Migrated Destination",
                        latitude = lat,
                        longitude = lng,
                        radius = radius,
                        isEnabled = enabled,
                    )
                saveAlarms(listOf(migratedAlarm))
                if (enabled) {
                    saveActiveAlarmId(migratedAlarm.id)
                }
            }

            // Clear old prefs
            prefs.edit().apply {
                remove("location_reached_lat")
                remove("location_reached_lng")
                remove("location_reached_radius")
                remove("location_reached_enabled")
                apply()
            }
        }
    }

    fun setIsProcessing(processing: Boolean) {
        _isProcessing.value = processing
    }

    fun saveAlarms(alarms: List<LocationAlarm>) {
        val json = gson.toJson(alarms)
        prefs.edit().putString("location_reached_alarms_json", json).apply()
        _alarmsFlow.value = alarms
    }

    fun getAlarms(): List<LocationAlarm> {
        val json = prefs.getString("location_reached_alarms_json", null) ?: return emptyList()
        val type = object : TypeToken<List<LocationAlarm>>() {}.type
        return try {
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** A new trip owns its progress even if it reuses the same saved destination. */
    fun beginTrip(id: String, startedAt: Long) {
        updatePausedState(id, false)
        prefs.edit()
            .putLong("location_reached_start_time", startedAt)
            .putFloat("location_reached_start_dist", 0f)
            .putBoolean(KEY_TRAVEL_ACTIVE, false)
            .putBoolean(KEY_TRAVEL_ARRIVED, false)
            .putString(KEY_ACTIVE_ALARM_ID, id)
            .apply()
        _activeAlarmId.value = id
    }

    fun isCurrentTrip(id: String?, startedAt: Long): Boolean =
        id != null && id == getActiveAlarmId() && startedAt == getStartTime()

    fun hasArrived(): Boolean = prefs.getBoolean(KEY_TRAVEL_ARRIVED, false)

    fun saveActiveAlarmId(id: String?) {
        val previousId = getActiveAlarmId()
        prefs.edit().apply {
            putString(KEY_ACTIVE_ALARM_ID, id)
            // The Island snapshot belongs to the old trip, never to a stopped/replaced alarm.
            if (id.isNullOrBlank() || previousId != id) {
                putBoolean(KEY_TRAVEL_ACTIVE, false)
                putBoolean(KEY_TRAVEL_ARRIVED, false)
            }
        }.apply()
        _activeAlarmId.value = id
    }

    fun getActiveAlarmId(): String? = prefs.getString(KEY_ACTIVE_ALARM_ID, null)

    fun saveLastTrip(alarm: LocationAlarm?) {
        if (alarm == null) {
            prefs.edit().remove("location_reached_last_trip_json").apply()
        } else {
            val json = gson.toJson(alarm)
            prefs.edit().putString("location_reached_last_trip_json", json).apply()
        }
    }

    fun getLastTrip(): LocationAlarm? {
        val json = prefs.getString("location_reached_last_trip_json", null) ?: return null
        return try {
            gson.fromJson(json, LocationAlarm::class.java)
        } catch (e: Exception) {
            null
        }
    }

    fun saveStartDistance(distance: Float) {
        prefs.edit().putFloat("location_reached_start_dist", distance).apply()
    }

    fun getStartDistance(): Float = prefs.getFloat("location_reached_start_dist", 0f)

    fun saveStartTime(time: Long) {
        prefs.edit().putLong("location_reached_start_time", time).apply()
    }

    fun getStartTime(): Long = prefs.getLong("location_reached_start_time", 0L)

    fun updateLastTravelled(
        alarmId: String,
        timestamp: Long,
    ) {
        val alarms = getAlarms().toMutableList()
        val index = alarms.indexOfFirst { it.id == alarmId }
        if (index != -1) {
            alarms[index] = alarms[index].copy(lastTravelled = timestamp)
            saveAlarms(alarms)
        }
    }

    fun updatePausedState(
        alarmId: String,
        isPaused: Boolean,
    ) {
        val alarms = getAlarms().toMutableList()
        val index = alarms.indexOfFirst { it.id == alarmId }
        if (index != -1) {
            alarms[index] = alarms[index].copy(isPaused = isPaused)
            saveAlarms(alarms)
        }

        // Also update temp alarm if it matches
        val currentTemp = _tempAlarm.value
        if (currentTemp?.id == alarmId) {
            _tempAlarm.value = currentTemp.copy(isPaused = isPaused)
        }
    }
}
