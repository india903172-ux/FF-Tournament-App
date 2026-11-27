package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ff_arena_session")

class SessionPreferences(private val context: Context) {
    private val loggedInUserIdKey = longPreferencesKey("logged_in_user_id")

    val loggedInUserId: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[loggedInUserIdKey]
    }

    suspend fun setLoggedInUserId(userId: Long) {
        context.dataStore.edit { prefs ->
            prefs[loggedInUserIdKey] = userId
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(loggedInUserIdKey)
        }
    }
}
