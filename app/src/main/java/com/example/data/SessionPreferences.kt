package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ff_arena_prefs")

class SessionPreferences(private val context: Context) {
    private val lastNotifReadAtKey = longPreferencesKey("last_notif_read_at_ms")
    private val lastPushShownAtKey = longPreferencesKey("last_push_shown_at_ms")

    val lastNotifReadAtMs: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[lastNotifReadAtKey] ?: 0L
    }

    val lastPushShownAtMs: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[lastPushShownAtKey] ?: 0L
    }

    suspend fun setLastNotifReadAtMs(timestampMs: Long) {
        context.dataStore.edit { prefs ->
            val current = prefs[lastNotifReadAtKey] ?: 0L
            if (timestampMs > current) {
                prefs[lastNotifReadAtKey] = timestampMs
            }
        }
    }

    suspend fun setLastPushShownAtMs(timestampMs: Long) {
        context.dataStore.edit { prefs ->
            val current = prefs[lastPushShownAtKey] ?: 0L
            if (timestampMs > current) {
                prefs[lastPushShownAtKey] = timestampMs
            }
        }
    }
}
