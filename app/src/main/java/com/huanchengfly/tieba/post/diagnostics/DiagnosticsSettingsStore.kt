package com.huanchengfly.tieba.post.diagnostics

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

interface DiagnosticsSettingsSource {
    val settings: Flow<DiagnosticsSettings>
    suspend fun setEnabled(enabled: Boolean)
    suspend fun setLevel(level: DiagnosticsLevel)
}

object DiagnosticsPreferenceKeys {
    const val ENABLED = "diagnostics_enabled"
    const val LEVEL = "diagnostics_level"
}

fun decodeDiagnosticsSettings(enabled: Boolean?, levelValue: String?): DiagnosticsSettings =
    DiagnosticsSettings(
        enabled = enabled ?: false,
        level = DiagnosticsLevel.fromStorage(levelValue),
    )

class DataStoreDiagnosticsSettingsSource(
    private val dataStore: DataStore<Preferences>,
) : DiagnosticsSettingsSource {
    private val enabledKey = booleanPreferencesKey(DiagnosticsPreferenceKeys.ENABLED)
    private val levelKey = stringPreferencesKey(DiagnosticsPreferenceKeys.LEVEL)

    override val settings: Flow<DiagnosticsSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            decodeDiagnosticsSettings(
                enabled = preferences[enabledKey],
                levelValue = preferences[levelKey],
            )
        }
        .distinctUntilChanged()

    override suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[enabledKey] = enabled
        }
    }

    override suspend fun setLevel(level: DiagnosticsLevel) {
        dataStore.edit { preferences ->
            preferences[levelKey] = level.storageValue
        }
    }
}
