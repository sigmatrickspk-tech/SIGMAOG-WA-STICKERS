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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.remember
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
import coil.request.ImageRequest
import com.example.R
import com.example.data.AdBannerEntity
import com.example.data.PackWithStickers
import com.example.data.RealInternetMeme
import com.example.data.StickerEntity
import com.example.ui.DiscoverFilter
import com.example.ui.components.AutoCarouselBanner
import com.example.ui.components.StickerPackCard
import com.example.ui.components.toCarouselBannerItem
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald

@Composable
fun DiscoverScreen(
    packs: List<PackWithStickers>,
    activeBanners: List<AdBannerEntity>,
    realInternetMemes: List<RealInternetMeme>,
    isLoadingRealMemes: Boolean,
    savingMemeId: String?,
    searchQuery: String,
    selectedFilter: DiscoverFilter,
    autoTrendEnabled: Boolean,
    downloadProgressMap: Map<String, Float>,
    playingStickerId: String?,
    onBannerClick: (String) -> Unit,
    onRefreshRealMemes: () -> Unit,
    onPreviewRealMemeAudio: (RealInternetMeme) -> Unit,
    onSaveRealMemeAsSticker: (RealInternetMeme) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (DiscoverFilter) -> Unit,
    onOpenPack: (String) -> Unit,
    onAddToWhatsApp: (PackWithStickers) -> Unit,
    onDownloadOffline: (String) -> Unit,
    onStickerTap: (StickerEntity) -> Unit,
    onNavigateToStudio: () -> Unit,
    onNavigateToTrends: () -> Unit,
    modifier: Modifier = Modifier
) {
    val carouselItems = remember(activeBanners) {
        activeBanners.map { it.toCarouselBannerItem() }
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
            // Top Reusable AutoCarouselBanner (Official https://sigmaxgemini.xo.je + AdSense/Monetag Ready)
            if (carouselItems.isNotEmpty()) {
                item(key = "top_auto_carousel_banner") {
                    AutoCarouselBanner(
                        items = carouselItems,
                        onItemClick = { item -> onBannerClick(item.clickUrl) }
                    )
                }
            }

            // Featured Neo-Desi Hero Banner
            item(key = "hero_banner") {
                HeroBannerCard(
                    autoTrendEnabled = autoTrendEnabled,
                    onNavigateToStudio = onNavigateToStudio,
                    onNavigateToTrends = onNavigateToTrends
                )
            }

            // Live Real Internet Memes Strip (Real Meme Photos + Real SFX Audio -> 1-Tap Save to WA Pack!)
            item(key = "live_real_memes_section") {
                LiveRealInternetMemesSection(
                    memes = realInternetMemes,
                    isLoading = isLoadingRealMemes,
                    savingMemeId = savingMemeId,
                    onRefresh = onRefreshRealMemes,
                    onPreviewAudio = onPreviewRealMemeAudio,
                    onSaveAsSticker = onSaveRealMemeAsSticker
                )
            }

            // Search bar
            item(key = "search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discover_search_input"),
                    placeholder = {
                        Text(
                            text = "Search 'Moye Moye', 'Kya bolti', Chai, Sigma...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        focusedContainerColor = CarbonSurface,
                        unfocusedContainerColor = CarbonSurface,
                        focusedBorderColor = WhatsAppEmerald,
                        unfocusedBorderColor = OutlineCarbon,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }

            // Category Filter Chips
            item(key = "filter_chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(DiscoverFilter.entries) { filter ->
                        val selected = selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(filter) },
                            label = {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WhatsAppEmerald,
                                selectedLabelColor = Color(0xFF04210F),
                                containerColor = CarbonSurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = OutlineCarbon,
                                selectedBorderColor = WhatsAppEmerald
                            )
                        )
                    }
                }
            }

            // Section Title
            item(key = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedFilter == DiscoverFilter.ALL) {
                            "Real Photo & Voiced Packs"
                        } else {
                            "${selectedFilter.label} (${packs.size})"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = CyberGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Tap for SFX!",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberGold
                        )
                    }
                }
            }

            if (packs.isEmpty()) {
                item(key = "empty_discover") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = CarbonSurface,
                        border = BorderStroke(1.dp, OutlineCarbon)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = CyberGold,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "No matching sticker packs yet",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "Generate your own custom pack in AI Studio or save a live meme above!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onNavigateToStudio,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppEmerald,
                                    contentColor = Color(0xFF04210F)
                                )
                            ) {
                                Text("Open AI Studio", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
                items(packs, key = { it.pack.id }) { packWithStickers ->
                    StickerPackCard(
                        packWithStickers = packWithStickers,
                        downloadProgress = downloadProgressMap[packWithStickers.pack.id],
                        playingStickerId = playingStickerId,
                        onOpenPack = { onOpenPack(packWithStickers.pack.id) },
                        onAddToWhatsApp = { onAddToWhatsApp(packWithStickers) },
                        onDownloadOffline = { onDownloadOffline(packWithStickers.pack.id) },
                        onStickerTap = onStickerTap
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveRealInternetMemesSection(
    memes: List<RealInternetMeme>,
    isLoading: Boolean,
    savingMemeId: String?,
    onRefresh: () -> Unit,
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
                        text = "Live Real Internet Memes",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Real meme photos • Tap sound or 1-tap Save as WA Sticker",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

        if (memes.isEmpty() && !isLoading) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = CarbonSurface,
                border = BorderStroke(1.dp, OutlineCarbon)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tap refresh to load live internet memes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = onRefresh) {
                        Text("Load Live")
                    }
                }
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(memes.take(14), key = { it.id }) { meme ->
                    val isSaving = savingMemeId == meme.id
                    Card(
                        modifier = Modifier
                            .width(172.dp)
                            .testTag("real_meme_card_${meme.id}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                        border = BorderStroke(1.dp, OutlineCarbon)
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
                                    .background(ElevatedCarbon)
                                    .clickable { onPreviewAudio(meme) }
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(meme.imageUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = meme.title,
                                    contentScale = ContentScale.Crop,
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
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Button(
                                onClick = { onSaveAsSticker(meme) },
                                enabled = savingMemeId == null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppEmerald,
                                    contentColor = Color(0xFF04210F)
                                )
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF04210F)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AddCircleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Make Sticker", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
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
    onNavigateToStudio: () -> Unit,
    onNavigateToTrends: () -> Unit
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(ElevatedCarbon)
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
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(
                        text = "Real Memes • Real SFX Audio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Real meme photos • Live animated FX • 1-click WhatsApp Packs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD5E1EE)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onNavigateToStudio,
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("hero_ai_studio_btn"),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppEmerald,
                            contentColor = Color(0xFF04210F)
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI & Photo", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onNavigateToTrends,
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("hero_trends_btn"),
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianBg.copy(alpha = 0.65f),
                            contentColor = CyberGold
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Viral Radar", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
