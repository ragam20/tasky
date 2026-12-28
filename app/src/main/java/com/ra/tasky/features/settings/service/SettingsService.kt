package com.ra.tasky.features.settings.service

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ra.tasky.features.settings.model.Settings
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.store by preferencesDataStore("tasky")

class SettingsService(private val context: Context) {
    private val key = stringPreferencesKey("settings")
    private val json = Json { ignoreUnknownKeys = true }
    val settings = context.store.data.map { prefs ->
        prefs[key]?.let { json.decodeFromString<Settings>(it) } ?: Settings()
    }.distinctUntilChanged()

    suspend fun save(value: Settings) {
        context.store.edit { it[key] = json.encodeToString(value) }
    }
}
