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
import org.json.JSONArray
import org.json.JSONObject

private val Context.sigmaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sigmaog_settings"
)

data class AudioTrimRange(
    val startFraction: Float = 0f,
    val endFraction: Float = 1f
) {
    val isTrimmed: Boolean
        get() = startFraction > 0.01f || endFraction < 0.99f
}

data class AppSettings(
    val autoTrendSyncEnabled: Boolean = true,
    val lastTrendSyncMillis: Long = 0L,
    val totalWhatsAppExports: Int = 0,
    val adminPasscodeSalt: String = "",
    val adminPasscodeHash: String = "",
    val adminSessionTimeoutSeconds: Int = 300,
    val recentlyUsedStickerIds: List<String> = emptyList(),
    val activeLocalUserEmail: String = "",
    val localFavoriteStickerIds: Set<String> = emptySet(),
    val preferredSortOrder: String = "MOST_POPULAR",
    val totalAppSessions: Int = 0,
    val lastSessionTimestampMillis: Long = 0L,
    val totalStickerPreviews: Int = 0,
    val totalStickersEdited: Int = 0,
    val totalStickersShared: Int = 0,
    val stickerUsageCounts: Map<String, Int> = emptyMap(),
    val stickerAudioTrims: Map<String, AudioTrimRange> = emptyMap(),
    val selectedInterestTopics: Set<String> = emptySet(),
    val interestTopicWeights: Map<String, Int> = emptyMap(),
    val interestCategoryWeights: Map<String, Int> = emptyMap(),
    val interestSfxWeights: Map<String, Int> = emptyMap(),
    val localStickerFolders: List<StickerPackFolder> = emptyList(),
    val lastDailyAutoDropDate: String = "",
    val watermarkVersionApplied: Int = 0,
    val lastSeenChangelogVersionCode: Int = 0
) {
    val isCustomAdminPinSet: Boolean
        get() = adminPasscodeSalt.isNotBlank() && adminPasscodeHash.isNotBlank()

    fun toInterestProfile(): UserInterestProfile = UserInterestProfile(
        selectedTopics = selectedInterestTopics,
        topicWeights = interestTopicWeights,
        categoryWeights = interestCategoryWeights,
        sfxWeights = interestSfxWeights
    )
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
        val PREFERRED_SORT_ORDER = stringPreferencesKey("preferred_sort_order")
        val TOTAL_APP_SESSIONS = intPreferencesKey("total_app_sessions")
        val LAST_SESSION_TIMESTAMP = longPreferencesKey("last_session_timestamp")
        val TOTAL_STICKER_PREVIEWS = intPreferencesKey("total_sticker_previews")
        val TOTAL_STICKERS_EDITED = intPreferencesKey("total_stickers_edited")
        val TOTAL_STICKERS_SHARED = intPreferencesKey("total_stickers_shared")
        val STICKER_USAGE_COUNTS_JSON = stringPreferencesKey("sticker_usage_counts_json")
        val STICKER_AUDIO_TRIMS_JSON = stringPreferencesKey("sticker_audio_trims_json")
        val SELECTED_INTEREST_TOPICS = stringPreferencesKey("selected_interest_topics")
        val INTEREST_TOPIC_WEIGHTS_JSON = stringPreferencesKey("interest_topic_weights_json")
        val INTEREST_CATEGORY_WEIGHTS_JSON = stringPreferencesKey("interest_category_weights_json")
        val INTEREST_SFX_WEIGHTS_JSON = stringPreferencesKey("interest_sfx_weights_json")
        val STICKER_FOLDERS_JSON = stringPreferencesKey("sticker_folders_json")
        val LAST_DAILY_AUTO_DROP_DATE = stringPreferencesKey("last_daily_auto_drop_date")
        val WATERMARK_VERSION_APPLIED = intPreferencesKey("watermark_version_applied")
        val LAST_SEEN_CHANGELOG_VERSION = intPreferencesKey("last_seen_changelog_version_code")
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
        val usageCounts = parseUsageCountsJson(prefs[Keys.STICKER_USAGE_COUNTS_JSON].orEmpty())
        val audioTrims = parseAudioTrimsJson(prefs[Keys.STICKER_AUDIO_TRIMS_JSON].orEmpty())
        val selectedTopics = prefs[Keys.SELECTED_INTEREST_TOPICS].orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
        val topicWeights = parseUsageCountsJson(prefs[Keys.INTEREST_TOPIC_WEIGHTS_JSON].orEmpty())
        val categoryWeights = parseUsageCountsJson(prefs[Keys.INTEREST_CATEGORY_WEIGHTS_JSON].orEmpty())
        val sfxWeights = parseUsageCountsJson(prefs[Keys.INTEREST_SFX_WEIGHTS_JSON].orEmpty())
        val localFolders = parseFoldersJson(prefs[Keys.STICKER_FOLDERS_JSON].orEmpty())

        AppSettings(
            autoTrendSyncEnabled = prefs[Keys.AUTO_TREND_SYNC] ?: true,
            lastTrendSyncMillis = prefs[Keys.LAST_TREND_SYNC] ?: 0L,
            totalWhatsAppExports = prefs[Keys.TOTAL_WA_EXPORTS] ?: 0,
            adminPasscodeSalt = prefs[Keys.ADMIN_SALT] ?: "",
            adminPasscodeHash = prefs[Keys.ADMIN_HASH] ?: "",
            adminSessionTimeoutSeconds = (prefs[Keys.ADMIN_SESSION_TIMEOUT] ?: 300).coerceIn(60, 1800),
            recentlyUsedStickerIds = recentList,
            activeLocalUserEmail = prefs[Keys.ACTIVE_LOCAL_EMAIL] ?: "",
            localFavoriteStickerIds = localFavSet,
            preferredSortOrder = prefs[Keys.PREFERRED_SORT_ORDER] ?: "FOR_YOU",
            totalAppSessions = prefs[Keys.TOTAL_APP_SESSIONS] ?: 0,
            lastSessionTimestampMillis = prefs[Keys.LAST_SESSION_TIMESTAMP] ?: 0L,
            totalStickerPreviews = prefs[Keys.TOTAL_STICKER_PREVIEWS] ?: 0,
            totalStickersEdited = prefs[Keys.TOTAL_STICKERS_EDITED] ?: 0,
            totalStickersShared = prefs[Keys.TOTAL_STICKERS_SHARED] ?: 0,
            stickerUsageCounts = usageCounts,
            stickerAudioTrims = audioTrims,
            selectedInterestTopics = selectedTopics,
            interestTopicWeights = topicWeights,
            interestCategoryWeights = categoryWeights,
            interestSfxWeights = sfxWeights,
            localStickerFolders = localFolders,
            lastDailyAutoDropDate = prefs[Keys.LAST_DAILY_AUTO_DROP_DATE] ?: "",
            watermarkVersionApplied = prefs[Keys.WATERMARK_VERSION_APPLIED] ?: 0,
            lastSeenChangelogVersionCode = prefs[Keys.LAST_SEEN_CHANGELOG_VERSION] ?: 0
        )
    }

    suspend fun setAutoTrendSync(enabled: Boolean) {
        context.sigmaDataStore.edit { it[Keys.AUTO_TREND_SYNC] = enabled }
    }

    suspend fun recordTrendSyncTimestamp(timestampMillis: Long = System.currentTimeMillis()) {
        context.sigmaDataStore.edit { it[Keys.LAST_TREND_SYNC] = timestampMillis }
    }

    suspend fun setLastDailyAutoDropDate(isoDate: String) {
        context.sigmaDataStore.edit { it[Keys.LAST_DAILY_AUTO_DROP_DATE] = isoDate.trim() }
    }

    suspend fun getLastDailyAutoDropDate(): String {
        return context.sigmaDataStore.data.first()[Keys.LAST_DAILY_AUTO_DROP_DATE] ?: ""
    }

    suspend fun getWatermarkVersionApplied(): Int {
        return context.sigmaDataStore.data.first()[Keys.WATERMARK_VERSION_APPLIED] ?: 0
    }

    suspend fun setWatermarkVersionApplied(version: Int) {
        context.sigmaDataStore.edit { it[Keys.WATERMARK_VERSION_APPLIED] = version }
    }

    suspend fun getLastSeenChangelogVersionCode(): Int {
        return context.sigmaDataStore.data.first()[Keys.LAST_SEEN_CHANGELOG_VERSION] ?: 0
    }

    suspend fun setLastSeenChangelogVersionCode(versionCode: Int) {
        markChangelogSeen(versionCode)
    }

    suspend fun markChangelogSeen(versionCode: Int) {
        context.sigmaDataStore.edit { it[Keys.LAST_SEEN_CHANGELOG_VERSION] = versionCode }
    }

    suspend fun incrementWhatsAppExports() {
        context.sigmaDataStore.edit { prefs ->
            val current = prefs[Keys.TOTAL_WA_EXPORTS] ?: 0
            prefs[Keys.TOTAL_WA_EXPORTS] = current + 1
        }
    }

    suspend fun recordAppSessionStart(timestampMillis: Long = System.currentTimeMillis()) {
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.TOTAL_APP_SESSIONS] = (prefs[Keys.TOTAL_APP_SESSIONS] ?: 0) + 1
            prefs[Keys.LAST_SESSION_TIMESTAMP] = timestampMillis
        }
    }

    suspend fun setPreferredSortOrder(orderName: String) {
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_SORT_ORDER] = orderName
        }
    }

    suspend fun incrementStickersEdited() {
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.TOTAL_STICKERS_EDITED] = (prefs[Keys.TOTAL_STICKERS_EDITED] ?: 0) + 1
        }
    }

    suspend fun incrementStickersShared() {
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.TOTAL_STICKERS_SHARED] = (prefs[Keys.TOTAL_STICKERS_SHARED] ?: 0) + 1
        }
    }

    suspend fun saveStickerAudioTrim(stickerId: String, startFraction: Float, endFraction: Float) {
        val cleanId = stickerId.trim()
        if (cleanId.isBlank()) return
        val safeStart = startFraction.coerceIn(0f, 0.90f)
        val safeEnd = endFraction.coerceIn((safeStart + 0.08f).coerceAtMost(1f), 1f)
        context.sigmaDataStore.edit { prefs ->
            val raw = prefs[Keys.STICKER_AUDIO_TRIMS_JSON].orEmpty()
            val root = runCatching {
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            }.getOrDefault(JSONObject())
            if (safeStart <= 0.01f && safeEnd >= 0.99f) {
                root.remove(cleanId)
            } else {
                root.put(
                    cleanId,
                    JSONObject().apply {
                        put("start", safeStart.toDouble())
                        put("end", safeEnd.toDouble())
                    }
                )
            }
            prefs[Keys.STICKER_AUDIO_TRIMS_JSON] = root.toString()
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

            prefs[Keys.TOTAL_STICKER_PREVIEWS] = (prefs[Keys.TOTAL_STICKER_PREVIEWS] ?: 0) + 1

            val rawCounts = prefs[Keys.STICKER_USAGE_COUNTS_JSON].orEmpty()
            val root = runCatching {
                if (rawCounts.isBlank()) JSONObject() else JSONObject(rawCounts)
            }.getOrDefault(JSONObject())
            root.put(cleanId, root.optInt(cleanId, 0) + 1)
            prefs[Keys.STICKER_USAGE_COUNTS_JSON] = root.toString()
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

    // --- Personalized Interest Profile Persistence ---

    suspend fun toggleInterestTopic(topicKey: String): UserInterestProfile {
        val cleanKey = topicKey.trim()
        var updatedProfile = UserInterestProfile()
        context.sigmaDataStore.edit { prefs ->
            val current = prefs[Keys.SELECTED_INTEREST_TOPICS]
                .orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toMutableSet()
            if (cleanKey in current) {
                current.remove(cleanKey)
            } else if (cleanKey.isNotBlank()) {
                current.add(cleanKey)
            }
            prefs[Keys.SELECTED_INTEREST_TOPICS] = current.joinToString(",")
            updatedProfile = UserInterestProfile(
                selectedTopics = current,
                topicWeights = parseUsageCountsJson(prefs[Keys.INTEREST_TOPIC_WEIGHTS_JSON].orEmpty()),
                categoryWeights = parseUsageCountsJson(prefs[Keys.INTEREST_CATEGORY_WEIGHTS_JSON].orEmpty()),
                sfxWeights = parseUsageCountsJson(prefs[Keys.INTEREST_SFX_WEIGHTS_JSON].orEmpty())
            )
        }
        return updatedProfile
    }

    suspend fun recordInterestSignal(
        topics: Set<UserInterestTopic>,
        category: String = "",
        soundEffectKey: String = "",
        weightDelta: Int
    ): UserInterestProfile {
        if (weightDelta <= 0) {
            return settingsFlow.first().toInterestProfile()
        }
        var updatedProfile = UserInterestProfile()
        context.sigmaDataStore.edit { prefs ->
            val topicRoot = runCatching {
                val raw = prefs[Keys.INTEREST_TOPIC_WEIGHTS_JSON].orEmpty()
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            }.getOrDefault(JSONObject())
            topics.forEach { topic ->
                val next = (topicRoot.optInt(topic.name, 0) + weightDelta).coerceAtMost(10_000)
                topicRoot.put(topic.name, next)
            }
            prefs[Keys.INTEREST_TOPIC_WEIGHTS_JSON] = topicRoot.toString()

            val normCat = category.trim().lowercase()
            val catRoot = runCatching {
                val raw = prefs[Keys.INTEREST_CATEGORY_WEIGHTS_JSON].orEmpty()
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            }.getOrDefault(JSONObject())
            if (normCat.isNotBlank()) {
                val next = (catRoot.optInt(normCat, 0) + weightDelta).coerceAtMost(10_000)
                catRoot.put(normCat, next)
                prefs[Keys.INTEREST_CATEGORY_WEIGHTS_JSON] = catRoot.toString()
            }

            val normSfx = soundEffectKey.trim()
            val sfxRoot = runCatching {
                val raw = prefs[Keys.INTEREST_SFX_WEIGHTS_JSON].orEmpty()
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            }.getOrDefault(JSONObject())
            if (normSfx.isNotBlank()) {
                val next = (sfxRoot.optInt(normSfx, 0) + weightDelta).coerceAtMost(10_000)
                sfxRoot.put(normSfx, next)
                prefs[Keys.INTEREST_SFX_WEIGHTS_JSON] = sfxRoot.toString()
            }

            val selectedTopics = prefs[Keys.SELECTED_INTEREST_TOPICS].orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet()

            updatedProfile = UserInterestProfile(
                selectedTopics = selectedTopics,
                topicWeights = parseUsageCountsJson(topicRoot.toString()),
                categoryWeights = parseUsageCountsJson(catRoot.toString()),
                sfxWeights = parseUsageCountsJson(sfxRoot.toString())
            )
        }
        return updatedProfile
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

    // --- Local Custom Sticker Pack Folders Persistence ---

    suspend fun upsertLocalStickerFolder(folder: StickerPackFolder) {
        context.sigmaDataStore.edit { prefs ->
            val current = parseFoldersJson(prefs[Keys.STICKER_FOLDERS_JSON].orEmpty()).toMutableList()
            val idx = current.indexOfFirst { it.id == folder.id }
            if (idx >= 0) {
                current[idx] = folder
            } else {
                current.add(0, folder)
            }
            prefs[Keys.STICKER_FOLDERS_JSON] = encodeFoldersJson(current)
        }
    }

    suspend fun deleteLocalStickerFolder(folderId: String) {
        context.sigmaDataStore.edit { prefs ->
            val current = parseFoldersJson(prefs[Keys.STICKER_FOLDERS_JSON].orEmpty())
                .filterNot { it.id == folderId }
            prefs[Keys.STICKER_FOLDERS_JSON] = encodeFoldersJson(current)
        }
    }

    suspend fun removePackFromAllLocalFolders(packId: String): List<StickerPackFolder> {
        val affected = mutableListOf<StickerPackFolder>()
        context.sigmaDataStore.edit { prefs ->
            val current = parseFoldersJson(prefs[Keys.STICKER_FOLDERS_JSON].orEmpty())
            val updated = current.map { folder ->
                if (packId in folder.packIds) {
                    val changed = folder.copy(
                        packIds = folder.packIds.filterNot { it == packId },
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    affected.add(changed)
                    changed
                } else {
                    folder
                }
            }
            prefs[Keys.STICKER_FOLDERS_JSON] = encodeFoldersJson(updated)
        }
        return affected
    }

    private fun parseFoldersJson(raw: String): List<StickerPackFolder> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<StickerPackFolder>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val name = obj.optString("name", "").trim()
                if (id.isBlank() || name.isBlank()) continue
                val colorHex = obj.optString("colorHex", "#25D366").ifBlank { "#25D366" }
                val updatedAt = obj.optLong("updatedAt", 0L)
                val packsArr = obj.optJSONArray("packIds")
                val packIds = ArrayList<String>()
                if (packsArr != null) {
                    for (j in 0 until packsArr.length()) {
                        val pid = packsArr.optString(j, "").trim()
                        if (pid.isNotBlank() && pid !in packIds) packIds.add(pid)
                    }
                }
                list.add(
                    StickerPackFolder(
                        id = id,
                        name = name,
                        colorHex = colorHex,
                        packIds = packIds.take(50),
                        updatedAtMillis = updatedAt
                    )
                )
            }
            list.sortedByDescending { it.updatedAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun encodeFoldersJson(folders: List<StickerPackFolder>): String {
        val arr = JSONArray()
        folders.take(40).forEach { folder ->
            val obj = JSONObject().apply {
                put("id", folder.id)
                put("name", folder.name.take(40))
                put("colorHex", folder.colorHex)
                put("updatedAt", folder.updatedAtMillis)
                put("packIds", JSONArray(folder.packIds.distinct().take(50)))
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseUsageCountsJson(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val map = HashMap<String, Int>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val count = root.optInt(key, 0)
                if (count > 0) map[key] = count
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun parseAudioTrimsJson(raw: String): Map<String, AudioTrimRange> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val map = HashMap<String, AudioTrimRange>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.optJSONObject(key) ?: continue
                val start = obj.optDouble("start", 0.0).toFloat().coerceIn(0f, 0.90f)
                val end = obj.optDouble("end", 1.0).toFloat().coerceIn((start + 0.08f).coerceAtMost(1f), 1f)
                map[key] = AudioTrimRange(startFraction = start, endFraction = end)
            }
            map
        }.getOrDefault(emptyMap())
    }
}
