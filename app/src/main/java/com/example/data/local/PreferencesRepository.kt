package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "minisidehustle_prefs")

data class AppSettings(
    val businessName: String = "My Mini Hustle",
    val currencySymbol: String = "₱",
    val themeOption: AppThemeOption = AppThemeOption.WARM_CREAM,
    val lowStockAlertsEnabled: Boolean = true,
    val hasCompletedOnboarding: Boolean = false
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val BUSINESS_NAME = stringPreferencesKey("business_name")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val THEME_ID = stringPreferencesKey("theme_id")
        val LOW_STOCK_ALERTS = booleanPreferencesKey("low_stock_alerts_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            businessName = prefs[Keys.BUSINESS_NAME]?.takeIf { it.isNotBlank() } ?: "My Mini Hustle",
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL]?.takeIf { it.isNotBlank() } ?: "₱",
            themeOption = AppThemeOption.fromId(prefs[Keys.THEME_ID]),
            lowStockAlertsEnabled = prefs[Keys.LOW_STOCK_ALERTS] ?: true,
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    suspend fun setBusinessName(name: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BUSINESS_NAME] = name.trim().ifEmpty { "My Mini Hustle" }
        }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CURRENCY_SYMBOL] = symbol
        }
    }

    suspend fun setThemeOption(themeOption: AppThemeOption) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_ID] = themeOption.id
        }
    }

    suspend fun setLowStockAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LOW_STOCK_ALERTS] = enabled
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }
}
