package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.PackWithStickers
import com.example.data.StickerEntity
import com.example.ui.TrendScanUiState
import com.example.ui.components.StickerPackCard
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TrendsScreen(
    packs: List<PackWithStickers>,
    settings: AppSettings,
    trendScanState: TrendScanUiState,
    downloadProgressMap: Map<String, Float>,
    playingStickerId: String?,
    favoriteStickerIds: Set<String>,
    onToggleAutoSync: (Boolean) -> Unit,
    onScanNow: () -> Unit,
    onOpenPack: (String) -> Unit,
    onAddToWhatsApp: (PackWithStickers) -> Unit,
    onDownloadOffline: (String) -> Unit,
    onStickerTap: (StickerEntity) -> Unit,
    onToggleFavorite: (StickerEntity, String) -> Unit,
    onCopyPackLink: (PackWithStickers) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val trendingPacks = remember(packs) {
        packs.filter { it.pack.isTrending }.sortedByDescending { it.pack.createdAt }
    }
    val lastSyncLabel = remember(settings.lastTrendSyncMillis) {
        if (settings.lastTrendSyncMillis == 0L) {
            "Ready for first live AI scan"
        } else {
            val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
            "Last synced: ${fmt.format(Date(settings.lastTrendSyncMillis))}"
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
            item(key = "radar_header") {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.dp, HyperMagenta.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        HyperMagenta.copy(alpha = 0.14f),
                                        CarbonSurface,
                                        WhatsAppEmerald.copy(alpha = 0.10f)
                                    )
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Radar,
                                contentDescription = null,
                                tint = HyperMagenta,
                                modifier = Modifier.size(30.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Social Trend Radar",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "Auto-discovers viral Instagram Reels, YouTube Shorts, X & Desi Vinglish trends",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Background WorkManager Toggle
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ElevatedCarbon
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Background Auto-Discovery (Every 6h)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = lastSyncLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CyberGold
                                    )
                                }
                                Switch(
                                    checked = settings.autoTrendSyncEnabled,
                                    onCheckedChange = onToggleAutoSync,
                                    modifier = Modifier.testTag("auto_trend_sync_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color(0xFF04210F),
                                        checkedTrackColor = WhatsAppEmerald
                                    )
                                )
                            }
                        }

                        Button(
                            onClick = onScanNow,
                            enabled = trendScanState !is TrendScanUiState.Scanning,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("scan_viral_trends_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HyperMagenta,
                                contentColor = Color.White
                            )
                        ) {
                            if (trendScanState is TrendScanUiState.Scanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Scanning Reels, Shorts & Desi Memes...", style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Scan & Add Viral Trends Now", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        if (trendScanState is TrendScanUiState.Error) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DangerRed.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = trendScanState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFFFB4B4),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "viral_packs_heading") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Whatshot,
                        contentDescription = null,
                        tint = CyberGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Live Discovered Packs (${trendingPacks.size})",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            items(trendingPacks, key = { it.pack.id }) { pws ->
                StickerPackCard(
                    packWithStickers = pws,
                    downloadProgress = downloadProgressMap[pws.pack.id],
                    playingStickerId = playingStickerId,
                    onOpenPack = { onOpenPack(pws.pack.id) },
                    onAddToWhatsApp = { onAddToWhatsApp(pws) },
                    onDownloadOffline = { onDownloadOffline(pws.pack.id) },
                    onStickerTap = onStickerTap,
                    favoriteStickerIds = favoriteStickerIds,
                    onToggleFavorite = onToggleFavorite,
                    onCopyPackLink = { onCopyPackLink(pws) }
                )
            }
        }
    }
}
