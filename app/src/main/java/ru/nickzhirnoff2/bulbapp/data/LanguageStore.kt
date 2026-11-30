package ru.nickzhirnoff2.bulbapp.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.nickzhirnoff2.bulbapp.core.i18n.AppLanguage

private val Context.languageDataStore by preferencesDataStore(name = "language")

/** Persists the in-app display language choice. */
class LanguageStore(context: Context) {

    private val dataStore = context.applicationContext.languageDataStore

    val language: Flow<AppLanguage> = dataStore.data.map { prefs ->
        AppLanguage.fromStored(prefs[LANGUAGE_KEY])
    }

    suspend fun set(language: AppLanguage) {
        dataStore.edit { it[LANGUAGE_KEY] = language.name }
    }

    private companion object {
        val LANGUAGE_KEY = stringPreferencesKey("app.language")
    }
}
