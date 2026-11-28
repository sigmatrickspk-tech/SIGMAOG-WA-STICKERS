package com.example.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ApiEndpointHealth {
    HEALTHY,
    FAILOVER_ACTIVE,
    DEGRADED,
    OFFLINE
}

enum class ApiDomain {
    MEME_FEED,
    AI_IMAGE,
    AI_TEXT,
    UPDATE_CHECK
}

data class ApiProviderStatus(
    val id: String,
    val displayName: String,
    val domain: ApiDomain,
    val health: ApiEndpointHealth = ApiEndpointHealth.HEALTHY,
    val lastLatencyMs: Long = 0L,
    val consecutiveFailures: Int = 0,
    val lastSuccessMillis: Long = 0L,
    val lastError: String = "",
    val cooldownUntilMillis: Long = 0L
) {
    fun isInCooldown(nowMillis: Long = System.currentTimeMillis()): Boolean =
        cooldownUntilMillis > nowMillis
}

data class ApiFailoverSummary(
    val providers: List<ApiProviderStatus>,
    val activeMemeProviderName: String,
    val activeAiTextModel: String,
    val activeAiImageModel: String,
    val totalAutoFailovers: Int,
    val lastHealthCheckMillis: Long
)

/**
 * Self-healing Multi-API Failover & Circuit Breaker Router.
 * Automatically tracks failures across Meme/Sticker APIs, Gemini AI models, and Update endpoints,
 * puts failing endpoints on temporary cooldown, and seamlessly switches to the next healthy API
 * so the app stays operational 24/7.
 */
object ResilientApiManager {

    private const val COOLDOWN_BASE_MS = 90_000L
    private const val MAX_COOLDOWN_MS = 10 * 60_000L

    private val defaultProviders = listOf(
        ApiProviderStatus("meme_api_reddit", "Meme-API Reddit Multi", ApiDomain.MEME_FEED),
        ApiProviderStatus("imgflip_classics", "Imgflip Top 100 Memes", ApiDomain.MEME_FEED),
        ApiProviderStatus("memegen_templates", "Memegen Sticker Templates", ApiDomain.MEME_FEED),
        ApiProviderStatus("reddit_direct_json", "Reddit Public JSON Direct", ApiDomain.MEME_FEED),
        ApiProviderStatus("cute_animals_anime", "Nekos & Cute Pets API", ApiDomain.MEME_FEED),
        ApiProviderStatus("dog_ceo_pets", "Cute Dogs Live API", ApiDomain.MEME_FEED),
        ApiProviderStatus("animated_gif_store", "Animated Reaction GIF Store", ApiDomain.MEME_FEED),
        ApiProviderStatus("real_meme_audio_cdn", "Original Meme Audio CDN", ApiDomain.MEME_FEED),
        ApiProviderStatus("curated_cdn_backup", "SigmaOG Curated Meme CDN", ApiDomain.MEME_FEED),
        ApiProviderStatus("ai_img_primary", "Gemini Nano Banana 2.1", ApiDomain.AI_IMAGE),
        ApiProviderStatus("ai_img_lite", "Gemini 3.1 Flash-Lite Image", ApiDomain.AI_IMAGE),
        ApiProviderStatus("ai_img_pro", "Gemini 3 Pro Image", ApiDomain.AI_IMAGE),
        ApiProviderStatus("ai_img_studio_engine", "SigmaOG Auto Art Engine", ApiDomain.AI_IMAGE),
        ApiProviderStatus("ai_text_primary", "Gemini 3.8 Flash", ApiDomain.AI_TEXT),
        ApiProviderStatus("ai_text_lite", "Gemini 3.5 Flash-Lite", ApiDomain.AI_TEXT),
        ApiProviderStatus("ai_text_local", "SigmaOG Vinglish Engine", ApiDomain.AI_TEXT),
        ApiProviderStatus("update_firestore", "Cloud Release Sync", ApiDomain.UPDATE_CHECK),
        ApiProviderStatus("update_github_api", "GitHub Releases API", ApiDomain.UPDATE_CHECK)
    )

    private val _summary = MutableStateFlow(
        ApiFailoverSummary(
            providers = defaultProviders,
            activeMemeProviderName = "Meme-API Reddit Multi",
            activeAiTextModel = "Gemini 3.8 Flash",
            activeAiImageModel = "Gemini Nano Banana 2.1",
            totalAutoFailovers = 0,
            lastHealthCheckMillis = 0L
        )
    )
    val summary: StateFlow<ApiFailoverSummary> = _summary.asStateFlow()

    fun shouldSkipDueToCooldown(providerId: String): Boolean {
        val p = _summary.value.providers.firstOrNull { it.id == providerId } ?: return false
        return p.isInCooldown()
    }

    fun recordSuccess(providerId: String, latencyMs: Long = 0L, isBackupFailover: Boolean = false) {
        val now = System.currentTimeMillis()
        _summary.update { current ->
            val updatedList = current.providers.map { p ->
                if (p.id == providerId) {
                    p.copy(
                        health = if (isBackupFailover) ApiEndpointHealth.FAILOVER_ACTIVE else ApiEndpointHealth.HEALTHY,
                        lastLatencyMs = latencyMs.coerceAtLeast(1L),
                        consecutiveFailures = 0,
                        lastSuccessMillis = now,
                        lastError = "",
                        cooldownUntilMillis = 0L
                    )
                } else p
            }
            val matched = updatedList.firstOrNull { it.id == providerId }
            current.copy(
                providers = updatedList,
                activeMemeProviderName = if (matched?.domain == ApiDomain.MEME_FEED) matched.displayName else current.activeMemeProviderName,
                activeAiTextModel = if (matched?.domain == ApiDomain.AI_TEXT) matched.displayName else current.activeAiTextModel,
                activeAiImageModel = if (matched?.domain == ApiDomain.AI_IMAGE) matched.displayName else current.activeAiImageModel,
                totalAutoFailovers = if (isBackupFailover) current.totalAutoFailovers + 1 else current.totalAutoFailovers,
                lastHealthCheckMillis = now
            )
        }
    }

    fun recordFailure(providerId: String, reason: String) {
        val now = System.currentTimeMillis()
        _summary.update { current ->
            val updatedList = current.providers.map { p ->
                if (p.id == providerId) {
                    val fails = p.consecutiveFailures + 1
                    val cooldown = (COOLDOWN_BASE_MS * fails).coerceAtMost(MAX_COOLDOWN_MS)
                    p.copy(
                        health = if (fails >= 2) ApiEndpointHealth.OFFLINE else ApiEndpointHealth.DEGRADED,
                        consecutiveFailures = fails,
                        lastError = reason.take(120),
                        cooldownUntilMillis = now + cooldown
                    )
                } else p
            }
            current.copy(
                providers = updatedList,
                totalAutoFailovers = current.totalAutoFailovers + 1,
                lastHealthCheckMillis = now
            )
        }
    }

    fun resetAllCooldowns() {
        _summary.update { current ->
            current.copy(
                providers = current.providers.map { p ->
                    p.copy(
                        health = ApiEndpointHealth.HEALTHY,
                        consecutiveFailures = 0,
                        cooldownUntilMillis = 0L,
                        lastError = ""
                    )
                },
                lastHealthCheckMillis = System.currentTimeMillis()
            )
        }
    }
}
