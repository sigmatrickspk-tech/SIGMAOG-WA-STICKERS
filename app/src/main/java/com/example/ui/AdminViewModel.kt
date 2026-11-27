package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MemeSoundEffect
import com.example.data.AdBannerEntity
import com.example.data.AppSettings
import com.example.data.BannerNetworkType
import com.example.data.PackWithStickers
import com.example.data.PreferencesManager
import com.example.data.SeedPacksCatalog
import com.example.data.StickerAnimationStyle
import com.example.data.StickerEntity
import com.example.data.StickerRepository
import com.example.data.SupportTicketEntity
import com.example.data.TicketStatus
import com.example.firebase.CloudAdBanner
import com.example.firebase.CloudStickerPack
import com.example.firebase.CloudSupportTicket
import com.example.firebase.FirestoreAdminRepository
import com.example.security.SecurityUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "AdminViewModel"

sealed interface CloudSyncState {
    data object Loading : CloudSyncState
    data object Ready : CloudSyncState
    data class Error(val message: String) : CloudSyncState
}

/**
 * Dedicated AdminViewModel powering the Scaffold-based Admin Panel.
 * Coordinates both Cloud Firestore (packs, AutoCarouselBanner slides, support tickets)
 * and local Room offline storage, with live/hide visibility toggles and verified admin access.
 */
class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val localRepo = StickerRepository(appContext)
    private val cloudRepo = FirestoreAdminRepository(appContext)
    private val preferences = PreferencesManager(appContext)

    val allLocalPacks: StateFlow<List<PackWithStickers>> = localRepo.allPacks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allLocalBanners: StateFlow<List<AdBannerEntity>> = localRepo.allBanners
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val localTickets: StateFlow<List<SupportTicketEntity>> = localRepo.supportTickets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<AppSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _cloudPacks = MutableStateFlow<List<CloudStickerPack>>(emptyList())
    val cloudPacks: StateFlow<List<CloudStickerPack>> = _cloudPacks.asStateFlow()

    private val _cloudBanners = MutableStateFlow<List<CloudAdBanner>>(emptyList())
    val cloudBanners: StateFlow<List<CloudAdBanner>> = _cloudBanners.asStateFlow()

    private val _cloudTickets = MutableStateFlow<List<CloudSupportTicket>>(emptyList())
    val cloudTickets: StateFlow<List<CloudSupportTicket>> = _cloudTickets.asStateFlow()

    private val _cloudSyncState = MutableStateFlow<CloudSyncState>(CloudSyncState.Loading)
    val cloudSyncState: StateFlow<CloudSyncState> = _cloudSyncState.asStateFlow()

    private val _isAdminVerified = MutableStateFlow(false)
    val isAdminVerified: StateFlow<Boolean> = _isAdminVerified.asStateFlow()

    private val _isPasscodeUnlocked = MutableStateFlow(false)
    val isPasscodeUnlocked: StateFlow<Boolean> = _isPasscodeUnlocked.asStateFlow()

    private val _adminEmail = MutableStateFlow(FirebaseAuth.getInstance().currentUser?.email.orEmpty())
    val adminEmail: StateFlow<String> = _adminEmail.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            val verified = cloudRepo.checkIsAdmin()
            _isAdminVerified.value = verified
            if (verified) {
                // Verified Firebase admin auto-unlocks smoothly
                _isPasscodeUnlocked.value = true
            }
            observeCloudCollections(verified)
        }
    }

    private fun observeCloudCollections(isAdmin: Boolean) {
        viewModelScope.launch {
            cloudRepo.observeStickerPacks(isAdminMode = isAdmin)
                .catch { error ->
                    val firestoreEx = extractFirestoreException(error)
                    if (firestoreEx != null) {
                        Log.e(TAG, "Cloud packs stream error: ${firestoreEx.code}", firestoreEx)
                        _cloudSyncState.value = CloudSyncState.Error("Cloud sync paused (${firestoreEx.code.name})")
                    } else if (error is CancellationException) {
                        throw error
                    } else {
                        Log.e(TAG, "Unexpected packs stream error", error)
                        _cloudSyncState.value = CloudSyncState.Error(error.localizedMessage ?: "Sync error")
                    }
                }
                .collect { packs ->
                    _cloudPacks.value = packs
                    _cloudSyncState.value = CloudSyncState.Ready
                }
        }

        viewModelScope.launch {
            cloudRepo.observeAdBanners(isAdminMode = isAdmin)
                .catch { error ->
                    val firestoreEx = extractFirestoreException(error)
                    if (firestoreEx != null) {
                        Log.e(TAG, "Cloud banners stream error: ${firestoreEx.code}", firestoreEx)
                    } else if (error is CancellationException) {
                        throw error
                    }
                }
                .collect { banners ->
                    _cloudBanners.value = banners
                }
        }

        viewModelScope.launch {
            cloudRepo.observeSupportTickets(isAdminMode = isAdmin)
                .catch { error ->
                    val firestoreEx = extractFirestoreException(error)
                    if (firestoreEx != null) {
                        Log.e(TAG, "Cloud tickets stream error: ${firestoreEx.code}", firestoreEx)
                    } else if (error is CancellationException) {
                        throw error
                    }
                }
                .collect { tickets ->
                    _cloudTickets.value = tickets
                }
        }
    }

    private fun extractFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    // --- Admin Security (Verified Google Admin + Local Salted PBKDF2 Passcode) ---

    fun claimOrUpdatePasscode(passcode: String) {
        val clean = passcode.trim()
        if (clean.length < 4 || clean.length > 20) {
            _statusMessage.value = "Admin passcode must be 4–20 characters."
            return
        }
        viewModelScope.launch {
            withContext(Dispatchers.Default) {
                val salt = SecurityUtils.generateSaltBase64()
                val hash = SecurityUtils.hashPasscode(clean, salt)
                preferences.saveAdminPasscodeHash(salt, hash)
            }
            _isPasscodeUnlocked.value = true
            _statusMessage.value = "Admin passcode securely saved."
        }
    }

    fun unlockWithPasscode(passcode: String): Boolean {
        val s = settings.value
        val ok = SecurityUtils.verifyPasscode(passcode.trim(), s.adminPasscodeSalt, s.adminPasscodeHash)
        if (ok) {
            _isPasscodeUnlocked.value = true
        } else {
            _statusMessage.value = "Incorrect admin passcode."
        }
        return ok
    }

    fun lockSession() {
        _isPasscodeUnlocked.value = false
    }

    // --- Sticker & Pack Management with Live/Hide Visibility Toggles ---

    fun togglePackVisibility(packId: String, live: Boolean) {
        viewModelScope.launch {
            localRepo.setPackPublished(packId, live)
            if (_isAdminVerified.value) {
                val localPack = allLocalPacks.value.firstOrNull { it.pack.id == packId }
                if (localPack != null) {
                    cloudRepo.upsertStickerPack(
                        packId = packId,
                        name = localPack.pack.name,
                        publisher = localPack.pack.publisher,
                        category = localPack.pack.category,
                        description = localPack.pack.description,
                        published = live,
                        voiced = localPack.pack.isVoiced,
                        animated = localPack.pack.isAnimated,
                        trending = localPack.pack.isTrending,
                        trendSource = localPack.pack.trendSource,
                        trendHeatScore = localPack.pack.trendHeatScore,
                        stickerCount = localPack.stickers.size,
                        sampleCaption = localPack.stickers.firstOrNull()?.captionTop.orEmpty(),
                        soundEffectKey = localPack.stickers.firstOrNull()?.soundEffectKey ?: MemeSoundEffect.VINE_BOOM.key
                    )
                } else {
                    cloudRepo.togglePackPublished(packId, live)
                }
            }
            _statusMessage.value = if (live) "Pack is now LIVE for users." else "Pack HIDDEN from users."
        }
    }

    fun toggleStickerVisibility(stickerId: String, live: Boolean) {
        viewModelScope.launch {
            localRepo.setStickerPublished(stickerId, live)
            _statusMessage.value = if (live) "Sticker is now LIVE." else "Sticker HIDDEN from users."
        }
    }

    fun createAdminPack(
        name: String,
        publisher: String,
        category: String,
        description: String,
        live: Boolean
    ) {
        if (name.isBlank()) {
            _statusMessage.value = "Enter a pack name first."
            return
        }
        viewModelScope.launch {
            val created = localRepo.createCustomPack(
                name = name,
                publisher = publisher.ifBlank { "SigmaOG Official" },
                description = description,
                isVoiced = true,
                isAnimated = true,
                isUserCreated = false,
                isPublished = live,
                category = category.ifBlank { "Real Memes" }
            )
            if (_isAdminVerified.value) {
                cloudRepo.upsertStickerPack(
                    packId = created.id,
                    name = created.name,
                    publisher = created.publisher,
                    category = created.category,
                    description = created.description,
                    published = live,
                    voiced = true,
                    animated = true,
                    trending = true,
                    trendSource = "Admin Drop",
                    trendHeatScore = 98,
                    stickerCount = 0,
                    sampleCaption = created.name,
                    soundEffectKey = MemeSoundEffect.AIRHORN_HYPE.key
                ).onFailure {
                    Log.w(TAG, "Cloud pack mirror failed: ${it.message}")
                }
            }
            _statusMessage.value = if (live) "Published pack '${created.name}'!" else "Saved hidden draft '${created.name}'."
        }
    }

    fun addStickerToPack(
        packId: String,
        captionTop: String,
        captionBottom: String,
        voiceText: String,
        emojis: String,
        accentColorHex: String,
        animationStyle: StickerAnimationStyle,
        soundEffect: MemeSoundEffect,
        bgDrawableName: String = SeedPacksCatalog.DRAWABLE_SHOCKED_BRO,
        live: Boolean
    ) {
        viewModelScope.launch {
            localRepo.adminAddMemeStickerToPack(
                packId = packId,
                captionTop = captionTop,
                captionBottom = captionBottom,
                voiceText = voiceText,
                emojis = emojis,
                accentColorHex = accentColorHex,
                animationStyle = animationStyle,
                isPublished = live,
                soundEffectKey = soundEffect.key,
                bgDrawableName = bgDrawableName
            )
            _statusMessage.value = "Real meme sticker added with ${soundEffect.displayName} SFX!"
        }
    }

    fun deletePack(packId: String) {
        viewModelScope.launch {
            localRepo.deletePack(packId)
            if (_isAdminVerified.value) {
                cloudRepo.deleteStickerPack(packId)
            }
            _statusMessage.value = "Sticker pack removed."
        }
    }

    fun deleteSticker(sticker: StickerEntity) {
        viewModelScope.launch {
            localRepo.deleteSticker(sticker.id, sticker.imagePath)
            _statusMessage.value = "Sticker deleted."
        }
    }

    // --- AutoCarouselBanner Management ---

    fun saveAdBanner(
        title: String,
        subtitle: String,
        ctaText: String,
        clickUrl: String,
        networkType: BannerNetworkType,
        adUnitOrZoneId: String,
        accentColorHex: String,
        active: Boolean
    ): Boolean {
        if (title.isBlank()) {
            _statusMessage.value = "Banner headline cannot be empty."
            return false
        }
        val validatedUrl = SecurityUtils.validateSafeHttpsUrl(clickUrl)
        if (validatedUrl == null) {
            _statusMessage.value = "Invalid URL: only secure public https:// links are allowed."
            return false
        }
        if (!SecurityUtils.isValidAdUnitOrZoneId(adUnitOrZoneId)) {
            _statusMessage.value = "Invalid AdSense/Monetag slot ID format."
            return false
        }

        val bannerId = "bnr_${UUID.randomUUID().toString().take(8)}"
        val sortOrder = allLocalBanners.value.size
        viewModelScope.launch {
            localRepo.saveAdBanner(
                AdBannerEntity(
                    id = bannerId,
                    title = title.trim(),
                    subtitle = subtitle.trim(),
                    ctaText = ctaText.trim().ifBlank { "Visit Site" },
                    clickUrl = validatedUrl,
                    networkType = networkType.name,
                    adUnitOrZoneId = adUnitOrZoneId.trim(),
                    accentColorHex = accentColorHex,
                    isActive = active,
                    sortOrder = sortOrder,
                    createdAt = System.currentTimeMillis()
                )
            )
            if (_isAdminVerified.value) {
                cloudRepo.createAdBanner(
                    bannerId = bannerId,
                    title = title,
                    subtitle = subtitle,
                    ctaText = ctaText,
                    clickUrl = validatedUrl,
                    networkType = networkType.name,
                    adUnitOrZoneId = adUnitOrZoneId,
                    accentColorHex = accentColorHex,
                    active = active,
                    sortOrder = sortOrder
                )
            }
            _statusMessage.value = "Carousel banner slide saved!"
        }
        return true
    }

    fun setBannerActive(bannerId: String, active: Boolean) {
        viewModelScope.launch {
            localRepo.setBannerActive(bannerId, active)
            if (_isAdminVerified.value) {
                cloudRepo.toggleBannerActive(bannerId, active)
            }
            _statusMessage.value = if (active) "Banner slide is LIVE." else "Banner slide hidden."
        }
    }

    fun deleteAdBanner(bannerId: String) {
        viewModelScope.launch {
            localRepo.deleteAdBanner(bannerId)
            if (_isAdminVerified.value) {
                cloudRepo.deleteAdBanner(bannerId)
            }
            _statusMessage.value = "Banner slide removed."
        }
    }

    // --- Support Tickets ---

    fun replySupportTicket(ticketId: String, reply: String, status: TicketStatus) {
        if (reply.isBlank()) {
            _statusMessage.value = "Enter a reply message first."
            return
        }
        viewModelScope.launch {
            localRepo.replyToSupportTicket(ticketId, reply, status)
            if (_isAdminVerified.value) {
                cloudRepo.replyToTicket(ticketId, reply, status.name)
            }
            _statusMessage.value = "Reply sent to user support panel!"
        }
    }

    fun deleteSupportTicket(ticketId: String) {
        viewModelScope.launch {
            localRepo.deleteSupportTicket(ticketId)
            if (_isAdminVerified.value) {
                cloudRepo.deleteTicket(ticketId)
            }
            _statusMessage.value = "Support ticket deleted."
        }
    }
}
