package com.cipriantxt.carlockapp.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

private val THRESHOLD_KEY = floatPreferencesKey("overheat_threshold")
private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
private val LANGUAGE_KEY = stringPreferencesKey("language")
private val CONTACT_NAME_KEY = stringPreferencesKey("contact_name")
private val CONTACT_NUMBER_KEY = stringPreferencesKey("contact_number")
private val DISPLAY_VISIBLE_KEY = booleanPreferencesKey("display_visible")

data class UserSettings(
    val overheatThreshold: Float = 50f,
    val darkMode: Boolean? = null,
    val language: String = "en",
    val contactName: String = "",
    val contactNumber: String = "",
    val displayVisible: Boolean = true
)

class SettingsDataStore(private val context: Context) {

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            overheatThreshold = prefs[THRESHOLD_KEY] ?: 50f,
            darkMode = prefs[DARK_MODE_KEY],
            language = prefs[LANGUAGE_KEY] ?: "en",
            contactName = prefs[CONTACT_NAME_KEY] ?: "",
            contactNumber = prefs[CONTACT_NUMBER_KEY] ?: "",
            displayVisible = prefs[DISPLAY_VISIBLE_KEY] ?: true
        )
    }

    suspend fun updateThreshold(value: Float) {
        context.dataStore.edit { it[THRESHOLD_KEY] = value }
    }

    suspend fun updateDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[DARK_MODE_KEY] = enabled }
    }

    suspend fun updateLanguage(lang: String) {
        context.dataStore.edit { it[LANGUAGE_KEY] = lang }
    }

    suspend fun updateContact(name: String, number: String) {
        context.dataStore.edit {
            it[CONTACT_NAME_KEY] = name
            it[CONTACT_NUMBER_KEY] = number
        }
    }

    suspend fun updateDisplayVisible(visible: Boolean) {
        context.dataStore.edit { it[DISPLAY_VISIBLE_KEY] = visible }
    }
}
