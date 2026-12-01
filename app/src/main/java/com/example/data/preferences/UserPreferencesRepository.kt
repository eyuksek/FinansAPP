package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AutoLockOption
import com.example.data.model.CurrencyOption
import com.example.data.model.DefaultPeriodOption
import com.example.data.model.FirstDayOption
import com.example.data.model.ThemeModeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "onevault_prefs")

data class UserPreferences(
    val themeMode: ThemeModeOption = ThemeModeOption.SYSTEM,
    val currency: CurrencyOption = CurrencyOption.TRY,
    val defaultPeriod: DefaultPeriodOption = DefaultPeriodOption.MONTHLY,
    val firstDayOfWeek: FirstDayOption = FirstDayOption.MONDAY,
    val biometricEnabled: Boolean = true,
    val hideAmountsOnHome: Boolean = true,
    val autoLock: AutoLockOption = AutoLockOption.ONE_MINUTE
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY = stringPreferencesKey("currency")
        val DEFAULT_PERIOD = stringPreferencesKey("default_period")
        val FIRST_DAY = stringPreferencesKey("first_day")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val HIDE_AMOUNTS_ON_HOME = booleanPreferencesKey("hide_amounts_on_home")
        val AUTO_LOCK = stringPreferencesKey("auto_lock")
    }

    val preferencesFlow: Flow<UserPreferences> = context.vaultDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeModeOption.valueOf(it) }.getOrNull()
            } ?: ThemeModeOption.SYSTEM,
            currency = prefs[Keys.CURRENCY]?.let {
                runCatching { CurrencyOption.valueOf(it) }.getOrNull()
            } ?: CurrencyOption.TRY,
            defaultPeriod = prefs[Keys.DEFAULT_PERIOD]?.let {
                runCatching { DefaultPeriodOption.valueOf(it) }.getOrNull()
            } ?: DefaultPeriodOption.MONTHLY,
            firstDayOfWeek = prefs[Keys.FIRST_DAY]?.let {
                runCatching { FirstDayOption.valueOf(it) }.getOrNull()
            } ?: FirstDayOption.MONDAY,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: true,
            hideAmountsOnHome = prefs[Keys.HIDE_AMOUNTS_ON_HOME] ?: true,
            autoLock = prefs[Keys.AUTO_LOCK]?.let {
                runCatching { AutoLockOption.valueOf(it) }.getOrNull()
            } ?: AutoLockOption.ONE_MINUTE
        )
    }

    suspend fun setThemeMode(option: ThemeModeOption) {
        context.vaultDataStore.edit { it[Keys.THEME_MODE] = option.name }
    }

    suspend fun setCurrency(option: CurrencyOption) {
        context.vaultDataStore.edit { it[Keys.CURRENCY] = option.name }
    }

    suspend fun setDefaultPeriod(option: DefaultPeriodOption) {
        context.vaultDataStore.edit { it[Keys.DEFAULT_PERIOD] = option.name }
    }

    suspend fun setFirstDayOfWeek(option: FirstDayOption) {
        context.vaultDataStore.edit { it[Keys.FIRST_DAY] = option.name }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setHideAmountsOnHome(hidden: Boolean) {
        context.vaultDataStore.edit { it[Keys.HIDE_AMOUNTS_ON_HOME] = hidden }
    }

    suspend fun setAutoLock(option: AutoLockOption) {
        context.vaultDataStore.edit { it[Keys.AUTO_LOCK] = option.name }
    }
}
