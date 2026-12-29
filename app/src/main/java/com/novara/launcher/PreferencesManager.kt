package com.novara.launcher

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Extension property buat bikin instance DataStore
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "novara_prefs")

object PreferencesManager {
    // Key buat nyimpen status installed per versi
    private fun getInstalledKey(versionName: String) = booleanPreferencesKey("installed_$versionName")

    // Fungsi buat simpen status installed
    suspend fun setInstalled(context: Context, versionName: String, isInstalled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[getInstalledKey(versionName)] = isInstalled
        }
    }

    // Fungsi buat baca status installed (return Flow biar auto-update UI)
    fun isInstalled(context: Context, versionName: String): Flow<Boolean> {
        return context.dataStore.data.map { preferences ->
            preferences[getInstalledKey(versionName)] ?: false
        }
    }
}
