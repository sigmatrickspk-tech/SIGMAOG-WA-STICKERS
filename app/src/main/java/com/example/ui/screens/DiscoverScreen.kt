package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Face
import com.example.data.AdBannerEntity
import com.example.data.AppUpdateInfo
import com.example.data.PackWithStickers
import com.example.data.RealInternetMeme
import com.example.data.RecommendedSticker
import com.example.data.StickerEntity
import com.example.data.StickerRepository
import com.example.data.UserInterestTopic
import com.example.ui.DiscoverFilter
import com.example.ui.StickerSortOrder
import com.example.ui.components.AppUpdateBannerCard
import com.example.ui.components.AutoCarouselBanner
import com.example.ui.components.StickerPackCard
import com.example.ui.components.StickerThumbnailTile
import com.example.ui.components.resolveStickerDrawableResId
import com.example.ui.components.toCarouselBannerItem
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.WhatsAppEmerald
import java.io.File

@Composable
fun DiscoverScreen(
    packs: List<PackWithStickers>,
    filteredStickers: List<Pair<StickerEntity, PackWithStickers>>,
    recommendedForYouStickers: List<RecommendedSticker>,
    selectedInterestTopics: Set<String>,
    recentlyUsedStickers: List<Pair<StickerEntity, PackWithStickers>>,
    featuredSticker: StickerEntity?,
    favoriteStickerIds: Set<String>,
    activeBanners: List<AdBannerEntity>,
    realInternetMemes: List<RealInternetMeme>,
    isLoadingRealMemes: Boolean,
    liveAutoPackStatus: String? = null,
    savingMemeId: String?,
    searchQuery: String,
    selectedFilter: DiscoverFilter,
    selectedSortOrder: StickerSortOrder,
    autoTrendEnabled: Boolean,
    downloadProgressMap: Map<String, Float>,
    playingStickerId: String?,
    onBannerClick: (String) -> Unit,
    onRefreshRealMemes: () -> Unit,
    onPreviewRealMeme: (RealInternetMeme) -> Unit,
    onPreviewRealMemeAudio: (RealInternetMeme) -> Unit,
    onSaveRealMemeAsSticker: (RealInternetMeme) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (DiscoverFilter) -> Unit,
    onSelectSortOrder: (StickerSortOrder) -> Unit,
    onToggleInterestTopic: (UserInterestTopic) -> Unit,
    onOpenPack: (String) -> Unit,
    onAddToWhatsApp: (PackWithStickers) -> Unit,
    onDownloadOffline: (String) -> Unit,
    onStickerTap: (StickerEntity) -> Unit,
    onToggleFavorite: (StickerEntity, String) -> Unit,
    onNavigateToStudio: () -> Unit,
    onNavigateToTrends: () -> Unit,
    onNavigateToAvatarStudio: () -> Unit = onNavigateToStudio,
    onNavigateToPhotoStudio: () -> Unit = onNavigateToStudio,
    availableAppUpdate: AppUpdateInfo? = null,
    onDownloadUpdate: (String) -> Unit = {},
    onOpenUpdateDetails: () -> Unit = {},
    isExportingLivePack: Boolean = false,
    onAddLiveMemesPackToWhatsApp: (RealInternetMeme?) -> Unit = {},
    onCopyPackLink: (PackWithStickers) -> Unit = {},
    onSyncOnlineAndOtherApps: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val carouselItems = remember(activeBanners) {
        activeBanners.map { it.toCarouselBannerItem() }
    }
    val allStickersMasterPack = remember(packs) {
        packs.firstOrNull { it.pack.id == StickerRepository.ALL_STICKERS_MASTER_PACK_ID }
    }
    val showPinnedMasterPack = remember(allStickersMasterPack, searchQuery, selectedFilter) {
        allStickersMasterPack != null &&
            searchQuery.isBlank() &&
            selectedFilter in listOf(DiscoverFilter.ALL, DiscoverFilter.FOR_YOU)
    }
    val archivedLivePacks = remember(packs) {
        packs.filter { p ->
            p.pack.id.startsWith("live_net_vol_") ||
                p.pack.category.equals("Live Internet", ignoreCase = true)
        }.sortedByDescending { it.pack.createdAt }
    }
    val archivedLivePackIds = remember(archivedLivePacks) {
        archivedLivePacks.map { it.pack.id }.toSet()
    }
    val remainingPacks = remember(packs, archivedLivePackIds, showPinnedMasterPack, searchQuery, selectedFilter) {
        packs.filter { p ->
            val hideAsLiveArchive = searchQuery.isBlank() &&
                selectedFilter == DiscoverFilter.ALL &&
                p.pack.id in archivedLivePackIds
            val hideAsPinnedMaster = showPinnedMasterPack &&
                p.pack.id == StickerRepository.ALL_STICKERS_MASTER_PACK_ID
            !hideAsLiveArchive && !hideAsPinnedMaster
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Home Search Bar for quick keyword search across sticker packs & captions
            item(key = "home_top_search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discover_search_input"),
                    placeholder = {
                        Text(
                            text = "Search sticker packs by keyword (Moye, Chai, Sigma...)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            tint = WhatsAppEmerald
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.testTag("clear_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = WhatsAppEmerald,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }

            // Live Auto-Update Pull Banner with direct website download link
            if (availableAppUpdate?.isUpdateAvailable == true) {
                item(key = "live_app_update_banner") {
                    AppUpdateBannerCard(
                        updateInfo = availableAppUpdate,
                        onDownloadClick = onDownloadUpdate,
                        onOpenDetails = onOpenUpdateDetails
                    )
                }
            }

            // Top Reusable AutoCarouselBanner (Text Promos + AdSense/Monetag Ready)
            if (carouselItems.isNotEmpty() && searchQuery.isBlank()) {
                item(key = "top_auto_carousel_banner") {
                    AutoCarouselBanner(
                        items = carouselItems,
                        onItemClick = { item -> onBannerClick(item.clickUrl) }
                    )
                }
            }

            // Featured Neo-Desi Hero Banner (collapses cleanly when searching by keyword)
            if (searchQuery.isBlank()) {
                item(key = "hero_banner") {
                    HeroBannerCard(
                        autoTrendEnabled = autoTrendEnabled,
                        featuredSticker = featuredSticker,
                        onPreviewFeaturedSticker = { sticker -> onStickerTap(sticker) },
                        onNavigateToAvatarStudio = onNavigateToAvatarStudio,
                        onNavigateToStudio = onNavigateToStudio,
                        onNavigateToPhotoStudio = onNavigateToPhotoStudio,
                        onNavigateToTrends = onNavigateToTrends
                    )
                }
            }

            // One-Tap Online Sources + Installed WhatsApp Sticker Apps Auto-Sync Banner
            if (searchQuery.isBlank()) {
                item(key = "online_and_apps_sync_banner") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_online_and_apps_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(ElectricCyan.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = null,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Online & Other WA Apps Sync",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Auto-fetch Hindi Pack 7, Greetings, web stores & installed WA sticker apps",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onSyncOnlineAndOtherApps,
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("sync_online_apps_btn"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = Color(0xFF031F24)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Sync Now",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            // Pinned #1 Master Pack: Full-App All Stickers Mega Pack (auto-updates with every new sticker!)
            if (showPinnedMasterPack && allStickersMasterPack != null) {
                item(key = "pinned_top_master_pack_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pinned_all_stickers_master_section"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AllInclusive,
                                contentDescription = null,
                                tint = WhatsAppEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "#1 Full-App Mega Pack • All Stickers",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Auto-includes every sticker in the app + all new stickers • Export to WhatsApp in 30-sticker parts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WhatsAppEmerald,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = WhatsAppEmerald.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "MEGA PACK",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = WhatsAppEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                item(key = "pinned_top_master_pack_card") {
                    StickerPackCard(
                        packWithStickers = allStickersMasterPack,
                        downloadProgress = downloadProgressMap[allStickersMasterPack.pack.id],
                        playingStickerId = playingStickerId,
                        onOpenPack = { onOpenPack(allStickersMasterPack.pack.id) },
                        onAddToWhatsApp = { onAddToWhatsApp(allStickersMasterPack) },
                        onDownloadOffline = { onDownloadOffline(allStickersMasterPack.pack.id) },
                        onStickerTap = onStickerTap,
                        favoriteStickerIds = favoriteStickerIds,
                        onToggleFavorite = onToggleFavorite,
                        onCopyPackLink = { onCopyPackLink(allStickersMasterPack) }
                    )
                }
            }

            // Live Real Internet Memes Strip (newest stay on top; older auto-pack below into 12-sticker packs!)
            if (searchQuery.isBlank()) {
                item(key = "live_real_memes_section") {
                    LiveRealInternetMemesSection(
                        memes = realInternetMemes,
                        isLoading = isLoadingRealMemes,
                        autoPackStatus = liveAutoPackStatus,
                        savingMemeId = savingMemeId,
                        isExportingPack = isExportingLivePack,
                        onRefresh = onRefreshRealMemes,
                        onAddPackToWhatsApp = onAddLiveMemesPackToWhatsApp,
                        onPreviewMeme = onPreviewRealMeme,
                        onPreviewAudio = onPreviewRealMemeAudio,
                        onSaveAsSticker = onSaveRealMemeAsSticker
                    )
                }

                // Permanent Auto-Packed Live Internet WhatsApp Packs right below the top strip (previous stickers NEVER vanish!)
                if (archivedLivePacks.isNotEmpty() && selectedFilter == DiscoverFilter.ALL) {
                    item(key = "archived_live_packs_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Saved Live Internet Packs (${archivedLivePacks.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Previous & auto-packed live stickers ready to Add to WhatsApp",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WhatsAppEmerald
                                )
                            }
                        }
                    }

                    items(archivedLivePacks, key = { "live_archive_${it.pack.id}" }) { livePack ->
                        StickerPackCard(
                            packWithStickers = livePack,
                            downloadProgress = downloadProgressMap[livePack.pack.id],
                            playingStickerId = playingStickerId,
                            onOpenPack = { onOpenPack(livePack.pack.id) },
                            onAddToWhatsApp = { onAddToWhatsApp(livePack) },
                            onDownloadOffline = { onDownloadOffline(livePack.pack.id) },
                            onStickerTap = onStickerTap,
                            favoriteStickerIds = favoriteStickerIds,
                            onToggleFavorite = onToggleFavorite,
                            onCopyPackLink = { onCopyPackLink(livePack) }
                        )
                    }
                }
            }

            // Personalized "Picked For You" Interest Algorithm Feed + Interest Picker
            if (searchQuery.isBlank() && recommendedForYouStickers.isNotEmpty()) {
                item(key = "picked_for_you_section") {
                    PickedForYouSection(
                        recommendations = recommendedForYouStickers,
                        selectedInterestTopics = selectedInterestTopics,
                        favoriteStickerIds = favoriteStickerIds,
                        playingStickerId = playingStickerId,
                        onToggleInterestTopic = onToggleInterestTopic,
                        onStickerTap = onStickerTap,
                        onToggleFavorite = onToggleFavorite
                    )
                }
            }

            // Horizontal Scrolling Category Chip Bar + Pinned 'Sort By' Dropdown right above the Main Sticker Grid
            item(key = "filter_chips") {
                var sortMenuExpanded by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sticker_category_chip_bar"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(DiscoverFilter.entries) { filter ->
                            val selected = selectedFilter == filter
                            val chipIcon = when (filter) {
                                DiscoverFilter.FOR_YOU -> Icons.Default.AutoAwesome
                                DiscoverFilter.ALL -> Icons.Default.GridView
                                DiscoverFilter.GREETINGS -> Icons.Default.WavingHand
                                DiscoverFilter.LIVE_INTERNET -> Icons.Default.Public
                                DiscoverFilter.TRENDING -> Icons.Default.Whatshot
                                DiscoverFilter.ANIMATED -> Icons.Default.Bolt
                                DiscoverFilter.MEMES -> Icons.Default.Mood
                                DiscoverFilter.VOICED -> Icons.AutoMirrored.Filled.VolumeUp
                                DiscoverFilter.FAVORITES -> Icons.Default.Favorite
                                DiscoverFilter.OFFLINE -> Icons.Default.DownloadDone
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectFilter(filter) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = chipIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (filter == DiscoverFilter.FAVORITES && favoriteStickerIds.isNotEmpty()) {
                                            "${filter.label} (${favoriteStickerIds.size})"
                                        } else {
                                            filter.label
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WhatsAppEmerald,
                                    selectedLabelColor = Color(0xFF04210F),
                                    selectedLeadingIconColor = Color(0xFF04210F),
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    iconColor = if (filter == DiscoverFilter.FAVORITES) HyperMagenta else CyberGold
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = WhatsAppEmerald
                                )
                            )
                        }
                    }

                    // Sort By Dropdown Trigger (Newest, Most Popular, Most Favorited)
                    Box {
                        Surface(
                            onClick = { sortMenuExpanded = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("sort_by_dropdown_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "Sort stickers",
                                    tint = CyberGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = selectedSortOrder.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Open sort menu",
                                    tint = CyberGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                            containerColor = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("sort_by_dropdown_menu")
                        ) {
                            StickerSortOrder.entries.forEach { order ->
                                val isSelected = selectedSortOrder == order
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = order.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (isSelected) WhatsAppEmerald else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    trailingIcon = {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected sort order",
                                                tint = WhatsAppEmerald,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        sortMenuExpanded = false
                                        onSelectSortOrder(order)
                                    },
                                    modifier = Modifier.testTag("sort_option_${order.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Recently Used Section (Last 5 Interacted Stickers) at the top of the Sticker Grid
            item(key = "recently_used_section") {
                RecentlyUsedStickersSection(
                    recentStickers = recentlyUsedStickers,
                    favoriteStickerIds = favoriteStickerIds,
                    playingStickerId = playingStickerId,
                    onStickerTap = onStickerTap,
                    onToggleFavorite = onToggleFavorite
                )
            }

            // Main Sticker Grid Header
            item(key = "sticker_grid_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedFilter == DiscoverFilter.ALL) {
                            "Sticker Grid (${filteredStickers.size})"
                        } else {
                            "${selectedFilter.label} Stickers (${filteredStickers.size})"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tap to preview • ♥ Favorite",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberGold
                    )
                }
            }

            // Main 3-Column Sticker Grid with Heart Favorite Button on every sticker card
            if (filteredStickers.isEmpty()) {
                item(key = "empty_sticker_grid") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (selectedFilter == DiscoverFilter.FAVORITES) Icons.Default.Favorite else Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = if (selectedFilter == DiscoverFilter.FAVORITES) HyperMagenta else CyberGold,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = if (selectedFilter == DiscoverFilter.FAVORITES) {
                                    "No favorited stickers yet"
                                } else {
                                    "No stickers match this filter"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (selectedFilter == DiscoverFilter.FAVORITES) {
                                    "Tap the heart icon on any sticker card to save it to your cloud favorites."
                                } else {
                                    "Tap Sync Now above to pull fresh online & installed WA sticker packs!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                val gridRows = filteredStickers.take(18).chunked(3)
                items(
                    items = gridRows,
                    key = { row -> "grid_row_${row.first().first.id}" }
                ) { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("main_sticker_grid_row"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (sticker, packWithStickers) ->
                            StickerThumbnailTile(
                                sticker = sticker,
                                isPlayingVoice = playingStickerId == sticker.id,
                                onClick = { onStickerTap(sticker) },
                                modifier = Modifier.weight(1f),
                                isFavorited = sticker.id in favoriteStickerIds,
                                onToggleFavorite = {
                                    onToggleFavorite(sticker, packWithStickers.pack.category)
                                }
                            )
                        }
                        repeat((3 - rowItems.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Curated Packs Section Title
            item(key = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedFilter == DiscoverFilter.ALL) {
                            "Online, Avatar & WA App Packs"
                        } else {
                            "${selectedFilter.label} Packs (${packs.size})"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = null,
                            tint = WhatsAppEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Real Packs",
                            style = MaterialTheme.typography.labelMedium,
                            color = WhatsAppEmerald
                        )
                    }
                }
            }

            if (remainingPacks.isEmpty() && archivedLivePacks.isEmpty() && !showPinnedMasterPack) {
                item(key = "empty_discover") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = CyberGold,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Syncing real sticker packs...",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pull real online packs (Hindi Pack 7, Greetings, Funny) & installed WhatsApp sticker apps now.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onSyncOnlineAndOtherApps,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = WhatsAppEmerald,
                                        contentColor = Color(0xFF04210F)
                                    )
                                ) {
                                    Text("Sync Online Packs", style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = onNavigateToStudio,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("AI Studio", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            } else {
                items(remainingPacks, key = { it.pack.id }) { packWithStickers ->
                    StickerPackCard(
                        packWithStickers = packWithStickers,
                        downloadProgress = downloadProgressMap[packWithStickers.pack.id],
                        playingStickerId = playingStickerId,
                        onOpenPack = { onOpenPack(packWithStickers.pack.id) },
                        onAddToWhatsApp = { onAddToWhatsApp(packWithStickers) },
                        onDownloadOffline = { onDownloadOffline(packWithStickers.pack.id) },
                        onStickerTap = onStickerTap,
                        favoriteStickerIds = favoriteStickerIds,
                        onToggleFavorite = onToggleFavorite,
                        onCopyPackLink = { onCopyPackLink(packWithStickers) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PickedForYouSection(
    recommendations: List<RecommendedSticker>,
    selectedInterestTopics: Set<String>,
    favoriteStickerIds: Set<String>,
    playingStickerId: String?,
    onToggleInterestTopic: (UserInterestTopic) -> Unit,
    onStickerTap: (StickerEntity) -> Unit,
    onToggleFavorite: (StickerEntity, String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("picked_for_you_section"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.42f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            WhatsAppEmerald.copy(alpha = 0.10f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(WhatsAppEmerald.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = WhatsAppEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Picked For You",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (selectedInterestTopics.isEmpty()) {
                                "Learns from your taps • Tap vibes below to tune"
                            } else {
                                "Ranked for your ${selectedInterestTopics.size} selected vibe(s) + activity"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = CyberGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Smart Feed",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberGold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Interactive User Interest Chips (Explicit Personalization Controls)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_interest_chips_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(UserInterestTopic.entries, key = { it.name }) { topic ->
                    val selected = topic.name in selectedInterestTopics
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleInterestTopic(topic) },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        } else null,
                        label = {
                            Text(
                                text = topic.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        },
                        modifier = Modifier.testTag("interest_topic_${topic.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyberGold,
                            selectedLabelColor = Color(0xFF1A1200),
                            selectedLeadingIconColor = Color(0xFF1A1200),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = CyberGold
                        )
                    )
                }
            }

            // Personalized Sticker Carousel with Match % & Reason Badges
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("picked_for_you_stickers_row"),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = recommendations.take(10),
                    key = { "foryou_${it.sticker.id}" }
                ) { rec ->
                    Column(
                        modifier = Modifier.width(104.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StickerThumbnailTile(
                            sticker = rec.sticker,
                            isPlayingVoice = playingStickerId == rec.sticker.id,
                            onClick = { onStickerTap(rec.sticker) },
                            modifier = Modifier.fillMaxWidth(),
                            isFavorited = rec.sticker.id in favoriteStickerIds,
                            onToggleFavorite = {
                                onToggleFavorite(rec.sticker, rec.packWithStickers.pack.category)
                            }
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${rec.matchPercent}% • ${rec.reasonLabel}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = WhatsAppEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentlyUsedStickersSection(
    recentStickers: List<Pair<StickerEntity, PackWithStickers>>,
    favoriteStickerIds: Set<String>,
    playingStickerId: String?,
    onStickerTap: (StickerEntity) -> Unit,
    onToggleFavorite: (StickerEntity, String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recently_used_section"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Recently Used",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${recentStickers.size}/5",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
            }

            if (recentStickers.isEmpty()) {
                Text(
                    text = "Tap, favorite, or save any sticker below to track your last 5 interacted stickers here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recently_used_row")
                ) {
                    items(
                        items = recentStickers.take(5),
                        key = { (sticker, _) -> "recent_${sticker.id}" }
                    ) { (sticker, packWithStickers) ->
                        StickerThumbnailTile(
                            sticker = sticker,
                            isPlayingVoice = playingStickerId == sticker.id,
                            onClick = { onStickerTap(sticker) },
                            modifier = Modifier.width(86.dp),
                            isFavorited = sticker.id in favoriteStickerIds,
                            onToggleFavorite = {
                                onToggleFavorite(sticker, packWithStickers.pack.category)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveRealInternetMemesSection(
    memes: List<RealInternetMeme>,
    isLoading: Boolean,
    autoPackStatus: String? = null,
    savingMemeId: String?,
    isExportingPack: Boolean,
    onRefresh: () -> Unit,
    onAddPackToWhatsApp: (RealInternetMeme?) -> Unit,
    onPreviewMeme: (RealInternetMeme) -> Unit,
    onPreviewAudio: (RealInternetMeme) -> Unit,
    onSaveAsSticker: (RealInternetMeme) -> Unit
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = if (memes.isNotEmpty()) {
                            "Live Internet Stickers (${memes.size} Fresh)"
                        } else {
                            "Live Internet Stickers"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Auto-updates on every open • Old stickers saved in WA packs below",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (memes.isNotEmpty()) {
                    Button(
                        onClick = { onAddPackToWhatsApp(null) },
                        enabled = !isExportingPack && savingMemeId == null,
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("live_memes_add_wa_pack_btn"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppEmerald,
                            contentColor = Color(0xFF04210F)
                        )
                    ) {
                        if (isExportingPack) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF04210F)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Add to WA",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_real_memes_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ElectricCyan
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh real internet memes",
                            tint = ElectricCyan
                        )
                    }
                }
            }
        }

        if (!autoPackStatus.isNullOrBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = WhatsAppEmerald.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = WhatsAppEmerald
                    )
                    Text(
                        text = autoPackStatus,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = WhatsAppEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (memes.isEmpty() && !isLoading) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tap refresh to load live internet stickers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = onRefresh) {
                        Text("Load Live")
                    }
                }
            }
        } else {
            var failedMemeIds by remember(memes) { mutableStateOf<Set<String>>(emptySet()) }
            val visibleMemes = remember(memes, failedMemeIds) {
                memes.filter { it.id !in failedMemeIds }.take(20)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(visibleMemes, key = { it.id }) { meme ->
                    val isSaving = savingMemeId == meme.id
                    Card(
                        modifier = Modifier
                            .width(172.dp)
                            .testTag("real_meme_card_${meme.id}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Transparent)
                                    .clickable { onPreviewMeme(meme) }
                                    .testTag("real_meme_preview_tap_${meme.id}")
                            ) {
                                SubcomposeAsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(meme.imageUrl)
                                        .size(320)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .crossfade(false)
                                        .build(),
                                    contentDescription = meme.title,
                                    contentScale = ContentScale.Crop,
                                    loading = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(22.dp),
                                                strokeWidth = 2.dp,
                                                color = ElectricCyan
                                            )
                                        }
                                    },
                                    onError = {
                                        if (meme.id !in failedMemeIds) {
                                            failedMemeIds = failedMemeIds + meme.id
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    color = ObsidianBg.copy(alpha = 0.82f)
                                ) {
                                    Text(
                                        text = meme.source,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(CyberGold)
                                        .clickable { onPreviewAudio(meme) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Play ${meme.suggestedSfx.displayName}",
                                        tint = Color(0xFF1A1200),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Text(
                                text = meme.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Button(
                                onClick = { onAddPackToWhatsApp(meme) },
                                enabled = !isExportingPack && savingMemeId == null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .testTag("real_meme_add_wa_btn_${meme.id}"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppEmerald,
                                    contentColor = Color(0xFF04210F)
                                )
                            ) {
                                if (isSaving || isExportingPack) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF04210F)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Add to WhatsApp",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        softWrap = false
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

@Composable
private fun HeroBannerCard(
    autoTrendEnabled: Boolean,
    featuredSticker: StickerEntity?,
    onPreviewFeaturedSticker: (StickerEntity) -> Unit,
    onNavigateToAvatarStudio: () -> Unit,
    onNavigateToStudio: () -> Unit,
    onNavigateToPhotoStudio: () -> Unit,
    onNavigateToTrends: () -> Unit
) {
    val context = LocalContext.current
    val featuredFallbackRes = remember(featuredSticker?.bgDrawableName) {
        resolveStickerDrawableResId(featuredSticker?.bgDrawableName.orEmpty())
    }
    val featuredFile = remember(featuredSticker?.imagePath) {
        featuredSticker?.imagePath
            ?.takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() && it.length() > 0L }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(232.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(ObsidianBg)
            .clickable(enabled = featuredSticker != null) {
                featuredSticker?.let(onPreviewFeaturedSticker)
            }
            .testTag("hero_banner_card")
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(R.drawable.img_hero_banner_1795769905108)
                .size(720, 420)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.25f),
                            ObsidianBg.copy(alpha = 0.72f),
                            ObsidianBg.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianBg.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "SIGMAOG REAL MEMES",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = WhatsAppEmerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    if (autoTrendEnabled) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = HyperMagenta.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, HyperMagenta.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Radar,
                                    contentDescription = null,
                                    tint = HyperMagenta,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "AUTO-RADAR ON",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Interactive Top Sticker Preview Pill — 1-tap launches StickerPreviewDialog with SFX
                if (featuredSticker != null) {
                    Surface(
                        onClick = { onPreviewFeaturedSticker(featuredSticker) },
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianBg.copy(alpha = 0.88f),
                        border = BorderStroke(1.5.dp, CyberGold.copy(alpha = 0.85f)),
                        modifier = Modifier.testTag("hero_top_sticker_preview")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(featuredFile ?: featuredFallbackRes)
                                    .placeholder(featuredFallbackRes)
                                    .error(featuredFallbackRes)
                                    .fallback(featuredFallbackRes)
                                    .size(128)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Preview featured top sticker",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                            )
                            Column {
                                Text(
                                    text = "PREVIEW STICKER",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = CyberGold
                                )
                                Text(
                                    text = featuredSticker.captionTop.ifBlank { "Sigma Boss" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(
                        text = "Avatars • Real Memes • Original Audio",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "SIGMA OG 1 Avatar Packs • Animated Store • 1-Click WhatsApp",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD5E1EE)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onNavigateToAvatarStudio,
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("hero_avatar_studio_btn"),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppEmerald,
                            contentColor = Color(0xFF04210F)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Face,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("My Avatar", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }

                    OutlinedButton(
                        onClick = onNavigateToPhotoStudio,
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("hero_photo_sticker_btn"),
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianBg.copy(alpha = 0.65f),
                            contentColor = ElectricCyan
                        ),
                        contentPadding = PaddingValues(horizontal = 11.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("My Photo", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onNavigateToStudio,
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("hero_ai_studio_btn"),
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianBg.copy(alpha = 0.65f),
                            contentColor = CyberGold
                        ),
                        contentPadding = PaddingValues(horizontal = 11.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("AI Art", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
