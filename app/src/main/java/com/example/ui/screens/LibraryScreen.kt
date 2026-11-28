package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.PackWithStickers
import com.example.data.StickerEntity
import com.example.ui.components.StickerPackCard
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald
import java.util.Locale

@Composable
fun LibraryScreen(
    allPacks: List<PackWithStickers>,
    settings: AppSettings,
    offlineBytes: Long,
    downloadProgressMap: Map<String, Float>,
    playingStickerId: String?,
    favoriteStickerIds: Set<String>,
    onOpenPack: (String) -> Unit,
    onAddToWhatsApp: (PackWithStickers) -> Unit,
    onDownloadOffline: (String) -> Unit,
    onStickerTap: (StickerEntity) -> Unit,
    onToggleFavorite: (StickerEntity, String) -> Unit,
    onCreatePack: (String, String) -> Unit,
    onDeletePack: (String) -> Unit,
    onGoToStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Offline Ready, 1 = My Custom Packs
    var showCreateDialog by remember { mutableStateOf(false) }

    val offlinePacks = remember(allPacks) { allPacks.filter { it.pack.isDownloadedOffline } }
    val customPacks = remember(allPacks) { allPacks.filter { it.pack.isUserCreated } }
    val displayedPacks = if (selectedTab == 0) offlinePacks else customPacks

    val storageText = remember(offlineBytes) {
        when {
            offlineBytes >= 1_048_576L -> String.format(Locale.US, "%.2f MB", offlineBytes / 1_048_576f)
            else -> "${(offlineBytes / 1024L).coerceAtLeast(1)} KB"
        }
    }

    if (showCreateDialog) {
        CreatePackDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, publisher ->
                onCreatePack(name, publisher)
                showCreateDialog = false
                selectedTab = 1
            }
        )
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
            item(key = "library_stats") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.dp, OutlineCarbon)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "My Packs & Offline Vault",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "100% offline WebP storage • Instant WhatsApp sync",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { showCreateDialog = true },
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("create_new_pack_btn"),
                                shape = RoundedCornerShape(13.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppEmerald,
                                    contentColor = Color(0xFF04210F)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Pack", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile(
                                label = "Offline Packs",
                                value = offlinePacks.size.toString(),
                                color = ElectricCyan,
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                label = "Local Cache",
                                value = storageText,
                                color = CyberGold,
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                label = "WA Exports",
                                value = settings.totalWhatsAppExports.toString(),
                                color = WhatsAppEmerald,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item(key = "library_tabs") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("library_tab_offline"),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = ElectricCyan,
                            activeContentColor = Color(0xFF031F24),
                            inactiveContainerColor = CarbonSurface,
                            inactiveContentColor = Color.White
                        )
                    ) {
                        Text("Offline (${offlinePacks.size})", style = MaterialTheme.typography.labelLarge)
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("library_tab_custom"),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = WhatsAppEmerald,
                            activeContentColor = Color(0xFF04210F),
                            inactiveContainerColor = CarbonSurface,
                            inactiveContentColor = Color.White
                        )
                    ) {
                        Text("My Custom (${customPacks.size})", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (displayedPacks.isEmpty()) {
                item(key = "empty_library") {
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
                                imageVector = if (selectedTab == 0) Icons.Default.DownloadDone else Icons.Default.FolderSpecial,
                                contentDescription = null,
                                tint = CyberGold,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = if (selectedTab == 0) "No offline packs saved yet" else "No custom packs created yet",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = if (selectedTab == 0) {
                                    "Tap 'Offline' on any pack in Discover to save all stickers locally for offline use."
                                } else {
                                    "Create a custom pack with AI Studio or your own photos & voice drops!"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onGoToStudio,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppEmerald,
                                    contentColor = Color(0xFF04210F)
                                )
                            ) {
                                Text("Create in Studio", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
                items(displayedPacks, key = { it.pack.id }) { pws ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        StickerPackCard(
                            packWithStickers = pws,
                            downloadProgress = downloadProgressMap[pws.pack.id],
                            playingStickerId = playingStickerId,
                            onOpenPack = { onOpenPack(pws.pack.id) },
                            onAddToWhatsApp = { onAddToWhatsApp(pws) },
                            onDownloadOffline = { onDownloadOffline(pws.pack.id) },
                            onStickerTap = onStickerTap,
                            favoriteStickerIds = favoriteStickerIds,
                            onToggleFavorite = onToggleFavorite
                        )
                        if (pws.pack.isUserCreated) {
                            IconButton(
                                onClick = { onDeletePack(pws.pack.id) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .testTag("delete_pack_${pws.pack.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete pack",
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

@Composable
private fun StatTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCarbon
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CreatePackDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, publisher: String) -> Unit
) {
    var packName by remember { mutableStateOf("") }
    var publisher by remember { mutableStateOf("SigmaOG Creator") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        title = { Text("Create Sticker Pack", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = packName,
                    onValueChange = { packName = it },
                    label = { Text("Pack Name (e.g., Squad Memes)") },
                    singleLine = true,
                    modifier = Modifier.testTag("new_pack_name_input")
                )
                OutlinedTextField(
                    value = publisher,
                    onValueChange = { publisher = it },
                    label = { Text("Creator / Publisher") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(packName, publisher) },
                enabled = packName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppEmerald,
                    contentColor = Color(0xFF04210F)
                ),
                modifier = Modifier.testTag("confirm_create_pack_btn")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
