package com.echo.accessibility.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.echo.accessibility.audio.SoundCategory
import com.echo.accessibility.audio.VibrationPattern
import kotlinx.coroutines.flow.map

private val Context.alertDataStore by preferencesDataStore(name = "alerts")

data class CategoryPreferences(val enabled: Boolean, val pattern: VibrationPattern)

class AlertPreferences(context: Context) {
    private val store = context.applicationContext.alertDataStore

    val categories = store.data.map { preferences ->
        SoundCategory.entries.associateWith { category ->
            CategoryPreferences(
                enabled = preferences[enabledKey(category)] ?: true,
                pattern = VibrationPattern(
                    pulses = preferences[countKey(category)] ?: category.defaultPattern.pulses,
                    pulseMs = preferences[lengthKey(category)] ?: category.defaultPattern.pulseMs,
                ),
            )
        }
    }

    suspend fun setEnabled(category: SoundCategory, enabled: Boolean) {
        store.edit { it[enabledKey(category)] = enabled }
    }

    suspend fun setPattern(category: SoundCategory, pattern: VibrationPattern) {
        store.edit {
            it[countKey(category)] = pattern.pulses
            it[lengthKey(category)] = pattern.pulseMs
        }
    }

    private fun enabledKey(category: SoundCategory) = booleanPreferencesKey("${category.key}_enabled")
    private fun countKey(category: SoundCategory) = intPreferencesKey("${category.key}_pulse_count")
    private fun lengthKey(category: SoundCategory) = intPreferencesKey("${category.key}_pulse_length")
}
