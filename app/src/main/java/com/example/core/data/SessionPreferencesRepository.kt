package com.example.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.campusPreferencesStore: DataStore<Preferences> by preferencesDataStore(
  name = "campus_one_preferences"
)

class SessionPreferencesRepository(private val context: Context) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val LAST_VERIFIED_EMAIL = stringPreferencesKey("last_verified_email")
    val PREVIEW_MODE_ACTIVE = booleanPreferencesKey("preview_mode_active")
  }

  val themeModeFlow: Flow<ThemeMode> = context.campusPreferencesStore.data.map { prefs ->
    val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
    runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
  }

  val lastEmailFlow: Flow<String> = context.campusPreferencesStore.data.map { prefs ->
    prefs[Keys.LAST_VERIFIED_EMAIL].orEmpty()
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.campusPreferencesStore.edit { prefs ->
      prefs[Keys.THEME_MODE] = mode.name
    }
  }

  suspend fun saveLastVerifiedEmail(email: String) {
    context.campusPreferencesStore.edit { prefs ->
      prefs[Keys.LAST_VERIFIED_EMAIL] = email
    }
  }

  suspend fun setPreviewModeActive(active: Boolean) {
    context.campusPreferencesStore.edit { prefs ->
      prefs[Keys.PREVIEW_MODE_ACTIVE] = active
    }
  }
}
