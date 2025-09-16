package com.example.translatier

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.Flow

// Create DataStore
val Context.dataStore by preferencesDataStore("user_prefs")

object UserPreferencesKeys {
    val INPUT_TEXT = stringPreferencesKey("input_text")
    val SOURCE_LANG = stringPreferencesKey("source_lang")
    val TARGET_LANG = stringPreferencesKey("target_lang")
}

class DataStoreManager(private val context: Context) {

    // Save text
    suspend fun saveInputText(text: String) {
        context.dataStore.edit { prefs ->
            prefs[UserPreferencesKeys.INPUT_TEXT] = text
        }
    }

    // Read text
    val inputText: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[UserPreferencesKeys.INPUT_TEXT] ?: ""
    }

    // Save languages
    suspend fun saveLanguages(source: String, target: String) {
        context.dataStore.edit { prefs ->
            prefs[UserPreferencesKeys.SOURCE_LANG] = source
            prefs[UserPreferencesKeys.TARGET_LANG] = target
        }
    }

    val sourceLang: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[UserPreferencesKeys.SOURCE_LANG] ?: "English"
    }

    val targetLang: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[UserPreferencesKeys.TARGET_LANG] ?: "Hindi"
    }
}
