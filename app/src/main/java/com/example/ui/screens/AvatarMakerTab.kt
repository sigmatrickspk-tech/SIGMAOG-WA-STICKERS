package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AvatarEmotionTemplate
import com.example.data.PackWithStickers
import com.example.ui.AvatarMakerUiState
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald

@Composable
fun AvatarMakerContent(
    avatarMakerState: AvatarMakerUiState,
    createdAvatarPack: PackWithStickers?,
    isBuildingAvatarPack: Boolean,
    onUploadPhotoForAvatar: (Uri) -> Unit,
    onConfirmAvatar: () -> Unit,
    onResetAvatar: () -> Unit,
    onBuildAvatarPack: (packName: String, templates: List<AvatarEmotionTemplate>, animatedWebp: Boolean) -> Unit,
    onAddCreatedPackToWhatsApp: (PackWithStickers) -> Unit,
    onOpenCreatedPack: (String) -> Unit
) {
    var packName by rememberSaveable { mutableStateOf("My Avatar • SigmaOG WA Stickers") }
    var animatedWebp by rememberSaveable { mutableStateOf(false) }
    var selectedTemplateIds by rememberSaveable {
        mutableStateOf(
            listOf(
                AvatarEmotionTemplate.FUNNY_ROFL.id,
                AvatarEmotionTemplate.SAD_MOYE.id,
                AvatarEmotionTemplate.ANGRY_ROAST.id,
                AvatarEmotionTemplate.SIGMA_BOSS.id,
                AvatarEmotionTemplate.THUMBS_UP.id,
                AvatarEmotionTemplate.PARTY_DANCE.id
            )
        )
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadPhotoForAvatar(uri)
        }
    }

    val stepNumber = when (avatarMakerState) {
        is AvatarMakerUiState.Idle,
        is AvatarMakerUiState.Generating,
        is AvatarMakerUiState.Error -> 1
        is AvatarMakerUiState.AwaitingConfirmation -> 2
        is AvatarMakerUiState.Confirmed -> 3
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Step Progress Banner
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = CarbonSurface),
            border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                WhatsAppEmerald.copy(alpha = 0.14f),
                                HyperMagenta.copy(alpha = 0.12f),
                                CarbonSurface
                            )
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.sigmaog_creator_avatar),
                        contentDescription = "SIGMA OG 1 Avatar Example",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .border(2.dp, WhatsAppEmerald, CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Face-to-Avatar Sticker Pack",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Upload your selfie → Confirm your cartoon avatar → Auto-fit onto 12 clean Emotion & Action templates!",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StepPill("1. Photo", active = stepNumber >= 1, current = stepNumber == 1, modifier = Modifier.weight(1f))
                    StepPill("2. Confirm", active = stepNumber >= 2, current = stepNumber == 2, modifier = Modifier.weight(1f))
                    StepPill("3. Pack", active = stepNumber >= 3, current = stepNumber == 3, modifier = Modifier.weight(1f))
                }
            }
        }

        // STEP 1: Upload / Generating / Error
        when (avatarMakerState) {
            is AvatarMakerUiState.Idle,
            is AvatarMakerUiState.Error -> {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.dp, OutlineCarbon)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (avatarMakerState is AvatarMakerUiState.Error) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF3F1D24),
                                border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = avatarMakerState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFCA5A5),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(WhatsAppEmerald.copy(alpha = 0.16f))
                                .border(1.5.dp, WhatsAppEmerald.copy(alpha = 0.7f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Face,
                                contentDescription = null,
                                tint = WhatsAppEmerald,
                                modifier = Modifier.size(42.dp)
                            )
                        }

                        Text(
                            text = "Upload Your Photo",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "We turn your face into a clean cartoon avatar head first and show it to you for confirmation before creating your sticker pack.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Button(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("avatar_upload_photo_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppEmerald,
                                contentColor = Color(0xFF04210F)
                            )
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose Selfie & Generate Avatar", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            is AvatarMakerUiState.Generating -> {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = WhatsAppEmerald)
                        Text(
                            text = avatarMakerState.statusLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Extracting crisp transparent head cutout for zero-mess templates...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // STEP 2: EXPLICIT USER CONFIRMATION BEFORE MAKING STICKER PACK
            is AvatarMakerUiState.AwaitingConfirmation -> {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.5.dp, CyberGold.copy(alpha = 0.8f)),
                    modifier = Modifier.testTag("avatar_confirmation_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CyberGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "STEP 2 • CONFIRM YOUR FACE AVATAR",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = CyberGold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(196.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color(0xFF1A2634), ObsidianBg)
                                    )
                                )
                                .border(2.dp, WhatsAppEmerald.copy(alpha = 0.7f), RoundedCornerShape(24.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = avatarMakerState.avatarHead.asImageBitmap(),
                                contentDescription = "Generated face avatar preview for confirmation",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(172.dp)
                                    .padding(8.dp)
                            )
                        }

                        Text(
                            text = if (avatarMakerState.usedCloudAi) {
                                "AI Cartoon Avatar Ready! Confirm to continue"
                            } else {
                                "Cartoon Avatar Ready! Confirm to continue"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Once you confirm, your face avatar will be aligned seamlessly onto Funny, Sad, Angry, Sigma, Love & Action sticker templates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Button(
                            onClick = onConfirmAvatar,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("confirm_avatar_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppEmerald,
                                contentColor = Color(0xFF04210F)
                            )
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Confirm Avatar & Choose Templates", style = MaterialTheme.typography.labelLarge)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("retry_avatar_btn"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Try Another Photo", style = MaterialTheme.typography.labelMedium)
                            }

                            OutlinedButton(
                                onClick = onResetAvatar,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, OutlineCarbon),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Text("Cancel", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // STEP 3: CONFIRMED AVATAR -> PICK EMOTION/ACTION TEMPLATES -> BUILD & 1-CLICK WHATSAPP
            is AvatarMakerUiState.Confirmed -> {
                ConfirmedAvatarTemplateBuilderCard(
                    avatarHead = avatarMakerState.avatarHead,
                    packName = packName,
                    onPackNameChange = { packName = it },
                    animatedWebp = animatedWebp,
                    onAnimatedChange = { animatedWebp = it },
                    selectedTemplateIds = selectedTemplateIds,
                    onToggleTemplate = { tplId ->
                        selectedTemplateIds = if (tplId in selectedTemplateIds) {
                            if (selectedTemplateIds.size > 3) selectedTemplateIds - tplId else selectedTemplateIds
                        } else {
                            selectedTemplateIds + tplId
                        }
                    },
                    onSelectPreset = { ids -> selectedTemplateIds = ids },
                    isBuilding = isBuildingAvatarPack,
                    onChangePhoto = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onBuildPack = {
                        val chosen = AvatarEmotionTemplate.entries.filter { it.id in selectedTemplateIds }
                        onBuildAvatarPack(packName, chosen, animatedWebp)
                    }
                )
            }
        }

        // Celebratory Instant 1-Click WhatsApp Export Card once User Avatar Pack is built!
        if (createdAvatarPack != null) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E2318)),
                border = BorderStroke(1.5.dp, WhatsAppEmerald),
                modifier = Modifier.testTag("created_avatar_pack_ready_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = WhatsAppEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Your Avatar Pack Is Ready!",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "${createdAvatarPack.pack.name} • ${createdAvatarPack.publishedStickers.size} stickers • made by SIGMA OG 1",
                                style = MaterialTheme.typography.labelSmall,
                                color = WhatsAppEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onAddCreatedPackToWhatsApp(createdAvatarPack) },
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("add_avatar_pack_whatsapp_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppEmerald,
                                contentColor = Color(0xFF04210F)
                            )
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add to WhatsApp", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = { onOpenCreatedPack(createdAvatarPack.pack.id) },
                            modifier = Modifier
                                .weight(0.9f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGold)
                        ) {
                            Text("Preview Pack", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmedAvatarTemplateBuilderCard(
    avatarHead: Bitmap,
    packName: String,
    onPackNameChange: (String) -> Unit,
    animatedWebp: Boolean,
    onAnimatedChange: (Boolean) -> Unit,
    selectedTemplateIds: List<String>,
    onToggleTemplate: (String) -> Unit,
    onSelectPreset: (List<String>) -> Unit,
    isBuilding: Boolean,
    onChangePhoto: () -> Unit,
    onBuildPack: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Confirmed Avatar Header Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(ObsidianBg)
                        .border(2.dp, WhatsAppEmerald, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = avatarHead.asImageBitmap(),
                        contentDescription = "Confirmed user face avatar",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(54.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Avatar Confirmed ✓",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = WhatsAppEmerald
                    )
                    Text(
                        text = "Select 3–12 emotion & action templates below",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onChangePhoto,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, OutlineCarbon),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                ) {
                    Text("Change", style = MaterialTheme.typography.labelSmall)
                }
            }

            OutlinedTextField(
                value = packName,
                onValueChange = onPackNameChange,
                label = { Text("Sticker Pack Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("avatar_pack_name_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = WhatsAppEmerald,
                    unfocusedBorderColor = OutlineCarbon,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            // Animated WebP Toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ElevatedCarbon,
                border = BorderStroke(1.dp, if (animatedWebp) HyperMagenta.copy(alpha = 0.7f) else OutlineCarbon)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = if (animatedWebp) HyperMagenta else CyberGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Animated WhatsApp Stickers",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Text(
                                text = "Export moving Animated WebP frames directly to WhatsApp",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = animatedWebp,
                        onCheckedChange = onAnimatedChange,
                        modifier = Modifier.testTag("avatar_animated_toggle"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = HyperMagenta
                        )
                    )
                }
            }

            // Quick Select Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Templates (${selectedTemplateIds.size}/12)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { onSelectPreset(AvatarEmotionTemplate.entries.map { it.id }) },
                        shape = RoundedCornerShape(50),
                        color = ElevatedCarbon,
                        border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "All 12",
                            style = MaterialTheme.typography.labelSmall,
                            color = WhatsAppEmerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        onClick = {
                            onSelectPreset(
                                listOf(
                                    AvatarEmotionTemplate.FUNNY_ROFL.id,
                                    AvatarEmotionTemplate.SAD_MOYE.id,
                                    AvatarEmotionTemplate.ANGRY_ROAST.id,
                                    AvatarEmotionTemplate.SIGMA_BOSS.id,
                                    AvatarEmotionTemplate.THUMBS_UP.id,
                                    AvatarEmotionTemplate.PARTY_DANCE.id
                                )
                            )
                        },
                        shape = RoundedCornerShape(50),
                        color = ElevatedCarbon,
                        border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Top 6",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // 2-Column Clean Template Selector Grid (no nested LazyGrid inside LazyColumn)
            val rows = remember { AvatarEmotionTemplate.entries.chunked(2) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { tpl ->
                            val isSelected = tpl.id in selectedTemplateIds
                            val accentColor = remember(tpl.accentHex) {
                                runCatching { Color(android.graphics.Color.parseColor(tpl.accentHex)) }
                                    .getOrDefault(WhatsAppEmerald)
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onToggleTemplate(tpl.id) }
                                    .testTag("avatar_tpl_${tpl.id}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) accentColor.copy(alpha = 0.16f) else ElevatedCarbon,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) accentColor else OutlineCarbon
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = tpl.emojis.substringBefore(","),
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tpl.title,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tpl.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accentColor
                                        )
                                    }
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(accentColor),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = Color(0xFF04150A),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Button(
                onClick = onBuildPack,
                enabled = !isBuilding && selectedTemplateIds.size >= 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("build_avatar_pack_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppEmerald,
                    contentColor = Color(0xFF04210F)
                )
            ) {
                if (isBuilding) {
                    CircularProgressIndicator(
                        color = Color(0xFF04210F),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Building ${selectedTemplateIds.size} Avatar Stickers...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (animatedWebp) {
                            "Create Animated Avatar Pack (${selectedTemplateIds.size})"
                        } else {
                            "Create Avatar Pack (${selectedTemplateIds.size} Stickers)"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun StepPill(
    label: String,
    active: Boolean,
    current: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = when {
            current -> WhatsAppEmerald
            active -> WhatsAppEmerald.copy(alpha = 0.22f)
            else -> ObsidianBg.copy(alpha = 0.7f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (active) WhatsAppEmerald else OutlineCarbon
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = when {
                current -> Color(0xFF04210F)
                active -> WhatsAppEmerald
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp)
        )
    }
}
