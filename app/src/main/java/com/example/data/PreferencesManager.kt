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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.sigmaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sigmaog_settings"
)

data class AppSettings(
    val autoTrendSyncEnabled: Boolean = true,
    val lastTrendSyncMillis: Long = 0L,
    val totalWhatsAppExports: Int = 0,
    val adminPasscodeSalt: String = "",
    val adminPasscodeHash: String = "",
    val adminSessionTimeoutSeconds: Int = 300,
    val recentlyUsedStickerIds: List<String> = emptyList(),
    val activeLocalUserEmail: String = "",
    val localFavoriteStickerIds: Set<String> = emptySet()
) {
    val isCustomAdminPinSet: Boolean
        get() = adminPasscodeSalt.isNotBlank() && adminPasscodeHash.isNotBlank()
}

class PreferencesManager(private val context: Context) {
    private object Keys {
        val AUTO_TREND_SYNC = booleanPreferencesKey("auto_trend_sync")
        val LAST_TREND_SYNC = longPreferencesKey("last_trend_sync")
        val TOTAL_WA_EXPORTS = intPreferencesKey("total_wa_exports")
        val ADMIN_SALT = stringPreferencesKey("admin_passcode_salt")
        val ADMIN_HASH = stringPreferencesKey("admin_passcode_hash")
        val ADMIN_SESSION_TIMEOUT = intPreferencesKey("admin_session_timeout_seconds")
        val RECENTLY_USED_STICKERS = stringPreferencesKey("recently_used_stickers")
        val LOCAL_AUTH_ACCOUNTS = stringPreferencesKey("local_auth_accounts_json")
        val ACTIVE_LOCAL_EMAIL = stringPreferencesKey("active_local_user_email")
        val LOCAL_FAVORITE_STICKERS = stringPreferencesKey("local_favorite_stickers")
    }

    val settingsFlow: Flow<AppSettings> = context.sigmaDataStore.data.map { prefs ->
        val rawRecent = prefs[Keys.RECENTLY_USED_STICKERS].orEmpty()
        val recentList = rawRecent
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(5)
        val rawLocalFavs = prefs[Keys.LOCAL_FAVORITE_STICKERS].orEmpty()
        val localFavSet = rawLocalFavs
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
        AppSettings(
            autoTrendSyncEnabled = prefs[Keys.AUTO_TREND_SYNC] ?: true,
            lastTrendSyncMillis = prefs[Keys.LAST_TREND_SYNC] ?: 0L,
            totalWhatsAppExports = prefs[Keys.TOTAL_WA_EXPORTS] ?: 0,
            adminPasscodeSalt = prefs[Keys.ADMIN_SALT] ?: "",
            adminPasscodeHash = prefs[Keys.ADMIN_HASH] ?: "",
            adminSessionTimeoutSeconds = (prefs[Keys.ADMIN_SESSION_TIMEOUT] ?: 300).coerceIn(60, 1800),
            recentlyUsedStickerIds = recentList,
            activeLocalUserEmail = prefs[Keys.ACTIVE_LOCAL_EMAIL] ?: "",
            localFavoriteStickerIds = localFavSet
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

    suspend fun resetAdminPasscodeToDefault() {
        context.sigmaDataStore.edit { prefs ->
            prefs.remove(Keys.ADMIN_SALT)
            prefs.remove(Keys.ADMIN_HASH)
        }
    }

    suspend fun setAdminSessionTimeoutSeconds(seconds: Int) {
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.ADMIN_SESSION_TIMEOUT] = seconds.coerceIn(60, 1800)
        }
    }

    suspend fun recordRecentlyUsedSticker(stickerId: String) {
        val cleanId = stickerId.trim()
        if (cleanId.isBlank()) return
        context.sigmaDataStore.edit { prefs ->
            val existing = prefs[Keys.RECENTLY_USED_STICKERS]
                .orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() && it != cleanId }
            val updated = (listOf(cleanId) + existing).take(5)
            prefs[Keys.RECENTLY_USED_STICKERS] = updated.joinToString(",")
        }
    }

    suspend fun toggleLocalFavoriteSticker(stickerId: String): Boolean {
        val cleanId = stickerId.trim()
        if (cleanId.isBlank()) return false
        var nowFavorited = false
        context.sigmaDataStore.edit { prefs ->
            val existing = prefs[Keys.LOCAL_FAVORITE_STICKERS]
                .orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toMutableSet()
            if (cleanId in existing) {
                existing.remove(cleanId)
                nowFavorited = false
            } else {
                existing.add(cleanId)
                nowFavorited = true
            }
            prefs[Keys.LOCAL_FAVORITE_STICKERS] = existing.joinToString(",")
        }
        return nowFavorited
    }

    // --- Local Salted PBKDF2 Email & Password Account Store ---

    suspend fun getLocalAccountCredentials(email: String): Pair<String, String>? {
        val normalized = email.trim().lowercase()
        val prefs = context.sigmaDataStore.data.first()
        val raw = prefs[Keys.LOCAL_AUTH_ACCOUNTS].orEmpty()
        if (raw.isBlank()) return null
        return runCatching {
            val root = JSONObject(raw)
            if (!root.has(normalized)) return null
            val entry = root.getJSONObject(normalized)
            val salt = entry.optString("salt", "")
            val hash = entry.optString("hash", "")
            if (salt.isNotBlank() && hash.isNotBlank()) salt to hash else null
        }.getOrNull()
    }

    suspend fun registerLocalEmailAccount(email: String, salt: String, hash: String) {
        val normalized = email.trim().lowercase()
        context.sigmaDataStore.edit { prefs ->
            val raw = prefs[Keys.LOCAL_AUTH_ACCOUNTS].orEmpty()
            val root = runCatching {
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            }.getOrDefault(JSONObject())
            val entry = JSONObject().apply {
                put("salt", salt)
                put("hash", hash)
                put("createdAt", System.currentTimeMillis())
            }
            root.put(normalized, entry)
            prefs[Keys.LOCAL_AUTH_ACCOUNTS] = root.toString()
            prefs[Keys.ACTIVE_LOCAL_EMAIL] = normalized
        }
    }

    suspend fun setActiveLocalUserEmail(email: String) {
        val normalized = email.trim().lowercase()
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_LOCAL_EMAIL] = normalized
        }
    }

    suspend fun clearActiveLocalUserSession() {
        context.sigmaDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_LOCAL_EMAIL)
        }
    }
}
