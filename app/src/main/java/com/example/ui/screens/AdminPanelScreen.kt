package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.MemeSoundEffect
import com.example.data.ApiEndpointHealth
import com.example.data.ApiFailoverSummary
import com.example.data.AppUpdateChecker
import com.example.data.AppUpdateInfo
import com.example.data.BannerNetworkType
import com.example.data.SeedPacksCatalog
import com.example.data.StickerAnimationStyle
import com.example.data.SupportTicketEntity
import com.example.data.TicketStatus
import com.example.firebase.CloudAppReleaseConfig
import com.example.ui.AdminViewModel
import com.example.ui.CloudSyncState
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald

/**
 * Scaffold-based Admin Panel driven by dedicated AdminViewModel.
 * Provides Firestore-synced sticker pack management, live/hide visibility toggles,
 * real meme SFX selection, AutoCarouselBanner management, and user support inbox.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    adminViewModel: AdminViewModel,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val allPacks by adminViewModel.allLocalPacks.collectAsStateWithLifecycle()
    val allBanners by adminViewModel.allLocalBanners.collectAsStateWithLifecycle()
    val supportTickets by adminViewModel.localTickets.collectAsStateWithLifecycle()
    val settings by adminViewModel.settings.collectAsStateWithLifecycle()
    val isAdminVerified by adminViewModel.isAdminVerified.collectAsStateWithLifecycle()
    val isUnlocked by adminViewModel.isPasscodeUnlocked.collectAsStateWithLifecycle()
    val isVerifyingPin by adminViewModel.isVerifyingPin.collectAsStateWithLifecycle()
    val pinErrorMessage by adminViewModel.pinErrorMessage.collectAsStateWithLifecycle()
    val lockoutRemainingSeconds by adminViewModel.lockoutRemainingSeconds.collectAsStateWithLifecycle()
    val sessionRemainingSeconds by adminViewModel.sessionRemainingSeconds.collectAsStateWithLifecycle()
    val sessionExpiredNotice by adminViewModel.sessionExpiredNotice.collectAsStateWithLifecycle()
    val cloudSyncState by adminViewModel.cloudSyncState.collectAsStateWithLifecycle()
    val cloudPacks by adminViewModel.cloudPacks.collectAsStateWithLifecycle()
    val cloudUsers by adminViewModel.cloudUsers.collectAsStateWithLifecycle()
    val cloudDailyDrops by adminViewModel.cloudDailyDrops.collectAsStateWithLifecycle()
    val cloudReleaseConfig by adminViewModel.cloudReleaseConfig.collectAsStateWithLifecycle()
    val apiFailoverSummary by adminViewModel.apiFailoverSummary.collectAsStateWithLifecycle()
    val isRunningAutoJob by adminViewModel.isRunningAutoJob.collectAsStateWithLifecycle()
    val adminEmail by adminViewModel.adminEmail.collectAsStateWithLifecycle()
    val statusMessage by adminViewModel.statusMessage.collectAsStateWithLifecycle()

    // Automatically trigger Admin Session Out whenever the app is closed/backgrounded or resumes past the idle limit
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, adminViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> adminViewModel.onAppBackgroundedOrClosed()
                Lifecycle.Event.ON_RESUME -> adminViewModel.checkIdleExpirationNow()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            adminViewModel.clearStatusMessage()
        }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Stickers, 1=Banners, 2=Support, 3=Security
    var showCreatePackDialog by remember { mutableStateOf(false) }
    var showSessionOutDialog by remember { mutableStateOf(false) }
    var addStickerTargetPackId by remember { mutableStateOf<String?>(null) }
    var expandedPackId by rememberSaveable { mutableStateOf<String?>(null) }

    if (showSessionOutDialog) {
        AlertDialog(
            onDismissRequest = { showSessionOutDialog = false },
            containerColor = CarbonSurface,
            icon = {
                Icon(
                    imageVector = Icons.Default.PowerSettingsNew,
                    contentDescription = null,
                    tint = DangerRed
                )
            },
            title = { Text("Request Admin Session Out?", color = Color.White) },
            text = {
                Text(
                    text = "Ending this admin session will immediately lock all admin controls. You will need to re-enter your Admin PIN to unlock again.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSessionOutDialog = false
                        adminViewModel.requestSessionOut("Admin session signed out by request. Enter PIN to unlock.")
                    },
                    modifier = Modifier.testTag("confirm_admin_session_out_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Session Out & Lock")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSessionOutDialog = false
                        adminViewModel.requestSessionOut("Admin session closed securely.")
                        onBack()
                    }
                ) {
                    Text("Lock & Exit", color = CyberGold)
                }
            }
        )
    }

    if (showCreatePackDialog) {
        AdminCreatePackDialog(
            onDismiss = { showCreatePackDialog = false },
            onConfirm = { name, publisher, category, desc, live ->
                adminViewModel.recordAdminActivity()
                adminViewModel.createAdminPack(name, publisher, category, desc, live)
                showCreatePackDialog = false
            }
        )
    }

    addStickerTargetPackId?.let { packId ->
        AdminAddStickerDialog(
            onDismiss = { addStickerTargetPackId = null },
            onConfirm = { top, bottom, voice, emojis, accent, anim, sfx, bgDrawable, live ->
                adminViewModel.recordAdminActivity()
                adminViewModel.addStickerToPack(
                    packId = packId,
                    captionTop = top,
                    captionBottom = bottom,
                    voiceText = voice,
                    emojis = emojis,
                    accentColorHex = accent,
                    animationStyle = anim,
                    soundEffect = sfx,
                    bgDrawableName = bgDrawable,
                    live = live
                )
                addStickerTargetPackId = null
            }
        )
    }

    val formattedCountdown = remember(sessionRemainingSeconds) {
        val mins = sessionRemainingSeconds / 60
        val secs = sessionRemainingSeconds % 60
        "%02d:%02d".format(mins, secs)
    }

    Scaffold(
        containerColor = ObsidianBg,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ElevatedCarbon,
                    contentColor = Color.White,
                    actionColor = WhatsAppEmerald
                )
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = CyberGold
                        )
                        Column {
                            Text(
                                text = "SigmaOG Admin Panel",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = if (isUnlocked) {
                                    "Session $formattedCountdown • Auto-lock on close"
                                } else {
                                    "PIN Protected • Session Locked"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUnlocked) WhatsAppEmerald else CyberGold
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Exit admin panel",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    if (isUnlocked) {
                        OutlinedButton(
                            onClick = { showSessionOutDialog = true },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("admin_session_out_btn"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PowerSettingsNew,
                                contentDescription = "Request Session Out",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Session Out", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .pointerInput(isUnlocked) {
                    if (isUnlocked) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                adminViewModel.recordAdminActivity()
                            }
                        }
                    }
                },
            contentAlignment = Alignment.TopCenter
        ) {
            if (!isUnlocked) {
                AdminPinLockGate(
                    isVerifying = isVerifyingPin,
                    pinErrorMessage = pinErrorMessage,
                    lockoutRemainingSeconds = lockoutRemainingSeconds,
                    sessionExpiredNotice = sessionExpiredNotice,
                    onUnlockWithPin = adminViewModel::unlockWithPin
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Firestore Sync Status Banner
                    item(key = "cloud_status_pill") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = CarbonSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isAdminVerified) WhatsAppEmerald.copy(alpha = 0.4f) else OutlineCarbon
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDone,
                                        contentDescription = null,
                                        tint = WhatsAppEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = if (isAdminVerified) {
                                                "Cloud Firestore Connected (${cloudPacks.size} synced packs)"
                                            } else {
                                                "Signed in: ${adminEmail.ifBlank { "Google Account" }}"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        val syncSub = when (val s = cloudSyncState) {
                                            CloudSyncState.Loading -> "Connecting to Firestore database..."
                                            CloudSyncState.Ready -> "Live/Hide visibility toggles sync in real time"
                                            is CloudSyncState.Error -> s.message
                                        }
                                        Text(
                                            text = syncSub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Admin Navigation Tabs
                    item(key = "admin_tabs") {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val labels = listOf("Packs", "Auto/API", "Banners", "Support", "Security")
                            labels.forEachIndexed { idx, label ->
                                SegmentedButton(
                                    selected = selectedTab == idx,
                                    onClick = {
                                        selectedTab = idx
                                        adminViewModel.recordAdminActivity()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(idx, labels.size),
                                    modifier = Modifier.testTag("admin_tab_$idx"),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = CyberGold,
                                        activeContentColor = Color(0xFF1A1200),
                                        inactiveContainerColor = CarbonSurface,
                                        inactiveContentColor = Color.White
                                    )
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    }

                    when (selectedTab) {
                        0 -> {
                            // TAB 0: STICKER MANAGEMENT LIST & LIVE / HIDE VISIBILITY TOGGLES
                            item(key = "packs_admin_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Sticker Management List",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White
                                        )
                                        val liveCount = allPacks.count { it.pack.isPublished }
                                        Text(
                                            text = "$liveCount Live • ${allPacks.size - liveCount} Hidden from users",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = WhatsAppEmerald
                                        )
                                    }
                                    Button(
                                        onClick = { showCreatePackDialog = true },
                                        modifier = Modifier.testTag("admin_create_pack_btn"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = WhatsAppEmerald,
                                            contentColor = Color(0xFF04210F)
                                        )
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("New Pack", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }

                            items(allPacks, key = { "adm_pack_${it.pack.id}" }) { pws ->
                                val pack = pws.pack
                                val expanded = expandedPackId == pack.id
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                                    border = BorderStroke(
                                        1.dp,
                                        if (pack.isPublished) WhatsAppEmerald.copy(alpha = 0.45f) else OutlineCarbon
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = pack.name,
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = Color.White
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (pack.isPublished) {
                                                            WhatsAppEmerald.copy(alpha = 0.18f)
                                                        } else {
                                                            DangerRed.copy(alpha = 0.18f)
                                                        }
                                                    ) {
                                                        Text(
                                                            text = if (pack.isPublished) "LIVE" else "HIDDEN",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = if (pack.isPublished) WhatsAppEmerald else DangerRed,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "${pws.stickers.size} stickers • ${pack.category}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            Switch(
                                                checked = pack.isPublished,
                                                onCheckedChange = { adminViewModel.togglePackVisibility(pack.id, it) },
                                                modifier = Modifier.testTag("admin_pack_live_switch_${pack.id}"),
                                                colors = SwitchDefaults.colors(
                                                    checkedTrackColor = WhatsAppEmerald,
                                                    checkedThumbColor = Color(0xFF04210F)
                                                )
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { expandedPackId = if (expanded) null else pack.id },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text(
                                                    if (expanded) "Collapse" else "Manage Stickers (${pws.stickers.size})",
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { addStickerTargetPackId = pack.id },
                                                modifier = Modifier.testTag("admin_add_sticker_btn_${pack.id}"),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.6f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGold)
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Text("Add Sticker", style = MaterialTheme.typography.labelMedium)
                                            }
                                            IconButton(
                                                onClick = { adminViewModel.deletePack(pack.id) },
                                                modifier = Modifier.testTag("admin_delete_pack_${pack.id}")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove pack", tint = DangerRed)
                                            }
                                        }

                                        if (expanded) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                pws.orderedStickers.forEach { stk ->
                                                    val sfx = MemeSoundEffect.fromKey(stk.soundEffectKey)
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = ElevatedCarbon
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = "${stk.captionTop} ${stk.captionBottom}".trim(),
                                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                                    color = if (stk.isPublished) Color.White else Color.Gray
                                                                )
                                                                Text(
                                                                    text = "${sfx.displayName} • ${stk.voiceText}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = CyberGold
                                                                )
                                                            }
                                                            IconButton(
                                                                onClick = { adminViewModel.toggleStickerVisibility(stk.id, !stk.isPublished) },
                                                                modifier = Modifier.testTag("admin_sticker_vis_${stk.id}")
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (stk.isPublished) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                                    contentDescription = if (stk.isPublished) "Hide sticker" else "Make sticker live",
                                                                    tint = if (stk.isPublished) WhatsAppEmerald else DangerRed
                                                                )
                                                            }
                                                            IconButton(onClick = { adminViewModel.deleteSticker(stk) }) {
                                                                Icon(
                                                                    imageVector = Icons.Default.DeleteOutline,
                                                                    contentDescription = "Remove sticker",
                                                                    tint = DangerRed
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // TAB 1: SELF-HEALING MULTI-API MONITOR, AUTO STICKER GENERATOR & LIVE UPDATE PULL
                            item(key = "admin_auto_api_control_panel") {
                                AdminAutoApiAndReleaseSection(
                                    cloudUsersCount = cloudUsers.size,
                                    cloudPacksCount = cloudPacks.size,
                                    cloudDropsCount = cloudDailyDrops.size,
                                    apiSummary = apiFailoverSummary,
                                    cloudReleaseConfig = cloudReleaseConfig,
                                    isRunningJob = isRunningAutoJob,
                                    onRunApiHealthCheck = adminViewModel::runApiHealthCheckAndAutoSwitch,
                                    onTriggerAutoPackNow = adminViewModel::triggerAutoCreateCustomPackNow,
                                    onPublishUpdate = adminViewModel::publishAppUpdateRelease
                                )
                            }
                        }

                        2 -> {
                            // TAB 2: TOP AUTO-CAROUSEL BANNER MANAGER (Links / AdSense / Monetag)
                            item(key = "banner_creator_card") {
                                AdminBannerCreatorCard(onSaveAdBanner = adminViewModel::saveAdBanner)
                            }

                            item(key = "banner_list_heading") {
                                Text(
                                    text = "Dashboard Carousel Banners (${allBanners.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                            }

                            items(allBanners, key = { it.id }) { banner ->
                                val network = remember(banner.networkType) {
                                    BannerNetworkType.fromString(banner.networkType)
                                }
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                                    border = BorderStroke(
                                        1.dp,
                                        if (banner.isActive) CyberGold.copy(alpha = 0.45f) else OutlineCarbon
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${network.badgeLabel} • ${banner.title}",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = banner.subtitle,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (banner.clickUrl.isNotBlank()) {
                                                    Text(
                                                        text = "Link: ${banner.clickUrl}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ElectricCyan
                                                    )
                                                }
                                                if (banner.adUnitOrZoneId.isNotBlank()) {
                                                    Text(
                                                        text = "Slot/Zone ID: ${banner.adUnitOrZoneId}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = CyberGold
                                                    )
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Switch(
                                                    checked = banner.isActive,
                                                    onCheckedChange = { adminViewModel.setBannerActive(banner.id, it) },
                                                    colors = SwitchDefaults.colors(
                                                        checkedTrackColor = WhatsAppEmerald,
                                                        checkedThumbColor = Color(0xFF04210F)
                                                    )
                                                )
                                                IconButton(onClick = { adminViewModel.deleteAdBanner(banner.id) }) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete banner", tint = DangerRed)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            // TAB 3: ADMIN SUPPORT INBOX
                            item(key = "support_inbox_header") {
                                Text(
                                    text = "User Support Inbox (${supportTickets.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                            }

                            if (supportTickets.isEmpty()) {
                                item(key = "empty_inbox") {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
                                        color = CarbonSurface,
                                        border = BorderStroke(1.dp, OutlineCarbon)
                                    ) {
                                        Text(
                                            text = "No user support tickets yet. Requests submitted from FAQ & Support appear here.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(20.dp)
                                        )
                                    }
                                }
                            } else {
                                items(supportTickets, key = { "adm_tkt_${it.id}" }) { ticket ->
                                    AdminTicketCard(
                                        ticket = ticket,
                                        onReply = { reply, status -> adminViewModel.replySupportTicket(ticket.id, reply, status) },
                                        onDelete = { adminViewModel.deleteSupportTicket(ticket.id) }
                                    )
                                }
                            }
                        }

                        4 -> {
                            // TAB 4: SECURITY, SESSION OUT, PIN & ACCOUNT SIGN-OUT
                            item(key = "security_overview") {
                                AdminSecurityTab(
                                    adminEmail = adminEmail,
                                    isAdminVerified = isAdminVerified,
                                    sessionCountdownLabel = formattedCountdown,
                                    currentTimeoutSeconds = settings.adminSessionTimeoutSeconds,
                                    isCustomPinSet = settings.isCustomAdminPinSet,
                                    onSelectTimeout = adminViewModel::updateSessionTimeoutSeconds,
                                    onUpdatePasscode = adminViewModel::claimOrUpdatePasscode,
                                    onResetDefaultPin = adminViewModel::resetToDefaultPin,
                                    onRequestSessionOut = { showSessionOutDialog = true },
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPinLockGate(
    isVerifying: Boolean,
    pinErrorMessage: String?,
    lockoutRemainingSeconds: Int,
    sessionExpiredNotice: String?,
    onUnlockWithPin: (String) -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    val isLockedOut = lockoutRemainingSeconds > 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = CyberGold.copy(alpha = 0.14f),
            border = BorderStroke(1.5.dp, CyberGold.copy(alpha = 0.6f))
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = CyberGold,
                modifier = Modifier
                    .padding(18.dp)
                    .size(44.dp)
            )
        }

        Text(
            text = "Admin PIN Required",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Protected by PBKDF2-HMAC-SHA256 PIN lock. Session automatically signs out whenever the app closes or times out.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        // Session Out / Auto-Lock Notification Banner
        sessionExpiredNotice?.let { notice ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_session_expired_banner"),
                shape = RoundedCornerShape(14.dp),
                color = CyberGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = CyberGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberGold
                    )
                }
            }
        }

        // Visual 7-dot PIN progress bar
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val dotCount = maxOf(7, pinInput.length.coerceAtMost(12))
            repeat(dotCount) { idx ->
                val filled = idx < pinInput.length
                Surface(
                    modifier = Modifier.size(12.dp),
                    shape = CircleShape,
                    color = if (filled) CyberGold else OutlineCarbon,
                    border = BorderStroke(1.dp, if (filled) CyberGold else OutlineCarbon)
                ) {}
            }
        }

        OutlinedTextField(
            value = pinInput,
            onValueChange = { raw ->
                pinInput = raw.filter { it.isDigit() }.take(16)
            },
            label = { Text("Enter Admin PIN") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = CyberGold
                )
            },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            enabled = !isVerifying && !isLockedOut,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_passcode_input"),
            shape = RoundedCornerShape(14.dp)
        )

        pinErrorMessage?.let { err ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = DangerRed.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f))
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = DangerRed,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Button(
            onClick = {
                val attempt = pinInput
                pinInput = ""
                onUnlockWithPin(attempt)
            },
            enabled = pinInput.length >= 4 && !isVerifying && !isLockedOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("admin_unlock_btn"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CyberGold,
                contentColor = Color(0xFF1A1200)
            )
        ) {
            if (isVerifying) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color(0xFF1A1200)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Verifying PIN...", style = MaterialTheme.typography.labelLarge)
            } else if (isLockedOut) {
                Text("Locked (${lockoutRemainingSeconds}s)", style = MaterialTheme.typography.labelLarge)
            } else {
                Text("Unlock Admin Panel", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun AdminBannerCreatorCard(
    onSaveAdBanner: (String, String, String, String, BannerNetworkType, String, String, Boolean) -> Boolean
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var ctaText by remember { mutableStateOf("Open") }
    var clickUrl by remember { mutableStateOf("") }
    var networkType by remember { mutableStateOf(BannerNetworkType.TEXT_PROMO) }
    var adUnitId by remember { mutableStateOf("") }
    var accentHex by remember { mutableStateOf("#25D366") }
    var isActive by remember { mutableStateOf(true) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = CyberGold)
                Text(
                    text = "Add Top Auto-Carousel Banner Slide",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BannerNetworkType.entries) { type ->
                    FilterChip(
                        selected = networkType == type,
                        onClick = { networkType = type },
                        label = { Text(type.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyberGold,
                            selectedLabelColor = Color(0xFF1A1200)
                        )
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Banner Headline Text") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_banner_title_input"),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { Text("Promo / Ad Description Text") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = ctaText,
                    onValueChange = { ctaText = it },
                    label = { Text("Button Label") },
                    singleLine = true,
                    modifier = Modifier.weight(0.42f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = clickUrl,
                    onValueChange = { clickUrl = it },
                    label = { Text("Clickable HTTPS Link") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.58f)
                        .testTag("admin_banner_url_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            if (networkType != BannerNetworkType.TEXT_PROMO) {
                OutlinedTextField(
                    value = adUnitId,
                    onValueChange = { adUnitId = it },
                    label = {
                        Text(
                            if (networkType == BannerNetworkType.ADSENSE) {
                                "AdSense Publisher / Slot ID (e.g. ca-pub-...)"
                            } else {
                                "Monetag Zone ID (e.g. zone-123456)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show Live in AutoCarouselBanner", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                Switch(
                    checked = isActive,
                    onCheckedChange = { isActive = it },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = WhatsAppEmerald,
                        checkedThumbColor = Color(0xFF04210F)
                    )
                )
            }

            Button(
                onClick = {
                    val urlToSave = if (clickUrl.trim() == "https://") "" else clickUrl
                    val ok = onSaveAdBanner(title, subtitle, ctaText, urlToSave, networkType, adUnitId, accentHex, isActive)
                    if (ok) {
                        title = ""
                        subtitle = ""
                        adUnitId = ""
                        clickUrl = ""
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_save_banner_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppEmerald,
                    contentColor = Color(0xFF04210F)
                )
            ) {
                Text("Publish Banner Slide", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun AdminTicketCard(
    ticket: SupportTicketEntity,
    onReply: (String, TicketStatus) -> Unit,
    onDelete: () -> Unit
) {
    var replyText by remember(ticket.id) { mutableStateOf(ticket.adminReply) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.dp, OutlineCarbon)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ticket.subject,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "${ticket.userName} • ${ticket.category} • ${ticket.status}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberGold
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete ticket", tint = DangerRed)
                }
            }
            Text(text = ticket.message, style = MaterialTheme.typography.bodyMedium, color = Color.White)

            OutlinedTextField(
                value = replyText,
                onValueChange = { replyText = it },
                label = { Text("Write Admin Reply") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onReply(replyText, TicketStatus.REPLIED) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = Color(0xFF031F24)
                    )
                ) {
                    Text("Send Reply", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = { onReply(replyText.ifBlank { "Resolved by SigmaOG Admin." }, TicketStatus.RESOLVED) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppEmerald,
                        contentColor = Color(0xFF04210F)
                    )
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Mark Resolved", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun AdminSecurityTab(
    adminEmail: String,
    isAdminVerified: Boolean,
    sessionCountdownLabel: String,
    currentTimeoutSeconds: Int,
    isCustomPinSet: Boolean,
    onSelectTimeout: (Int) -> Unit,
    onUpdatePasscode: (String) -> Unit,
    onResetDefaultPin: () -> Unit,
    onRequestSessionOut: () -> Unit,
    onSignOut: () -> Unit
) {
    var newPin by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CarbonSurface),
            border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Security & Session Protection",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = "• Account: ${adminEmail.ifBlank { "Signed-in User" }} (${if (isAdminVerified) "Verified Cloud Admin" else "PIN-Protected Admin"})\n" +
                        "• Active Session Time Left: $sessionCountdownLabel\n" +
                        "• Auto Session Out on App Close: ENABLED (locks immediately when app closes or moves to background)\n" +
                        "• PIN Lock: Salted PBKDF2-HMAC-SHA256 with 5-attempt cooldown\n" +
                        "• Strict HTTPS-only link validation for AutoCarouselBanner",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Session Out & Timeout Controls
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CarbonSurface),
            border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = CyberGold)
                    Text(
                        text = "Session Out & Auto-Lock Timeout",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                Text(
                    text = "Automatically locks Admin Panel after inactivity or whenever the app is closed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val presets = listOf(120 to "2 min", 300 to "5 min", 900 to "15 min")
                    presets.forEach { (secs, label) ->
                        FilterChip(
                            selected = currentTimeoutSeconds == secs,
                            onClick = { onSelectTimeout(secs) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberGold,
                                selectedLabelColor = Color(0xFF1A1200)
                            )
                        )
                    }
                }

                Button(
                    onClick = onRequestSessionOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_request_session_out_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerRed,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.PowerSettingsNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Request Admin Session Out Now", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CarbonSurface),
            border = BorderStroke(1.dp, OutlineCarbon)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Change Admin PIN",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { raw -> newPin = raw.filter { it.isDigit() }.take(16) },
                    label = { Text("New Numeric PIN (4–16 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            onUpdatePasscode(newPin)
                            newPin = ""
                        },
                        enabled = newPin.length >= 4,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberGold,
                            contentColor = Color(0xFF1A1200)
                        )
                    ) {
                        Text("Save New PIN", style = MaterialTheme.typography.labelLarge)
                    }
                    if (isCustomPinSet) {
                        OutlinedButton(
                            onClick = onResetDefaultPin,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                        ) {
                            Text("Reset PIN", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_sign_out_btn"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign Out of Account", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun AdminCreatePackDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, publisher: String, category: String, desc: String, live: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var publisher by remember { mutableStateOf("SigmaOG Official") }
    var category by remember { mutableStateOf("Real Memes") }
    var desc by remember { mutableStateOf("Real photo memes with real SFX audio & live animations") }
    var live by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        title = { Text("Create New Sticker Pack", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Pack Name") }, singleLine = true)
                OutlinedTextField(value = publisher, onValueChange = { publisher = it }, label = { Text("Publisher") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Publish Live Immediately", color = Color.White)
                    Switch(checked = live, onCheckedChange = { live = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, publisher, category, desc, live) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppEmerald, contentColor = Color(0xFF04210F))
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AdminAddStickerDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, StickerAnimationStyle, MemeSoundEffect, String, Boolean) -> Unit
) {
    var top by remember { mutableStateOf("") }
    var bottom by remember { mutableStateOf("") }
    var voice by remember { mutableStateOf("") }
    var emojis by remember { mutableStateOf("🔥,😂") }
    var anim by remember { mutableStateOf(StickerAnimationStyle.GLITCH_SHAKE) }
    var sfx by remember { mutableStateOf(MemeSoundEffect.VINE_BOOM) }
    var live by remember { mutableStateOf(true) }

    val realPhotoOptions = remember {
        listOf(
            "Shocked Bro" to SeedPacksCatalog.DRAWABLE_SHOCKED_BRO,
            "Sigma Boss" to SeedPacksCatalog.DRAWABLE_SMUG_SIGMA,
            "Roast Laugh" to SeedPacksCatalog.DRAWABLE_LAUGHING_ROAST,
            "Moye Sad" to SeedPacksCatalog.DRAWABLE_SAD_MOYE,
            "Chai Uncle" to SeedPacksCatalog.DRAWABLE_CHAI_UNCLE,
            "Cricket Six" to SeedPacksCatalog.DRAWABLE_CRICKET_HYPE,
            "Biryani" to SeedPacksCatalog.DRAWABLE_BIRYANI_BOSS,
            "Empty Wallet" to SeedPacksCatalog.DRAWABLE_PAISA_BARBAAD
        )
    }
    var selectedDrawable by remember { mutableStateOf(realPhotoOptions.first().second) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        title = { Text("Add Real Meme Sticker", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = top, onValueChange = { top = it }, label = { Text("Top Meme Caption") }, singleLine = true)
                OutlinedTextField(value = bottom, onValueChange = { bottom = it }, label = { Text("Bottom Caption") }, singleLine = true)
                OutlinedTextField(value = voice, onValueChange = { voice = it }, label = { Text("Voice Drop Line") }, singleLine = true)
                Text("Real Meme Photo:", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(realPhotoOptions) { (label, drawable) ->
                        FilterChip(
                            selected = selectedDrawable == drawable,
                            onClick = { selectedDrawable = drawable },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Real Meme SFX Audio:", style = MaterialTheme.typography.labelMedium, color = CyberGold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MemeSoundEffect.entries) { effect ->
                        FilterChip(
                            selected = sfx == effect,
                            onClick = { sfx = effect },
                            label = { Text(effect.badge, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StickerAnimationStyle.entries) { style ->
                        FilterChip(
                            selected = anim == style,
                            onClick = { anim = style },
                            label = { Text(style.badgeText, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live for Users", color = Color.White)
                    Switch(checked = live, onCheckedChange = { live = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(top, bottom, voice, emojis, "#25D366", anim, sfx, selectedDrawable, live) },
                enabled = top.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppEmerald, contentColor = Color(0xFF04210F))
            ) { Text("Add Sticker") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
