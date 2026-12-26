package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.watchNestPrefs by preferencesDataStore(name = "watchnest_prefs")

data class LocalPreferences(
    val themeId: String = "forest",
    val accentId: String = "sky",
    val avatarStyle: String = "sunset",
    val autoQuality: Boolean = true,
    val autoPerformanceMode: Boolean = true,
    val lowSpecOverride: Boolean = false
)

class PreferencesStore(private val context: Context) {
    private val keyTheme = stringPreferencesKey("theme_id")
    private val keyAccent = stringPreferencesKey("accent_id")
    private val keyAvatar = stringPreferencesKey("avatar_style")
    private val keyAutoQuality = booleanPreferencesKey("auto_quality")
    private val keyAutoPerf = booleanPreferencesKey("auto_performance_mode")
    private val keyLowSpecOverride = booleanPreferencesKey("low_spec_override")

    val preferences: Flow<LocalPreferences> = context.watchNestPrefs.data.map { prefs ->
        LocalPreferences(
            themeId = prefs[keyTheme] ?: "forest",
            accentId = prefs[keyAccent] ?: "sky",
            avatarStyle = prefs[keyAvatar] ?: "sunset",
            autoQuality = prefs[keyAutoQuality] ?: true,
            autoPerformanceMode = prefs[keyAutoPerf] ?: true,
            lowSpecOverride = prefs[keyLowSpecOverride] ?: false
        )
    }

    suspend fun save(prefs: LocalPreferences) {
        context.watchNestPrefs.edit {
            it[keyTheme] = prefs.themeId
            it[keyAccent] = prefs.accentId
            it[keyAvatar] = prefs.avatarStyle
            it[keyAutoQuality] = prefs.autoQuality
            it[keyAutoPerf] = prefs.autoPerformanceMode
            it[keyLowSpecOverride] = prefs.lowSpecOverride
        }
    }
}
