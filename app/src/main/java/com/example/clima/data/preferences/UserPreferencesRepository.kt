package com.example.clima.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences>
        by preferencesDataStore(name = "user_preferences")

data class UserPreferences(
    val useGps: Boolean = false,
    val lastCity: String = "Valencia",
    val lastLatitude: Double = 39.4699,
    val lastLongitude: Double = -0.3763,
    val notificationsEnabled: Boolean = false,
    val updateIntervalHours: Int = 6
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USE_GPS = booleanPreferencesKey("use_gps")
        val LAST_CITY = stringPreferencesKey("last_city")
        val LAST_LATITUDE = doublePreferencesKey("last_latitude")
        val LAST_LONGITUDE = doublePreferencesKey("last_longitude")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val UPDATE_INTERVAL_HOURS = intPreferencesKey("update_interval_hours")
    }

    val preferencesFlow: Flow<UserPreferences> =
        context.dataStore.data.map { preferences ->
            UserPreferences(
                useGps = preferences[Keys.USE_GPS] ?: false,
                lastCity = preferences[Keys.LAST_CITY] ?: "Valencia",
                lastLatitude = preferences[Keys.LAST_LATITUDE] ?: 39.4699,
                lastLongitude = preferences[Keys.LAST_LONGITUDE] ?: -0.3763,
                notificationsEnabled = preferences[Keys.NOTIFICATIONS_ENABLED] ?: false,
                updateIntervalHours = preferences[Keys.UPDATE_INTERVAL_HOURS] ?: 6
            )
        }

    suspend fun updateUseGps(useGps: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[Keys.USE_GPS] = useGps
        }
    }

    suspend fun updateLastLocation(
        city: String,
        latitude: Double,
        longitude: Double
    ) {
        context.dataStore.edit { preferences ->
            preferences[Keys.LAST_CITY] = city
            preferences[Keys.LAST_LATITUDE] = latitude
            preferences[Keys.LAST_LONGITUDE] = longitude
        }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun updateInterval(hours: Int) {
        context.dataStore.edit { preferences ->
            preferences[Keys.UPDATE_INTERVAL_HOURS] = hours
        }
    }
}
