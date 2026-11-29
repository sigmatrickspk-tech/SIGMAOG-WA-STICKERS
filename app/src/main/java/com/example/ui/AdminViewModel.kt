package com.example.ui

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiStickerService
import com.example.audio.MemeSoundEffect
import com.example.data.AdBannerEntity
import com.example.data.AppSettings
import com.example.data.AutoStickerEngine
import com.example.data.BannerNetworkType
import com.example.data.DownloadPerformanceMonitor
import com.example.data.DownloadPerformanceSnapshot
import com.example.data.ExternalStickerSourcesEngine
import com.example.data.PackWithStickers
import com.example.data.PreferencesManager
import com.example.data.RealMemeApiService
import com.example.data.ResilientApiManager
import com.example.data.ScrapedStickerPack
import com.example.data.SeedPacksCatalog
import com.example.data.StickerAnimationStyle
import com.example.data.StickerEntity
import com.example.data.StickerRepository
import com.example.data.SupportTicketEntity
import com.example.data.TicketStatus
import com.example.firebase.CloudAdBanner
import com.example.firebase.CloudAppReleaseConfig
import com.example.firebase.CloudDailyDrop
import com.example.firebase.CloudStickerPack
import com.example.firebase.CloudSupportTicket
import com.example.firebase.CloudUserProfile
import com.example.firebase.CloudUserRecoveryVaultRecord
import com.example.firebase.FirestoreAdminRepository
import com.example.security.SecurityUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

import com.example.data.LocalEmailUserRecord
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "AdminViewModel"
private const val MAX_FAILED_PIN_ATTEMPTS = 5
private const val PIN_LOCKOUT_SECONDS = 30

sealed interface CloudSyncState {
    data object Loading : CloudSyncState
    data object Ready : CloudSyncState
    data class Error(val message: String) : CloudSyncState
}

sealed interface AdminLinkPreviewState {
    data object Idle : AdminLinkPreviewState
    data object Loading : AdminLinkPreviewState
    data class Ready(val pack: ScrapedStickerPack) : AdminLinkPreviewState
    data class Error(val message: String) : AdminLinkPreviewState
}

data class ManagedUserItem(
    val id: String,
    val displayName: String,
    val email: String,
    val authProvider: String, // "Google" or "Email"
    val photoUrl: String = "",
    val whatsappExportsCount: Int = 0,
    val customStickersCount: Int = 0,
    val savedPacksCount: Int = 0,
    val ticketCount: Int = 0,
    val createdAtMillis: Long = 0L,
    val lastLoginAtMillis: Long = 0L,
    val hasActiveResetToken: Boolean = false,
    val passwordHashMethod: String = "PBKDF2-HMAC-SHA256",
    val recoveryStatus: String = "ACTIVE",
    val resetCount: Int = 0,
    val resetTokenExpiresAtMillis: Long = 0L,
    val notes: String = "",
    val savedInCloudVault: Boolean = false
)

data class AdminResetEmailLaunch(
    val email: String,
    val displayName: String,
    val resetCode: String,
    val resetDeepLink: String,
    val webResetLink: String,
    val firebaseResetTriggered: Boolean,
    val syncedToCloudVault: Boolean = false
)

/**
 * Dedicated AdminViewModel powering the Scaffold-based Admin Panel.
 * Coordinates both Cloud Firestore and local Room offline storage,
 * strictly gated behind PBKDF2-verified Admin PIN + auto Session Out when closed or idle.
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

    private val _cloudUsers = MutableStateFlow<List<CloudUserProfile>>(emptyList())
    val cloudUsers: StateFlow<List<CloudUserProfile>> = _cloudUsers.asStateFlow()

    private val _cloudRecoveryVault = MutableStateFlow<List<CloudUserRecoveryVaultRecord>>(emptyList())

    private val localEmailUsers: StateFlow<List<LocalEmailUserRecord>> = preferences.observeLocalEmailAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allManagedUsers: StateFlow<List<ManagedUserItem>> = combine(
        _cloudUsers,
        _cloudRecoveryVault,
        localEmailUsers,
        localTickets,
        settings
    ) { cloudList, vaultList, emailList, tickets, appSettings ->
        val now = System.currentTimeMillis()
        val ticketsByEmail = tickets
            .filter { it.userEmail.isNotBlank() }
            .groupingBy { it.userEmail.trim().lowercase() }
            .eachCount()

        val mergedByKey = LinkedHashMap<String, ManagedUserItem>()

        cloudList.forEach { cu ->
            val key = cu.email.trim().lowercase().ifBlank { cu.userId }
            val createdMs = cu.createdAt?.toDate()?.time ?: 0L
            val lastMs = cu.lastLoginAt?.toDate()?.time ?: createdMs
            mergedByKey[key] = ManagedUserItem(
                id = cu.userId.ifBlank { cu.id },
                displayName = cu.displayName.ifBlank { cu.email.substringBefore("@").ifBlank { "SigmaOG User" } },
                email = cu.email.trim(),
                authProvider = "Google",
                photoUrl = cu.photoUrl,
                whatsappExportsCount = cu.whatsappExportsCount,
                customStickersCount = cu.customStickersCount,
                savedPacksCount = cu.savedPacksCount,
                ticketCount = ticketsByEmail[cu.email.trim().lowercase()] ?: 0,
                createdAtMillis = createdMs,
                lastLoginAtMillis = lastMs,
                passwordHashMethod = "GOOGLE_OAUTH",
                recoveryStatus = "ACTIVE"
            )
        }

        emailList.forEach { lu ->
            val key = lu.email.trim().lowercase()
            val existing = mergedByKey[key]
            val method = if (lu.hasPasswordHash) "PBKDF2-HMAC-SHA256" else "RESET_REQUIRED"
            if (existing == null) {
                val isActiveLocal = appSettings.activeLocalUserEmail.equals(key, ignoreCase = true)
                mergedByKey[key] = ManagedUserItem(
                    id = "email_${SecurityUtils.sha256ShortId(key)}",
                    displayName = lu.username.ifBlank { key.substringBefore("@") },
                    email = key,
                    authProvider = "Email",
                    whatsappExportsCount = if (isActiveLocal) appSettings.totalWhatsAppExports else 0,
                    customStickersCount = if (isActiveLocal) appSettings.totalStickersEdited else 0,
                    savedPacksCount = 0,
                    ticketCount = ticketsByEmail[key] ?: 0,
                    createdAtMillis = lu.createdAtMillis,
                    lastLoginAtMillis = lu.lastLoginAtMillis,
                    hasActiveResetToken = lu.hasActiveResetToken,
                    passwordHashMethod = method,
                    recoveryStatus = lu.recoveryStatus,
                    resetCount = lu.resetCount,
                    resetTokenExpiresAtMillis = lu.resetTokenExpiresAtMillis,
                    notes = lu.notes
                )
            } else {
                mergedByKey[key] = existing.copy(
                    displayName = lu.username.takeIf { it.isNotBlank() } ?: existing.displayName,
                    hasActiveResetToken = lu.hasActiveResetToken,
                    passwordHashMethod = if (lu.hasPasswordHash) "PBKDF2-HMAC-SHA256" else existing.passwordHashMethod,
                    recoveryStatus = if (lu.hasActiveResetToken) "RESET_PENDING" else lu.recoveryStatus,
                    resetCount = maxOf(existing.resetCount, lu.resetCount),
                    resetTokenExpiresAtMillis = maxOf(existing.resetTokenExpiresAtMillis, lu.resetTokenExpiresAtMillis),
                    notes = lu.notes.ifBlank { existing.notes }
                )
            }
        }

        // Merge Admin Cloud Recovery Vault records (authoritative hashed recovery status & admin notes)
        vaultList.forEach { vr ->
            val key = vr.email.trim().lowercase()
            if (key.isBlank()) return@forEach
            val vaultActiveToken = vr.recoveryTokenHash.isNotBlank() && vr.recoveryTokenExpiresAt > now
            val vaultCreatedMs = vr.createdAt?.toDate()?.time ?: 0L
            val vaultUpdatedMs = vr.updatedAt?.toDate()?.time ?: vaultCreatedMs
            val existing = mergedByKey[key]
            if (existing == null) {
                mergedByKey[key] = ManagedUserItem(
                    id = vr.id.ifBlank { "usr_${SecurityUtils.sha256ShortId(key)}" },
                    displayName = vr.username.ifBlank { key.substringBefore("@") },
                    email = key,
                    authProvider = vr.authProvider.ifBlank { "Email" },
                    ticketCount = ticketsByEmail[key] ?: 0,
                    createdAtMillis = vaultCreatedMs,
                    lastLoginAtMillis = vaultUpdatedMs,
                    hasActiveResetToken = vaultActiveToken,
                    passwordHashMethod = vr.passwordHashMethod.ifBlank { "PBKDF2-HMAC-SHA256" },
                    recoveryStatus = if (vaultActiveToken) "RESET_PENDING" else vr.recoveryStatus.ifBlank { "ACTIVE" },
                    resetCount = vr.resetCount,
                    resetTokenExpiresAtMillis = if (vaultActiveToken) vr.recoveryTokenExpiresAt else 0L,
                    notes = vr.notes,
                    savedInCloudVault = true
                )
            } else {
                mergedByKey[key] = existing.copy(
                    displayName = vr.username.takeIf { it.isNotBlank() } ?: existing.displayName,
                    authProvider = vr.authProvider.takeIf { it.isNotBlank() } ?: existing.authProvider,
                    hasActiveResetToken = existing.hasActiveResetToken || vaultActiveToken,
                    passwordHashMethod = vr.passwordHashMethod.takeIf { it.isNotBlank() } ?: existing.passwordHashMethod,
                    recoveryStatus = when {
                        existing.hasActiveResetToken || vaultActiveToken -> "RESET_PENDING"
                        vr.recoveryStatus.isNotBlank() -> vr.recoveryStatus
                        else -> existing.recoveryStatus
                    },
                    resetCount = maxOf(existing.resetCount, vr.resetCount),
                    resetTokenExpiresAtMillis = maxOf(existing.resetTokenExpiresAtMillis, if (vaultActiveToken) vr.recoveryTokenExpiresAt else 0L),
                    notes = vr.notes.ifBlank { existing.notes },
                    savedInCloudVault = true
                )
            }
        }

        // Also ensure current signed-in Firebase user appears even if offline
        val currentFb = FirebaseAuth.getInstance().currentUser
        val currentFbEmail = currentFb?.email?.trim()?.lowercase().orEmpty()
        if (currentFb != null && currentFbEmail.isNotBlank() && !mergedByKey.containsKey(currentFbEmail)) {
            mergedByKey[currentFbEmail] = ManagedUserItem(
                id = currentFb.uid,
                displayName = currentFb.displayName?.takeIf { it.isNotBlank() }
                    ?: currentFbEmail.substringBefore("@"),
                email = currentFbEmail,
                authProvider = "Google",
                photoUrl = currentFb.photoUrl?.toString().orEmpty(),
                whatsappExportsCount = appSettings.totalWhatsAppExports,
                customStickersCount = appSettings.totalStickersEdited,
                savedPacksCount = allLocalPacks.value.count { it.pack.isDownloadedOffline },
                ticketCount = ticketsByEmail[currentFbEmail] ?: 0,
                createdAtMillis = currentFb.metadata?.creationTimestamp ?: 0L,
                lastLoginAtMillis = currentFb.metadata?.lastSignInTimestamp ?: System.currentTimeMillis(),
                passwordHashMethod = "GOOGLE_OAUTH",
                recoveryStatus = "ACTIVE"
            )
        }

        mergedByKey.values.sortedByDescending { it.lastLoginAtMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _pendingResetEmailLaunch = MutableStateFlow<AdminResetEmailLaunch?>(null)
    val pendingResetEmailLaunch: StateFlow<AdminResetEmailLaunch?> = _pendingResetEmailLaunch.asStateFlow()

    private val _cloudDailyDrops = MutableStateFlow<List<CloudDailyDrop>>(emptyList())
    val cloudDailyDrops: StateFlow<List<CloudDailyDrop>> = _cloudDailyDrops.asStateFlow()

    private val _cloudReleaseConfig = MutableStateFlow<CloudAppReleaseConfig?>(null)
    val cloudReleaseConfig: StateFlow<CloudAppReleaseConfig?> = _cloudReleaseConfig.asStateFlow()

    val apiFailoverSummary = ResilientApiManager.summary

    // Hidden Admin-only performance monitoring telemetry (never exposed in regular user screens)
    val downloadPerfSnapshot: StateFlow<DownloadPerformanceSnapshot> = DownloadPerformanceMonitor.snapshot

    fun resetDownloadPerformanceMetrics() {
        DownloadPerformanceMonitor.reset()
        _statusMessage.value = "Download performance telemetry reset."
    }

    private val _isRunningAutoJob = MutableStateFlow(false)
    val isRunningAutoJob: StateFlow<Boolean> = _isRunningAutoJob.asStateFlow()

    private val _linkPreviewState = MutableStateFlow<AdminLinkPreviewState>(AdminLinkPreviewState.Idle)
    val linkPreviewState: StateFlow<AdminLinkPreviewState> = _linkPreviewState.asStateFlow()

    private val _isPublishingLinkPack = MutableStateFlow(false)
    val isPublishingLinkPack: StateFlow<Boolean> = _isPublishingLinkPack.asStateFlow()

    private val _isUploadingPhotos = MutableStateFlow(false)
    val isUploadingPhotos: StateFlow<Boolean> = _isUploadingPhotos.asStateFlow()

    private val _cloudSyncState = MutableStateFlow<CloudSyncState>(CloudSyncState.Loading)
    val cloudSyncState: StateFlow<CloudSyncState> = _cloudSyncState.asStateFlow()

    private val _isAdminVerified = MutableStateFlow(false)
    val isAdminVerified: StateFlow<Boolean> = _isAdminVerified.asStateFlow()

    // Always starts locked on launch and after app close — requires Admin PIN every session
    private val _isPasscodeUnlocked = MutableStateFlow(false)
    val isPasscodeUnlocked: StateFlow<Boolean> = _isPasscodeUnlocked.asStateFlow()

    private val _isVerifyingPin = MutableStateFlow(false)
    val isVerifyingPin: StateFlow<Boolean> = _isVerifyingPin.asStateFlow()

    private val _pinErrorMessage = MutableStateFlow<String?>(null)
    val pinErrorMessage: StateFlow<String?> = _pinErrorMessage.asStateFlow()

    private val _failedPinAttempts = MutableStateFlow(0)
    val failedPinAttempts: StateFlow<Int> = _failedPinAttempts.asStateFlow()

    private val _lockoutRemainingSeconds = MutableStateFlow(0)
    val lockoutRemainingSeconds: StateFlow<Int> = _lockoutRemainingSeconds.asStateFlow()

    private val _sessionRemainingSeconds = MutableStateFlow(300)
    val sessionRemainingSeconds: StateFlow<Int> = _sessionRemainingSeconds.asStateFlow()

    private val _sessionExpiredNotice = MutableStateFlow<String?>(null)
    val sessionExpiredNotice: StateFlow<String?> = _sessionExpiredNotice.asStateFlow()

    private val _adminEmail = MutableStateFlow(FirebaseAuth.getInstance().currentUser?.email.orEmpty())
    val adminEmail: StateFlow<String> = _adminEmail.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var sessionTimerJob: Job? = null
    private var lockoutTimerJob: Job? = null
    private var lastActivityElapsedMs: Long = 0L
    private var activeTimeoutSeconds: Int = 300

    init {
        viewModelScope.launch {
            val verified = cloudRepo.checkIsAdmin()
            _isAdminVerified.value = verified
            if (FirebaseAuth.getInstance().currentUser != null) {
                observeCloudCollections(verified)
            } else {
                _cloudSyncState.value = CloudSyncState.Ready
            }
        }
        viewModelScope.launch {
            preferences.settingsFlow.collect { appSettings ->
                val firebaseEmail = FirebaseAuth.getInstance().currentUser?.email.orEmpty()
                _adminEmail.value = firebaseEmail.ifBlank { appSettings.activeLocalUserEmail }
            }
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
                    localRepo.syncCloudTicketsToLocal(tickets)
                }
        }

        if (isAdmin) {
            viewModelScope.launch {
                cloudRepo.observeAllUsersForAdmin()
                    .catch { error ->
                        if (error is CancellationException) throw error
                        Log.w(TAG, "Cloud users stream warning: ${error.message}")
                    }
                    .collect { users ->
                        _cloudUsers.value = users
                    }
            }
            viewModelScope.launch {
                cloudRepo.observeRecoveryVaultForAdmin()
                    .catch { error ->
                        if (error is CancellationException) throw error
                        Log.w(TAG, "Cloud recovery vault stream warning: ${error.message}")
                    }
                    .collect { vaultRecords ->
                        _cloudRecoveryVault.value = vaultRecords
                    }
            }
        }

        viewModelScope.launch {
            cloudRepo.observeDailyDrops(isAdminMode = isAdmin)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Cloud daily drops stream warning: ${error.message}")
                }
                .collect { drops ->
                    _cloudDailyDrops.value = drops
                }
        }

        viewModelScope.launch {
            cloudRepo.observeAppReleaseConfig()
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Cloud app release config warning: ${error.message}")
                }
                .collect { cfg ->
                    _cloudReleaseConfig.value = cfg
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

    // --- Admin Security (PBKDF2 PIN Lock + App-Close Auto Session Out + Inactivity Timeout) ---

    fun unlockWithPin(enteredPin: String) {
        if (_isVerifyingPin.value) return
        if (_lockoutRemainingSeconds.value > 0) {
            _pinErrorMessage.value = "Too many wrong attempts. Wait ${_lockoutRemainingSeconds.value}s."
            return
        }
        val clean = enteredPin.trim()
        if (clean.length < 4) {
            _pinErrorMessage.value = "Enter your Admin PIN."
            return
        }

        _isVerifyingPin.value = true
        _pinErrorMessage.value = null
        viewModelScope.launch {
            val s = settings.value
            val ok = withContext(Dispatchers.Default) {
                SecurityUtils.verifyAdminPin(
                    enteredPin = clean,
                    customSaltBase64 = s.adminPasscodeSalt,
                    customHashBase64 = s.adminPasscodeHash
                )
            }
            _isVerifyingPin.value = false
            if (ok) {
                _failedPinAttempts.value = 0
                _pinErrorMessage.value = null
                _sessionExpiredNotice.value = null
                _isPasscodeUnlocked.value = true
                startOrResetSessionTimer()
                _statusMessage.value = "Admin Panel unlocked. Auto session-out active."
            } else {
                val nextAttempts = _failedPinAttempts.value + 1
                _failedPinAttempts.value = nextAttempts
                if (nextAttempts >= MAX_FAILED_PIN_ATTEMPTS) {
                    startLockoutCooldown()
                    _pinErrorMessage.value = "PIN locked for ${PIN_LOCKOUT_SECONDS}s after $MAX_FAILED_PIN_ATTEMPTS wrong tries."
                } else {
                    val left = MAX_FAILED_PIN_ATTEMPTS - nextAttempts
                    _pinErrorMessage.value = "Incorrect Admin PIN ($left attempt${if (left == 1) "" else "s"} left)."
                }
            }
        }
    }

    fun claimOrUpdatePasscode(newPin: String) {
        val clean = newPin.trim()
        if (clean.length < 4 || clean.length > 16 || !clean.all { it.isDigit() }) {
            _statusMessage.value = "Admin PIN must be 4–16 digits."
            return
        }
        viewModelScope.launch {
            withContext(Dispatchers.Default) {
                val salt = SecurityUtils.generateSaltBase64()
                val hash = SecurityUtils.hashPasscode(clean, salt)
                preferences.saveAdminPasscodeHash(salt, hash)
            }
            recordAdminActivity()
            _statusMessage.value = "Admin PIN updated and securely hashed."
        }
    }

    fun resetToDefaultPin() {
        viewModelScope.launch {
            preferences.resetAdminPasscodeToDefault()
            recordAdminActivity()
            _statusMessage.value = "Restored default Admin PIN."
        }
    }

    fun updateSessionTimeoutSeconds(seconds: Int) {
        viewModelScope.launch {
            preferences.setAdminSessionTimeoutSeconds(seconds)
            if (_isPasscodeUnlocked.value) {
                startOrResetSessionTimer(seconds)
            }
            _statusMessage.value = "Admin auto session-out set to ${seconds / 60} min."
        }
    }

    fun recordAdminActivity() {
        if (!_isPasscodeUnlocked.value) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastActivityElapsedMs < 1_500L) return
        startOrResetSessionTimer()
    }

    /**
     * Checks wall-clock elapsed idle time (e.g. on ON_RESUME after device sleep).
     * Immediately locks the Admin Panel if the 5-minute idle limit has elapsed.
     */
    fun checkIdleExpirationNow() {
        if (!_isPasscodeUnlocked.value) return
        val elapsedSeconds = ((SystemClock.elapsedRealtime() - lastActivityElapsedMs) / 1_000L).toInt()
        if (elapsedSeconds >= activeTimeoutSeconds) {
            sessionTimerJob?.cancel()
            _isPasscodeUnlocked.value = false
            _sessionRemainingSeconds.value = 0
            _sessionExpiredNotice.value =
                "Session Out: Admin panel remained idle for ${activeTimeoutSeconds / 60} min. Re-enter Admin PIN to unlock."
            _statusMessage.value = "Admin session timed out after inactivity."
        } else {
            _sessionRemainingSeconds.value = (activeTimeoutSeconds - elapsedSeconds).coerceAtLeast(0)
        }
    }

    /**
     * Triggered automatically via Lifecycle.Event.ON_STOP when the app is closed or backgrounded.
     * Immediately expires the Admin session so returning to the app always requires PIN re-entry.
     */
    fun onAppBackgroundedOrClosed() {
        if (_isPasscodeUnlocked.value) {
            sessionTimerJob?.cancel()
            _isPasscodeUnlocked.value = false
            _sessionRemainingSeconds.value = 0
            _sessionExpiredNotice.value =
                "Session Out: App was closed or backgrounded. Enter Admin PIN to unlock again."
        }
    }

    /**
     * Explicit Admin Session Out request from the top bar or Security tab.
     */
    fun requestSessionOut(reason: String = "Admin session ended securely. Enter PIN to re-enter.") {
        sessionTimerJob?.cancel()
        _isPasscodeUnlocked.value = false
        _sessionRemainingSeconds.value = 0
        _sessionExpiredNotice.value = reason
        _statusMessage.value = "Admin session signed out & locked."
    }

    fun lockSession() {
        requestSessionOut("Admin panel locked. Enter PIN to unlock.")
    }

    private fun startOrResetSessionTimer(overrideSeconds: Int? = null) {
        sessionTimerJob?.cancel()
        val totalSeconds = (overrideSeconds ?: settings.value.adminSessionTimeoutSeconds).coerceIn(60, 1800)
        activeTimeoutSeconds = totalSeconds
        lastActivityElapsedMs = SystemClock.elapsedRealtime()
        _sessionRemainingSeconds.value = totalSeconds

        sessionTimerJob = viewModelScope.launch {
            while (_isPasscodeUnlocked.value) {
                val elapsedSeconds = ((SystemClock.elapsedRealtime() - lastActivityElapsedMs) / 1_000L).toInt()
                val remaining = (totalSeconds - elapsedSeconds).coerceAtLeast(0)
                _sessionRemainingSeconds.value = remaining
                if (remaining <= 0) {
                    _isPasscodeUnlocked.value = false
                    _sessionExpiredNotice.value =
                        "Session Out: Admin panel remained idle for ${totalSeconds / 60} min. Re-enter Admin PIN to unlock."
                    _statusMessage.value = "Admin session timed out after inactivity."
                    break
                }
                delay(1_000L)
            }
        }
    }

    private fun startLockoutCooldown() {
        lockoutTimerJob?.cancel()
        _lockoutRemainingSeconds.value = PIN_LOCKOUT_SECONDS
        lockoutTimerJob = viewModelScope.launch {
            var remaining = PIN_LOCKOUT_SECONDS
            while (remaining > 0) {
                delay(1_000L)
                remaining -= 1
                _lockoutRemainingSeconds.value = remaining
            }
            _failedPinAttempts.value = 0
            _pinErrorMessage.value = null
        }
    }

    override fun onCleared() {
        super.onCleared()
        sessionTimerJob?.cancel()
        lockoutTimerJob?.cancel()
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

    // --- Admin Upload Photos -> Stickers & WhatsApp Sticker Share Link Importer ---

    fun uploadAdminPhotosAsStickers(
        uris: List<Uri>,
        targetPackId: String?,
        newPackName: String?,
        category: String
    ) {
        if (uris.isEmpty()) {
            _statusMessage.value = "Pick at least 1 photo to upload as stickers."
            return
        }
        if (_isUploadingPhotos.value) return
        recordAdminActivity()
        viewModelScope.launch {
            _isUploadingPhotos.value = true
            try {
                val (pack, addedCount) = localRepo.saveAdminUploadedPhotoStickers(
                    uris = uris,
                    targetPackId = targetPackId?.takeIf { it.isNotBlank() },
                    newPackName = newPackName?.takeIf { it.isNotBlank() },
                    category = category.ifBlank { "Admin Uploads" }
                )
                if (pack != null && addedCount > 0) {
                    _statusMessage.value =
                        "Uploaded $addedCount photo sticker(s) to '${pack.pack.name}' & updated All Stickers Mega Pack!"
                } else {
                    _statusMessage.value = "Could not process selected photos. Try JPG, PNG, or WebP images."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Admin photo sticker upload failed", e)
                _statusMessage.value = "Upload failed: ${e.localizedMessage ?: "Try again"}"
            } finally {
                _isUploadingPhotos.value = false
            }
        }
    }

    fun fetchStickerLinkPreview(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            _linkPreviewState.value = AdminLinkPreviewState.Error("Paste a WhatsApp sticker pack link first.")
            return
        }
        recordAdminActivity()
        viewModelScope.launch {
            _linkPreviewState.value = AdminLinkPreviewState.Loading
            try {
                val result = ExternalStickerSourcesEngine.fetchStickerPackFromShareUrl(trimmed)
                val scraped = result.getOrNull()
                if (scraped != null && scraped.stickerUrls.isNotEmpty()) {
                    _linkPreviewState.value = AdminLinkPreviewState.Ready(scraped)
                    _statusMessage.value = "Found ${scraped.stickerUrls.size} stickers in '${scraped.title}'! Review & publish below."
                } else {
                    _linkPreviewState.value = AdminLinkPreviewState.Error(
                        result.exceptionOrNull()?.localizedMessage
                            ?: "No stickers found at that link. Try a getstickerpack.com, sticker.ly, sigstick.com, or direct sticker page URL."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sticker link preview failed", e)
                _linkPreviewState.value = AdminLinkPreviewState.Error(
                    e.localizedMessage ?: "Failed to read stickers from link."
                )
            }
        }
    }

    fun clearLinkPreview() {
        _linkPreviewState.value = AdminLinkPreviewState.Idle
    }

    fun publishScrapedLinkPack(customTitle: String, customCategory: String) {
        val current = _linkPreviewState.value as? AdminLinkPreviewState.Ready ?: return
        if (_isPublishingLinkPack.value) return
        recordAdminActivity()
        viewModelScope.launch {
            _isPublishingLinkPack.value = true
            try {
                val scraped = current.pack
                val resolvedTitle = customTitle.trim().ifBlank { scraped.title }.take(56)
                val resolvedCategory = customCategory.trim().ifBlank { scraped.category }.take(32)
                val customizedPack = scraped.copy(
                    title = resolvedTitle,
                    category = resolvedCategory
                )

                val importedCount = ExternalStickerSourcesEngine.importScrapedPackIntoRepository(
                    pack = customizedPack,
                    repository = localRepo,
                    maxStickers = 30
                )

                var mirroredToCloud = false
                if (importedCount >= 3 && FirebaseAuth.getInstance().currentUser != null) {
                    val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    val arr = JSONArray()
                    customizedPack.stickerUrls.take(24).forEachIndexed { idx, imgUrl ->
                        if (imgUrl.startsWith("https://")) {
                            arr.put(
                                JSONObject().apply {
                                    put("captionTop", "")
                                    put("captionBottom", "")
                                    put("voiceText", "$resolvedTitle ${idx + 1}")
                                    put("emojis", "🔥,😂")
                                    put("sfxKey", "")
                                    put("accent", "#25D366")
                                    put("imageUrl", imgUrl)
                                    put("style", "CLEAN_BORDERLESS")
                                    put("anim", StickerAnimationStyle.BOUNCE.name)
                                    put("prompt", resolvedTitle)
                                }
                            )
                        }
                    }
                    if (arr.length() >= 3) {
                        mirroredToCloud = cloudRepo.publishDailyDrop(
                            dropId = customizedPack.packId.take(40),
                            packName = resolvedTitle,
                            publisher = "SigmaOG Admin Import",
                            category = resolvedCategory,
                            description = "Imported from ${customizedPack.sourceLabel} ($importedCount stickers)",
                            dropDate = todayKey,
                            heatScore = 96,
                            stickersJson = arr.toString(),
                            published = true
                        ).isSuccess
                    }
                }

                if (importedCount > 0) {
                    _linkPreviewState.value = AdminLinkPreviewState.Idle
                    val otaNote = if (mirroredToCloud) " & pushed OTA to all users!" else " & added to All Stickers Mega Pack!"
                    _statusMessage.value =
                        "Published '$resolvedTitle' ($importedCount stickers) ready for WhatsApp$otaNote"
                } else {
                    _statusMessage.value = "Could not download stickers from that link. Check connection & retry."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Publishing scraped link pack failed", e)
                _statusMessage.value = "Publish failed: ${e.localizedMessage ?: "Try again"}"
            } finally {
                _isPublishingLinkPack.value = false
            }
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

    // --- Support Tickets (Full Lifecycle: Open -> In Progress -> Replied -> Confirmed / Stopped / Cancelled) ---

    fun replySupportTicket(ticketId: String, reply: String, status: TicketStatus) {
        val cleanReply = reply.trim()
        val effectiveReply = when {
            cleanReply.isNotBlank() -> cleanReply
            status == TicketStatus.IN_PROGRESS -> "Your ticket is currently In Progress. SigmaOG Admin is reviewing your issue."
            status == TicketStatus.CONFIRMED -> "Confirmed & resolved by SigmaOG Admin."
            status == TicketStatus.STOPPED -> "Ticket processing paused/stopped by SigmaOG Admin."
            status == TicketStatus.CANCELLED -> "Ticket cancelled by SigmaOG Admin."
            else -> {
                _statusMessage.value = "Enter a reply message first."
                return
            }
        }
        recordAdminActivity()
        viewModelScope.launch {
            localRepo.replyToSupportTicket(ticketId, effectiveReply, status)
            if (_isAdminVerified.value) {
                cloudRepo.replyToTicket(ticketId, effectiveReply, status.name)
            }
            _statusMessage.value = "Ticket updated to '${status.label}' & synced to user!"
        }
    }

    fun deleteSupportTicket(ticketId: String) {
        recordAdminActivity()
        viewModelScope.launch {
            localRepo.deleteSupportTicket(ticketId)
            if (_isAdminVerified.value) {
                cloudRepo.deleteTicket(ticketId)
            }
            _statusMessage.value = "Support ticket deleted."
        }
    }

    // --- Admin User Directory & Secure Password Reset Link (Zero Plaintext Passwords) ---

    fun clearPendingResetEmailLaunch() {
        _pendingResetEmailLaunch.value = null
    }

    fun copyTextToClipboard(label: String, text: String) {
        val clipboard = appContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
        clipboard?.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
        _statusMessage.value = "$label copied!"
    }

    fun saveUserToSecureVault(
        email: String,
        username: String,
        authProvider: String,
        notes: String
    ) {
        val cleanEmail = email.trim().lowercase()
        if (!SecurityUtils.isValidEmail(cleanEmail)) {
            _statusMessage.value = "Enter a valid user email address."
            return
        }
        val cleanName = username.trim().ifBlank { cleanEmail.substringBefore("@") }.take(60)
        val safeProvider = if (authProvider.equals("Google", ignoreCase = true)) "Google" else "Email"
        val hashMethod = if (safeProvider == "Google") "GOOGLE_OAUTH" else "PBKDF2-HMAC-SHA256"
        recordAdminActivity()
        viewModelScope.launch {
            preferences.upsertAdminManagedUserProfile(
                email = cleanEmail,
                username = cleanName,
                notes = notes
            )
            val synced = if (_isAdminVerified.value) {
                cloudRepo.upsertRecoveryVaultProfile(
                    email = cleanEmail,
                    username = cleanName,
                    authProvider = safeProvider,
                    passwordHashMethod = hashMethod,
                    notes = notes
                ).isSuccess
            } else {
                false
            }
            _statusMessage.value = if (synced) {
                "Saved '$cleanName' ($cleanEmail) to Cloud & Local Secure Vault!"
            } else {
                "Saved '$cleanName' ($cleanEmail) to Local Secure Vault!"
            }
        }
    }

    fun sendPasswordResetLinkToUser(email: String, displayName: String) {
        val cleanEmail = email.trim().lowercase()
        if (!SecurityUtils.isValidEmail(cleanEmail)) {
            _statusMessage.value = "This user does not have a valid email address."
            return
        }
        recordAdminActivity()
        viewModelScope.launch {
            val matchedUser = allManagedUsers.value.firstOrNull { it.email.equals(cleanEmail, ignoreCase = true) }
            val resolvedName = displayName.trim().ifBlank {
                matchedUser?.displayName ?: cleanEmail.substringBefore("@")
            }
            val resolvedProvider = matchedUser?.authProvider ?: "Email"
            val resolvedHashMethod = matchedUser?.passwordHashMethod
                ?: if (resolvedProvider == "Google") "GOOGLE_OAUTH" else "PBKDF2-HMAC-SHA256"

            // 1. Trigger official Firebase Auth password reset email if account exists in Firebase Auth
            val firebaseSent = runCatching {
                FirebaseAuth.getInstance().sendPasswordResetEmail(cleanEmail).await()
                true
            }.getOrDefault(false)

            // 2. Issue a cryptographically random 1-time reset code (24h TTL, stored ONLY as SHA-256 hash)
            val (resetCode, tokenHash) = preferences.issueLocalPasswordResetTokenWithHash(cleanEmail)
            val expiresAtMillis = System.currentTimeMillis() + 24L * 60L * 60L * 1000L

            // 3. Mirror ONLY the SHA-256 recovery token hash + expiry to admin-only Cloud Firestore vault
            val cloudSynced = if (_isAdminVerified.value) {
                cloudRepo.recordRecoveryLinkIssuedInVault(
                    email = cleanEmail,
                    username = resolvedName,
                    authProvider = resolvedProvider,
                    passwordHashMethod = resolvedHashMethod,
                    tokenHash = tokenHash,
                    expiresAtMillis = expiresAtMillis
                ).isSuccess
            } else {
                false
            }

            val encodedEmail = URLEncoder.encode(cleanEmail, "UTF-8")
            val deepLink = "sigmaog://reset-password?email=$encodedEmail&token=$resetCode"
            val webLink = "https://sigmaog-wa-stickers.vercel.app/#reset?email=$encodedEmail&token=$resetCode"

            val clipboard = appContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("SigmaOG Password Reset Link", "$deepLink\nWeb: $webLink"))

            _pendingResetEmailLaunch.value = AdminResetEmailLaunch(
                email = cleanEmail,
                displayName = resolvedName,
                resetCode = resetCode,
                resetDeepLink = deepLink,
                webResetLink = webLink,
                firebaseResetTriggered = firebaseSent,
                syncedToCloudVault = cloudSynced
            )
            _statusMessage.value = when {
                firebaseSent && cloudSynced -> "Reset link sent via Firebase & SHA-256 hash synced to Cloud Vault!"
                cloudSynced -> "One-time recovery link generated & SHA-256 hash saved to Cloud Vault!"
                else -> "One-time reset link generated & copied for $cleanEmail!"
            }
        }
    }

    fun revokePasswordResetLink(email: String) {
        val cleanEmail = email.trim().lowercase()
        if (!SecurityUtils.isValidEmail(cleanEmail)) return
        recordAdminActivity()
        viewModelScope.launch {
            preferences.revokeLocalPasswordResetToken(cleanEmail)
            if (_isAdminVerified.value) {
                cloudRepo.revokeRecoveryTokenInVault(cleanEmail)
            }
            _statusMessage.value = "Active recovery link revoked for $cleanEmail."
        }
    }

    // --- Self-Healing API Failover, Auto-Sticker Generator & App Update Pull Controls ---

    fun runApiHealthCheckAndAutoSwitch() {
        if (_isRunningAutoJob.value) return
        recordAdminActivity()
        viewModelScope.launch {
            _isRunningAutoJob.value = true
            try {
                val healthyCount = RealMemeApiService().runFullApiHealthCheckAndAutoSwitch()
                _statusMessage.value = "API Health Check complete: $healthyCount/6 live feeds healthy & auto-failover armed!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = "API health check failed: ${e.localizedMessage ?: "Check connection"}"
            } finally {
                _isRunningAutoJob.value = false
            }
        }
    }

    fun triggerAutoCreateCustomPackNow() {
        if (_isRunningAutoJob.value) return
        recordAdminActivity()
        viewModelScope.launch {
            _isRunningAutoJob.value = true
            try {
                val result = AutoStickerEngine.runDailyAutoStickerDrop(
                    context = appContext,
                    repository = localRepo,
                    realMemeApi = RealMemeApiService(),
                    aiService = GeminiStickerService(),
                    cloudRepo = cloudRepo,
                    forceNow = true
                )
                val cloudSuffix = if (result.mirroredToCloud) " & pushed OTA to all users!" else ""
                _statusMessage.value = "${result.summaryMessage}$cloudSuffix"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = "Auto sticker generation warning: ${e.localizedMessage ?: "Retry"}"
            } finally {
                _isRunningAutoJob.value = false
            }
        }
    }

    fun publishAppUpdateRelease(
        versionCodeText: String,
        versionName: String,
        releaseNotes: String,
        downloadUrl: String,
        forceUpdate: Boolean
    ) {
        recordAdminActivity()
        val parsedCode = versionCodeText.trim().toIntOrNull()
        if (parsedCode == null || parsedCode < 1) {
            _statusMessage.value = "Enter a valid numeric Version Code (e.g., 2)."
            return
        }
        val cleanName = versionName.trim().ifBlank { "$parsedCode.0" }
        val validatedUrl = SecurityUtils.validateSafeHttpsUrl(downloadUrl)
            ?.takeIf { it.isNotBlank() }
        if (validatedUrl == null) {
            _statusMessage.value = "Enter a valid public https:// website or APK download link."
            return
        }
        viewModelScope.launch {
            _isRunningAutoJob.value = true
            try {
                val result = cloudRepo.publishAppReleaseConfig(
                    latestVersionCode = parsedCode,
                    latestVersionName = cleanName,
                    releaseNotes = releaseNotes.trim().ifBlank {
                        "New SigmaOG update available with fresh daily sticker packs and upgrades!"
                    },
                    downloadUrl = validatedUrl,
                    forceUpdate = forceUpdate
                )
                result.onSuccess {
                    _statusMessage.value = "Live Update Notice v$cleanName pushed! Users will see the download link automatically."
                }.onFailure { err ->
                    _statusMessage.value = "Update push requires signed-in Admin Google account (${err.localizedMessage ?: "Check auth"})."
                }
            } finally {
                _isRunningAutoJob.value = false
            }
        }
    }
}
