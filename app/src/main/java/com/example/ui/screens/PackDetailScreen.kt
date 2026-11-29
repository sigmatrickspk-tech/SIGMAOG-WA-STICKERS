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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PackWithStickers
import com.example.data.StickerEntity
import com.example.data.StickerRepository
import com.example.ui.components.FeatureBadge
import com.example.ui.components.StickerThumbnailTile
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.WhatsAppEmerald
import com.example.whatsapp.WhatsAppExporter
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackDetailScreen(
    packWithStickers: PackWithStickers,
    downloadProgress: Float?,
    playingStickerId: String?,
    favoriteStickerIds: Set<String>,
    onBack: () -> Unit,
    onAddToWhatsApp: () -> Unit,
    onDownloadOffline: () -> Unit,
    onStickerTap: (StickerEntity) -> Unit,
    onToggleFavorite: (StickerEntity, String) -> Unit,
    onDeleteSticker: (StickerEntity) -> Unit,
    onAddMoreInStudio: () -> Unit,
    onCopyPackLink: () -> Unit = {},
    onSharePackLink: () -> Unit = {},
    onAddMasterVolumeToWhatsApp: (Int) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val pack = packWithStickers.pack
    val isMasterPack = pack.id == StickerRepository.ALL_STICKERS_MASTER_PACK_ID
    val stickers = packWithStickers.orderedStickers
    val totalMasterVolumes = remember(stickers.size) { ((stickers.size + 29) / 30).coerceAtLeast(1) }
    val onlinePackUrl = remember(pack.id) { WhatsAppExporter.buildPackOnlineUrl(pack.id) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = pack.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pack_detail_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "pack_hero") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            if (isMasterPack) CyberGold.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "${pack.publisher} • ${stickers.size} stickers • ${pack.trendSource}",
                                style = MaterialTheme.typography.labelMedium,
                                color = WhatsAppEmerald
                            )
                            Text(
                                text = pack.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (pack.isVoiced) {
                                    FeatureBadge("AUDIO SFX", CyberGold, Icons.AutoMirrored.Filled.VolumeUp)
                                }
                                if (pack.isAnimated) {
                                    FeatureBadge("INTERACTIVE FX", HyperMagenta, Icons.Default.Bolt)
                                }
                                if (pack.isDownloadedOffline) {
                                    FeatureBadge("OFFLINE READY", ElectricCyan, Icons.Default.DownloadDone)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onAddToWhatsApp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("detail_add_whatsapp_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = WhatsAppEmerald,
                                        contentColor = Color(0xFF04210F)
                                    )
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            isMasterPack && totalMasterVolumes > 1 -> "Add Part 1 to WhatsApp"
                                            pack.isAddedToWhatsApp -> "Added to WhatsApp"
                                            else -> "Add to WhatsApp"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                OutlinedButton(
                                    onClick = onDownloadOffline,
                                    enabled = downloadProgress == null,
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("detail_offline_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (pack.isDownloadedOffline) ElectricCyan else MaterialTheme.colorScheme.outline
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = if (pack.isDownloadedOffline) ElectricCyan else MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    if (downloadProgress != null) {
                                        CircularProgressIndicator(
                                            progress = { downloadProgress },
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = ElectricCyan
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (pack.isDownloadedOffline) Icons.Default.DownloadDone else Icons.Default.Download,
                                            contentDescription = "Save offline",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(if (pack.isDownloadedOffline) "Offline" else "Save", style = MaterialTheme.typography.labelLarge)
                                }
                            }

                            // Multi-Part WhatsApp Export for All Stickers Mega Pack (>30 stickers)
                            if (isMasterPack && totalMasterVolumes > 1) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("master_pack_volumes_card"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.55f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Add All ${stickers.size} Stickers to WhatsApp ($totalMasterVolumes Parts)",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = WhatsAppEmerald
                                        )
                                        Text(
                                            text = "WhatsApp allows up to 30 stickers per pack. Tap each part below to add every sticker in the app!",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items((1..totalMasterVolumes).toList()) { vol ->
                                                val start = (vol - 1) * 30 + 1
                                                val end = minOf(vol * 30, stickers.size)
                                                Button(
                                                    onClick = { onAddMasterVolumeToWhatsApp(vol) },
                                                    modifier = Modifier.testTag("master_vol_btn_$vol"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = WhatsAppEmerald,
                                                        contentColor = Color(0xFF04210F)
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                                ) {
                                                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Part $vol ($start–$end)",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Online Shareable WhatsApp Pack Link Panel
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pack_online_link_card"),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Link,
                                            contentDescription = null,
                                            tint = CyberGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Online WhatsApp Pack Link",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = CyberGold
                                        )
                                    }
                                    Text(
                                        text = onlinePackUrl,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ElectricCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = onCopyPackLink,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .testTag("detail_copy_pack_link_btn"),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.65f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGold),
                                            contentPadding = PaddingValues(horizontal = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy online pack link",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Copy Link", style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = onSharePackLink,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .testTag("detail_share_pack_link_btn"),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                                            contentPadding = PaddingValues(horizontal = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "Share online pack link",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Share Link", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }

                            if (pack.isUserCreated) {
                                OutlinedButton(
                                    onClick = onAddMoreInStudio,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGold)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (stickers.size < 3) {
                                            "Add ${3 - stickers.size} more sticker(s) for WhatsApp export"
                                        } else {
                                            "Add More Custom Stickers in Studio"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }, key = "tap_hint") {
                    Text(
                        text = "Tap any sticker to test interactive chat animation & hear its voice drop",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                items(stickers, key = { it.id }) { sticker ->
                    Box {
                        StickerThumbnailTile(
                            sticker = sticker,
                            isPlayingVoice = playingStickerId == sticker.id,
                            onClick = { onStickerTap(sticker) },
                            isFavorited = sticker.id in favoriteStickerIds,
                            onToggleFavorite = { onToggleFavorite(sticker, pack.category) }
                        )
                        if (pack.isUserCreated) {
                            IconButton(
                                onClick = { onDeleteSticker(sticker) },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete sticker",
                                    tint = DangerRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
