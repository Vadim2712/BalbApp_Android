package ru.nickzhirnoff2.bulbapp.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first

private val Context.modeDataStore by preferencesDataStore(name = "mode")

/**
 * Persists the debug-only mock/backend switch across launches, so the app
 * always comes back in the mode the player left it in — backend by default.
 */
class ModeStore(context: Context) {

    private val dataStore = context.applicationContext.modeDataStore

    /** True when the player chose the local mock; the default is backend. */
    val backendMode: Flow<Boolean> = dataStore.data.map { prefs -> prefs[BACKEND_KEY] ?: true }

    suspend fun load(): Boolean = dataStore.data.first()[BACKEND_KEY] ?: true

    suspend fun setBackendMode(value: Boolean) {
        dataStore.edit { it[BACKEND_KEY] = value }
    }

    private companion object {
        val BACKEND_KEY = booleanPreferencesKey("backend_mode")
    }
}
