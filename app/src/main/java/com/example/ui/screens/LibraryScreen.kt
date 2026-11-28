package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.FOLDER_COLOR_PRESETS
import com.example.data.PackWithStickers
import com.example.data.StickerEntity
import com.example.data.StickerPackFolder
import com.example.ui.components.StickerPackCard
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald
import java.util.Locale

private const val TAB_OFFLINE = 0
private const val TAB_FOLDERS = 1
private const val TAB_FAVORITES = 2
private const val TAB_CUSTOM = 3

@Composable
fun LibraryScreen(
    allPacks: List<PackWithStickers>,
    stickerFolders: List<StickerPackFolder>,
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
    onCreateFolder: (name: String, colorHex: String, initialPackId: String?) -> Unit,
    onUpdateFolder: (folderId: String, name: String, colorHex: String) -> Unit,
    onDeleteFolder: (folderId: String) -> Unit,
    onTogglePackInFolder: (folderId: String, packId: String) -> Unit,
    onGoToStudio: () -> Unit,
    onCopyPackLink: (PackWithStickers) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_OFFLINE) }
    var selectedFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreatePackDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var pendingInitialPackIdForNewFolder by remember { mutableStateOf<String?>(null) }
    var editingFolder by remember { mutableStateOf<StickerPackFolder?>(null) }
    var assigningPack by remember { mutableStateOf<PackWithStickers?>(null) }

    val offlinePacks = remember(allPacks) { allPacks.filter { it.pack.isDownloadedOffline } }
    val customPacks = remember(allPacks) { allPacks.filter { it.pack.isUserCreated } }
    val favoritePacks = remember(allPacks, favoriteStickerIds) {
        allPacks.filter { pws -> pws.stickers.any { it.id in favoriteStickerIds } }
    }

    val activeFolder = remember(selectedFolderId, stickerFolders) {
        stickerFolders.firstOrNull { it.id == selectedFolderId }
    }

    val displayedPacks = remember(
        selectedTab,
        activeFolder,
        offlinePacks,
        customPacks,
        favoritePacks,
        allPacks
    ) {
        val base = when (selectedTab) {
            TAB_OFFLINE -> offlinePacks
            TAB_FAVORITES -> favoritePacks
            TAB_CUSTOM -> customPacks
            TAB_FOLDERS -> {
                if (activeFolder != null) {
                    val idSet = activeFolder.packIds.toSet()
                    allPacks.filter { it.pack.id in idSet }
                } else {
                    emptyList()
                }
            }
            else -> offlinePacks
        }
        if (selectedTab != TAB_FOLDERS && activeFolder != null) {
            val idSet = activeFolder.packIds.toSet()
            base.filter { it.pack.id in idSet }
        } else {
            base
        }
    }

    val storageText = remember(offlineBytes) {
        when {
            offlineBytes >= 1_048_576L -> String.format(Locale.US, "%.2f MB", offlineBytes / 1_048_576f)
            else -> "${(offlineBytes / 1024L).coerceAtLeast(1)} KB"
        }
    }

    if (showCreatePackDialog) {
        CreatePackDialog(
            onDismiss = { showCreatePackDialog = false },
            onCreate = { name, publisher ->
                onCreatePack(name, publisher)
                showCreatePackDialog = false
                selectedTab = TAB_CUSTOM
            }
        )
    }

    if (showCreateFolderDialog || editingFolder != null) {
        val targetEdit = editingFolder
        CreateOrEditFolderDialog(
            existingFolder = targetEdit,
            onDismiss = {
                showCreateFolderDialog = false
                editingFolder = null
                pendingInitialPackIdForNewFolder = null
            },
            onConfirm = { name, colorHex ->
                if (targetEdit != null) {
                    onUpdateFolder(targetEdit.id, name, colorHex)
                } else {
                    onCreateFolder(name, colorHex, pendingInitialPackIdForNewFolder)
                    if (pendingInitialPackIdForNewFolder == null) {
                        selectedTab = TAB_FOLDERS
                    }
                }
                showCreateFolderDialog = false
                editingFolder = null
                pendingInitialPackIdForNewFolder = null
            }
        )
    }

    assigningPack?.let { targetPack ->
        AssignPackToFoldersDialog(
            packWithStickers = targetPack,
            folders = stickerFolders,
            onToggleFolder = { folderId -> onTogglePackInFolder(folderId, targetPack.pack.id) },
            onCreateNewFolderAndAdd = {
                val packIdToAttach = targetPack.pack.id
                assigningPack = null
                pendingInitialPackIdForNewFolder = packIdToAttach
                showCreateFolderDialog = true
            },
            onDismiss = { assigningPack = null }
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "My Packs & Folders",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Group offline, custom & favorite packs into custom folders",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    pendingInitialPackIdForNewFolder = null
                                    showCreateFolderDialog = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("create_new_folder_btn"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = Color(0xFF031F24)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New Folder", style = MaterialTheme.typography.labelLarge)
                            }

                            Button(
                                onClick = { showCreatePackDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("create_new_pack_btn"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppEmerald,
                                    contentColor = Color(0xFF04210F)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New Pack", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile(
                                label = "Folders",
                                value = stickerFolders.size.toString(),
                                color = ElectricCyan,
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                label = "Offline",
                                value = offlinePacks.size.toString(),
                                color = WhatsAppEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                label = "Local Cache",
                                value = storageText,
                                color = CyberGold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Section Tabs: Offline | Folders | Favorites | Custom
            item(key = "library_tabs") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item(key = "tab_offline") {
                        FilterChip(
                            selected = selectedTab == TAB_OFFLINE,
                            onClick = { selectedTab = TAB_OFFLINE },
                            label = { Text("Offline (${offlinePacks.size})") },
                            leadingIcon = {
                                Icon(Icons.Default.DownloadDone, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("library_tab_offline"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = Color(0xFF031F24),
                                selectedLeadingIconColor = Color(0xFF031F24),
                                containerColor = CarbonSurface,
                                labelColor = Color.White
                            )
                        )
                    }
                    item(key = "tab_folders") {
                        FilterChip(
                            selected = selectedTab == TAB_FOLDERS,
                            onClick = { selectedTab = TAB_FOLDERS },
                            label = { Text("Folders (${stickerFolders.size})") },
                            leadingIcon = {
                                Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("library_tab_folders"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberGold,
                                selectedLabelColor = Color(0xFF1A1200),
                                selectedLeadingIconColor = Color(0xFF1A1200),
                                containerColor = CarbonSurface,
                                labelColor = Color.White
                            )
                        )
                    }
                    item(key = "tab_favorites") {
                        FilterChip(
                            selected = selectedTab == TAB_FAVORITES,
                            onClick = { selectedTab = TAB_FAVORITES },
                            label = { Text("Favorites (${favoritePacks.size})") },
                            leadingIcon = {
                                Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("library_tab_favorites"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HyperMagenta,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White,
                                containerColor = CarbonSurface,
                                labelColor = Color.White
                            )
                        )
                    }
                    item(key = "tab_custom") {
                        FilterChip(
                            selected = selectedTab == TAB_CUSTOM,
                            onClick = { selectedTab = TAB_CUSTOM },
                            label = { Text("My Custom (${customPacks.size})") },
                            leadingIcon = {
                                Icon(Icons.Default.FolderSpecial, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("library_tab_custom"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WhatsAppEmerald,
                                selectedLabelColor = Color(0xFF04210F),
                                selectedLeadingIconColor = Color(0xFF04210F),
                                containerColor = CarbonSurface,
                                labelColor = Color.White
                            )
                        )
                    }
                }
            }

            // Quick Custom Folder Filter Strip (visible whenever user has folders & not in overview-only mode)
            if (stickerFolders.isNotEmpty()) {
                item(key = "folder_quick_strip") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item(key = "folder_filter_all") {
                            FilterChip(
                                selected = selectedFolderId == null,
                                onClick = { selectedFolderId = null },
                                label = { Text(if (selectedTab == TAB_FOLDERS) "All Folders" else "All Packs") },
                                modifier = Modifier.testTag("folder_chip_all"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElevatedCarbon,
                                    selectedLabelColor = Color.White,
                                    containerColor = CarbonSurface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                        items(stickerFolders, key = { "chip_${it.id}" }) { folder ->
                            val accent = parseFolderColor(folder.colorHex)
                            val isSelected = selectedFolderId == folder.id
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedFolderId = if (isSelected) null else folder.id
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                },
                                label = {
                                    Text("${folder.name} (${folder.packIds.size})")
                                },
                                modifier = Modifier.testTag("folder_chip_${folder.id}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.24f),
                                    selectedLabelColor = Color.White,
                                    containerColor = CarbonSurface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }

            // TAB_FOLDERS: Show Folder Management Cards (or active folder header + packs inside)
            if (selectedTab == TAB_FOLDERS) {
                if (stickerFolders.isEmpty()) {
                    item(key = "empty_folders") {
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
                                    imageVector = Icons.Default.CreateNewFolder,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "No Custom Folders Yet",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "Create folders like 'Squad Roasts', 'Daily Chai', or 'Favorite Memes' to group your sticker packs neatly.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        pendingInitialPackIdForNewFolder = null
                                        showCreateFolderDialog = true
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("create_first_folder_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = Color(0xFF031F24)
                                    )
                                ) {
                                    Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Create First Folder", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                } else if (activeFolder == null) {
                    items(stickerFolders, key = { "folder_card_${it.id}" }) { folder ->
                        val folderPacks = remember(folder.packIds, allPacks) {
                            val idSet = folder.packIds.toSet()
                            allPacks.filter { it.pack.id in idSet }
                        }
                        FolderSummaryCard(
                            folder = folder,
                            packCount = folderPacks.size,
                            stickerCount = folderPacks.sumOf { it.stickers.size },
                            previewPackNames = folderPacks.take(3).map { it.pack.name },
                            onOpenFolder = { selectedFolderId = folder.id },
                            onEditFolder = { editingFolder = folder },
                            onDeleteFolder = {
                                if (selectedFolderId == folder.id) selectedFolderId = null
                                onDeleteFolder(folder.id)
                            }
                        )
                    }
                } else {
                    item(key = "active_folder_header_${activeFolder.id}") {
                        val accent = parseFolderColor(activeFolder.colorHex)
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FolderOpen,
                                            contentDescription = null,
                                            tint = accent
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = activeFolder.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${displayedPacks.size} pack(s) grouped in this folder",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = accent
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { editingFolder = activeFolder },
                                        modifier = Modifier.testTag("edit_active_folder_btn")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Rename folder", tint = CyberGold)
                                    }
                                    TextButton(
                                        onClick = { selectedFolderId = null },
                                        modifier = Modifier.testTag("back_to_all_folders_btn")
                                    ) {
                                        Text("All Folders", color = ElectricCyan)
                                    }
                                }
                            }
                        }
                    }

                    if (displayedPacks.isEmpty()) {
                        item(key = "empty_active_folder") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = CarbonSurface,
                                border = BorderStroke(1.dp, OutlineCarbon)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "No packs in '${activeFolder.name}' yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Open Offline, Favorites, or My Custom and tap the Folder icon on any sticker pack to add it here.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            selectedFolderId = null
                                            selectedTab = TAB_OFFLINE
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Browse My Packs")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pack List (for Offline / Favorites / Custom OR inside an opened Custom Folder)
            if (selectedTab != TAB_FOLDERS || activeFolder != null) {
                if (displayedPacks.isEmpty() && selectedTab != TAB_FOLDERS) {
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
                                    imageVector = when (selectedTab) {
                                        TAB_FAVORITES -> Icons.Default.Favorite
                                        TAB_OFFLINE -> Icons.Default.DownloadDone
                                        else -> Icons.Default.FolderSpecial
                                    },
                                    contentDescription = null,
                                    tint = CyberGold,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = when {
                                        activeFolder != null -> "No matching packs in '${activeFolder.name}'"
                                        selectedTab == TAB_FAVORITES -> "No favorited sticker packs yet"
                                        selectedTab == TAB_OFFLINE -> "No offline packs saved yet"
                                        else -> "No custom packs created yet"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = when {
                                        activeFolder != null -> "Tap 'All Packs' above or assign packs to this folder using the folder button."
                                        selectedTab == TAB_FAVORITES -> "Tap the heart on any sticker to favorite it, then group your favorite packs into custom folders!"
                                        selectedTab == TAB_OFFLINE -> "Tap 'Offline' on any pack in Discover to save all stickers locally for offline use."
                                        else -> "Create a custom pack with AI Studio or your own photos & voice drops!"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        if (activeFolder != null) {
                                            selectedFolderId = null
                                        } else {
                                            onGoToStudio()
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = WhatsAppEmerald,
                                        contentColor = Color(0xFF04210F)
                                    )
                                ) {
                                    Text(
                                        text = if (activeFolder != null) "Clear Folder Filter" else "Create in Studio",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                } else if (displayedPacks.isNotEmpty()) {
                    items(displayedPacks, key = { "pack_${it.pack.id}" }) { pws ->
                        val assignedFolders = remember(stickerFolders, pws.pack.id) {
                            stickerFolders.filter { pws.pack.id in it.packIds }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            // Folder membership pills + quick assign row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (assignedFolders.isEmpty()) {
                                        item(key = "unfiled_${pws.pack.id}") {
                                            Text(
                                                text = "Not in a folder",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        items(assignedFolders, key = { "tag_${pws.pack.id}_${it.id}" }) { fld ->
                                            val accent = parseFolderColor(fld.colorHex)
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = accent.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                                                modifier = Modifier.clickable {
                                                    selectedFolderId = fld.id
                                                    selectedTab = TAB_FOLDERS
                                                }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Folder,
                                                        contentDescription = null,
                                                        tint = accent,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = fld.name,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { assigningPack = pws },
                                        modifier = Modifier.testTag("assign_folder_${pws.pack.id}"),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CreateNewFolder,
                                            contentDescription = "Organize pack into folders",
                                            tint = if (assignedFolders.isNotEmpty()) CyberGold else ElectricCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (assignedFolders.isEmpty()) "Add to Folder" else "Folders (${assignedFolders.size})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (assignedFolders.isNotEmpty()) CyberGold else ElectricCyan
                                        )
                                    }

                                    if (pws.pack.isUserCreated) {
                                        IconButton(
                                            onClick = { onDeletePack(pws.pack.id) },
                                            modifier = Modifier.testTag("delete_pack_${pws.pack.id}")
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
        }
    }
}

@Composable
private fun FolderSummaryCard(
    folder: StickerPackFolder,
    packCount: Int,
    stickerCount: Int,
    previewPackNames: List<String>,
    onOpenFolder: () -> Unit,
    onEditFolder: () -> Unit,
    onDeleteFolder: () -> Unit
) {
    val accent = parseFolderColor(folder.colorHex)
    Card(
        onClick = onOpenFolder,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("folder_card_${folder.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.2f))
                    .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = "Custom folder ${folder.name}",
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$packCount pack(s) • $stickerCount stickers",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
                if (previewPackNames.isNotEmpty()) {
                    Text(
                        text = previewPackNames.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEditFolder,
                    modifier = Modifier.testTag("edit_folder_${folder.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit folder",
                        tint = CyberGold
                    )
                }
                IconButton(
                    onClick = onDeleteFolder,
                    modifier = Modifier.testTag("delete_folder_${folder.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete folder",
                        tint = DangerRed
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateOrEditFolderDialog(
    existingFolder: StickerPackFolder?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, colorHex: String) -> Unit
) {
    var folderName by remember(existingFolder) { mutableStateOf(existingFolder?.name ?: "") }
    var selectedHex by remember(existingFolder) { mutableStateOf(existingFolder?.colorHex ?: FOLDER_COLOR_PRESETS.first().first) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        title = {
            Text(
                text = if (existingFolder == null) "Create Custom Folder" else "Edit Folder",
                color = Color.White
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { if (it.length <= 40) folderName = it },
                    label = { Text("Folder Name (e.g., Squad Roasts)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_name_input")
                )
                Text(
                    text = "Folder Accent Color",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FOLDER_COLOR_PRESETS.forEach { (hex, label) ->
                        val color = parseFolderColor(hex)
                        val isSelected = selectedHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) Color.White else OutlineCarbon,
                                    shape = CircleShape
                                )
                                .clickable { selectedHex = hex }
                                .testTag("folder_color_$label"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected color $label",
                                    tint = Color.Black,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(folderName, selectedHex) },
                enabled = folderName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = Color(0xFF031F24)
                ),
                modifier = Modifier.testTag("confirm_folder_btn")
            ) {
                Text(if (existingFolder == null) "Create Folder" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AssignPackToFoldersDialog(
    packWithStickers: PackWithStickers,
    folders: List<StickerPackFolder>,
    onToggleFolder: (folderId: String) -> Unit,
    onCreateNewFolderAndAdd: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Organize Into Folders", color = Color.White)
                Text(
                    text = packWithStickers.pack.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberGold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (folders.isEmpty()) {
                    Text(
                        text = "You haven't created any folders yet. Create one now and this pack will be added automatically!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    folders.forEach { folder ->
                        val checked = packWithStickers.pack.id in folder.packIds
                        val accent = parseFolderColor(folder.colorHex)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (checked) accent.copy(alpha = 0.16f) else ElevatedCarbon,
                            border = BorderStroke(1.dp, if (checked) accent else OutlineCarbon),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleFolder(folder.id) }
                                .testTag("toggle_pack_folder_${folder.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${folder.packIds.size} pack(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { onToggleFolder(folder.id) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = accent,
                                        checkmarkColor = Color.Black
                                    )
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = OutlineCarbon, modifier = Modifier.padding(vertical = 4.dp))
                OutlinedButton(
                    onClick = onCreateNewFolderAndAdd,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dialog_create_new_folder_btn"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                ) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create New Folder & Add")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppEmerald,
                    contentColor = Color(0xFF04210F)
                ),
                modifier = Modifier.testTag("done_assign_folders_btn")
            ) {
                Text("Done")
            }
        }
    )
}

private fun parseFolderColor(hex: String): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }
        .getOrDefault(WhatsAppEmerald)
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
