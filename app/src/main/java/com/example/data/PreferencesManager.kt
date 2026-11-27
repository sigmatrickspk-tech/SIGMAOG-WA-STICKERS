package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sigmaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sigmaog_settings"
)

data class AppSettings(
    val autoTrendSyncEnabled: Boolean = true,
    val lastTrendSyncMillis: Long = 0L,
    val totalWhatsAppExports: Int = 0,
    val adminPasscodeSalt: String = "",
    val adminPasscodeHash: String = ""
) {
    val isAdminPasscodeClaimed: Boolean
        get() = adminPasscodeSalt.isNotBlank() && adminPasscodeHash.isNotBlank()
}

class PreferencesManager(private val context: Context) {
    private object Keys {
        val AUTO_TREND_SYNC = booleanPreferencesKey("auto_trend_sync")
        val LAST_TREND_SYNC = longPreferencesKey("last_trend_sync")
        val TOTAL_WA_EXPORTS = intPreferencesKey("total_wa_exports")
        val ADMIN_SALT = stringPreferencesKey("admin_passcode_salt")
        val ADMIN_HASH = stringPreferencesKey("admin_passcode_hash")
    }

    val settingsFlow: Flow<AppSettings> = context.sigmaDataStore.data.map { prefs ->
        AppSettings(
            autoTrendSyncEnabled = prefs[Keys.AUTO_TREND_SYNC] ?: true,
            lastTrendSyncMillis = prefs[Keys.LAST_TREND_SYNC] ?: 0L,
            totalWhatsAppExports = prefs[Keys.TOTAL_WA_EXPORTS] ?: 0,
            adminPasscodeSalt = prefs[Keys.ADMIN_SALT] ?: "",
            adminPasscodeHash = prefs[Keys.ADMIN_HASH] ?: ""
        )
    }

    suspend fun setAutoTrendSync(enabled: Boolean) {
        context.sigmaDataStore.edit { it[Keys.AUTO_TREND_SYNC] = enabled }
    }

    suspend fun recordTrendSyncTimestamp(timestampMillis: Long = System.currentTimeMillis()) {
        context.sigmaDataStore.edit { it[Keys.LAST_TREND_SYNC] = timestampMillis }
    }

    suspend fun incrementWhatsAppExports() {
        context.sigmaDataStore.edit { prefs ->
            val current = prefs[Keys.TOTAL_WA_EXPORTS] ?: 0
            prefs[Keys.TOTAL_WA_EXPORTS] = current + 1
        }
    }

    suspend fun saveAdminPasscodeHash(salt: String, hash: String) {
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.ADMIN_SALT] = salt
            prefs[Keys.ADMIN_HASH] = hash
        }
    }
}
