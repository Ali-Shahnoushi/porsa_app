package ir.porsa.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ir.porsa.app.domain.model.ThemePreference
import ir.porsa.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.porsaDataStore by preferencesDataStore(name = "porsa_settings")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val AUTO_ADVANCE = booleanPreferencesKey("auto_advance")
    }

    val preferencesFlow: Flow<UserPreferences> = context.porsaDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_PREFERENCE] ?: ThemePreference.SYSTEM.name
        val theme = runCatching { ThemePreference.valueOf(themeStr) }.getOrDefault(ThemePreference.SYSTEM)
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themePreference = theme,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            autoAdvanceEnabled = prefs[Keys.AUTO_ADVANCE] ?: true,
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.porsaDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.porsaDataStore.edit { it[Keys.THEME_PREFERENCE] = theme.name }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.porsaDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setAutoAdvance(enabled: Boolean) {
        context.porsaDataStore.edit { it[Keys.AUTO_ADVANCE] = enabled }
    }
}
