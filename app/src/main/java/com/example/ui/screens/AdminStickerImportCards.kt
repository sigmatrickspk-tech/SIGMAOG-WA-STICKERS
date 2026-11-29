package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Preview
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.PackWithStickers
import com.example.ui.AdminLinkPreviewState
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.WhatsAppEmerald

/**
 * Admin Tool 1: Upload 1–30 photos from gallery via zero-permission Android Photo Picker
 * and immediately convert them into clean borderless 512x512 WebP WhatsApp stickers.
 */
@Composable
fun AdminPhotoStickersUploadCard(
    existingPacks: List<PackWithStickers>,
    isUploading: Boolean,
    onUploadPhotos: (uris: List<Uri>, targetPackId: String?, newPackName: String?, category: String) -> Unit
) {
    var selectedPackId by rememberSaveable { mutableStateOf<String?>(null) } // null = create new pack
    var newPackName by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Admin Uploads") }

    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onUploadPhotos(
                uris,
                selectedPackId,
                if (selectedPackId == null) newPackName.ifBlank { "Admin Sticker Pack" } else null,
                category.ifBlank { "Admin Uploads" }
            )
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_photo_stickers_upload_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = null,
                    tint = WhatsAppEmerald,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Upload Photos as Stickers",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Pick up to 30 photos — auto-converted to borderless 512x512 WhatsApp stickers & synced to All-Stickers Mega Pack",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Target Pack Selection Row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item(key = "target_new_pack") {
                    FilterChip(
                        selected = selectedPackId == null,
                        onClick = { selectedPackId = null },
                        label = { Text("+ New Pack", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("admin_upload_target_new"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = WhatsAppEmerald,
                            selectedLabelColor = Color(0xFF04210F)
                        )
                    )
                }
                items(existingPacks.take(12), key = { "target_${it.pack.id}" }) { pws ->
                    FilterChip(
                        selected = selectedPackId == pws.pack.id,
                        onClick = { selectedPackId = pws.pack.id },
                        label = {
                            Text(
                                text = pws.pack.name,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan,
                            selectedLabelColor = Color(0xFF031F24)
                        )
                    )
                }
            }

            if (selectedPackId == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newPackName,
                        onValueChange = { newPackName = it },
                        label = { Text("New Pack Name") },
                        placeholder = { Text("e.g. Funny Desi Pack") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("admin_upload_pack_name_input")
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        placeholder = { Text("Funny / Greetings") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("admin_upload_category_input")
                    )
                }
            }

            Button(
                onClick = {
                    multiPhotoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isUploading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_pick_photos_upload_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppEmerald,
                    contentColor = Color(0xFF04210F)
                )
            ) {
                if (isUploading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF04210F)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Converting Photos to Stickers...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (selectedPackId == null) "Pick Photos & Create Sticker Pack" else "Pick Photos & Add to Selected Pack",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

/**
 * Admin Tool 2: Paste any WhatsApp sticker sharing link (getstickerpack.com, sticker.ly, sigstick.com,
 * whatsticker.online, combot.org, .wastickers), preview ALL extracted stickers in a live borderless
 * grid, customize title/category, and publish directly to the app & WhatsApp export.
 */
@Composable
fun AdminWhatsAppLinkImporterCard(
    previewState: AdminLinkPreviewState,
    isPublishing: Boolean,
    onFetchPreview: (String) -> Unit,
    onPublishPack: (customTitle: String, customCategory: String) -> Unit,
    onClearPreview: () -> Unit
) {
    val context = LocalContext.current
    var shareUrl by rememberSaveable { mutableStateOf("") }
    var editedTitle by rememberSaveable { mutableStateOf("") }
    var editedCategory by rememberSaveable { mutableStateOf("Online Imported") }

    LaunchedEffect(previewState) {
        if (previewState is AdminLinkPreviewState.Ready) {
            editedTitle = previewState.pack.title
            editedCategory = previewState.pack.category.ifBlank { "Online Imported" }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_wa_link_importer_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Link,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Import WhatsApp Sticker Share Link",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Paste getstickerpack.com, sticker.ly, sigstick.com or .wastickers link — app auto-previews every sticker & lets users add to WhatsApp",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = shareUrl,
                onValueChange = { shareUrl = it },
                label = { Text("WhatsApp Sticker Pack URL") },
                placeholder = { Text("https://getstickerpack.com/stickers/hindi-pack-7") },
                singleLine = true,
                trailingIcon = {
                    if (shareUrl.isNotEmpty()) {
                        IconButton(onClick = {
                            shareUrl = ""
                            onClearPreview()
                        }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear link"
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_wa_link_url_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onFetchPreview(shareUrl) },
                    enabled = shareUrl.isNotBlank() && previewState !is AdminLinkPreviewState.Loading && !isPublishing,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_preview_link_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = Color(0xFF031F24)
                    )
                ) {
                    if (previewState is AdminLinkPreviewState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF031F24)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scanning Link...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Preview,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Preview All Stickers", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }

                OutlinedButton(
                    onClick = {
                        shareUrl = "https://getstickerpack.com/stickers/hindi-pack-7"
                        onFetchPreview(shareUrl)
                    },
                    enabled = previewState !is AdminLinkPreviewState.Loading && !isPublishing,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_quick_hindi_pack7_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGold)
                ) {
                    Text("Hindi Pack 7", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }

            when (previewState) {
                AdminLinkPreviewState.Idle -> Unit
                AdminLinkPreviewState.Loading -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = ElectricCyan.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = ElectricCyan
                            )
                            Text(
                                text = "Extracting all stickers from the link...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                is AdminLinkPreviewState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = DangerRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = previewState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerRed,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                is AdminLinkPreviewState.Ready -> {
                    val pack = previewState.pack
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_link_preview_ready_box"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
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
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = WhatsAppEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${pack.stickerUrls.size} Stickers Found (${pack.sourceLabel})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = WhatsAppEmerald
                                    )
                                }
                                IconButton(
                                    onClick = onClearPreview,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear preview",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = editedTitle,
                                    onValueChange = { editedTitle = it },
                                    label = { Text("Pack Title") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("admin_link_pack_title_input")
                                )
                                OutlinedTextField(
                                    value = editedCategory,
                                    onValueChange = { editedCategory = it },
                                    label = { Text("Category") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .testTag("admin_link_pack_category_input")
                                )
                            }

                            // Borderless 4-Column Live Preview Grid of ALL extracted stickers
                            val previewRows = remember(pack.stickerUrls) {
                                pack.stickerUrls.take(30).chunked(4)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_link_preview_grid"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                previewRows.forEachIndexed { rowIdx, rowUrls ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowUrls.forEachIndexed { colIdx, stickerUrl ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.Transparent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context)
                                                        .data(stickerUrl)
                                                        .size(256)
                                                        .crossfade(true)
                                                        .build(),
                                                    contentDescription = "Preview sticker ${rowIdx * 4 + colIdx + 1}",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(2.dp)
                                                )
                                            }
                                        }
                                        repeat((4 - rowUrls.size).coerceAtLeast(0)) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    onPublishPack(
                                        editedTitle.ifBlank { pack.title },
                                        editedCategory.ifBlank { pack.category }
                                    )
                                },
                                enabled = !isPublishing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("admin_publish_link_pack_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppEmerald,
                                    contentColor = Color(0xFF04210F)
                                )
                            ) {
                                if (isPublishing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF04210F)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Importing & Publishing to App...", style = MaterialTheme.typography.labelLarge)
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.CloudUpload,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Publish Pack to App & WhatsApp",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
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
