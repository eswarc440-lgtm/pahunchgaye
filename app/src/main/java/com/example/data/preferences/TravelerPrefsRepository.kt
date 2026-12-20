package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.travelerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pahunch_traveler_prefs"
)

data class TravelerProfile(
    val name: String = "",
    val email: String = "",
    val autoGeofenceEnabled: Boolean = true,
    val soundAlertEnabled: Boolean = true,
)

class TravelerPrefsRepository(private val context: Context) {
    private object Keys {
        val NAME = stringPreferencesKey("traveler_name")
        val EMAIL = stringPreferencesKey("traveler_email")
        val AUTO_GEOFENCE = booleanPreferencesKey("auto_geofence_enabled")
        val SOUND_ALERT = booleanPreferencesKey("sound_alert_enabled")
    }

    val profileFlow: Flow<TravelerProfile> = context.travelerDataStore.data.map { prefs ->
        TravelerProfile(
            name = prefs[Keys.NAME].orEmpty(),
            email = prefs[Keys.EMAIL].orEmpty(),
            autoGeofenceEnabled = prefs[Keys.AUTO_GEOFENCE] ?: true,
            soundAlertEnabled = prefs[Keys.SOUND_ALERT] ?: true,
        )
    }

    suspend fun saveIdentity(name: String, email: String) {
        context.travelerDataStore.edit { prefs ->
            prefs[Keys.NAME] = name.trim()
            prefs[Keys.EMAIL] = email.trim()
        }
    }

    suspend fun setAutoGeofence(enabled: Boolean) {
        context.travelerDataStore.edit { prefs ->
            prefs[Keys.AUTO_GEOFENCE] = enabled
        }
    }

    suspend fun setSoundAlert(enabled: Boolean) {
        context.travelerDataStore.edit { prefs ->
            prefs[Keys.SOUND_ALERT] = enabled
        }
    }
}
