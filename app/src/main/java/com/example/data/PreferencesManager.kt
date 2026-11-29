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
import com.example.audio.MemeSoundEffect
import java.security.MessageDigest
import java.security.SecureRandom

data class LocalEmailUserRecord(
    val email: String,
    val username: String,
    val createdAtMillis: Long,
    val lastLoginAtMillis: Long,
    val hasActiveResetToken: Boolean = false,
    val hasPasswordHash: Boolean = true,
    val resetTokenExpiresAtMillis: Long = 0L,
    val resetCount: Int = 0,
    val recoveryStatus: String = "ACTIVE",
    val notes: String = ""
)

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
    val lastSeenChangelogVersionCode: Int = 0,
    val rememberMeEnabled: Boolean = true,
    val rememberedLoginEmail: String = "",
    val customUserDisplayName: String = "",
    val appThemeMode: String = AppThemeMode.SYSTEM.name,
    val catalogCleanupVersion: Int = 0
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
        val LIVE_PACK_VOL_COUNTER = intPreferencesKey("live_pack_vol_counter")
        val ARCHIVED_LIVE_URLS_JSON = stringPreferencesKey("archived_live_urls_json")
        val LAST_LIVE_TOP_URLS_JSON = stringPreferencesKey("last_live_top_urls_json")
        val LAST_LIVE_TOP_MEMES_JSON = stringPreferencesKey("last_live_top_memes_json")
        val REMEMBER_ME_ENABLED = booleanPreferencesKey("remember_me_enabled")
        val REMEMBERED_LOGIN_EMAIL = stringPreferencesKey("remembered_login_email")
        val CUSTOM_USER_DISPLAY_NAME = stringPreferencesKey("custom_user_display_name")
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val CATALOG_CLEANUP_VERSION = intPreferencesKey("catalog_cleanup_version")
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
            lastSeenChangelogVersionCode = prefs[Keys.LAST_SEEN_CHANGELOG_VERSION] ?: 0,
            rememberMeEnabled = prefs[Keys.REMEMBER_ME_ENABLED] ?: true,
            rememberedLoginEmail = prefs[Keys.REMEMBERED_LOGIN_EMAIL] ?: "",
            customUserDisplayName = prefs[Keys.CUSTOM_USER_DISPLAY_NAME] ?: "",
            appThemeMode = prefs[Keys.APP_THEME_MODE] ?: AppThemeMode.SYSTEM.name,
            catalogCleanupVersion = prefs[Keys.CATALOG_CLEANUP_VERSION] ?: 0
        )
    }

    suspend fun setAppThemeMode(mode: AppThemeMode) {
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.APP_THEME_MODE] = mode.name
        }
    }

    suspend fun getCatalogCleanupVersion(): Int {
        return context.sigmaDataStore.data.first()[Keys.CATALOG_CLEANUP_VERSION] ?: 0
    }

    suspend fun setCatalogCleanupVersion(version: Int) {
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.CATALOG_CLEANUP_VERSION] = version
        }
    }

    suspend fun saveRememberMePreference(enabled: Boolean, email: String) {
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.REMEMBER_ME_ENABLED] = enabled
            prefs[Keys.REMEMBERED_LOGIN_EMAIL] = if (enabled) email.trim().lowercase() else ""
        }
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

    suspend fun getNextLivePackVolumeNumber(): Int {
        var nextVol = 1
        context.sigmaDataStore.edit { prefs ->
            nextVol = (prefs[Keys.LIVE_PACK_VOL_COUNTER] ?: 0) + 1
            prefs[Keys.LIVE_PACK_VOL_COUNTER] = nextVol
        }
        return nextVol
    }

    suspend fun getLivePackVolumeCount(): Int {
        return context.sigmaDataStore.data.first()[Keys.LIVE_PACK_VOL_COUNTER] ?: 0
    }

    suspend fun getArchivedLiveUrls(): Set<String> {
        val raw = context.sigmaDataStore.data.first()[Keys.ARCHIVED_LIVE_URLS_JSON].orEmpty()
        if (raw.isBlank()) return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            val out = LinkedHashSet<String>(arr.length())
            for (i in 0 until arr.length()) {
                val url = arr.optString(i, "").trim()
                if (url.isNotBlank()) out.add(url)
            }
            out
        }.getOrDefault(emptySet())
    }

    suspend fun addArchivedLiveUrls(urls: Collection<String>) {
        if (urls.isEmpty()) return
        context.sigmaDataStore.edit { prefs ->
            val current = runCatching {
                val raw = prefs[Keys.ARCHIVED_LIVE_URLS_JSON].orEmpty()
                if (raw.isBlank()) mutableListOf()
                else {
                    val arr = JSONArray(raw)
                    MutableList(arr.length()) { idx -> arr.optString(idx, "") }.filter { it.isNotBlank() }.toMutableList()
                }
            }.getOrDefault(mutableListOf())
            for (u in urls) {
                val clean = u.trim()
                if (clean.isNotBlank() && clean !in current) {
                    current.add(clean)
                }
            }
            val capped = if (current.size > 900) current.takeLast(900) else current
            prefs[Keys.ARCHIVED_LIVE_URLS_JSON] = JSONArray(capped).toString()
        }
    }

    suspend fun getLastLiveTopUrls(): List<String> {
        val raw = context.sigmaDataStore.data.first()[Keys.LAST_LIVE_TOP_URLS_JSON].orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.optString(idx, "").trim() }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    suspend fun setLastLiveTopUrls(urls: List<String>) {
        val capped = urls.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(24)
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.LAST_LIVE_TOP_URLS_JSON] = JSONArray(capped).toString()
        }
    }

    suspend fun getLastLiveTopMemes(): List<RealInternetMeme> {
        val raw = context.sigmaDataStore.data.first()[Keys.LAST_LIVE_TOP_MEMES_JSON].orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<RealInternetMeme>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("imageUrl", "").trim()
                if (!url.startsWith("https://")) continue
                list.add(
                    RealInternetMeme(
                        id = obj.optString("id", "live_${url.hashCode()}"),
                        title = obj.optString("title", "Viral Meme"),
                        imageUrl = url,
                        source = obj.optString("source", "Live Internet"),
                        isAnimatedFormat = obj.optBoolean("isAnimated", false),
                        suggestedSfx = MemeSoundEffect.fromKey(obj.optString("sfxKey", MemeSoundEffect.VINE_BOOM.key)),
                        suggestedVinglish = obj.optString("vinglish", "VIRAL MEME"),
                        heatScore = obj.optInt("heatScore", 94),
                        category = obj.optString("category", "Viral Memes")
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    suspend fun setLastLiveTopMemes(memes: List<RealInternetMeme>) {
        val capped = memes.distinctBy { it.imageUrl }.take(24)
        val arr = JSONArray()
        capped.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title.take(60))
                    put("imageUrl", m.imageUrl)
                    put("source", m.source.take(30))
                    put("isAnimated", m.isAnimatedFormat)
                    put("sfxKey", m.suggestedSfx.key)
                    put("vinglish", m.suggestedVinglish.take(40))
                    put("heatScore", m.heatScore)
                    put("category", m.category.take(30))
                }
            )
        }
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.LAST_LIVE_TOP_MEMES_JSON] = arr.toString()
            prefs[Keys.LAST_LIVE_TOP_URLS_JSON] = JSONArray(capped.map { it.imageUrl }).toString()
        }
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

    suspend fun registerLocalEmailAccount(
        email: String,
        salt: String,
        hash: String,
        username: String = ""
    ) {
        val normalized = email.trim().lowercase()
        val now = System.currentTimeMillis()
        val resolvedName = username.trim().ifBlank {
            normalized.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "SigmaOG User" }
        }.take(60)
        context.sigmaDataStore.edit { prefs ->
            val raw = prefs[Keys.LOCAL_AUTH_ACCOUNTS].orEmpty()
            val root = runCatching {
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            }.getOrDefault(JSONObject())
            val existing = root.optJSONObject(normalized)
            val entry = JSONObject().apply {
                put("salt", salt)
                put("hash", hash)
                put("username", resolvedName)
                put("createdAt", existing?.optLong("createdAt", now) ?: now)
                put("lastLoginAt", now)
            }
            root.put(normalized, entry)
            prefs[Keys.LOCAL_AUTH_ACCOUNTS] = root.toString()
            prefs[Keys.ACTIVE_LOCAL_EMAIL] = normalized
        }
    }

    suspend fun setActiveLocalUserEmail(email: String) {
        val normalized = email.trim().lowercase()
        val now = System.currentTimeMillis()
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_LOCAL_EMAIL] = normalized
            val raw = prefs[Keys.LOCAL_AUTH_ACCOUNTS].orEmpty()
            if (raw.isNotBlank()) {
                val root = runCatching { JSONObject(raw) }.getOrNull()
                val existing = root?.optJSONObject(normalized)
                if (existing != null) {
                    existing.put("lastLoginAt", now)
                    root.put(normalized, existing)
                    prefs[Keys.LOCAL_AUTH_ACCOUNTS] = root.toString()
                }
            }
        }
    }

    suspend fun getLocalUserDisplayName(email: String): String {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) return ""
        val raw = context.sigmaDataStore.data.first()[Keys.LOCAL_AUTH_ACCOUNTS].orEmpty()
        if (raw.isBlank()) return normalized.substringBefore("@")
        return runCatching {
            val obj = JSONObject(raw).optJSONObject(normalized)
            obj?.optString("username", "")?.takeIf { it.isNotBlank() }
                ?: normalized.substringBefore("@")
        }.getOrDefault(normalized.substringBefore("@"))
    }

    fun observeLocalEmailAccounts(): Flow<List<LocalEmailUserRecord>> =
        context.sigmaDataStore.data.map { prefs ->
            parseLocalEmailAccounts(prefs[Keys.LOCAL_AUTH_ACCOUNTS].orEmpty())
        }

    suspend fun getAllLocalEmailAccounts(): List<LocalEmailUserRecord> {
        val raw = context.sigmaDataStore.data.first()[Keys.LOCAL_AUTH_ACCOUNTS].orEmpty()
        return parseLocalEmailAccounts(raw)
    }

    /**
     * Updates the signed-in user's username in DataStore (both custom display name and local email account entry).
     */
    suspend fun updateUserDisplayName(newUsername: String, activeEmail: String = "") {
        val cleanName = newUsername.trim().take(60)
        if (cleanName.isBlank()) return
        val normalizedEmail = activeEmail.trim().lowercase()
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_USER_DISPLAY_NAME] = cleanName
            if (normalizedEmail.isNotBlank()) {
                val raw = prefs[Keys.LOCAL_AUTH_ACCOUNTS].orEmpty()
                if (raw.isNotBlank()) {
                    val root = runCatching { JSONObject(raw) }.getOrNull()
                    val existing = root?.optJSONObject(normalizedEmail)
                    if (existing != null) {
                        existing.put("username", cleanName)
                        root.put(normalizedEmail, existing)
                        prefs[Keys.LOCAL_AUTH_ACCOUNTS] = root.toString()
                    }
                }
            }
        }
    }

    /**
     * Replaces an existing local account's salted PBKDF2-HMAC-SHA256 password hash (never stores plaintext).
     */
    suspend fun updateLocalAccountPasswordHash(
        email: String,
        newSalt: String,
        newHash: String,
        usernameIfNew: String = ""
    ) {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank() || newSalt.isBlank() || newHash.isBlank()) return
        val now = System.currentTimeMillis()
        context.sigmaDataStore.edit { prefs ->
            val raw = prefs[Keys.LOCAL_AUTH_ACCOUNTS].orEmpty()
            val root = runCatching {
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            }.getOrDefault(JSONObject())
            val entry = root.optJSONObject(normalized) ?: JSONObject().apply {
                put(
                    "username",
                    usernameIfNew.trim().ifBlank {
                        normalized.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "SigmaOG User" }
                    }.take(60)
                )
                put("createdAt", now)
            }
            entry.put("salt", newSalt)
            entry.put("hash", newHash)
            entry.put("lastLoginAt", now)
            entry.put("recoveryStatus", "ACTIVE")
            root.put(normalized, entry)
            prefs[Keys.LOCAL_AUTH_ACCOUNTS] = root.toString()
        }
    }

    /**
     * Saves or updates an admin-managed user profile record in local storage while strictly preserving
     * any existing PBKDF2 password salt/hash and recovery token hashes.
     */
    suspend fun upsertAdminManagedUserProfile(
        email: String,
        username: String,
        notes: String = ""
    ) {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) return
        val cleanName = username.trim().ifBlank {
            normalized.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "SigmaOG User" }
        }.take(60)
        val cleanNotes = notes.trim().take(200)
        val now = System.currentTimeMillis()
        context.sigmaDataStore.edit { prefs ->
            val raw = prefs[Keys.LOCAL_AUTH_ACCOUNTS].orEmpty()
            val root = runCatching {
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            }.getOrDefault(JSONObject())
            val entry = root.optJSONObject(normalized) ?: JSONObject().apply {
                put("createdAt", now)
                put("lastLoginAt", now)
                put("recoveryStatus", "ACTIVE")
                put("resetCount", 0)
            }
            entry.put("username", cleanName)
            entry.put("notes", cleanNotes)
            root.put(normalized, entry)
            prefs[Keys.LOCAL_AUTH_ACCOUNTS] = root.toString()
        }
    }

    /**
     * Generates a cryptographically random 1-time reset code (valid for 24h) for an email user.
     * Stores ONLY the SHA-256 hash of the token (never plaintext passwords or raw tokens).
     * Returns Pair(rawOneTimeCode, sha256TokenHash).
     */
    suspend fun issueLocalPasswordResetTokenWithHash(email: String): Pair<String, String> {
        val normalized = email.trim().lowercase()
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rng = SecureRandom()
        val rawCode = buildString(8) {
            repeat(8) { append(alphabet[rng.nextInt(alphabet.length)]) }
        }
        val tokenHash = sha256Hex("$normalized:$rawCode")
        val expiresAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L

        context.sigmaDataStore.edit { prefs ->
            val raw = prefs[Keys.LOCAL_AUTH_ACCOUNTS].orEmpty()
            val root = runCatching {
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            }.getOrDefault(JSONObject())
            val entry = root.optJSONObject(normalized) ?: JSONObject().apply {
                put("username", normalized.substringBefore("@").ifBlank { "SigmaOG User" })
                put("createdAt", System.currentTimeMillis())
                put("lastLoginAt", System.currentTimeMillis())
            }
            entry.put("resetTokenHash", tokenHash)
            entry.put("resetTokenExpiresAt", expiresAt)
            entry.put("resetCount", (entry.optInt("resetCount", 0) + 1).coerceAtMost(1000))
            entry.put("recoveryStatus", "RESET_PENDING")
            root.put(normalized, entry)
            prefs[Keys.LOCAL_AUTH_ACCOUNTS] = root.toString()
        }
        return rawCode to tokenHash
    }

    /**
     * Backwards-compatible wrapper returning only the one-time reset code.
     */
    suspend fun issueLocalPasswordResetToken(email: String): String =
        issueLocalPasswordResetTokenWithHash(email).first

    /**
     * Immediately revokes any active password recovery token for the given email.
     */
    suspend fun revokeLocalPasswordResetToken(email: String) {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) return
        context.sigmaDataStore.edit { prefs ->
            val raw = prefs[Keys.LOCAL_AUTH_ACCOUNTS].orEmpty()
            if (raw.isBlank()) return@edit
            val root = runCatching { JSONObject(raw) }.getOrNull() ?: return@edit
            val entry = root.optJSONObject(normalized) ?: return@edit
            entry.remove("resetTokenHash")
            entry.remove("resetTokenExpiresAt")
            entry.put("recoveryStatus", "REVOKED")
            root.put(normalized, entry)
            prefs[Keys.LOCAL_AUTH_ACCOUNTS] = root.toString()
        }
    }

    /**
     * Verifies a one-time Admin-issued password reset code (comparing SHA-256 hashes),
     * replaces the user's password with a fresh salted PBKDF2-HMAC-SHA256 hash, and invalidates the token.
     */
    suspend fun verifyAndResetLocalPassword(
        email: String,
        resetCode: String,
        newSalt: String,
        newHash: String
    ): Boolean {
        val normalized = email.trim().lowercase()
        val cleanCode = resetCode.trim().uppercase()
        if (normalized.isBlank() || cleanCode.length < 6) return false
        val expectedHash = sha256Hex("$normalized:$cleanCode")
        var succeeded = false

        context.sigmaDataStore.edit { prefs ->
            val raw = prefs[Keys.LOCAL_AUTH_ACCOUNTS].orEmpty()
            if (raw.isBlank()) return@edit
            val root = runCatching { JSONObject(raw) }.getOrNull() ?: return@edit
            val entry = root.optJSONObject(normalized) ?: return@edit
            val storedHash = entry.optString("resetTokenHash", "")
            val expiresAt = entry.optLong("resetTokenExpiresAt", 0L)
            if (storedHash.isNotBlank() &&
                expiresAt >= System.currentTimeMillis() &&
                MessageDigest.isEqual(storedHash.toByteArray(Charsets.UTF_8), expectedHash.toByteArray(Charsets.UTF_8))
            ) {
                entry.put("salt", newSalt)
                entry.put("hash", newHash)
                entry.remove("resetTokenHash")
                entry.remove("resetTokenExpiresAt")
                entry.put("recoveryStatus", "RECOVERED")
                entry.put("lastLoginAt", System.currentTimeMillis())
                root.put(normalized, entry)
                prefs[Keys.LOCAL_AUTH_ACCOUNTS] = root.toString()
                succeeded = true
            }
        }
        return succeeded
    }

    private fun parseLocalEmailAccounts(raw: String): List<LocalEmailUserRecord> {
        if (raw.isBlank()) return emptyList()
        val now = System.currentTimeMillis()
        return runCatching {
            val root = JSONObject(raw)
            val out = mutableListOf<LocalEmailUserRecord>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val email = keys.next().trim().lowercase()
                if (email.isBlank()) continue
                val obj = root.optJSONObject(email) ?: continue
                val username = obj.optString("username", "")
                    .ifBlank { email.substringBefore("@").replaceFirstChar { it.uppercase() } }
                val createdAt = obj.optLong("createdAt", 0L)
                val lastLoginAt = obj.optLong("lastLoginAt", createdAt)
                val tokenHash = obj.optString("resetTokenHash", "")
                val tokenExp = obj.optLong("resetTokenExpiresAt", 0L)
                val hasActiveToken = tokenHash.isNotBlank() && tokenExp > now
                val hasPwHash = obj.optString("salt", "").isNotBlank() && obj.optString("hash", "").isNotBlank()
                val resetCount = obj.optInt("resetCount", 0).coerceAtLeast(0)
                val storedStatus = obj.optString("recoveryStatus", "")
                    .ifBlank { if (hasActiveToken) "RESET_PENDING" else "ACTIVE" }
                val notes = obj.optString("notes", "")
                out.add(
                    LocalEmailUserRecord(
                        email = email,
                        username = username,
                        createdAtMillis = createdAt,
                        lastLoginAtMillis = lastLoginAt,
                        hasActiveResetToken = hasActiveToken,
                        hasPasswordHash = hasPwHash,
                        resetTokenExpiresAtMillis = if (hasActiveToken) tokenExp else 0L,
                        resetCount = resetCount,
                        recoveryStatus = if (hasActiveToken) "RESET_PENDING" else storedStatus,
                        notes = notes
                    )
                )
            }
            out.sortedByDescending { it.lastLoginAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun setActiveLocalUserSession(email: String, username: String = "") {
        val cleanEmail = email.trim().lowercase()
        val cleanName = username.trim()
        context.sigmaDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_LOCAL_EMAIL] = cleanEmail
            if (cleanName.isNotBlank() && prefs[Keys.CUSTOM_USER_DISPLAY_NAME].isNullOrBlank()) {
                prefs[Keys.CUSTOM_USER_DISPLAY_NAME] = cleanName
            }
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
