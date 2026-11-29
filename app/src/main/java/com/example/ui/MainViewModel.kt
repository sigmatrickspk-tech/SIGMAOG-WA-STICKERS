package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiStickerService
import com.example.ai.VinglishCaptionIdea
import com.example.audio.MemeSoundEffect
import com.example.audio.VoiceStickerManager
import com.example.data.AdBannerEntity
import com.example.data.AppSettings
import com.example.data.AppThemeMode
import com.example.data.AppUpdateChecker
import com.example.data.AppUpdateInfo
import com.example.data.AudioTrimRange
import com.example.data.AutoStickerEngine
import com.example.data.AvatarEmotionTemplate
import com.example.data.CartoonizerEngine
import com.example.data.EdgeAutoCropper
import com.example.data.EditorTextPosition
import com.example.data.ExternalStickerSourcesEngine
import com.example.data.InterestRecommendationEngine
import com.example.data.InterestSignalType
import com.example.data.MemeTemplateStyle
import com.example.data.PackWithStickers
import com.example.data.PreferencesManager
import com.example.data.RealInternetMeme
import com.example.data.RealMemeApiService
import com.example.data.RecommendedSticker
import com.example.data.ResilientApiManager
import com.example.data.StickerAiStyle
import com.example.data.StickerAnimationStyle
import com.example.data.StickerCutoutShape
import com.example.data.StickerEntity
import com.example.data.StickerPackFolder
import com.example.data.StickerRepository
import com.example.data.SupportTicketEntity
import com.example.data.UserInterestProfile
import com.example.data.UserInterestTopic
import com.example.firebase.CloudAdBanner
import com.example.firebase.CloudAppReleaseConfig
import com.example.firebase.CloudDailyDrop
import com.example.firebase.CloudStickerFolder
import com.example.firebase.CloudTrendingMeme
import com.example.firebase.CloudUserInterestProfile
import com.example.firebase.FirestoreAdminRepository
import java.util.UUID
import com.example.security.SecurityUtils
import com.example.whatsapp.WhatsAppExportResult
import com.example.whatsapp.WhatsAppExporter
import com.example.whatsapp.WhatsAppPreparedExport
import com.example.worker.TrendWorkScheduler
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.tasks.await

private const val TAG = "SigmaOGViewModel"

enum class DiscoverFilter(val label: String) {
    FOR_YOU("For You"),
    ALL("All"),
    GREETINGS("Greetings"),
    LIVE_INTERNET("Live Net"),
    TRENDING("Trending"),
    ANIMATED("Animated"),
    MEMES("Memes"),
    VOICED("Voiced"),
    FAVORITES("Favorites"),
    OFFLINE("Offline")
}

enum class StickerSortOrder(val label: String) {
    FOR_YOU("For You"),
    MOST_POPULAR("Most Popular"),
    NEWEST("Newest"),
    MOST_FAVORITED("Most Favorited");

    companion object {
        fun fromString(raw: String): StickerSortOrder {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FOR_YOU
        }
    }
}

sealed interface AiImageGenUiState {
    data object Idle : AiImageGenUiState
    data class Loading(val statusLabel: String) : AiImageGenUiState
    data class Success(val bitmap: Bitmap, val promptUsed: String) : AiImageGenUiState
    data class Error(val message: String) : AiImageGenUiState
}

sealed interface VinglishIdeasUiState {
    data object Idle : VinglishIdeasUiState
    data object Loading : VinglishIdeasUiState
    data class Success(val ideas: List<VinglishCaptionIdea>) : VinglishIdeasUiState
    data class Error(val message: String) : VinglishIdeasUiState
}

sealed interface TrendScanUiState {
    data object Idle : TrendScanUiState
    data object Scanning : TrendScanUiState
    data class Success(val packsAdded: Int) : TrendScanUiState
    data class Error(val message: String) : TrendScanUiState
}

sealed interface AvatarMakerUiState {
    data object Idle : AvatarMakerUiState
    data class Generating(val statusLabel: String) : AvatarMakerUiState
    data class AwaitingConfirmation(val avatarHead: Bitmap, val usedCloudAi: Boolean) : AvatarMakerUiState
    data class Confirmed(val avatarHead: Bitmap) : AvatarMakerUiState
    data class Error(val message: String) : AvatarMakerUiState
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = StickerRepository(appContext)
    private val cloudRepo = FirestoreAdminRepository(appContext)
    private val realMemeApi = RealMemeApiService()
    private val preferences = PreferencesManager(appContext)
    private val aiService = GeminiStickerService()
    val voiceManager = VoiceStickerManager(appContext)

    val allPacks: StateFlow<List<PackWithStickers>> = repository.allPacks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val publishedPacks: StateFlow<List<PackWithStickers>> = allPacks
        .map { packs ->
            packs
                .filter { it.pack.isPublished }
                .map { pws -> pws.copy(stickers = pws.publishedStickers) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isInitialSeedingComplete = MutableStateFlow(false)
    val isInitialSeedingComplete: StateFlow<Boolean> = _isInitialSeedingComplete.asStateFlow()

    private val _cloudBanners = MutableStateFlow<List<CloudAdBanner>>(emptyList())

    // Merge Firestore active banners (if any) with local active banners for instant offline + cloud sync
    val activeBanners: StateFlow<List<AdBannerEntity>> = combine(
        repository.activeBanners,
        _cloudBanners
    ) { local, cloud ->
        if (cloud.isNotEmpty()) {
            val mappedCloud = cloud.filter { it.active }.map { cb ->
                AdBannerEntity(
                    id = cb.id,
                    title = cb.title,
                    subtitle = cb.subtitle,
                    ctaText = cb.ctaText,
                    clickUrl = cb.clickUrl,
                    networkType = cb.networkType,
                    adUnitOrZoneId = cb.adUnitOrZoneId,
                    accentColorHex = cb.accentColorHex,
                    isActive = cb.active,
                    sortOrder = cb.sortOrder,
                    createdAt = (cb.createdAt?.seconds ?: 0L) * 1000L
                )
            }
            val cloudIds = mappedCloud.map { it.id }.toSet()
            mappedCloud + local.filter { it.id !in cloudIds }
        } else {
            local
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val supportTickets: StateFlow<List<SupportTicketEntity>> = repository.supportTickets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<AppSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _cloudInterestProfile = MutableStateFlow<CloudUserInterestProfile?>(null)

    val userInterestProfile: StateFlow<UserInterestProfile> = combine(
        settings,
        _cloudInterestProfile
    ) { appSettings, cloud ->
        val local = appSettings.toInterestProfile()
        if (cloud == null) {
            local
        } else {
            val cloudTopics = cloud.selectedTopics.map { it.trim() }.filter { it.isNotBlank() }.toSet()
            UserInterestProfile(
                selectedTopics = local.selectedTopics + cloudTopics,
                topicWeights = mergeMaxWeightMaps(local.topicWeights, parseWeightMapJson(cloud.topicWeightsJson)),
                categoryWeights = mergeMaxWeightMaps(local.categoryWeights, parseWeightMapJson(cloud.categoryWeightsJson)),
                sfxWeights = mergeMaxWeightMaps(local.sfxWeights, parseWeightMapJson(cloud.sfxWeightsJson))
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserInterestProfile())

    private val _realInternetMemes = MutableStateFlow<List<RealInternetMeme>>(emptyList())
    private val _cloudTrendingMemes = MutableStateFlow<List<CloudTrendingMeme>>(emptyList())

    val realInternetMemes: StateFlow<List<RealInternetMeme>> = combine(
        _realInternetMemes,
        _cloudTrendingMemes,
        userInterestProfile
    ) { live, cloud, profile ->
        val mappedCloud = cloud.map { cm ->
            RealInternetMeme(
                id = cm.id,
                title = cm.title,
                imageUrl = cm.imageUrl,
                source = cm.source,
                isAnimatedFormat = cm.animatedFormat,
                suggestedSfx = MemeSoundEffect.fromKey(cm.suggestedSfxKey),
                suggestedVinglish = cm.suggestedVinglish,
                heatScore = cm.heatScore
            )
        }
        val merged = (live + mappedCloud).distinctBy { it.imageUrl }
        InterestRecommendationEngine.rankTrendingMemesForUser(merged, profile)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isLoadingRealMemes = MutableStateFlow(false)
    val isLoadingRealMemes: StateFlow<Boolean> = _isLoadingRealMemes.asStateFlow()

    private val _liveAutoPackStatus = MutableStateFlow<String?>(null)
    val liveAutoPackStatus: StateFlow<String?> = _liveAutoPackStatus.asStateFlow()

    private val _savingMemeId = MutableStateFlow<String?>(null)
    val savingMemeId: StateFlow<String?> = _savingMemeId.asStateFlow()

    private val _isExportingLivePack = MutableStateFlow(false)
    val isExportingLivePack: StateFlow<Boolean> = _isExportingLivePack.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(DiscoverFilter.ALL)
    val selectedFilter: StateFlow<DiscoverFilter> = _selectedFilter.asStateFlow()

    val selectedSortOrder: StateFlow<StickerSortOrder> = settings
        .map { StickerSortOrder.fromString(it.preferredSortOrder) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StickerSortOrder.FOR_YOU)

    private val _cloudFavoriteStickerIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteStickerIds: StateFlow<Set<String>> = combine(
        _cloudFavoriteStickerIds,
        settings
    ) { cloudFavs, appSettings ->
        cloudFavs + appSettings.localFavoriteStickerIds
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val recommendedForYouStickers: StateFlow<List<RecommendedSticker>> = combine(
        publishedPacks,
        userInterestProfile,
        favoriteStickerIds,
        settings
    ) { packs, profile, favIds, appSettings ->
        val candidates = packs.flatMap { pws ->
            pws.orderedStickers.map { sticker -> sticker to pws }
        }
        InterestRecommendationEngine.rankStickersForUser(
            candidates = candidates,
            profile = profile,
            favoriteStickerIds = favIds,
            usageCounts = appSettings.stickerUsageCounts,
            recentlyUsedIds = appSettings.recentlyUsedStickerIds
        ).take(12)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val settingsAndInterestProfile = combine(settings, userInterestProfile) { appSettings, profile ->
        appSettings to profile
    }

    val filteredPacks: StateFlow<List<PackWithStickers>> = combine(
        publishedPacks,
        searchQuery,
        selectedFilter,
        favoriteStickerIds,
        settingsAndInterestProfile
    ) { packs, query, filter, favIds, (appSettings, profile) ->
        val q = query.trim().lowercase()
        val sortOrder = StickerSortOrder.fromString(appSettings.preferredSortOrder)
        val usageCounts = appSettings.stickerUsageCounts

        val matched = packs.filter { pws ->
            val p = pws.pack
            val matchesFilter = when (filter) {
                DiscoverFilter.FOR_YOU -> true
                DiscoverFilter.ALL -> true
                DiscoverFilter.GREETINGS -> p.id.contains("greeting", ignoreCase = true) ||
                    p.category.contains("Greeting", ignoreCase = true) ||
                    p.name.contains("Greeting", ignoreCase = true) ||
                    p.name.contains("Salam", ignoreCase = true) ||
                    p.name.contains("Good Morning", ignoreCase = true)
                DiscoverFilter.LIVE_INTERNET -> p.id.startsWith("live_net_") ||
                    p.id.startsWith("ext_") ||
                    p.id.startsWith("auto_") ||
                    p.id == "pack_internet_real_memes" ||
                    p.category.contains("Live", ignoreCase = true) ||
                    p.trendSource.contains("Live", ignoreCase = true) ||
                    p.trendSource.contains("getstickerpack", ignoreCase = true) ||
                    p.trendSource.contains("WhatsApp", ignoreCase = true)
                DiscoverFilter.TRENDING -> p.isTrending
                DiscoverFilter.ANIMATED -> p.isAnimated
                DiscoverFilter.MEMES -> p.category.contains("Meme", ignoreCase = true) ||
                    p.category.contains("Desi", ignoreCase = true) ||
                    p.category.contains("Funny", ignoreCase = true) ||
                    p.category.contains("Roast", ignoreCase = true) ||
                    p.trendSource.contains("Meme", ignoreCase = true)
                DiscoverFilter.VOICED -> p.isVoiced
                DiscoverFilter.FAVORITES -> pws.stickers.any { it.id in favIds }
                DiscoverFilter.OFFLINE -> p.isDownloadedOffline
            }
            val matchesQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.category.lowercase().contains(q) ||
                p.description.lowercase().contains(q) ||
                pws.stickers.any {
                    it.captionTop.lowercase().contains(q) ||
                        it.captionBottom.lowercase().contains(q) ||
                        it.voiceText.lowercase().contains(q)
                }
            matchesFilter && matchesQuery
        }

        val effectiveSort = if (filter == DiscoverFilter.FOR_YOU) StickerSortOrder.FOR_YOU else sortOrder
        val sorted = when (effectiveSort) {
            StickerSortOrder.FOR_YOU -> matched.sortedByDescending { pws ->
                InterestRecommendationEngine.scorePackForUser(
                    packWithStickers = pws,
                    profile = profile,
                    favoriteStickerIds = favIds,
                    usageCounts = usageCounts,
                    recentlyUsedIds = appSettings.recentlyUsedStickerIds
                )
            }
            StickerSortOrder.NEWEST -> matched.sortedByDescending { it.pack.createdAt }
            StickerSortOrder.MOST_POPULAR -> matched.sortedByDescending { pws ->
                pws.pack.trendHeatScore + pws.stickers.sumOf { (usageCounts[it.id] ?: 0) * 10 }
            }
            StickerSortOrder.MOST_FAVORITED -> matched.sortedWith(
                compareByDescending<PackWithStickers> { pws -> pws.stickers.count { it.id in favIds } }
                    .thenByDescending { it.pack.trendHeatScore }
            )
        }

        // Pin All Stickers Mega Pack at #1 and Greetings pack right after at top of listing
        if (q.isEmpty() && filter in listOf(DiscoverFilter.ALL, DiscoverFilter.FOR_YOU, DiscoverFilter.GREETINGS)) {
            val masterPack = sorted.firstOrNull { it.pack.id == StickerRepository.ALL_STICKERS_MASTER_PACK_ID }
            val greetingsPack = sorted.firstOrNull {
                it.pack.id != StickerRepository.ALL_STICKERS_MASTER_PACK_ID &&
                    (it.pack.category.contains("Greeting", ignoreCase = true) ||
                        it.pack.name.contains("Greeting", ignoreCase = true))
            }
            val pinned = listOfNotNull(
                if (filter != DiscoverFilter.GREETINGS) masterPack else null,
                greetingsPack
            )
            if (pinned.isNotEmpty()) {
                val pinnedIds = pinned.map { it.pack.id }.toSet()
                pinned + sorted.filterNot { it.pack.id in pinnedIds }
            } else {
                sorted
            }
        } else {
            sorted
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredStickers: StateFlow<List<Pair<StickerEntity, PackWithStickers>>> = combine(
        publishedPacks,
        searchQuery,
        selectedFilter,
        favoriteStickerIds,
        settingsAndInterestProfile
    ) { packs, query, filter, favIds, (appSettings, profile) ->
        val q = query.trim().lowercase()
        val sortOrder = StickerSortOrder.fromString(appSettings.preferredSortOrder)
        val usageCounts = appSettings.stickerUsageCounts

        val matched = packs.flatMap { pws ->
            pws.orderedStickers.map { sticker -> sticker to pws }
        }.filter { (sticker, pws) ->
            val p = pws.pack
            val matchesFilter = when (filter) {
                DiscoverFilter.FOR_YOU -> true
                DiscoverFilter.ALL -> true
                DiscoverFilter.GREETINGS -> p.id.contains("greeting", ignoreCase = true) ||
                    p.category.contains("Greeting", ignoreCase = true) ||
                    p.name.contains("Greeting", ignoreCase = true)
                DiscoverFilter.LIVE_INTERNET -> p.id.startsWith("live_net_") ||
                    p.id.startsWith("ext_") ||
                    p.id.startsWith("auto_") ||
                    p.id == "pack_internet_real_memes" ||
                    p.category.contains("Live", ignoreCase = true) ||
                    p.trendSource.contains("Live", ignoreCase = true) ||
                    p.trendSource.contains("getstickerpack", ignoreCase = true) ||
                    p.trendSource.contains("WhatsApp", ignoreCase = true)
                DiscoverFilter.TRENDING -> p.isTrending
                DiscoverFilter.ANIMATED -> p.isAnimated || sticker.animationStyle.isNotBlank()
                DiscoverFilter.MEMES -> p.category.contains("Meme", ignoreCase = true) ||
                    p.category.contains("Desi", ignoreCase = true) ||
                    p.category.contains("Funny", ignoreCase = true) ||
                    p.category.contains("Roast", ignoreCase = true) ||
                    p.trendSource.contains("Meme", ignoreCase = true)
                DiscoverFilter.VOICED -> p.isVoiced || sticker.voiceText.isNotBlank() || sticker.soundEffectKey.isNotBlank()
                DiscoverFilter.FAVORITES -> sticker.id in favIds
                DiscoverFilter.OFFLINE -> p.isDownloadedOffline
            }
            val matchesQuery = q.isEmpty() ||
                sticker.captionTop.lowercase().contains(q) ||
                sticker.captionBottom.lowercase().contains(q) ||
                sticker.voiceText.lowercase().contains(q) ||
                p.name.lowercase().contains(q) ||
                p.category.lowercase().contains(q)
            matchesFilter && matchesQuery
        }

        val effectiveSort = if (filter == DiscoverFilter.FOR_YOU) StickerSortOrder.FOR_YOU else sortOrder
        when (effectiveSort) {
            StickerSortOrder.FOR_YOU -> InterestRecommendationEngine.rankStickersForUser(
                candidates = matched,
                profile = profile,
                favoriteStickerIds = favIds,
                usageCounts = usageCounts,
                recentlyUsedIds = appSettings.recentlyUsedStickerIds
            ).map { it.sticker to it.packWithStickers }
            StickerSortOrder.NEWEST -> matched.sortedWith(
                compareByDescending<Pair<StickerEntity, PackWithStickers>> { (_, pws) -> pws.pack.createdAt }
                    .thenByDescending { (sticker, _) -> sticker.orderIndex }
            )
            StickerSortOrder.MOST_POPULAR -> matched.sortedWith(
                compareByDescending<Pair<StickerEntity, PackWithStickers>> { (sticker, pws) ->
                    (usageCounts[sticker.id] ?: 0) * 15 + pws.pack.trendHeatScore
                }.thenBy { (sticker, _) -> sticker.orderIndex }
            )
            StickerSortOrder.MOST_FAVORITED -> matched.sortedWith(
                compareByDescending<Pair<StickerEntity, PackWithStickers>> { (sticker, _) ->
                    if (sticker.id in favIds) 1 else 0
                }.thenByDescending { (sticker, pws) ->
                    (usageCounts[sticker.id] ?: 0) * 10 + pws.pack.trendHeatScore
                }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentlyUsedStickers: StateFlow<List<Pair<StickerEntity, PackWithStickers>>> = combine(
        publishedPacks,
        settings
    ) { packs, appSettings ->
        val byId = HashMap<String, Pair<StickerEntity, PackWithStickers>>()
        packs.forEach { pws ->
            pws.orderedStickers.forEach { sticker ->
                byId[sticker.id] = sticker to pws
            }
        }
        appSettings.recentlyUsedStickerIds.mapNotNull { id -> byId[id] }.take(5)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _downloadProgressMap = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgressMap: StateFlow<Map<String, Float>> = _downloadProgressMap.asStateFlow()

    private val _stickerOfflineProgressMap = MutableStateFlow<Map<String, Float>>(emptyMap())
    val stickerOfflineProgressMap: StateFlow<Map<String, Float>> = _stickerOfflineProgressMap.asStateFlow()

    private val _offlineBytes = MutableStateFlow(0L)
    val offlineBytes: StateFlow<Long> = _offlineBytes.asStateFlow()

    private val _aiImageState = MutableStateFlow<AiImageGenUiState>(AiImageGenUiState.Idle)
    val aiImageState: StateFlow<AiImageGenUiState> = _aiImageState.asStateFlow()

    private val _vinglishIdeasState = MutableStateFlow<VinglishIdeasUiState>(VinglishIdeasUiState.Idle)
    val vinglishIdeasState: StateFlow<VinglishIdeasUiState> = _vinglishIdeasState.asStateFlow()

    private val _trendScanState = MutableStateFlow<TrendScanUiState>(TrendScanUiState.Idle)
    val trendScanState: StateFlow<TrendScanUiState> = _trendScanState.asStateFlow()

    private val _avatarMakerState = MutableStateFlow<AvatarMakerUiState>(AvatarMakerUiState.Idle)
    val avatarMakerState: StateFlow<AvatarMakerUiState> = _avatarMakerState.asStateFlow()

    private val _createdAvatarPack = MutableStateFlow<PackWithStickers?>(null)
    val createdAvatarPack: StateFlow<PackWithStickers?> = _createdAvatarPack.asStateFlow()

    private val _isBuildingAvatarPack = MutableStateFlow(false)
    val isBuildingAvatarPack: StateFlow<Boolean> = _isBuildingAvatarPack.asStateFlow()

    private val _pickedPhotoBitmap = MutableStateFlow<Bitmap?>(null)
    val pickedPhotoBitmap: StateFlow<Bitmap?> = _pickedPhotoBitmap.asStateFlow()

    private val _originalPickedPhotoBitmap = MutableStateFlow<Bitmap?>(null)
    private val _originalAiBitmap = MutableStateFlow<Bitmap?>(null)

    private val _isAutoCropping = MutableStateFlow(false)
    val isAutoCropping: StateFlow<Boolean> = _isAutoCropping.asStateFlow()

    private val _isPhotoAutoCropped = MutableStateFlow(false)
    val isPhotoAutoCropped: StateFlow<Boolean> = _isPhotoAutoCropped.asStateFlow()

    private val _isAiAutoCropped = MutableStateFlow(false)
    val isAiAutoCropped: StateFlow<Boolean> = _isAiAutoCropped.asStateFlow()

    private val _edgeCropSensitivity = MutableStateFlow(0.50f)
    val edgeCropSensitivity: StateFlow<Float> = _edgeCropSensitivity.asStateFlow()

    private val _lastAutoCropInfo = MutableStateFlow<String?>(null)
    val lastAutoCropInfo: StateFlow<String?> = _lastAutoCropInfo.asStateFlow()

    private val _cloudStickerFolders = MutableStateFlow<List<CloudStickerFolder>>(emptyList())
    private val _deletedFolderIds = MutableStateFlow<Set<String>>(emptySet())

    val stickerFolders: StateFlow<List<StickerPackFolder>> = combine(
        settings,
        _cloudStickerFolders,
        _deletedFolderIds
    ) { appSettings, cloudFolders, deletedIds ->
        val merged = LinkedHashMap<String, StickerPackFolder>()
        cloudFolders.forEach { cf ->
            if (cf.id.isNotBlank() && cf.id !in deletedIds) {
                merged[cf.id] = StickerPackFolder(
                    id = cf.id,
                    name = cf.name.ifBlank { "My Folder" },
                    colorHex = cf.colorHex.ifBlank { "#25D366" },
                    packIds = cf.packIds.distinct(),
                    updatedAtMillis = (cf.updatedAt?.seconds ?: 0L) * 1000L
                )
            }
        }
        appSettings.localStickerFolders.forEach { lf ->
            if (lf.id !in deletedIds) {
                val existing = merged[lf.id]
                if (existing == null || lf.updatedAtMillis >= existing.updatedAtMillis) {
                    merged[lf.id] = lf
                }
            }
        }
        merged.values.sortedByDescending { it.updatedAtMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    data class PendingWhatsAppExport(
        val pack: PackWithStickers,
        val intent: Intent
    )

    private val _pendingWhatsAppExport = MutableStateFlow<PendingWhatsAppExport?>(null)
    val pendingWhatsAppExport: StateFlow<PendingWhatsAppExport?> = _pendingWhatsAppExport.asStateFlow()

    // Self-healing Multi-API Failover Status
    val apiFailoverSummary = ResilientApiManager.summary

    // Auto-Update Pull System (Cloud Firestore app_config/release + GitHub Releases failover)
    private val _cloudReleaseUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    private val _githubReleaseUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    private val _updateDialogDismissed = MutableStateFlow(false)

    val availableAppUpdate: StateFlow<AppUpdateInfo?> = combine(
        _cloudReleaseUpdate,
        _githubReleaseUpdate
    ) { cloud, gh ->
        val best = when {
            cloud != null && cloud.isUpdateAvailable -> cloud
            gh != null && gh.isUpdateAvailable -> gh
            else -> null
        }
        best
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val showUpdateDialog: StateFlow<Boolean> = combine(
        availableAppUpdate,
        _updateDialogDismissed
    ) { update, dismissed ->
        update != null && update.isUpdateAvailable && (update.forceUpdate || !dismissed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    // Post-Update "What's New" Highlights (shown once per versionCode, zero secrets exposed)
    private val installedVersionPair: Pair<Int, String> = AppUpdateChecker.getInstalledVersion(appContext)
    val installedVersionName: String = installedVersionPair.second
    private val _showWhatsNewDialog = MutableStateFlow(false)
    val showWhatsNewDialog: StateFlow<Boolean> = _showWhatsNewDialog.asStateFlow()

    private var cloudBannersJob: Job? = null
    private var cloudFavoritesJob: Job? = null
    private var cloudTrendingMemesJob: Job? = null
    private var cloudInterestProfileJob: Job? = null
    private var cloudFoldersJob: Job? = null
    private var cloudDailyDropsJob: Job? = null
    private var cloudReleaseConfigJob: Job? = null
    private var cloudTicketsJob: Job? = null
    private var searchInterestSignalJob: Job? = null
    private var lastObservedUid: String? = null

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val newUid = firebaseAuth.currentUser?.uid
        if (newUid != lastObservedUid) {
            lastObservedUid = newUid
            restartCloudObservers()
        }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.recordAppSessionStart()
            // Instant startup: load cached live stickers immediately on IO so Live Strip renders in <50ms!
            val cachedLive = preferences.getLastLiveTopMemes().ifEmpty { realMemeApi.getInstantStarterMemes() }
            if (_realInternetMemes.value.isEmpty() && cachedLive.isNotEmpty()) {
                _realInternetMemes.value = cachedLive
            }

            val needsZeroOverlapMigration = preferences.getWatermarkVersionApplied() < 2
            repository.ensureSeeded(forceWatermarkRefresh = needsZeroOverlapMigration)
            _isInitialSeedingComplete.value = true
            if (needsZeroOverlapMigration) {
                preferences.setWatermarkVersionApplied(2)
            }
            refreshOfflineStorageSize()
            TrendWorkScheduler.setAutoTrendSync(appContext, settings.value.autoTrendSyncEnabled)

            // Show one-time "What's New" dialog for new or recently updated users
            val lastSeenVersion = preferences.getLastSeenChangelogVersionCode()
            if (lastSeenVersion < installedVersionPair.first) {
                _showWhatsNewDialog.value = true
            }

            // Defer daily online/app sticker sync cleanly so UI scrolling stays 100% smooth on launch
            delay(1_400L)
            val dropResult = AutoStickerEngine.runDailyAutoStickerDrop(
                context = appContext,
                repository = repository,
                realMemeApi = realMemeApi,
                aiService = aiService,
                cloudRepo = cloudRepo,
                forceNow = false
            )
            if (dropResult.packsCreatedOrUpdated > 0) {
                refreshOfflineStorageSize()
                _snackbarMessage.value = dropResult.summaryMessage
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            delay(1_800L)
            voiceManager.preloadAllSoundEffects()
        }
        viewModelScope.launch(Dispatchers.IO) {
            delay(2_400L)
            val ghUpdate = AppUpdateChecker.pullLatestUpdateFromGitHub(appContext)
            if (ghUpdate != null && ghUpdate.isUpdateAvailable) {
                _githubReleaseUpdate.value = ghUpdate
            }
        }
        lastObservedUid = FirebaseAuth.getInstance().currentUser?.uid
        restartCloudObservers()
        FirebaseAuth.getInstance().addAuthStateListener(authStateListener)
        viewModelScope.launch {
            delay(650L)
            refreshRealInternetMemes(forceFresh = false)
        }
    }

    fun dismissUpdateDialog() {
        _updateDialogDismissed.value = true
    }

    fun reopenUpdateDialog() {
        _updateDialogDismissed.value = false
    }

    fun openUpdateDownloadUrl(url: String) {
        val target = url.ifBlank { AppUpdateChecker.PRIMARY_GITHUB_APK_URL }
        viewModelScope.launch {
            val resolvedUrl = AppUpdateChecker.resolveHealthyApkMirror(target)
            if (resolvedUrl != target) {
                _snackbarMessage.value = "Primary GitHub link busy — switched automatically to backup download mirror!"
            }
            val opened = SecurityUtils.openSafeExternalUrl(appContext, resolvedUrl)
            if (!opened) {
                SecurityUtils.openSafeExternalUrl(appContext, AppUpdateChecker.GITHUB_RELEASES_PAGE_URL)
            }
        }
    }

    fun copyUpdateDownloadUrl(url: String) {
        val target = url.ifBlank { AppUpdateChecker.OFFICIAL_WEBSITE_URL }
        val clipboard = appContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
        clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("SigmaOG Update Link", target))
        _snackbarMessage.value = "Update download link copied: $target"
    }

    fun dismissWhatsNewDialog() {
        _showWhatsNewDialog.value = false
        viewModelScope.launch {
            preferences.setLastSeenChangelogVersionCode(installedVersionPair.first)
        }
    }

    private fun restartCloudObservers() {
        syncCurrentUserProfileToCloud()
        observeCloudActiveBanners()
        observeCloudFavorites()
        observeCloudTrendingMemes()
        observeCloudSupportTickets()
        observeCloudInterestProfile()
        observeCloudStickerFolders()
        observeCloudDailyDrops()
        observeCloudAppReleaseConfig()
    }

    private fun syncCurrentUserProfileToCloud(overrideDisplayName: String? = null) {
        if (FirebaseAuth.getInstance().currentUser == null) return
        viewModelScope.launch {
            val s = settings.value
            val customCount = allPacks.value.filter { it.pack.isUserCreated }.sumOf { it.stickers.size }
            cloudRepo.upsertCurrentUserProfile(
                whatsappExportsCount = s.totalWhatsAppExports,
                customStickersCount = customCount,
                savedPacksCount = allPacks.value.size,
                overrideDisplayName = overrideDisplayName ?: s.customUserDisplayName.takeIf { it.isNotBlank() }
            ).onFailure { Log.w(TAG, "Cloud user profile sync warning: ${it.message}") }
        }
    }

    private fun observeCloudDailyDrops() {
        cloudDailyDropsJob?.cancel()
        cloudDailyDropsJob = viewModelScope.launch {
            cloudRepo.observeDailyDrops(isAdminMode = false)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError != null) {
                        Log.w(TAG, "Cloud daily drops listener warning: ${fsError.code}")
                    } else if (error is CancellationException) {
                        throw error
                    }
                }
                .collect { drops ->
                    if (drops.isNotEmpty()) {
                        val imported = AutoStickerEngine.ingestCloudDailyDrops(drops, repository, realMemeApi)
                        if (imported > 0) {
                            refreshOfflineStorageSize()
                            _snackbarMessage.value = "Auto-added $imported new live sticker pack(s) over the air!"
                        }
                    }
                }
        }
    }

    private fun observeCloudAppReleaseConfig() {
        cloudReleaseConfigJob?.cancel()
        cloudReleaseConfigJob = viewModelScope.launch {
            cloudRepo.observeAppReleaseConfig()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError != null) {
                        Log.w(TAG, "Cloud release config listener warning: ${fsError.code}")
                    } else if (error is CancellationException) {
                        throw error
                    }
                }
                .collect { config ->
                    if (config != null) {
                        _cloudReleaseUpdate.value = AppUpdateChecker.evaluateFromCloudConfig(appContext, config)
                    }
                }
        }
    }

    private fun observeCloudStickerFolders() {
        cloudFoldersJob?.cancel()
        cloudFoldersJob = viewModelScope.launch {
            cloudRepo.observeStickerFolders()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError != null) {
                        Log.w(TAG, "Cloud sticker folders listener warning: ${fsError.code}")
                    } else if (error is CancellationException) {
                        throw error
                    }
                }
                .collect { folders ->
                    _cloudStickerFolders.value = folders
                }
        }
    }

    private fun observeCloudInterestProfile() {
        cloudInterestProfileJob?.cancel()
        cloudInterestProfileJob = viewModelScope.launch {
            cloudRepo.observeUserInterestProfile()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError != null) {
                        Log.w(TAG, "Cloud interest profile listener warning: ${fsError.code}")
                    } else if (error is CancellationException) {
                        throw error
                    }
                }
                .collect { profile ->
                    _cloudInterestProfile.value = profile
                }
        }
    }

    private fun observeCloudTrendingMemes() {
        cloudTrendingMemesJob?.cancel()
        cloudTrendingMemesJob = viewModelScope.launch {
            cloudRepo.observeTrendingMemes()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError != null) {
                        Log.w(TAG, "Cloud trending memes listener warning: ${fsError.code}")
                    } else if (error is CancellationException) {
                        throw error
                    }
                }
                .collect { memes ->
                    _cloudTrendingMemes.value = memes
                }
        }
    }

    private fun observeCloudFavorites() {
        cloudFavoritesJob?.cancel()
        cloudFavoritesJob = viewModelScope.launch {
            cloudRepo.observeFavoriteStickerIds()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError != null) {
                        Log.w(TAG, "Cloud favorites listener warning: ${fsError.code}")
                    } else if (error is CancellationException) {
                        throw error
                    }
                }
                .collect { ids ->
                    _cloudFavoriteStickerIds.value = ids
                }
        }
    }

    fun toggleInterestTopic(topic: UserInterestTopic) {
        viewModelScope.launch {
            val updated = preferences.toggleInterestTopic(topic.name)
            syncInterestProfileToCloud(updated)
        }
    }

    private fun trackStickerInterest(stickerId: String, signal: InterestSignalType) {
        if (stickerId.isBlank()) return
        val match = publishedPacks.value.firstNotNullOfOrNull { pws ->
            pws.orderedStickers.firstOrNull { it.id == stickerId }?.let { it to pws.pack }
        } ?: return
        val (sticker, pack) = match
        val topics = InterestRecommendationEngine.inferTopicsForSticker(sticker, pack)
        viewModelScope.launch {
            val updated = preferences.recordInterestSignal(
                topics = topics,
                category = pack.category,
                soundEffectKey = sticker.soundEffectKey,
                weightDelta = signal.weight
            )
            syncInterestProfileToCloud(updated)
        }
    }

    private fun trackPackInterest(packWithStickers: PackWithStickers, signal: InterestSignalType) {
        val sampleSticker = packWithStickers.orderedStickers.firstOrNull() ?: return
        val topics = InterestRecommendationEngine.inferTopicsForSticker(sampleSticker, packWithStickers.pack)
        viewModelScope.launch {
            val updated = preferences.recordInterestSignal(
                topics = topics,
                category = packWithStickers.pack.category,
                soundEffectKey = sampleSticker.soundEffectKey,
                weightDelta = signal.weight
            )
            syncInterestProfileToCloud(updated)
        }
    }

    private suspend fun syncInterestProfileToCloud(profile: UserInterestProfile) {
        if (FirebaseAuth.getInstance().currentUser == null) return
        cloudRepo.saveUserInterestProfile(profile)
            .onFailure { Log.w(TAG, "Interest profile cloud sync skipped: ${it.message}") }
    }

    fun recordRecentStickerInteraction(stickerId: String) {
        if (stickerId.isBlank()) return
        trackStickerInterest(stickerId, InterestSignalType.PREVIEW)
        viewModelScope.launch {
            preferences.recordRecentlyUsedSticker(stickerId)
        }
    }

    fun toggleFavoriteSticker(sticker: StickerEntity, category: String = "Memes") {
        recordRecentStickerInteraction(sticker.id)
        val hasFirebaseUser = FirebaseAuth.getInstance().currentUser != null
        val wasFavorited = sticker.id in favoriteStickerIds.value
        if (!wasFavorited) {
            trackStickerInterest(sticker.id, InterestSignalType.FAVORITE)
        }

        if (!hasFirebaseUser) {
            viewModelScope.launch {
                val isNowFavorited = preferences.toggleLocalFavoriteSticker(sticker.id)
                _snackbarMessage.value = if (isNowFavorited) {
                    "Added '${sticker.captionTop.ifBlank { "Sticker" }}' to Favorites"
                } else {
                    "Removed from Favorites"
                }
            }
            return
        }

        // Optimistic instant UI feedback for Firebase cloud favorites
        _cloudFavoriteStickerIds.value = if (wasFavorited) {
            _cloudFavoriteStickerIds.value - sticker.id
        } else {
            _cloudFavoriteStickerIds.value + sticker.id
        }
        viewModelScope.launch {
            val result = cloudRepo.toggleFavoriteSticker(
                stickerId = sticker.id,
                packId = sticker.packId,
                captionTop = sticker.captionTop,
                category = category,
                currentlyFavorited = wasFavorited
            )
            result.onSuccess { isNowFavorited ->
                _snackbarMessage.value = if (isNowFavorited) {
                    "Added '${sticker.captionTop.ifBlank { "Sticker" }}' to Favorites"
                } else {
                    "Removed from Favorites"
                }
            }.onFailure { err ->
                // Roll back optimistic toggle if Firestore write failed
                _cloudFavoriteStickerIds.value = if (wasFavorited) {
                    _cloudFavoriteStickerIds.value + sticker.id
                } else {
                    _cloudFavoriteStickerIds.value - sticker.id
                }
                Log.w(TAG, "Favorite toggle failed: ${err.message}")
                _snackbarMessage.value = "Could not sync favorite: ${err.localizedMessage ?: "Try again"}"
            }
        }
    }

    private fun observeCloudActiveBanners() {
        cloudBannersJob?.cancel()
        cloudBannersJob = viewModelScope.launch {
            cloudRepo.observeAdBanners(isAdminMode = false)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError != null) {
                        Log.w(TAG, "Cloud banners listener warning: ${fsError.code}")
                    } else if (error is CancellationException) {
                        throw error
                    }
                }
                .collect { banners ->
                    _cloudBanners.value = banners
                }
        }
    }

    private var liveAutoPackJob: Job? = null
    private var lastAutoLiveRefreshMillis: Long = System.currentTimeMillis()

    /**
     * Called automatically every time the user opens or returns to the APK on mobile.
     * Fetches fresh real memes & online stickers and rolls previous top stickers down into
     * permanent 10-15 sticker WhatsApp packs below (12s debounce prevents double-firing on dialogs).
     */
    fun onAppForegrounded() {
        val now = System.currentTimeMillis()
        // Throttle foreground auto-refresh to 10 minutes so switching apps never triggers CPU/network lag
        if (now - lastAutoLiveRefreshMillis < 600_000L) return
        lastAutoLiveRefreshMillis = now
        refreshRealInternetMemes(forceFresh = false)
    }

    fun refreshRealInternetMemes(forceFresh: Boolean = true) {
        if (_isLoadingRealMemes.value) return
        lastAutoLiveRefreshMillis = System.currentTimeMillis()
        viewModelScope.launch {
            _isLoadingRealMemes.value = true
            try {
                val previousTopSnapshot = _realInternetMemes.value.toList()
                val memes = realMemeApi.fetchLiveRealMemes(forceBypassCooldown = forceFresh)
                if (memes.isNotEmpty()) {
                    _realInternetMemes.value = memes
                    withContext(Dispatchers.IO) {
                        preferences.setLastLiveTopMemes(memes.take(18))
                    }
                    if (FirebaseAuth.getInstance().currentUser != null) {
                        cloudRepo.syncTrendingMemesToFirestore(memes)
                            .onFailure { Log.w(TAG, "Cloud trending memes sync skipped: ${it.message}") }
                    }
                    // Only pack at most 1 clean live pack when needed (max 4 rolling live packs total — prevents endless Vol. 23 lag!)
                    val existingLivePackCount = allPacks.value.count { it.pack.id.startsWith("live_net_vol_") }
                    if (existingLivePackCount < 4 || forceFresh) {
                        launchAutonomousLivePackRollover(
                            incomingMemes = memes,
                            previousTopMemes = previousTopSnapshot,
                            forceRestart = forceFresh
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Real memes fetch failed: ${e.message}")
            } finally {
                _isLoadingRealMemes.value = false
            }
        }
    }

    private fun launchAutonomousLivePackRollover(
        incomingMemes: List<RealInternetMeme>,
        previousTopMemes: List<RealInternetMeme>,
        forceRestart: Boolean = false
    ) {
        if (liveAutoPackJob?.isActive == true) {
            if (!forceRestart) return
            liveAutoPackJob?.cancel()
        }
        liveAutoPackJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = AutoStickerEngine.autoPackLiveInternetStream(
                    context = appContext,
                    repository = repository,
                    realMemeApi = realMemeApi,
                    incomingMemes = incomingMemes,
                    previousTopMemes = previousTopMemes,
                    targetPackSize = 12,
                    minPackSize = 10,
                    maxNewPacksPerRun = 1,
                    onProgressPack = { label -> _liveAutoPackStatus.value = label }
                )
                // Prune oldest excess live_net_vol_* packs beyond 4 so the app stays ultra-fast and lightweight
                val livePacksSorted = repository.getAllPacksSync()
                    .filter { it.pack.id.startsWith("live_net_vol_") }
                    .sortedByDescending { it.pack.createdAt }
                if (livePacksSorted.size > 4) {
                    livePacksSorted.drop(4).forEach { oldPack ->
                        repository.deletePack(oldPack.pack.id)
                    }
                    repository.rebuildAllStickersMasterPack()
                }
                if (result.freshTopMemes.isNotEmpty()) {
                    _realInternetMemes.value = result.freshTopMemes
                }
                if (result.packsCreated > 0) {
                    refreshOfflineStorageSize()
                    val latest = result.latestPackName ?: "Live Internet Pack"
                    _snackbarMessage.value =
                        "Updated live stickers! Saved $latest (${result.stickersArchived} borderless stickers ready for WhatsApp)"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Autonomous live rollover warning: ${e.message}")
            } finally {
                _liveAutoPackStatus.value = null
            }
        }
    }

    fun previewRealMemeAudio(meme: RealInternetMeme) {
        viewModelScope.launch {
            val prepared = voiceManager.prepareSoundEffectFile(meme.suggestedSfx)
            voiceManager.playMemeSoundEffectPreview(meme.suggestedSfx, preparedSfxFile = prepared)
        }
    }

    fun saveRealInternetMemeAsSticker(meme: RealInternetMeme, onSavedPack: (String) -> Unit = {}) {
        if (_savingMemeId.value != null) return
        viewModelScope.launch {
            _savingMemeId.value = meme.id
            try {
                val bmp = realMemeApi.downloadMemeBitmap(meme.imageUrl)
                if (bmp == null) {
                    _snackbarMessage.value = "Could not download meme image. Check connection."
                } else {
                    val (packId, _) = repository.saveRealInternetMemeAsSticker(meme, bmp)
                    bmp.recycle()
                    refreshOfflineStorageSize()
                    voiceManager.playMemeSoundEffectPreview(meme.suggestedSfx)
                    val memeTopics = InterestRecommendationEngine.inferTopicsForMeme(meme)
                    val updatedProfile = preferences.recordInterestSignal(
                        topics = memeTopics,
                        category = "Real Memes",
                        soundEffectKey = meme.suggestedSfx.key,
                        weightDelta = InterestSignalType.SAVE_OFFLINE.weight
                    )
                    syncInterestProfileToCloud(updatedProfile)
                    _snackbarMessage.value = "Saved real meme to 'Live Internet Memes' pack with ${meme.suggestedSfx.displayName}!"
                    onSavedPack(packId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving internet meme sticker", e)
                _snackbarMessage.value = "Could not save meme: ${e.localizedMessage ?: "Unknown error"}"
            } finally {
                _savingMemeId.value = null
            }
        }
    }

    /**
     * True 1-click "Add to WhatsApp" for online Live Internet Memes:
     * Downloads & converts the selected meme (if any) plus trending online memes into
     * 512x512 WhatsApp-compliant WebP stickers inside `pack_internet_real_memes` so the pack
     * always has >= 3 valid stickers + tray icon, then launches WhatsApp's official importer immediately.
     */
    fun addLiveMemesPackToWhatsApp(
        priorityMeme: RealInternetMeme? = null,
        onReady: () -> Unit = {}
    ) {
        if (_isExportingLivePack.value) return
        viewModelScope.launch {
            _isExportingLivePack.value = true
            try {
                val packId = "pack_internet_real_memes"
                val existingPack = allPacks.value.firstOrNull { it.pack.id == packId }
                val existingVoiceTitles = existingPack?.stickers
                    ?.map { it.voiceText.trim().lowercase() }
                    ?.toMutableSet()
                    ?: mutableSetOf()
                var currentCount = existingPack?.publishedStickers?.size ?: 0

                val candidates = buildList {
                    if (priorityMeme != null) add(priorityMeme)
                    addAll(realInternetMemes.value)
                }.distinctBy { it.imageUrl }

                if (candidates.isEmpty() && currentCount < 3) {
                    _snackbarMessage.value = "Loading live memes first — please tap Refresh and try again."
                    return@launch
                }

                // Ensure priorityMeme is always added if not already present, and top up pack to at least 3 stickers (up to 6 fresh)
                val targetMin = maxOf(3, if (priorityMeme != null) currentCount + 1 else 3)
                var addedNow = 0
                for (meme in candidates) {
                    val isPriority = priorityMeme != null && meme.imageUrl == priorityMeme.imageUrl
                    if (currentCount >= targetMin && !isPriority) break
                    if (addedNow >= 6) break

                    val key = meme.title.trim().lowercase()
                    if (key in existingVoiceTitles && !isPriority) continue

                    val bmp = realMemeApi.downloadMemeBitmap(meme.imageUrl) ?: continue
                    try {
                        repository.saveRealInternetMemeAsSticker(meme, bmp)
                        existingVoiceTitles.add(key)
                        currentCount++
                        addedNow++
                    } finally {
                        bmp.recycle()
                    }
                }

                val readyPack = repository.downloadPackOffline(packId)
                refreshOfflineStorageSize()

                if (readyPack == null || readyPack.publishedStickers.size < 3) {
                    _snackbarMessage.value = "Could not download 3 online memes right now. Check internet connection."
                    return@launch
                }

                onReady()
                launchPreparedWhatsAppExport(readyPack)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed 1-click Live Memes WhatsApp export", e)
                _snackbarMessage.value = "Could not prepare online sticker pack: ${e.localizedMessage ?: "Try again"}"
            } finally {
                _isExportingLivePack.value = false
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchInterestSignalJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length >= 3) {
            searchInterestSignalJob = viewModelScope.launch {
                delay(900L)
                val topics = InterestRecommendationEngine.inferTopicsForQuery(trimmed)
                if (topics.isNotEmpty()) {
                    val updated = preferences.recordInterestSignal(
                        topics = topics,
                        weightDelta = InterestSignalType.SEARCH.weight
                    )
                    syncInterestProfileToCloud(updated)
                }
            }
        }
    }

    fun selectFilter(filter: DiscoverFilter) {
        _selectedFilter.value = filter
    }

    fun selectSortOrder(order: StickerSortOrder) {
        viewModelScope.launch {
            preferences.setPreferredSortOrder(order.name)
        }
    }

    fun setAppThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferences.setAppThemeMode(mode)
        }
    }

    fun cycleLightDarkTheme() {
        val current = AppThemeMode.fromString(settings.value.appThemeMode)
        val next = when (current) {
            AppThemeMode.DARK -> AppThemeMode.LIGHT
            AppThemeMode.LIGHT -> AppThemeMode.DARK
            AppThemeMode.SYSTEM -> AppThemeMode.LIGHT
        }
        setAppThemeMode(next)
    }

    fun syncOnlineAndOtherAppsNow() {
        if (_isLoadingRealMemes.value) return
        viewModelScope.launch {
            _isLoadingRealMemes.value = true
            _liveAutoPackStatus.value = "Fetching online packs (Hindi, Greetings, Funny) & installed sticker apps..."
            try {
                val webRes = withContext(Dispatchers.IO) {
                    ExternalStickerSourcesEngine.syncCuratedAndTrendingWebStickerPacks(
                        repository = repository,
                        forceRefresh = true
                    )
                }
                val appRes = withContext(Dispatchers.IO) {
                    ExternalStickerSourcesEngine.syncFromInstalledWhatsAppStickerApps(
                        context = appContext,
                        repository = repository
                    )
                }
                withContext(Dispatchers.IO) {
                    repository.rebuildAllStickersMasterPack()
                }
                refreshOfflineStorageSize()
                val totalPacks = webRes.first + appRes.first
                val totalStickers = webRes.second + appRes.second
                _snackbarMessage.value = if (totalPacks > 0) {
                    "Synced $totalPacks pack(s) ($totalStickers stickers) from online sources & installed WA sticker apps! All Stickers Mega Pack updated."
                } else {
                    "All online & installed sticker app packs are already synced and up to date!"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "External sticker sync failed: ${e.message}")
                _snackbarMessage.value = "Sync warning: ${e.localizedMessage ?: "Check internet connection"}"
            } finally {
                _liveAutoPackStatus.value = null
                _isLoadingRealMemes.value = false
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun openBannerUrl(rawUrl: String) {
        if (rawUrl.isBlank()) return
        val opened = SecurityUtils.openSafeExternalUrl(appContext, rawUrl)
        if (!opened) {
            _snackbarMessage.value = "Blocked unsafe or invalid link."
        }
    }

    private fun observeCloudSupportTickets() {
        cloudTicketsJob?.cancel()
        if (FirebaseAuth.getInstance().currentUser == null) return
        cloudTicketsJob = viewModelScope.launch {
            cloudRepo.observeSupportTickets(isAdminMode = false)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Cloud user support tickets stream paused: ${error.message}")
                }
                .collect { cloudTickets ->
                    repository.syncCloudTicketsToLocal(cloudTickets)
                }
        }
    }

    fun submitSupportTicket(
        userName: String,
        category: String,
        subject: String,
        message: String,
        screenshotUri: Uri? = null
    ): Boolean {
        if (subject.isBlank() || message.isBlank()) {
            _snackbarMessage.value = "Please enter both a subject and description."
            return false
        }
        viewModelScope.launch {
            val ticketId = "tkt_${UUID.randomUUID().toString().take(8)}"
            val firebaseUser = FirebaseAuth.getInstance().currentUser
            val resolvedEmail = firebaseUser?.email?.trim()?.takeIf { it.isNotBlank() }
                ?: settings.value.activeLocalUserEmail.trim()
            val resolvedName = userName.trim().ifBlank {
                firebaseUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
                    ?: preferences.getLocalUserDisplayName(resolvedEmail).takeIf { it.isNotBlank() }
                    ?: resolvedEmail.substringBefore("@").ifBlank { "SigmaOG User" }
            }

            val (attachmentPath, attachmentBase64) = if (screenshotUri != null) {
                repository.prepareTicketScreenshot(screenshotUri, ticketId)
            } else {
                "" to ""
            }

            repository.submitSupportTicket(
                ticketId = ticketId,
                userName = resolvedName,
                userEmail = resolvedEmail,
                category = category,
                subject = subject,
                message = message,
                attachmentPath = attachmentPath,
                attachmentBase64 = attachmentBase64
            )
            if (firebaseUser != null) {
                cloudRepo.submitSupportTicket(
                    ticketId = ticketId,
                    userName = resolvedName,
                    userEmail = resolvedEmail,
                    category = category,
                    subject = subject,
                    message = message,
                    attachmentBase64 = attachmentBase64
                ).onFailure { Log.w(TAG, "Cloud ticket sync skipped: ${it.message}") }
            }
            _snackbarMessage.value = if (attachmentBase64.isNotBlank()) {
                "Support ticket + screenshot sent to SigmaOG Admin!"
            } else {
                "Support ticket sent to SigmaOG Admin!"
            }
        }
        return true
    }

    fun downloadPackOffline(packId: String) {
        if (_downloadProgressMap.value.containsKey(packId)) return
        viewModelScope.launch {
            _downloadProgressMap.value = _downloadProgressMap.value + (packId to 0.05f)
            try {
                repository.downloadPackOffline(packId) { progress ->
                    _downloadProgressMap.value = _downloadProgressMap.value + (packId to progress)
                }
                refreshOfflineStorageSize()
                _snackbarMessage.value = "Pack saved offline — ready for 1-click WhatsApp export!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Offline download failed", e)
                _snackbarMessage.value = "Offline save failed: ${e.localizedMessage ?: "Unknown error"}"
            } finally {
                _downloadProgressMap.value = _downloadProgressMap.value - packId
            }
        }
    }

    suspend fun findPackByIdNow(packId: String): PackWithStickers? {
        return repository.getPackByIdNow(packId)
    }

    fun importWastickersUriAndAddToWhatsApp(
        uri: Uri,
        onPackOpened: (String) -> Unit
    ) {
        viewModelScope.launch {
            _snackbarMessage.value = "Importing WhatsApp Sticker Pack (.wastickers)..."
            val imported = repository.importWastickersArchive(uri)
            if (imported != null) {
                onPackOpened(imported.pack.id)
                _snackbarMessage.value = "Adding '${imported.pack.name}' directly to WhatsApp..."
                addPackToWhatsApp(imported)
            } else {
                _snackbarMessage.value = "Could not import .wastickers pack — please open a valid pack from SigmaOG website."
            }
        }
    }

    fun addPackToWhatsApp(pack: PackWithStickers) {
        trackPackInterest(pack, InterestSignalType.WHATSAPP_EXPORT)
        viewModelScope.launch {
            // Always verify all 512x512 WebP stickers & 96x96 tray_icon.png exist on disk before launching WhatsApp
            val readyPack = repository.downloadPackOffline(pack.pack.id) ?: pack

            // If user tapped Add to WhatsApp on Live Internet Memes with <3 saved stickers, auto-top-up from online feed!
            if (readyPack.pack.id == "pack_internet_real_memes" &&
                readyPack.publishedStickers.size < 3 &&
                realInternetMemes.value.isNotEmpty()
            ) {
                addLiveMemesPackToWhatsApp()
                return@launch
            }

            launchPreparedWhatsAppExport(readyPack)
            refreshOfflineStorageSize()
        }
    }

    fun addMasterPackVolumeToWhatsApp(pack: PackWithStickers, volumeIndex: Int) {
        trackPackInterest(pack, InterestSignalType.WHATSAPP_EXPORT)
        viewModelScope.launch {
            val readyPack = repository.downloadPackOffline(pack.pack.id) ?: pack
            when (val prepared = WhatsAppExporter.prepareMasterPackVolumeExport(appContext, readyPack, volumeIndex)) {
                is WhatsAppPreparedExport.Ready -> {
                    _pendingWhatsAppExport.value = PendingWhatsAppExport(
                        pack = readyPack,
                        intent = prepared.intent
                    )
                }
                is WhatsAppPreparedExport.NeedMoreStickers -> {
                    _snackbarMessage.value =
                        "Part $volumeIndex needs at least 3 stickers to export to WhatsApp."
                }
                is WhatsAppPreparedExport.WhatsAppNotInstalled -> {
                    _snackbarMessage.value =
                        "Install WhatsApp or WhatsApp Business to add '${readyPack.pack.name}'."
                }
            }
            refreshOfflineStorageSize()
        }
    }

    private fun launchPreparedWhatsAppExport(readyPack: PackWithStickers) {
        when (val prepared = WhatsAppExporter.preparePackExport(appContext, readyPack)) {
            is WhatsAppPreparedExport.Ready -> {
                _pendingWhatsAppExport.value = PendingWhatsAppExport(
                    pack = readyPack,
                    intent = prepared.intent
                )
            }
            is WhatsAppPreparedExport.NeedMoreStickers -> {
                val needed = 3 - prepared.currentCount
                _snackbarMessage.value =
                    "WhatsApp requires at least 3 stickers per pack. Add $needed more sticker(s) first!"
            }
            is WhatsAppPreparedExport.WhatsAppNotInstalled -> {
                _snackbarMessage.value =
                    "Install WhatsApp or WhatsApp Business to add '${readyPack.pack.name}' directly as a sticker pack."
            }
        }
    }

    fun copyPackOnlineLink(pack: PackWithStickers) {
        val url = WhatsAppExporter.copyPackOnlineLink(appContext, pack)
        _snackbarMessage.value = "Online pack link copied: $url"
    }

    fun sharePackOnlineLink(pack: PackWithStickers) {
        val opened = WhatsAppExporter.sharePackOnlineLink(appContext, pack)
        if (!opened) {
            copyPackOnlineLink(pack)
        }
    }

    fun consumePendingWhatsAppExport() {
        _pendingWhatsAppExport.value = null
    }

    fun onWhatsAppExportResult(pack: PackWithStickers, resultCode: Int, validationError: String?) {
        viewModelScope.launch {
            when (resultCode) {
                Activity.RESULT_OK -> {
                    repository.markAddedToWhatsApp(pack.pack.id)
                    preferences.incrementWhatsAppExports()
                    _snackbarMessage.value =
                        "Added '${pack.pack.name}' to WhatsApp! Open any chat → Stickers."
                }
                else -> {
                    if (!validationError.isNullOrBlank()) {
                        Log.e(TAG, "WhatsApp validation error for ${pack.pack.id}: $validationError")
                        _snackbarMessage.value = "WhatsApp could not add pack: $validationError"
                    } else {
                        _snackbarMessage.value = "WhatsApp sticker import closed for '${pack.pack.name}'."
                    }
                }
            }
            refreshOfflineStorageSize()
        }
    }

    fun onWhatsAppExportLaunchFailed(pack: PackWithStickers) {
        viewModelScope.launch {
            _snackbarMessage.value =
                "WhatsApp or WhatsApp Business was not found on this device. Install WhatsApp to add '${pack.pack.name}' directly as a sticker pack."
        }
    }

    fun saveStickerOffline(sticker: StickerEntity) {
        val current = _stickerOfflineProgressMap.value[sticker.id]
        if (current != null && current < 1f) return
        recordRecentStickerInteraction(sticker.id)
        trackStickerInterest(sticker.id, InterestSignalType.SAVE_OFFLINE)
        viewModelScope.launch {
            try {
                _stickerOfflineProgressMap.value = _stickerOfflineProgressMap.value + (sticker.id to 0.08f)
                delay(140L)
                _stickerOfflineProgressMap.value = _stickerOfflineProgressMap.value + (sticker.id to 0.30f)

                repository.downloadPackOffline(sticker.packId) { packProgress ->
                    val mapped = (0.30f + packProgress * 0.62f).coerceIn(0.30f, 0.92f)
                    _stickerOfflineProgressMap.value = _stickerOfflineProgressMap.value + (sticker.id to mapped)
                }

                delay(180L)
                _stickerOfflineProgressMap.value = _stickerOfflineProgressMap.value + (sticker.id to 1.0f)
                refreshOfflineStorageSize()
                _snackbarMessage.value = "'${sticker.captionTop.ifBlank { "Sticker" }}' saved offline — ready anytime!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sticker offline save failed", e)
                _stickerOfflineProgressMap.value = _stickerOfflineProgressMap.value - sticker.id
                _snackbarMessage.value = "Offline save failed: ${e.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    fun shareSticker(sticker: StickerEntity, includeVoice: Boolean = false) {
        recordRecentStickerInteraction(sticker.id)
        trackStickerInterest(sticker.id, InterestSignalType.SHARE)
        viewModelScope.launch {
            try {
                val readyFile = withContext(Dispatchers.IO) {
                    repository.ensureStickerFileReady(sticker)
                }
                val audioFile = if (includeVoice) {
                    voiceManager.resolveRealAudioFile(sticker.soundEffectKey, sticker.voiceAudioPath)
                } else null
                val ok = withContext(Dispatchers.IO) {
                    WhatsAppExporter.shareSingleSticker(
                        context = appContext,
                        sticker = sticker,
                        includeVoiceClip = includeVoice,
                        resolvedFile = readyFile,
                        resolvedAudioFile = audioFile
                    )
                }
                if (ok) {
                    preferences.incrementStickersShared()
                } else {
                    _snackbarMessage.value = "Could not open Share Sheet on this device."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sticker share failed", e)
                _snackbarMessage.value = "Share failed: ${e.localizedMessage ?: "Try again"}"
            }
        }
    }

    fun shareAudioStickerToWhatsApp(sticker: StickerEntity) {
        recordRecentStickerInteraction(sticker.id)
        trackStickerInterest(sticker.id, InterestSignalType.SHARE)
        viewModelScope.launch {
            try {
                val readyFile = withContext(Dispatchers.IO) {
                    repository.ensureStickerFileReady(sticker)
                }
                val audioFile = voiceManager.resolveRealAudioFile(
                    soundEffectKey = sticker.soundEffectKey,
                    customAudioPath = sticker.voiceAudioPath
                )
                val ok = withContext(Dispatchers.IO) {
                    WhatsAppExporter.shareAudioStickerToWhatsApp(
                        context = appContext,
                        sticker = sticker,
                        resolvedStickerFile = readyFile,
                        resolvedAudioFile = audioFile
                    )
                }
                if (ok) {
                    preferences.incrementStickersShared()
                } else {
                    _snackbarMessage.value = "Could not open WhatsApp Audio Sticker share."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio sticker share failed", e)
                _snackbarMessage.value = "Audio share failed: ${e.localizedMessage ?: "Try again"}"
            }
        }
    }

    /**
     * Step 1 of Custom Face Avatar Maker:
     * Decodes user's chosen photo, transforms face into a clean cartoon avatar via Firebase AI Logic
     * (with instant automatic failover to on-device cartoonizer), extracts clean transparent head,
     * and pauses in [AvatarMakerUiState.AwaitingConfirmation] so the user confirms before pack creation.
     */
    fun generateUserAvatarFromPhoto(uri: Uri) {
        viewModelScope.launch {
            _createdAvatarPack.value = null
            _avatarMakerState.value = AvatarMakerUiState.Generating("Turning your photo into a clean cartoon avatar...")
            try {
                val decoded: Bitmap? = withContext(Dispatchers.IO) {
                    repository.renderer.decodeUriToBitmap(uri)
                }
                if (decoded == null) {
                    _avatarMakerState.value = AvatarMakerUiState.Error("Could not read that photo. Please pick another clear portrait.")
                    return@launch
                }

                var usedCloudAi = false
                val avatarHead: Bitmap = withContext(Dispatchers.IO) {
                    val cloudRaw = runCatching {
                        aiService.generateCartoonFaceAvatar(decoded)
                    }.getOrNull()
                    if (cloudRaw != null) {
                        usedCloudAi = true
                        val extracted = repository.avatarEngine.extractCleanAvatarHead(cloudRaw)
                        if (extracted !== cloudRaw) runCatching { cloudRaw.recycle() }
                        extracted
                    } else {
                        repository.avatarEngine.createOnDeviceCartoonAvatar(decoded)
                    }
                }
                runCatching { decoded.recycle() }

                _avatarMakerState.value = AvatarMakerUiState.AwaitingConfirmation(
                    avatarHead = avatarHead,
                    usedCloudAi = usedCloudAi
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Avatar generation failed", e)
                _avatarMakerState.value = AvatarMakerUiState.Error(
                    e.localizedMessage ?: "Avatar generation failed. Please try another photo."
                )
            }
        }
    }

    fun confirmGeneratedAvatar() {
        val current = _avatarMakerState.value
        if (current is AvatarMakerUiState.AwaitingConfirmation) {
            _avatarMakerState.value = AvatarMakerUiState.Confirmed(current.avatarHead)
            _snackbarMessage.value = "Avatar confirmed! Now select templates and create your sticker pack."
        }
    }

    fun resetAvatarMaker() {
        _avatarMakerState.value = AvatarMakerUiState.Idle
        _createdAvatarPack.value = null
    }

    fun buildConfirmedUserAvatarPack(
        packName: String,
        templates: List<AvatarEmotionTemplate>,
        animatedWebp: Boolean
    ) {
        val confirmed = _avatarMakerState.value as? AvatarMakerUiState.Confirmed ?: return
        if (_isBuildingAvatarPack.value) return
        viewModelScope.launch {
            _isBuildingAvatarPack.value = true
            try {
                val builtPack = repository.buildUserAvatarStickerPack(
                    avatarHead = confirmed.avatarHead,
                    packName = packName,
                    templates = templates,
                    animatedWebp = animatedWebp
                )
                if (builtPack != null) {
                    _createdAvatarPack.value = builtPack
                    refreshOfflineStorageSize()
                    _snackbarMessage.value =
                        "Created '${builtPack.pack.name}' (${builtPack.publishedStickers.size} stickers)! Tap Add to WhatsApp."
                } else {
                    _snackbarMessage.value = "Could not build avatar pack. Please try again."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Avatar pack creation failed", e)
                _snackbarMessage.value = "Pack build error: ${e.localizedMessage ?: "Try again"}"
            } finally {
                _isBuildingAvatarPack.value = false
            }
        }
    }

    fun shareEditedSticker(
        sticker: StickerEntity,
        stickerScale: Float,
        overlayText: String,
        textColorHex: String,
        textSizePx: Float,
        textPosition: EditorTextPosition,
        templateStyle: MemeTemplateStyle = MemeTemplateStyle.NONE,
        secondaryText: String = "",
        onComplete: () -> Unit = {}
    ) {
        recordRecentStickerInteraction(sticker.id)
        trackStickerInterest(sticker.id, InterestSignalType.EDIT)
        viewModelScope.launch {
            try {
                val editedFile = repository.renderEditedStickerForShare(
                    sticker = sticker,
                    stickerScale = stickerScale,
                    overlayText = overlayText,
                    textColorHex = textColorHex,
                    textSizePx = textSizePx,
                    textPosition = textPosition,
                    templateStyle = templateStyle,
                    secondaryText = secondaryText
                )
                preferences.incrementStickersEdited()
                val caption = overlayText.trim().ifBlank { sticker.captionTop }
                val ok = WhatsAppExporter.shareStickerFile(
                    context = appContext,
                    stickerFile = editedFile,
                    shareText = "$caption — Edited with SigmaOG WA Stickers"
                )
                if (ok) {
                    preferences.incrementStickersShared()
                } else {
                    _snackbarMessage.value = "Could not open Share Sheet for edited sticker."
                }
                onComplete()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Edited sticker share failed", e)
                _snackbarMessage.value = "Could not share edited sticker: ${e.localizedMessage ?: "Try again"}"
                onComplete()
            }
        }
    }

    fun exportEditedStickerToWhatsApp(
        sticker: StickerEntity,
        stickerScale: Float,
        overlayText: String,
        textColorHex: String,
        textSizePx: Float,
        textPosition: EditorTextPosition,
        templateStyle: MemeTemplateStyle = MemeTemplateStyle.NONE,
        secondaryText: String = "",
        onComplete: () -> Unit = {}
    ) {
        recordRecentStickerInteraction(sticker.id)
        trackStickerInterest(sticker.id, InterestSignalType.EDIT)
        viewModelScope.launch {
            try {
                val (updatedPack, editedSticker) = repository.saveEditedStickerToPack(
                    sourceSticker = sticker,
                    stickerScale = stickerScale,
                    overlayText = overlayText,
                    textColorHex = textColorHex,
                    textSizePx = textSizePx,
                    textPosition = textPosition,
                    templateStyle = templateStyle,
                    secondaryText = secondaryText
                )
                preferences.incrementStickersEdited()
                recordRecentStickerInteraction(editedSticker.id)
                refreshOfflineStorageSize()
                if (updatedPack != null) {
                    addPackToWhatsApp(updatedPack)
                } else {
                    _snackbarMessage.value = "Edited sticker saved to your pack!"
                }
                onComplete()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Edited sticker export failed", e)
                _snackbarMessage.value = "Could not export edited sticker: ${e.localizedMessage ?: "Try again"}"
                onComplete()
            }
        }
    }

    fun saveStickerAudioTrim(stickerId: String, startFraction: Float, endFraction: Float) {
        if (stickerId.isBlank()) return
        viewModelScope.launch {
            preferences.saveStickerAudioTrim(stickerId, startFraction, endFraction)
        }
    }

    fun playStickerVoice(
        sticker: StickerEntity,
        overrideTrimStart: Float? = null,
        overrideTrimEnd: Float? = null,
        sfxOnly: Boolean = false
    ) {
        recordRecentStickerInteraction(sticker.id)
        viewModelScope.launch {
            val savedTrim = settings.value.stickerAudioTrims[sticker.id] ?: AudioTrimRange()
            val trimStart = (overrideTrimStart ?: savedTrim.startFraction).coerceIn(0f, 0.92f)
            val trimEnd = (overrideTrimEnd ?: savedTrim.endFraction).coerceIn((trimStart + 0.08f).coerceAtMost(1f), 1f)

            val prepared = if (sticker.soundEffectKey.isNotBlank() && sticker.voiceAudioPath.isBlank()) {
                val sfx = MemeSoundEffect.fromKey(sticker.soundEffectKey)
                voiceManager.getPreloadedSoundEffect(sfx) ?: voiceManager.prepareSoundEffectFile(sfx)
            } else {
                null
            }
            voiceManager.playStickerVoice(
                stickerId = sticker.id,
                voiceText = sticker.voiceText.ifBlank { "${sticker.captionTop} ${sticker.captionBottom}" },
                voiceAudioPath = sticker.voiceAudioPath,
                soundEffectKey = sticker.soundEffectKey,
                preparedSfxFile = prepared,
                trimStartFraction = trimStart,
                trimEndFraction = trimEnd,
                sfxOnly = sfxOnly
            )
        }
    }

    fun stopVoice() {
        voiceManager.stopPlayback()
    }

    fun importCustomAudioClip(uri: Uri) {
        viewModelScope.launch {
            val path = voiceManager.importAudioUri(uri)
            _snackbarMessage.value = if (path != null) {
                "Real meme audio clip attached! Tap preview to listen."
            } else {
                "Could not import audio (max 8 MB MP3/WAV/M4A)."
            }
        }
    }

    fun generateAiSticker(prompt: String, style: StickerAiStyle) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            _aiImageState.value = AiImageGenUiState.Error("Enter a sticker idea first (e.g., Desi cat drinking chai).")
            return
        }
        viewModelScope.launch {
            _aiImageState.value = AiImageGenUiState.Loading("Synthesizing ${style.label} sticker (auto-failover active)...")
            try {
                val bitmap = aiService.generateStickerImage(cleanPrompt, style)
                _originalAiBitmap.value = bitmap
                _isAiAutoCropped.value = false
                _lastAutoCropInfo.value = null
                _aiImageState.value = AiImageGenUiState.Success(bitmap, cleanPrompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Cloud AI sticker generation unavailable, auto-switching to SigmaOG Auto Art Engine: ${e.message}")
                val fallbackBitmap = withContext(Dispatchers.Default) {
                    val start = System.currentTimeMillis()
                    val shortTop = cleanPrompt.split(" ").take(3).joinToString(" ").uppercase().take(20)
                    val bmp = repository.renderer.synthesizeAutoCustomStickerBitmap(
                        prompt = cleanPrompt,
                        style = style,
                        captionTop = shortTop,
                        captionBottom = "SIGMAOG EDITION",
                        emojis = "🔥,😎",
                        accentColorHex = "#25D366"
                    )
                    ResilientApiManager.recordSuccess(
                        "ai_img_studio_engine",
                        latencyMs = System.currentTimeMillis() - start,
                        isBackupFailover = true
                    )
                    bmp
                }
                _originalAiBitmap.value = fallbackBitmap
                _isAiAutoCropped.value = false
                _lastAutoCropInfo.value = null
                _aiImageState.value = AiImageGenUiState.Success(fallbackBitmap, cleanPrompt)
                _snackbarMessage.value = "Auto-switched to SigmaOG Art Engine — custom sticker ready (made by SIGMAOG1)!"
            }
        }
    }

    fun remixPickedPhotoWithAi(style: StickerAiStyle, instruction: String) {
        val source = _originalPickedPhotoBitmap.value ?: _pickedPhotoBitmap.value
        if (source == null) {
            _snackbarMessage.value = "Pick a photo first to convert into a cartoon sticker!"
            return
        }
        viewModelScope.launch {
            _aiImageState.value = AiImageGenUiState.Loading("Converting your photo into ${style.label}...")
            try {
                val remixed = aiService.remixPhotoAsSticker(source, style, instruction)
                _pickedPhotoBitmap.value = remixed
                _originalAiBitmap.value = remixed
                _isPhotoAutoCropped.value = false
                _isAiAutoCropped.value = false
                _lastAutoCropInfo.value = null
                _aiImageState.value = AiImageGenUiState.Success(remixed, instruction.ifBlank { style.label })
                _snackbarMessage.value = "AI ${style.label} sticker ready! Customize text, placement & color below."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Cloud AI photo cartoonizer unavailable, running on-device CartoonizerEngine: ${e.message}")
                val cartoonized = withContext(Dispatchers.Default) {
                    val start = System.currentTimeMillis()
                    val bmp = CartoonizerEngine.cartoonizeBitmap(
                        source = source,
                        style = style,
                        targetMaxSide = 512
                    )
                    ResilientApiManager.recordSuccess(
                        "ai_img_studio_engine",
                        latencyMs = System.currentTimeMillis() - start,
                        isBackupFailover = true
                    )
                    bmp
                }
                _pickedPhotoBitmap.value = cartoonized
                _aiImageState.value = AiImageGenUiState.Success(cartoonized, instruction.ifBlank { style.label })
                _snackbarMessage.value = "Converted photo to ${style.label} cartoon! Customize text & save."
            }
        }
    }

    fun generateVinglishCaptionIdeas(topic: String) {
        val clean = topic.trim().ifBlank { "Desi friends group chat banter" }
        viewModelScope.launch {
            _vinglishIdeasState.value = VinglishIdeasUiState.Loading
            try {
                val ideas = aiService.generateVinglishCaptions(clean)
                _vinglishIdeasState.value = VinglishIdeasUiState.Success(ideas)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Cloud Vinglish AI unavailable, auto-switching to SigmaOG Vinglish Engine: ${e.message}")
                ResilientApiManager.recordSuccess("ai_text_local", latencyMs = 15L, isBackupFailover = true)
                val shortTopic = clean.split(" ").take(2).joinToString(" ").uppercase().take(16)
                val fallbackIdeas = listOf(
                    VinglishCaptionIdea(
                        captionTop = "$shortTopic OP!",
                        captionBottom = "FULL SIGMA MODE",
                        voiceScript = "$clean full sigma mode activated!",
                        emojis = "🔥,😎",
                        animationStyle = StickerAnimationStyle.BOUNCE
                    ),
                    VinglishCaptionIdea(
                        captionTop = "BRO SCENE ON HAI",
                        captionBottom = shortTopic,
                        voiceScript = "Bro scene on hai! $clean!",
                        emojis = "⚡,😂",
                        animationStyle = StickerAnimationStyle.PULSE
                    ),
                    VinglishCaptionIdea(
                        captionTop = "LEVEL ALAG HAI",
                        captionBottom = "NO COMPETITION",
                        voiceScript = "Level hi alag hai bhai, no competition!",
                        emojis = "👑,🗿",
                        animationStyle = StickerAnimationStyle.GLITCH_SHAKE
                    ),
                    VinglishCaptionIdea(
                        captionTop = "MOYE MOYE BRO",
                        captionBottom = "NEXT TIME PAKKA",
                        voiceScript = "Moye moye bro, next time pakka!",
                        emojis = "😭,🤣",
                        animationStyle = StickerAnimationStyle.WOBBLE
                    )
                )
                _vinglishIdeasState.value = VinglishIdeasUiState.Success(fallbackIdeas)
                _snackbarMessage.value = "Auto-switched to SigmaOG Vinglish Engine — 4 fresh captions ready!"
            }
        }
    }

    fun loadPickedPhoto(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                repository.renderer.decodeUriToBitmap(uri)
            }
            if (bitmap != null) {
                _originalPickedPhotoBitmap.value = bitmap
                _pickedPhotoBitmap.value = bitmap
                _isPhotoAutoCropped.value = false
                _lastAutoCropInfo.value = null
            } else {
                _snackbarMessage.value = "Could not load selected image."
            }
        }
    }

    fun updateEdgeCropSensitivity(value: Float) {
        _edgeCropSensitivity.value = value.coerceIn(0.15f, 0.88f)
    }

    fun autoCropActiveStudioBitmap(isAiTab: Boolean, sensitivity: Float = _edgeCropSensitivity.value) {
        if (_isAutoCropping.value) return
        val baseBitmap = if (isAiTab) {
            _originalAiBitmap.value ?: (_aiImageState.value as? AiImageGenUiState.Success)?.bitmap
        } else {
            _originalPickedPhotoBitmap.value ?: _pickedPhotoBitmap.value
        }
        if (baseBitmap == null) {
            _snackbarMessage.value = if (isAiTab) "Generate an AI sticker first to auto-crop!" else "Pick a photo first to remove its background!"
            return
        }
        val clampedSensitivity = sensitivity.coerceIn(0.15f, 0.88f)
        _edgeCropSensitivity.value = clampedSensitivity

        viewModelScope.launch {
            _isAutoCropping.value = true
            try {
                if (isAiTab && _originalAiBitmap.value == null) {
                    _originalAiBitmap.value = baseBitmap
                } else if (!isAiTab && _originalPickedPhotoBitmap.value == null) {
                    _originalPickedPhotoBitmap.value = baseBitmap
                }
                val result = withContext(Dispatchers.Default) {
                    EdgeAutoCropper.autoCropRemoveBackground(baseBitmap, clampedSensitivity)
                }
                if (isAiTab) {
                    val promptUsed = (_aiImageState.value as? AiImageGenUiState.Success)?.promptUsed ?: "AI Sticker"
                    _aiImageState.value = AiImageGenUiState.Success(result.bitmap, promptUsed)
                    _isAiAutoCropped.value = true
                } else {
                    _pickedPhotoBitmap.value = result.bitmap
                    _isPhotoAutoCropped.value = true
                }
                val modeNote = if (result.usedSalientFallback) "Salient Subject Focus" else "Sobel Edge Cutout"
                _lastAutoCropInfo.value = "$modeNote • ${result.removedBackgroundPercent}% background removed"
                _snackbarMessage.value = "Auto-cropped subject & removed ${result.removedBackgroundPercent}% background!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Edge auto-crop failed", e)
                _snackbarMessage.value = "Auto-crop failed: ${e.localizedMessage ?: "Try another sensitivity"}"
            } finally {
                _isAutoCropping.value = false
            }
        }
    }

    fun restoreOriginalStudioBitmap(isAiTab: Boolean) {
        if (isAiTab) {
            val orig = _originalAiBitmap.value ?: return
            val promptUsed = (_aiImageState.value as? AiImageGenUiState.Success)?.promptUsed ?: "AI Sticker"
            _aiImageState.value = AiImageGenUiState.Success(orig, promptUsed)
            _isAiAutoCropped.value = false
        } else {
            val orig = _originalPickedPhotoBitmap.value ?: return
            _pickedPhotoBitmap.value = orig
            _isPhotoAutoCropped.value = false
        }
        _lastAutoCropInfo.value = null
        _snackbarMessage.value = "Restored original image."
    }

    fun saveStudioSticker(
        sourceBitmap: Bitmap,
        targetPackId: String?,
        newPackName: String?,
        shape: StickerCutoutShape,
        captionTop: String,
        captionBottom: String,
        textColorHex: String,
        borderColorHex: String,
        voiceText: String,
        voiceAudioPath: String,
        emojis: String,
        animationStyle: StickerAnimationStyle,
        soundEffectKey: String = MemeSoundEffect.VINE_BOOM.key,
        textPosition: EditorTextPosition = EditorTextPosition.BOTTOM,
        textSizeScale: Float = 1.0f,
        onSaved: (packId: String) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val resolvedPackId = when {
                    !targetPackId.isNullOrBlank() -> targetPackId
                    !newPackName.isNullOrBlank() -> repository.createCustomPack(newPackName).id
                    else -> {
                        val existingCustom = allPacks.value.firstOrNull { it.pack.isUserCreated }
                        existingCustom?.pack?.id ?: repository.createCustomPack("My SigmaOG Pack").id
                    }
                }
                repository.saveCustomStickerToPack(
                    packId = resolvedPackId,
                    sourceBitmap = sourceBitmap,
                    shape = shape,
                    captionTop = captionTop,
                    captionBottom = captionBottom,
                    textColorHex = textColorHex,
                    borderColorHex = borderColorHex,
                    voiceText = voiceText,
                    voiceAudioPath = voiceAudioPath,
                    emojis = emojis,
                    animationStyle = animationStyle,
                    soundEffectKey = soundEffectKey,
                    textPosition = textPosition,
                    textSizeScale = textSizeScale
                )
                voiceManager.clearRecordedVoice()
                refreshOfflineStorageSize()
                syncCurrentUserProfileToCloud()
                _snackbarMessage.value = "Custom sticker saved & synced to All Stickers Mega Pack!"
                onSaved(resolvedPackId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving custom sticker", e)
                _snackbarMessage.value = "Save failed: ${e.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    /**
     * Saves the user's custom photo or AI sticker AND launches WhatsApp's 1-click importer immediately.
     */
    fun saveAndAddStudioStickerToWhatsApp(
        sourceBitmap: Bitmap,
        targetPackId: String?,
        newPackName: String?,
        shape: StickerCutoutShape,
        captionTop: String,
        captionBottom: String,
        textColorHex: String,
        borderColorHex: String,
        voiceText: String,
        voiceAudioPath: String,
        emojis: String,
        animationStyle: StickerAnimationStyle,
        soundEffectKey: String = MemeSoundEffect.VINE_BOOM.key,
        textPosition: EditorTextPosition = EditorTextPosition.BOTTOM,
        textSizeScale: Float = 1.0f
    ) {
        viewModelScope.launch {
            try {
                val resolvedPackId = when {
                    !targetPackId.isNullOrBlank() -> targetPackId
                    !newPackName.isNullOrBlank() -> repository.createCustomPack(newPackName).id
                    else -> {
                        val existingCustom = allPacks.value.firstOrNull { it.pack.isUserCreated }
                        existingCustom?.pack?.id ?: repository.createCustomPack("My Photo Stickers").id
                    }
                }
                repository.saveCustomStickerToPack(
                    packId = resolvedPackId,
                    sourceBitmap = sourceBitmap,
                    shape = shape,
                    captionTop = captionTop,
                    captionBottom = captionBottom,
                    textColorHex = textColorHex,
                    borderColorHex = borderColorHex,
                    voiceText = voiceText,
                    voiceAudioPath = voiceAudioPath,
                    emojis = emojis,
                    animationStyle = animationStyle,
                    soundEffectKey = soundEffectKey,
                    textPosition = textPosition,
                    textSizeScale = textSizeScale
                )

                // WhatsApp requires at least 3 stickers per pack — auto-add matching companion variants if needed
                var currentPack = repository.getPackByIdSync(resolvedPackId)
                val existingCount = currentPack?.publishedStickers?.size ?: 0
                if (existingCount < 3) {
                    val missing = 3 - existingCount
                    val variantCaptions = listOf(
                        (captionTop.ifBlank { "SIGMA VIBES" }) to "FULL OP 🔥",
                        "LEGEND MODE" to (captionBottom.ifBlank { "ONLY FACTS" })
                    )
                    for (i in 0 until missing) {
                        val (vTop, vBot) = variantCaptions[i % variantCaptions.size]
                        repository.saveCustomStickerToPack(
                            packId = resolvedPackId,
                            sourceBitmap = sourceBitmap,
                            shape = shape,
                            captionTop = vTop,
                            captionBottom = vBot,
                            textColorHex = textColorHex,
                            borderColorHex = borderColorHex,
                            voiceText = voiceText,
                            voiceAudioPath = voiceAudioPath,
                            emojis = emojis,
                            animationStyle = animationStyle,
                            soundEffectKey = soundEffectKey,
                            textPosition = textPosition,
                            textSizeScale = textSizeScale
                        )
                    }
                }

                voiceManager.clearRecordedVoice()
                currentPack = repository.downloadPackOffline(resolvedPackId)
                refreshOfflineStorageSize()
                syncCurrentUserProfileToCloud()

                if (currentPack != null && currentPack.publishedStickers.size >= 3) {
                    launchPreparedWhatsAppExport(currentPack)
                } else {
                    _snackbarMessage.value = "Sticker saved! Open pack to add to WhatsApp."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Save & Add to WhatsApp failed", e)
                _snackbarMessage.value = "Could not export custom sticker: ${e.localizedMessage ?: "Try again"}"
            }
        }
    }

    fun createNewCustomPack(name: String, publisher: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createCustomPack(name = name, publisher = publisher)
            _snackbarMessage.value = "Created pack '$name'! Add 3+ stickers to export to WhatsApp."
        }
    }

    fun deletePack(packId: String) {
        viewModelScope.launch {
            repository.deletePack(packId)
            val affectedFolders = preferences.removePackFromAllLocalFolders(packId)
            if (FirebaseAuth.getInstance().currentUser != null) {
                affectedFolders.forEach { folder ->
                    cloudRepo.upsertStickerFolder(folder)
                        .onFailure { Log.w(TAG, "Folder pack cleanup sync skipped: ${it.message}") }
                }
            }
            refreshOfflineStorageSize()
            _snackbarMessage.value = "Sticker pack removed."
        }
    }

    // --- Custom User-Defined Sticker Pack Folders ---

    fun createStickerFolder(name: String, colorHex: String, initialPackId: String? = null) {
        val cleanName = name.trim().take(40)
        if (cleanName.isBlank()) {
            _snackbarMessage.value = "Enter a folder name first."
            return
        }
        val cleanHex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(colorHex)) colorHex else "#25D366"
        val folderId = "fld_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val initialPacks = if (!initialPackId.isNullOrBlank()) listOf(initialPackId) else emptyList()
        val folder = StickerPackFolder(
            id = folderId,
            name = cleanName,
            colorHex = cleanHex,
            packIds = initialPacks,
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            preferences.upsertLocalStickerFolder(folder)
            if (FirebaseAuth.getInstance().currentUser != null) {
                cloudRepo.upsertStickerFolder(folder)
                    .onFailure { Log.w(TAG, "Cloud folder create sync skipped: ${it.message}") }
            }
            _snackbarMessage.value = if (initialPacks.isNotEmpty()) {
                "Created folder '$cleanName' and added pack!"
            } else {
                "Created folder '$cleanName'!"
            }
        }
    }

    fun updateStickerFolder(folderId: String, newName: String, newColorHex: String) {
        val existing = stickerFolders.value.firstOrNull { it.id == folderId } ?: return
        val cleanName = newName.trim().take(40)
        if (cleanName.isBlank()) return
        val cleanHex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(newColorHex)) newColorHex else existing.colorHex
        val updated = existing.copy(
            name = cleanName,
            colorHex = cleanHex,
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            preferences.upsertLocalStickerFolder(updated)
            if (FirebaseAuth.getInstance().currentUser != null) {
                cloudRepo.upsertStickerFolder(updated)
                    .onFailure { Log.w(TAG, "Cloud folder update sync skipped: ${it.message}") }
            }
            _snackbarMessage.value = "Updated folder '$cleanName'."
        }
    }

    fun deleteStickerFolder(folderId: String) {
        val existing = stickerFolders.value.firstOrNull { it.id == folderId }
        _deletedFolderIds.value = _deletedFolderIds.value + folderId
        viewModelScope.launch {
            preferences.deleteLocalStickerFolder(folderId)
            if (FirebaseAuth.getInstance().currentUser != null) {
                cloudRepo.deleteStickerFolder(folderId)
                    .onFailure { Log.w(TAG, "Cloud folder delete sync skipped: ${it.message}") }
            }
            _snackbarMessage.value = "Deleted folder '${existing?.name ?: "Folder"}'."
        }
    }

    fun togglePackInFolder(folderId: String, packId: String) {
        val existing = stickerFolders.value.firstOrNull { it.id == folderId } ?: return
        val isCurrentlyIn = packId in existing.packIds
        val updatedPackIds = if (isCurrentlyIn) {
            existing.packIds.filterNot { it == packId }
        } else {
            (existing.packIds + packId).distinct().take(50)
        }
        val updated = existing.copy(
            packIds = updatedPackIds,
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            preferences.upsertLocalStickerFolder(updated)
            if (FirebaseAuth.getInstance().currentUser != null) {
                cloudRepo.upsertStickerFolder(updated)
                    .onFailure { Log.w(TAG, "Cloud folder pack toggle sync skipped: ${it.message}") }
            }
            _snackbarMessage.value = if (isCurrentlyIn) {
                "Removed pack from '${existing.name}'."
            } else {
                "Added pack to '${existing.name}'!"
            }
        }
    }

    fun deleteSticker(sticker: StickerEntity) {
        viewModelScope.launch {
            repository.deleteSticker(sticker.id, sticker.imagePath)
            refreshOfflineStorageSize()
            _snackbarMessage.value = "Sticker deleted."
        }
    }

    fun scanViralTrendsNow() {
        if (_trendScanState.value is TrendScanUiState.Scanning) return
        TrendWorkScheduler.triggerImmediateTrendSync(appContext)
        viewModelScope.launch {
            _trendScanState.value = TrendScanUiState.Scanning
            try {
                val liveMemes = realMemeApi.fetchLiveRealMemes()
                var syncedMemes = 0
                if (liveMemes.isNotEmpty()) {
                    _realInternetMemes.value = liveMemes
                    if (FirebaseAuth.getInstance().currentUser != null) {
                        syncedMemes = cloudRepo.syncTrendingMemesToFirestore(liveMemes).getOrDefault(0)
                    }
                }

                val autoResult = AutoStickerEngine.runDailyAutoStickerDrop(
                    context = appContext,
                    repository = repository,
                    realMemeApi = realMemeApi,
                    aiService = aiService,
                    cloudRepo = cloudRepo,
                    forceNow = true
                )

                val totalAdded = autoResult.packsCreatedOrUpdated
                preferences.recordTrendSyncTimestamp()
                refreshOfflineStorageSize()
                _trendScanState.value = TrendScanUiState.Success(totalAdded)
                _snackbarMessage.value = when {
                    totalAdded > 0 && syncedMemes > 0 ->
                        "Synced $totalAdded online/app sticker pack(s) & $syncedMemes live memes! All Stickers Mega Pack updated."
                    totalAdded > 0 ->
                        autoResult.summaryMessage
                    syncedMemes > 0 ->
                        "Synced $syncedMemes fresh trending social memes!"
                    else ->
                        "All online & installed sticker packs are up to date!"
                }
            } catch (e: TimeoutCancellationException) {
                _trendScanState.value = TrendScanUiState.Error("Trend radar timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Manual trend scan failed", e)
                _trendScanState.value = TrendScanUiState.Error(
                    e.localizedMessage ?: "Could not scan trends right now."
                )
            }
        }
    }

    fun toggleAutoTrendSync(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoTrendSync(enabled)
            TrendWorkScheduler.setAutoTrendSync(appContext, enabled)
            _snackbarMessage.value = if (enabled) {
                "Background Auto-Trend Radar enabled (scans & syncs every 6h)."
            } else {
                "Background Auto-Trend Radar paused."
            }
        }
    }

    // --- Account Settings (Set Username & Change Login Password) ---

    private val localEmailAccountsFlow = preferences.observeLocalEmailAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val currentUserEmail: StateFlow<String> = settings
        .map { appSettings ->
            FirebaseAuth.getInstance().currentUser?.email?.trim().orEmpty()
                .ifBlank { appSettings.activeLocalUserEmail.trim() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val currentUserAuthProvider: StateFlow<String> = settings
        .map { appSettings ->
            val fbUser = FirebaseAuth.getInstance().currentUser
            if (fbUser != null) "Google" else if (appSettings.activeLocalUserEmail.isNotBlank()) "Email" else "Account"
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "Account")

    val currentUserDisplayName: StateFlow<String> = combine(
        settings,
        localEmailAccountsFlow
    ) { appSettings, localAccounts ->
        val fbUser = FirebaseAuth.getInstance().currentUser
        val email = fbUser?.email?.trim().orEmpty().ifBlank { appSettings.activeLocalUserEmail.trim() }
        val localMatch = localAccounts.firstOrNull { it.email.equals(email, ignoreCase = true) }
        appSettings.customUserDisplayName.trim().takeIf { it.isNotBlank() }
            ?: localMatch?.username?.trim()?.takeIf { it.isNotBlank() }
            ?: fbUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "SigmaOG User" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "SigmaOG User")

    fun updateUserUsername(
        newUsername: String,
        onComplete: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val cleanName = newUsername.trim().take(60)
        if (cleanName.length < 2) {
            onComplete(false, "Username must be at least 2 characters.")
            return
        }
        viewModelScope.launch {
            val activeEmail = currentUserEmail.value
            preferences.updateUserDisplayName(cleanName, activeEmail)
            val fbUser = FirebaseAuth.getInstance().currentUser
            if (fbUser != null) {
                runCatching {
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build()
                    fbUser.updateProfile(profileUpdates).await()
                }.onFailure { Log.w(TAG, "Firebase displayName update warning: ${it.message}") }
                syncCurrentUserProfileToCloud(overrideDisplayName = cleanName)
            }
            val msg = "Username updated to '$cleanName'!"
            _snackbarMessage.value = msg
            onComplete(true, msg)
        }
    }

    fun changeUserLoginPassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onComplete: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val cleanNew = newPassword.trim()
        val cleanConfirm = confirmPassword.trim()
        if (cleanNew.length < 6) {
            onComplete(false, "New password must be at least 6 characters.")
            return
        }
        if (cleanNew != cleanConfirm) {
            onComplete(false, "New password and confirmation do not match.")
            return
        }
        val activeEmail = currentUserEmail.value.trim().lowercase()
        if (!SecurityUtils.isValidEmail(activeEmail)) {
            onComplete(false, "No valid account email found for password update.")
            return
        }

        viewModelScope.launch {
            val existingCreds = preferences.getLocalAccountCredentials(activeEmail)
            if (existingCreds != null) {
                if (currentPassword.isBlank()) {
                    onComplete(false, "Please enter your current password.")
                    return@launch
                }
                val verified = withContext(Dispatchers.Default) {
                    SecurityUtils.verifyPasscode(currentPassword, existingCreds.first, existingCreds.second)
                }
                if (!verified) {
                    onComplete(false, "Current password is incorrect.")
                    return@launch
                }
            }

            val (newSalt, newHash) = withContext(Dispatchers.Default) {
                val salt = SecurityUtils.generateSaltBase64()
                val hash = SecurityUtils.hashPasscode(cleanNew, salt)
                salt to hash
            }
            preferences.updateLocalAccountPasswordHash(
                email = activeEmail,
                newSalt = newSalt,
                newHash = newHash,
                usernameIfNew = currentUserDisplayName.value
            )
            val msg = if (existingCreds != null) {
                "Login password updated securely (PBKDF2-SHA256)!"
            } else {
                "Email login password saved securely for $activeEmail!"
            }
            _snackbarMessage.value = msg
            onComplete(true, msg)
        }
    }

    fun sendSelfPasswordResetEmail(onComplete: (Boolean, String) -> Unit = { _, _ -> }) {
        val activeEmail = currentUserEmail.value.trim().lowercase()
        if (!SecurityUtils.isValidEmail(activeEmail)) {
            onComplete(false, "No valid email address found on your account.")
            return
        }
        viewModelScope.launch {
            val sent = runCatching {
                FirebaseAuth.getInstance().sendPasswordResetEmail(activeEmail).await()
                true
            }.getOrDefault(false)
            val msg = if (sent) {
                "Password reset link sent to $activeEmail! Check your inbox."
            } else {
                "Use the form above to update your app login password, or contact WhatsApp/Telegram support."
            }
            _snackbarMessage.value = msg
            onComplete(sent, msg)
        }
    }

    private suspend fun refreshOfflineStorageSize() {
        _offlineBytes.value = repository.calculateOfflineBytes()
    }

    private fun parseWeightMapJson(raw: String): Map<String, Int> {
        if (raw.isBlank() || raw == "{}") return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = HashMap<String, Int>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = root.optInt(key, 0)
                if (value > 0) result[key] = value
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun mergeMaxWeightMaps(a: Map<String, Int>, b: Map<String, Int>): Map<String, Int> {
        if (b.isEmpty()) return a
        if (a.isEmpty()) return b
        val merged = HashMap<String, Int>(a)
        b.forEach { (k, v) ->
            merged[k] = maxOf(merged[k] ?: 0, v)
        }
        return merged
    }

    override fun onCleared() {
        super.onCleared()
        FirebaseAuth.getInstance().removeAuthStateListener(authStateListener)
        cloudBannersJob?.cancel()
        cloudFavoritesJob?.cancel()
        cloudTrendingMemesJob?.cancel()
        cloudInterestProfileJob?.cancel()
        cloudFoldersJob?.cancel()
        cloudDailyDropsJob?.cancel()
        cloudReleaseConfigJob?.cancel()
        searchInterestSignalJob?.cancel()
        voiceManager.release()
    }
}
