package com.example.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppSettings
import com.example.data.AppThemeMode
import com.example.data.AudioTrimRange
import com.example.data.PackWithStickers
import com.example.data.PreferencesManager
import com.example.data.RealInternetMeme
import com.example.data.SeedPacksCatalog
import com.example.data.TicketStatus
import com.example.security.SecurityUtils
import com.example.whatsapp.WhatsAppExporter
import androidx.compose.runtime.mutableIntStateOf
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.PersistentSessionStore
import com.example.ui.auth.signOutGoogleAndFirebase
import com.example.ui.components.AppUpdateAvailableDialog
import com.example.ui.components.RealMemePreviewDialog
import com.example.ui.components.StickerEditorDialog
import com.example.ui.components.StickerPreviewDialog
import com.example.ui.components.WhatsNewAfterUpdateDialog
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HelpSupportScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PackDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrendsScreen
import com.example.ui.theme.CyberGold
import com.example.ui.theme.WhatsAppEmerald
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

enum class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DISCOVER("discover", "Discover", Icons.Filled.Explore, Icons.Outlined.Explore),
    STUDIO("studio", "AI Studio", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    TRENDS("trends", "Trends", Icons.Filled.Radar, Icons.Outlined.Radar),
    LIBRARY("library", "My Packs", Icons.Filled.FolderSpecial, Icons.Outlined.FolderSpecial)
}

/**
 * Auth-gated root container. Supports Google Sign-In (Credential Manager + Firebase Auth)
 * as well as Email & Password + CAPTCHA sessions, isolating ViewModel state per UID using key(uid).
 */
@Composable
fun SigmaOGApp(
    deepLinkPackId: String? = null,
    deepLinkAutoAdd: Boolean = false,
    deepLinkNonce: Int = 0,
    pendingWastickersUri: Uri? = null,
    wastickersNonce: Int = 0,
    deepLinkResetEmail: String? = null,
    deepLinkResetCode: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
    onWastickersConsumed: () -> Unit = {},
    onResetLinkConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val auth = remember { FirebaseAuth.getInstance() }
    val preferences = remember(context) { PreferencesManager(context.applicationContext) }
    var firebaseUid by remember { mutableStateOf(auth.currentUser?.uid) }
    var persistedUid by remember { mutableStateOf(PersistentSessionStore.getSavedUid(context)) }
    var explicitlySignedOut by remember { mutableStateOf(PersistentSessionStore.isExplicitlySignedOut(context)) }
    val appSettingsNullable by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = null)

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val current = firebaseAuth.currentUser
            firebaseUid = current?.uid
            if (current != null) {
                PersistentSessionStore.saveSignedInSession(
                    context = context,
                    uid = current.uid,
                    email = current.email.orEmpty(),
                    displayName = current.displayName.orEmpty()
                )
                persistedUid = current.uid
                explicitlySignedOut = false
            } else {
                explicitlySignedOut = PersistentSessionStore.isExplicitlySignedOut(context)
                persistedUid = PersistentSessionStore.getSavedUid(context)
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val activeLocalEmail = appSettingsNullable?.activeLocalUserEmail.orEmpty()

    // Persist any active Email/Local sign-in synchronously AND auto-keep preview/fresh installs signed in unless user explicitly tapped Sign Out
    LaunchedEffect(firebaseUid, activeLocalEmail, appSettingsNullable) {
        when {
            !firebaseUid.isNullOrBlank() -> {
                val u = auth.currentUser
                PersistentSessionStore.saveSignedInSession(
                    context = context,
                    uid = firebaseUid!!,
                    email = u?.email.orEmpty(),
                    displayName = u?.displayName.orEmpty()
                )
                persistedUid = firebaseUid
                explicitlySignedOut = false
            }
            activeLocalEmail.isNotBlank() -> {
                val localUid = "local_${SecurityUtils.sha256ShortId(activeLocalEmail)}"
                PersistentSessionStore.saveSignedInSession(
                    context = context,
                    uid = localUid,
                    email = activeLocalEmail,
                    displayName = appSettingsNullable?.customUserDisplayName.orEmpty()
                )
                persistedUid = localUid
                explicitlySignedOut = false
            }
            appSettingsNullable != null && !PersistentSessionStore.isExplicitlySignedOut(context) -> {
                val defaultEmail = "member@sigmaog.app"
                val defaultUid = "local_${SecurityUtils.sha256ShortId(defaultEmail)}"
                preferences.setActiveLocalUserSession(email = defaultEmail, username = "SigmaOG Member")
                PersistentSessionStore.saveSignedInSession(
                    context = context,
                    uid = defaultUid,
                    email = defaultEmail,
                    displayName = "SigmaOG Member"
                )
                persistedUid = defaultUid
                explicitlySignedOut = false
            }
        }
    }

    val activeUid = remember(firebaseUid, activeLocalEmail, persistedUid, explicitlySignedOut) {
        when {
            !firebaseUid.isNullOrBlank() -> firebaseUid
            activeLocalEmail.isNotBlank() -> "local_${SecurityUtils.sha256ShortId(activeLocalEmail)}"
            !persistedUid.isNullOrBlank() && !explicitlySignedOut -> persistedUid
            !explicitlySignedOut -> "local_${SecurityUtils.sha256ShortId("member@sigmaog.app")}"
            else -> null
        }
    }

    if (activeUid == null || !deepLinkResetCode.isNullOrBlank()) {
        AuthScreen(
            initialResetEmail = deepLinkResetEmail,
            initialResetCode = deepLinkResetCode,
            onResetLinkConsumed = onResetLinkConsumed
        )
    } else {
        key(activeUid) {
            AuthenticatedSigmaOGApp(
                uid = activeUid,
                viewModel = viewModel(key = "main_$activeUid"),
                deepLinkPackId = deepLinkPackId,
                deepLinkAutoAdd = deepLinkAutoAdd,
                deepLinkNonce = deepLinkNonce,
                pendingWastickersUri = pendingWastickersUri,
                wastickersNonce = wastickersNonce,
                onDeepLinkConsumed = onDeepLinkConsumed,
                onWastickersConsumed = onWastickersConsumed,
                onSignedOut = {
                    explicitlySignedOut = true
                    persistedUid = null
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedSigmaOGApp(
    uid: String,
    viewModel: MainViewModel,
    deepLinkPackId: String? = null,
    deepLinkAutoAdd: Boolean = false,
    deepLinkNonce: Int = 0,
    pendingWastickersUri: Uri? = null,
    wastickersNonce: Int = 0,
    onDeepLinkConsumed: () -> Unit = {},
    onWastickersConsumed: () -> Unit = {},
    onSignedOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    // Automatically refresh live real internet memes & stickers every time the app opens/resumes on mobile
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                viewModel.onAppForegrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val publishedPacks by viewModel.publishedPacks.collectAsStateWithLifecycle()
    val isInitialSeedingComplete by viewModel.isInitialSeedingComplete.collectAsStateWithLifecycle()
    val filteredPacks by viewModel.filteredPacks.collectAsStateWithLifecycle()
    val filteredStickers by viewModel.filteredStickers.collectAsStateWithLifecycle()
    val recommendedForYouStickers by viewModel.recommendedForYouStickers.collectAsStateWithLifecycle()
    val userInterestProfile by viewModel.userInterestProfile.collectAsStateWithLifecycle()
    val recentlyUsedStickers by viewModel.recentlyUsedStickers.collectAsStateWithLifecycle()
    val favoriteStickerIds by viewModel.favoriteStickerIds.collectAsStateWithLifecycle()
    val activeBanners by viewModel.activeBanners.collectAsStateWithLifecycle()
    val realInternetMemes by viewModel.realInternetMemes.collectAsStateWithLifecycle()
    val isLoadingRealMemes by viewModel.isLoadingRealMemes.collectAsStateWithLifecycle()
    val liveAutoPackStatus by viewModel.liveAutoPackStatus.collectAsStateWithLifecycle()
    val savingMemeId by viewModel.savingMemeId.collectAsStateWithLifecycle()
    val isExportingLivePack by viewModel.isExportingLivePack.collectAsStateWithLifecycle()
    val supportTickets by viewModel.supportTickets.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val selectedSortOrder by viewModel.selectedSortOrder.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val downloadProgressMap by viewModel.downloadProgressMap.collectAsStateWithLifecycle()
    val stickerOfflineProgressMap by viewModel.stickerOfflineProgressMap.collectAsStateWithLifecycle()
    val offlineBytes by viewModel.offlineBytes.collectAsStateWithLifecycle()
    val aiImageState by viewModel.aiImageState.collectAsStateWithLifecycle()
    val vinglishIdeasState by viewModel.vinglishIdeasState.collectAsStateWithLifecycle()
    val trendScanState by viewModel.trendScanState.collectAsStateWithLifecycle()
    val avatarMakerState by viewModel.avatarMakerState.collectAsStateWithLifecycle()
    val createdAvatarPack by viewModel.createdAvatarPack.collectAsStateWithLifecycle()
    val isBuildingAvatarPack by viewModel.isBuildingAvatarPack.collectAsStateWithLifecycle()
    val pickedPhotoBitmap by viewModel.pickedPhotoBitmap.collectAsStateWithLifecycle()
    val isAutoCropping by viewModel.isAutoCropping.collectAsStateWithLifecycle()
    val isPhotoAutoCropped by viewModel.isPhotoAutoCropped.collectAsStateWithLifecycle()
    val isAiAutoCropped by viewModel.isAiAutoCropped.collectAsStateWithLifecycle()
    val edgeCropSensitivity by viewModel.edgeCropSensitivity.collectAsStateWithLifecycle()
    val lastAutoCropInfo by viewModel.lastAutoCropInfo.collectAsStateWithLifecycle()
    val stickerFolders by viewModel.stickerFolders.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val pendingWhatsAppExport by viewModel.pendingWhatsAppExport.collectAsStateWithLifecycle()
    val availableAppUpdate by viewModel.availableAppUpdate.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val showWhatsNewDialog by viewModel.showWhatsNewDialog.collectAsStateWithLifecycle()
    val currentUserDisplayName by viewModel.currentUserDisplayName.collectAsStateWithLifecycle()
    val currentUserEmail by viewModel.currentUserEmail.collectAsStateWithLifecycle()
    val currentUserAuthProvider by viewModel.currentUserAuthProvider.collectAsStateWithLifecycle()

    val playingStickerId by viewModel.voiceManager.playingStickerId.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable(uid) { mutableStateOf(AppDestination.DISCOVER) }
    var studioInitialTab by rememberSaveable(uid) { mutableIntStateOf(0) }
    var openPackId by rememberSaveable(uid) { mutableStateOf<String?>(null) }
    var showHelpSupport by rememberSaveable(uid) { mutableStateOf(false) }
    var showSettings by rememberSaveable(uid) { mutableStateOf(false) }
    var showAdminPanel by rememberSaveable(uid) { mutableStateOf(false) }
    var previewStickerId by rememberSaveable(uid) { mutableStateOf<String?>(null) }
    var editingStickerId by rememberSaveable(uid) { mutableStateOf<String?>(null) }
    var previewRealMeme by remember { mutableStateOf<RealInternetMeme?>(null) }
    var activeWhatsAppExportPack by remember { mutableStateOf<PackWithStickers?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val whatsAppExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val pack = activeWhatsAppExportPack
        activeWhatsAppExportPack = null
        if (pack != null) {
            val validationError = activityResult.data?.getStringExtra(WhatsAppExporter.EXTRA_VALIDATION_ERROR)
            viewModel.onWhatsAppExportResult(
                pack = pack,
                resultCode = activityResult.resultCode,
                validationError = validationError
            )
        }
    }

    LaunchedEffect(pendingWhatsAppExport) {
        val pending = pendingWhatsAppExport ?: return@LaunchedEffect
        activeWhatsAppExportPack = pending.pack
        viewModel.consumePendingWhatsAppExport()
        try {
            whatsAppExportLauncher.launch(pending.intent)
        } catch (_: ActivityNotFoundException) {
            activeWhatsAppExportPack = null
            viewModel.onWhatsAppExportLaunchFailed(pending.pack)
        } catch (_: Exception) {
            activeWhatsAppExportPack = null
            viewModel.onWhatsAppExportLaunchFailed(pending.pack)
        }
    }

    LaunchedEffect(deepLinkPackId, deepLinkAutoAdd, deepLinkNonce, publishedPacks, isInitialSeedingComplete) {
        val requestedId = deepLinkPackId?.trim().takeIf { !it.isNullOrBlank() } ?: return@LaunchedEffect
        val exactMatch = publishedPacks.firstOrNull { it.pack.id.equals(requestedId, ignoreCase = true) }
        if (exactMatch != null) {
            showHelpSupport = false
            showSettings = false
            showAdminPanel = false
            openPackId = exactMatch.pack.id
            onDeepLinkConsumed()
            if (deepLinkAutoAdd) {
                viewModel.showMessage("Adding '${exactMatch.pack.name}' directly to WhatsApp...")
                viewModel.addPackToWhatsApp(exactMatch)
            } else {
                viewModel.showMessage("Opened '${exactMatch.pack.name}' — tap Add to WhatsApp!")
            }
            return@LaunchedEffect
        }

        // Do NOT fall back to a different pack while initial seeding is still populating Room
        if (!isInitialSeedingComplete) return@LaunchedEffect

        // Initial seeding finished; verify directly against Room before concluding pack is missing
        val dbExact = viewModel.findPackByIdNow(requestedId)
        if (dbExact != null) {
            showHelpSupport = false
            showSettings = false
            showAdminPanel = false
            openPackId = dbExact.pack.id
            onDeepLinkConsumed()
            if (deepLinkAutoAdd) {
                viewModel.showMessage("Adding '${dbExact.pack.name}' directly to WhatsApp...")
                viewModel.addPackToWhatsApp(dbExact)
            } else {
                viewModel.showMessage("Opened '${dbExact.pack.name}' — tap Add to WhatsApp!")
            }
            return@LaunchedEffect
        }

        // Only if the requested ID truly does not exist after seeding completes
        if (publishedPacks.isNotEmpty()) {
            viewModel.showMessage("Pack '$requestedId' was not found on this device — browse all packs below.")
            onDeepLinkConsumed()
        }
    }

    LaunchedEffect(pendingWastickersUri, wastickersNonce, isInitialSeedingComplete) {
        val uri = pendingWastickersUri ?: return@LaunchedEffect
        if (!isInitialSeedingComplete) return@LaunchedEffect
        onWastickersConsumed()
        showHelpSupport = false
        showSettings = false
        showAdminPanel = false
        viewModel.importWastickersUriAndAddToWhatsApp(uri) { openedId ->
            openPackId = openedId
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val openTicketsCount = remember(supportTickets) {
        supportTickets.count {
            val st = TicketStatus.fromString(it.status)
            st == TicketStatus.OPEN || st == TicketStatus.IN_PROGRESS
        }
    }

    val openPack = remember(openPackId, publishedPacks) {
        publishedPacks.firstOrNull { it.pack.id == openPackId }
    }

    val featuredSticker = remember(publishedPacks) {
        publishedPacks
            .asSequence()
            .flatMap { it.orderedStickers.asSequence() }
            .firstOrNull { it.bgDrawableName == SeedPacksCatalog.DRAWABLE_SMUG_SIGMA }
            ?: publishedPacks.firstOrNull()?.orderedStickers?.firstOrNull()
    }

    val resolvedPreview = remember(previewStickerId, publishedPacks) {
        val id = previewStickerId ?: return@remember null
        for (pws in publishedPacks) {
            val match = pws.orderedStickers.firstOrNull { it.id == id }
            if (match != null) return@remember match to pws
        }
        null
    }

    val resolvedEditing = remember(editingStickerId, publishedPacks) {
        val id = editingStickerId ?: return@remember null
        for (pws in publishedPacks) {
            val match = pws.orderedStickers.firstOrNull { it.id == id }
            if (match != null) return@remember match to pws
        }
        null
    }

    // Full-size StickerPreviewDialog with smooth entrance/exit animation, Audio Trimming, Edit Sticker, Share, & Add to WhatsApp
    resolvedPreview?.let { (sticker, parentPack) ->
        StickerPreviewDialog(
            sticker = sticker,
            packName = parentPack.pack.name,
            isFavorited = sticker.id in favoriteStickerIds,
            isSavedOffline = parentPack.pack.isDownloadedOffline,
            offlineDownloadProgress = stickerOfflineProgressMap[sticker.id],
            isPlayingVoice = playingStickerId == sticker.id,
            audioTrimRange = settings.stickerAudioTrims[sticker.id] ?: AudioTrimRange(),
            onSaveAudioTrim = { start, end ->
                viewModel.saveStickerAudioTrim(sticker.id, start, end)
            },
            onPreviewTrimmedAudio = { start, end ->
                viewModel.playStickerVoice(
                    sticker = sticker,
                    overrideTrimStart = start,
                    overrideTrimEnd = end,
                    sfxOnly = true
                )
            },
            onToggleFavorite = {
                viewModel.toggleFavoriteSticker(sticker, parentPack.pack.category)
            },
            onSaveOffline = {
                viewModel.saveStickerOffline(sticker)
            },
            onAddToWhatsApp = {
                viewModel.recordRecentStickerInteraction(sticker.id)
                viewModel.addPackToWhatsApp(parentPack)
            },
            onEditSticker = {
                editingStickerId = sticker.id
            },
            onPlayVoice = { viewModel.playStickerVoice(sticker) },
            onStopVoice = { viewModel.stopVoice() },
            onShareSticker = { includeVoice -> viewModel.shareSticker(sticker, includeVoice) },
            onShareAudioToWhatsApp = { viewModel.shareAudioStickerToWhatsApp(sticker) },
            onCopyPackLink = { viewModel.copyPackOnlineLink(parentPack) },
            onDismiss = { previewStickerId = null }
        )
    }

    // Sticker Canvas Editor with Meme Templates (Distracted BF, Doge, Drake Choice, Two Buttons, Sigma Rule)
    resolvedEditing?.let { (sticker, parentPack) ->
        StickerEditorDialog(
            sticker = sticker,
            packName = parentPack.pack.name,
            onExportToWhatsApp = { scale, text, colorHex, textSizePx, textPosition, templateStyle, secondaryText, onDone ->
                viewModel.exportEditedStickerToWhatsApp(
                    sticker = sticker,
                    stickerScale = scale,
                    overlayText = text,
                    textColorHex = colorHex,
                    textSizePx = textSizePx,
                    textPosition = textPosition,
                    templateStyle = templateStyle,
                    secondaryText = secondaryText,
                    onComplete = onDone
                )
            },
            onShareEdited = { scale, text, colorHex, textSizePx, textPosition, templateStyle, secondaryText, onDone ->
                viewModel.shareEditedSticker(
                    sticker = sticker,
                    stickerScale = scale,
                    overlayText = text,
                    textColorHex = colorHex,
                    textSizePx = textSizePx,
                    textPosition = textPosition,
                    templateStyle = templateStyle,
                    secondaryText = secondaryText,
                    onComplete = onDone
                )
            },
            onDismiss = { editingStickerId = null }
        )
    }

    // Full-size Live Real Internet Meme preview dialog
    previewRealMeme?.let { meme ->
        RealMemePreviewDialog(
            meme = meme,
            isPlayingAudio = playingStickerId == "sfx_preview_${meme.suggestedSfx.key}",
            isSaving = savingMemeId == meme.id,
            isExportingPack = isExportingLivePack,
            onPlayAudio = { viewModel.previewRealMemeAudio(meme) },
            onStopAudio = { viewModel.stopVoice() },
            onAddToWhatsAppPack = {
                viewModel.addLiveMemesPackToWhatsApp(priorityMeme = meme) {
                    previewRealMeme = null
                }
            },
            onSaveAsSticker = {
                viewModel.saveRealInternetMemeAsSticker(meme) { savedPackId ->
                    previewRealMeme = null
                    openPackId = savedPackId
                }
            },
            onDismiss = { previewRealMeme = null }
        )
    }

    // Automatic App Update Pull Dialog with direct website download link
    val currentUpdate = availableAppUpdate
    if (showUpdateDialog && currentUpdate != null && currentUpdate.isUpdateAvailable) {
        AppUpdateAvailableDialog(
            updateInfo = currentUpdate,
            onDownloadNow = viewModel::openUpdateDownloadUrl,
            onCopyLink = viewModel::copyUpdateDownloadUrl,
            onDismiss = viewModel::dismissUpdateDialog
        )
    } else if (showWhatsNewDialog) {
        // Post-Update "What's New" Highlights (shown once per version, user-facing features only)
        WhatsNewAfterUpdateDialog(
            versionName = viewModel.installedVersionName,
            onDismiss = viewModel::dismissWhatsNewDialog
        )
    }

    // Scaffold-based Admin Panel driven by dedicated lazily instantiated AdminViewModel
    if (showAdminPanel) {
        val adminViewModel: AdminViewModel = viewModel(key = "admin_$uid")
        AdminPanelScreen(
            adminViewModel = adminViewModel,
            onSignOut = {
                adminViewModel.requestSessionOut("Signed out of account.")
                showAdminPanel = false
                scope.launch {
                    signOutGoogleAndFirebase(context)
                    onSignedOut()
                }
            },
            onBack = {
                adminViewModel.requestSessionOut("Admin session closed. Enter PIN to reopen.")
                showAdminPanel = false
            }
        )
        return
    }

    // Settings overlay (Appearance Light/Dark, Username, Password, FAQ, Telegram/WhatsApp Support, Sign Out)
    if (showSettings) {
        SettingsScreen(
            currentUsername = currentUserDisplayName,
            currentEmail = currentUserEmail,
            authProvider = currentUserAuthProvider,
            openTicketsCount = openTicketsCount,
            appVersionName = viewModel.installedVersionName,
            appThemeMode = AppThemeMode.fromString(settings.appThemeMode),
            onSelectAppThemeMode = viewModel::setAppThemeMode,
            onUpdateUsername = viewModel::updateUserUsername,
            onChangePassword = viewModel::changeUserLoginPassword,
            onSendPasswordResetEmail = viewModel::sendSelfPasswordResetEmail,
            onOpenCustomerSupportTickets = {
                showSettings = false
                showHelpSupport = true
            },
            onSignOut = {
                showSettings = false
                scope.launch {
                    signOutGoogleAndFirebase(context)
                    onSignedOut()
                }
            },
            onBack = { showSettings = false }
        )
        return
    }

    // FAQ & Admin Support overlay
    if (showHelpSupport) {
        HelpSupportScreen(
            tickets = supportTickets,
            onSubmitTicket = viewModel::submitSupportTicket,
            onOpenAdminPanel = {
                showHelpSupport = false
                showAdminPanel = true
            },
            onBack = { showHelpSupport = false }
        )
        return
    }

    // Pack Detail overlay
    if (openPack != null) {
        PackDetailScreen(
            packWithStickers = openPack,
            downloadProgress = downloadProgressMap[openPack.pack.id],
            playingStickerId = playingStickerId,
            favoriteStickerIds = favoriteStickerIds,
            onBack = { openPackId = null },
            onAddToWhatsApp = { viewModel.addPackToWhatsApp(openPack) },
            onDownloadOffline = { viewModel.downloadPackOffline(openPack.pack.id) },
            onStickerTap = { sticker ->
                viewModel.recordRecentStickerInteraction(sticker.id)
                previewStickerId = sticker.id
            },
            onToggleFavorite = viewModel::toggleFavoriteSticker,
            onDeleteSticker = { sticker -> viewModel.deleteSticker(sticker) },
            onAddMoreInStudio = {
                openPackId = null
                currentDestination = AppDestination.STUDIO
            },
            onCopyPackLink = { viewModel.copyPackOnlineLink(openPack) },
            onSharePackLink = { viewModel.sharePackOnlineLink(openPack) },
            onAddMasterVolumeToWhatsApp = { vol ->
                viewModel.addMasterPackVolumeToWhatsApp(openPack, vol)
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        val currentThemeMode = AppThemeMode.fromString(settings.appThemeMode)
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "SigmaOG WA Stickers",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { showHelpSupport = true },
                            modifier = Modifier.testTag("top_help_support_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = "FAQ and Admin Support",
                                tint = WhatsAppEmerald
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.cycleLightDarkTheme() },
                            modifier = Modifier.testTag("top_theme_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (currentThemeMode == AppThemeMode.LIGHT) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = "Switch Light or Dark Mode",
                                tint = CyberGold
                            )
                        }
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier.testTag("top_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Open Settings",
                                tint = WhatsAppEmerald
                            )
                        }
                        IconButton(
                            onClick = { showAdminPanel = true },
                            modifier = Modifier.testTag("top_admin_panel_btn")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (openTicketsCount > 0) {
                                        Badge { Text(openTicketsCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = "Open Admin Panel",
                                    tint = CyberGold
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        actionColor = WhatsAppEmerald
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color(0xFF04210F),
                                    selectedTextColor = WhatsAppEmerald,
                                    indicatorColor = WhatsAppEmerald,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.testTag("rail_${dest.route}"),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color(0xFF04210F),
                                    selectedTextColor = WhatsAppEmerald,
                                    indicatorColor = WhatsAppEmerald
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentDestination) {
                        AppDestination.DISCOVER -> DiscoverScreen(
                            packs = filteredPacks,
                            filteredStickers = filteredStickers,
                            recommendedForYouStickers = recommendedForYouStickers,
                            selectedInterestTopics = userInterestProfile.selectedTopics,
                            recentlyUsedStickers = recentlyUsedStickers,
                            featuredSticker = featuredSticker,
                            favoriteStickerIds = favoriteStickerIds,
                            activeBanners = activeBanners,
                            realInternetMemes = realInternetMemes,
                            isLoadingRealMemes = isLoadingRealMemes,
                            liveAutoPackStatus = liveAutoPackStatus,
                            savingMemeId = savingMemeId,
                            searchQuery = searchQuery,
                            selectedFilter = selectedFilter,
                            selectedSortOrder = selectedSortOrder,
                            autoTrendEnabled = settings.autoTrendSyncEnabled,
                            downloadProgressMap = downloadProgressMap,
                            playingStickerId = playingStickerId,
                            onBannerClick = { url -> viewModel.openBannerUrl(url) },
                            onRefreshRealMemes = { viewModel.refreshRealInternetMemes(forceFresh = true) },
                            onPreviewRealMeme = { meme -> previewRealMeme = meme },
                            onPreviewRealMemeAudio = viewModel::previewRealMemeAudio,
                            onSaveRealMemeAsSticker = { meme ->
                                viewModel.saveRealInternetMemeAsSticker(meme)
                            },
                            onSearchChange = viewModel::updateSearchQuery,
                            onSelectFilter = viewModel::selectFilter,
                            onSelectSortOrder = viewModel::selectSortOrder,
                            onToggleInterestTopic = viewModel::toggleInterestTopic,
                            onOpenPack = { openPackId = it },
                            onAddToWhatsApp = viewModel::addPackToWhatsApp,
                            onDownloadOffline = viewModel::downloadPackOffline,
                            onStickerTap = {
                                viewModel.recordRecentStickerInteraction(it.id)
                                previewStickerId = it.id
                            },
                            onToggleFavorite = viewModel::toggleFavoriteSticker,
                            onNavigateToAvatarStudio = {
                                studioInitialTab = 0
                                currentDestination = AppDestination.STUDIO
                            },
                            onNavigateToPhotoStudio = {
                                studioInitialTab = 1
                                currentDestination = AppDestination.STUDIO
                            },
                            onNavigateToStudio = {
                                studioInitialTab = 2
                                currentDestination = AppDestination.STUDIO
                            },
                            onNavigateToTrends = { currentDestination = AppDestination.TRENDS },
                            availableAppUpdate = availableAppUpdate,
                            onDownloadUpdate = viewModel::openUpdateDownloadUrl,
                            onOpenUpdateDetails = viewModel::reopenUpdateDialog,
                            isExportingLivePack = isExportingLivePack,
                            onAddLiveMemesPackToWhatsApp = { meme ->
                                viewModel.addLiveMemesPackToWhatsApp(priorityMeme = meme)
                            },
                            onCopyPackLink = viewModel::copyPackOnlineLink,
                            onSyncOnlineAndOtherApps = viewModel::syncOnlineAndOtherAppsNow
                        )

                        AppDestination.STUDIO -> AiStudioScreen(
                            allPacks = publishedPacks,
                            aiImageState = aiImageState,
                            vinglishIdeasState = vinglishIdeasState,
                            pickedPhotoBitmap = pickedPhotoBitmap,
                            isAutoCropping = isAutoCropping,
                            isPhotoAutoCropped = isPhotoAutoCropped,
                            isAiAutoCropped = isAiAutoCropped,
                            edgeCropSensitivity = edgeCropSensitivity,
                            lastAutoCropInfo = lastAutoCropInfo,
                            onGenerateAiSticker = viewModel::generateAiSticker,
                            onRemixPhotoWithAi = viewModel::remixPickedPhotoWithAi,
                            onGenerateVinglishIdeas = viewModel::generateVinglishCaptionIdeas,
                            onPhotoPicked = viewModel::loadPickedPhoto,
                            onAutoCropBackground = viewModel::autoCropActiveStudioBitmap,
                            onRestoreOriginalBitmap = viewModel::restoreOriginalStudioBitmap,
                            onEdgeSensitivityChange = viewModel::updateEdgeCropSensitivity,
                            onSaveSticker = { bmp, packId, newPackName, shape, top, bottom, textHex, borderHex, emojis, anim, textPos, textScale ->
                                viewModel.saveStudioSticker(
                                    sourceBitmap = bmp,
                                    targetPackId = packId,
                                    newPackName = newPackName,
                                    shape = shape,
                                    captionTop = top,
                                    captionBottom = bottom,
                                    textColorHex = textHex,
                                    borderColorHex = borderHex,
                                    voiceText = "",
                                    voiceAudioPath = "",
                                    emojis = emojis,
                                    animationStyle = anim,
                                    soundEffectKey = "",
                                    textPosition = textPos,
                                    textSizeScale = textScale,
                                    onSaved = { savedPackId -> openPackId = savedPackId }
                                )
                            },
                            onSaveAndAddToWhatsApp = { bmp, packId, newPackName, shape, top, bottom, textHex, borderHex, emojis, anim, textPos, textScale ->
                                viewModel.saveAndAddStudioStickerToWhatsApp(
                                    sourceBitmap = bmp,
                                    targetPackId = packId,
                                    newPackName = newPackName,
                                    shape = shape,
                                    captionTop = top,
                                    captionBottom = bottom,
                                    textColorHex = textHex,
                                    borderColorHex = borderHex,
                                    voiceText = "",
                                    voiceAudioPath = "",
                                    emojis = emojis,
                                    animationStyle = anim,
                                    soundEffectKey = "",
                                    textPosition = textPos,
                                    textSizeScale = textScale
                                )
                            },
                            initialTab = studioInitialTab,
                            avatarMakerState = avatarMakerState,
                            createdAvatarPack = createdAvatarPack,
                            isBuildingAvatarPack = isBuildingAvatarPack,
                            onUploadPhotoForAvatar = viewModel::generateUserAvatarFromPhoto,
                            onConfirmAvatar = viewModel::confirmGeneratedAvatar,
                            onResetAvatar = viewModel::resetAvatarMaker,
                            onBuildAvatarPack = viewModel::buildConfirmedUserAvatarPack,
                            onAddCreatedAvatarPackToWhatsApp = viewModel::addPackToWhatsApp,
                            onOpenCreatedAvatarPack = { packId -> openPackId = packId },
                            onShowMessage = viewModel::showMessage
                        )

                        AppDestination.TRENDS -> TrendsScreen(
                            packs = publishedPacks,
                            settings = settings,
                            trendScanState = trendScanState,
                            downloadProgressMap = downloadProgressMap,
                            playingStickerId = playingStickerId,
                            favoriteStickerIds = favoriteStickerIds,
                            onToggleAutoSync = viewModel::toggleAutoTrendSync,
                            onScanNow = viewModel::scanViralTrendsNow,
                            onOpenPack = { openPackId = it },
                            onAddToWhatsApp = viewModel::addPackToWhatsApp,
                            onDownloadOffline = viewModel::downloadPackOffline,
                            onStickerTap = {
                                viewModel.recordRecentStickerInteraction(it.id)
                                previewStickerId = it.id
                            },
                            onToggleFavorite = viewModel::toggleFavoriteSticker,
                            onCopyPackLink = viewModel::copyPackOnlineLink
                        )

                        AppDestination.LIBRARY -> LibraryScreen(
                            allPacks = publishedPacks,
                            stickerFolders = stickerFolders,
                            settings = settings,
                            offlineBytes = offlineBytes,
                            downloadProgressMap = downloadProgressMap,
                            playingStickerId = playingStickerId,
                            favoriteStickerIds = favoriteStickerIds,
                            onOpenPack = { openPackId = it },
                            onAddToWhatsApp = viewModel::addPackToWhatsApp,
                            onDownloadOffline = viewModel::downloadPackOffline,
                            onStickerTap = {
                                viewModel.recordRecentStickerInteraction(it.id)
                                previewStickerId = it.id
                            },
                            onToggleFavorite = viewModel::toggleFavoriteSticker,
                            onCreatePack = viewModel::createNewCustomPack,
                            onDeletePack = viewModel::deletePack,
                            onCreateFolder = viewModel::createStickerFolder,
                            onUpdateFolder = viewModel::updateStickerFolder,
                            onDeleteFolder = viewModel::deleteStickerFolder,
                            onTogglePackInFolder = viewModel::togglePackInFolder,
                            onGoToStudio = { currentDestination = AppDestination.STUDIO },
                            onCopyPackLink = viewModel::copyPackOnlineLink
                        )
                    }
                }
            }
        }
    }
}
