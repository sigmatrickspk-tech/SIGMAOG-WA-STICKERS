package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.filled.Send
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.core.content.ContextCompat
import com.example.audio.MemeSoundEffect
import com.example.audio.RealMemeAudioEngine
import com.example.data.AvatarEmotionTemplate
import com.example.data.PackWithStickers
import com.example.data.StickerAiStyle
import com.example.data.StickerAnimationStyle
import com.example.data.StickerCutoutShape
import com.example.ui.AiImageGenUiState
import com.example.ui.AvatarMakerUiState
import com.example.ui.VinglishIdeasUiState
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald

private val quickAiPrompts = listOf(
    "Cool desi cat sipping masala chai wearing neon shades",
    "Funny Pakistani cricket fan celebrating a giant sixer",
    "Sigma sunglasses boss holding biryani plate",
    "Expressive cartoon bro laughing on smartphone"
)

private val textSwatches = listOf(
    "#FFFFFF" to Color.White,
    "#FFB300" to CyberGold,
    "#25D366" to WhatsAppEmerald,
    "#FF3B8D" to HyperMagenta,
    "#00E5FF" to ElectricCyan
)

@Composable
fun AiStudioScreen(
    allPacks: List<PackWithStickers>,
    aiImageState: AiImageGenUiState,
    vinglishIdeasState: VinglishIdeasUiState,
    pickedPhotoBitmap: Bitmap?,
    isAutoCropping: Boolean,
    isPhotoAutoCropped: Boolean,
    isAiAutoCropped: Boolean,
    edgeCropSensitivity: Float,
    lastAutoCropInfo: String?,
    isRecordingVoice: Boolean,
    recordedVoicePath: String?,
    onGenerateAiSticker: (String, StickerAiStyle) -> Unit,
    onRemixPhotoWithAi: (StickerAiStyle, String) -> Unit,
    onGenerateVinglishIdeas: (String) -> Unit,
    onPhotoPicked: (android.net.Uri) -> Unit,
    onAutoCropBackground: (isAiTab: Boolean, sensitivity: Float) -> Unit,
    onRestoreOriginalBitmap: (isAiTab: Boolean) -> Unit,
    onEdgeSensitivityChange: (Float) -> Unit,
    onImportRealAudio: (android.net.Uri) -> Unit,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: () -> Unit,
    onPreviewVoice: (String, String, String) -> Unit,
    onSaveSticker: (
        bitmap: Bitmap,
        targetPackId: String?,
        newPackName: String?,
        shape: StickerCutoutShape,
        captionTop: String,
        captionBottom: String,
        textColorHex: String,
        borderColorHex: String,
        voiceText: String,
        voiceAudioPath: String,
        emojis: String,
        animationStyle: StickerAnimationStyle,
        soundEffectKey: String
    ) -> Unit,
    onSaveAndAddToWhatsApp: (
        bitmap: Bitmap,
        targetPackId: String?,
        newPackName: String?,
        shape: StickerCutoutShape,
        captionTop: String,
        captionBottom: String,
        textColorHex: String,
        borderColorHex: String,
        voiceText: String,
        voiceAudioPath: String,
        emojis: String,
        animationStyle: StickerAnimationStyle,
        soundEffectKey: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    initialTab: Int = 0,
    avatarMakerState: AvatarMakerUiState = AvatarMakerUiState.Idle,
    createdAvatarPack: PackWithStickers? = null,
    isBuildingAvatarPack: Boolean = false,
    onUploadPhotoForAvatar: (android.net.Uri) -> Unit = {},
    onConfirmAvatar: () -> Unit = {},
    onResetAvatar: () -> Unit = {},
    onBuildAvatarPack: (packName: String, templates: List<AvatarEmotionTemplate>, animatedWebp: Boolean) -> Unit = { _, _, _ -> },
    onAddCreatedAvatarPackToWhatsApp: (PackWithStickers) -> Unit = {},
    onOpenCreatedAvatarPack: (String) -> Unit = {},
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab) } // 0 = Avatar Pack, 1 = Photo, 2 = AI Art
    LaunchedEffect(initialTab) {
        selectedTab = initialTab
    }
    var promptText by rememberSaveable { mutableStateOf("") }
    var selectedAiStyle by rememberSaveable { mutableStateOf(StickerAiStyle.DESI_COMIC) }
    var selectedShape by rememberSaveable { mutableStateOf(StickerCutoutShape.ROUNDED_BADGE) }
    var captionTop by rememberSaveable { mutableStateOf("KYA BOLTI PUBLIC") }
    var captionBottom by rememberSaveable { mutableStateOf("FULL VIBES 🔥") }
    var voiceScript by rememberSaveable { mutableStateOf("Kya bolti public! Full sigma vibes!") }
    var selectedTextColorHex by rememberSaveable { mutableStateOf("#FFFFFF") }
    var selectedBorderColorHex by rememberSaveable { mutableStateOf("#25D366") }
    var selectedAnimation by rememberSaveable { mutableStateOf(StickerAnimationStyle.BOUNCE) }
    var selectedSoundEffect by rememberSaveable { mutableStateOf(MemeSoundEffect.AIRHORN_HYPE) }
    var selectedPackId by rememberSaveable { mutableStateOf<String?>(null) }
    var newPackName by rememberSaveable { mutableStateOf("My SigmaOG Pack") }

    val context = LocalContext.current

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPhotoPicked(uri)
        }
    }

    // Zero-permission system audio file picker for attaching real MP3/WAV/M4A meme audio
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportRealAudio(uri)
        }
    }

    // Runtime RECORD_AUDIO permission for custom voice drops
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceRecord()
        } else {
            onShowMessage("Microphone permission is needed to record a custom voice drop. You can still use Vinglish TTS!")
        }
    }

    val isAiTab = selectedTab == 2
    val activeBitmap: Bitmap? = if (isAiTab) {
        (aiImageState as? AiImageGenUiState.Success)?.bitmap
    } else {
        pickedPhotoBitmap
    }
    val isActiveAutoCropped = if (isAiTab) isAiAutoCropped else isPhotoAutoCropped

    val customPacks = remember(allPacks) { allPacks.filter { it.pack.isUserCreated } }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "studio_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Sticker Maker Studio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 3),
                            modifier = Modifier.testTag("studio_mode_avatar"),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = WhatsAppEmerald,
                                activeContentColor = Color(0xFF04210F),
                                inactiveContainerColor = CarbonSurface,
                                inactiveContentColor = Color.White
                            )
                        ) {
                            Text("Avatar Pack", style = MaterialTheme.typography.labelMedium)
                        }
                        SegmentedButton(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 3),
                            modifier = Modifier.testTag("studio_mode_photo"),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = WhatsAppEmerald,
                                activeContentColor = Color(0xFF04210F),
                                inactiveContainerColor = CarbonSurface,
                                inactiveContentColor = Color.White
                            )
                        ) {
                            Text("Photo", style = MaterialTheme.typography.labelMedium)
                        }
                        SegmentedButton(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            shape = SegmentedButtonDefaults.itemShape(2, 3),
                            modifier = Modifier.testTag("studio_mode_ai"),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = WhatsAppEmerald,
                                activeContentColor = Color(0xFF04210F),
                                inactiveContainerColor = CarbonSurface,
                                inactiveContentColor = Color.White
                            )
                        ) {
                            Text("AI Art", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // TAB 0: CUSTOM FACE-TO-AVATAR STICKER PACK MAKER (Upload -> Confirm Avatar -> Templates -> 1-Click WhatsApp)
            if (selectedTab == 0) {
                item(key = "avatar_maker_content") {
                    AvatarMakerContent(
                        avatarMakerState = avatarMakerState,
                        createdAvatarPack = createdAvatarPack,
                        isBuildingAvatarPack = isBuildingAvatarPack,
                        onUploadPhotoForAvatar = onUploadPhotoForAvatar,
                        onConfirmAvatar = onConfirmAvatar,
                        onResetAvatar = onResetAvatar,
                        onBuildAvatarPack = onBuildAvatarPack,
                        onAddCreatedPackToWhatsApp = onAddCreatedAvatarPackToWhatsApp,
                        onOpenCreatedPack = onOpenCreatedAvatarPack
                    )
                }
            }

            // TAB 2: AI STICKER GENERATOR (Firebase AI Logic)
            if (selectedTab == 2) {
                item(key = "ai_prompt_card") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                        border = BorderStroke(1.dp, OutlineCarbon)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Describe Your Sticker",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            OutlinedTextField(
                                value = promptText,
                                onValueChange = { promptText = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_prompt_input"),
                                placeholder = {
                                    Text(
                                        "e.g., Cool desi boy drinking cutting chai with sunglasses",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = WhatsAppEmerald,
                                    unfocusedBorderColor = OutlineCarbon,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )

                            // Quick prompt inspiration chips
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(quickAiPrompts) { suggestion ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = ElevatedCarbon,
                                        border = BorderStroke(1.dp, OutlineCarbon),
                                        modifier = Modifier.clickable { promptText = suggestion }
                                    ) {
                                        Text(
                                            text = suggestion.take(28) + "...",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CyberGold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Art Style",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(StickerAiStyle.entries) { style ->
                                    FilterChip(
                                        selected = selectedAiStyle == style,
                                        onClick = { selectedAiStyle = style },
                                        label = { Text(style.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = HyperMagenta,
                                            selectedLabelColor = Color.White,
                                            containerColor = ElevatedCarbon,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onGenerateAiSticker(promptText, selectedAiStyle) },
                                    enabled = aiImageState !is AiImageGenUiState.Loading,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("generate_ai_sticker_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = WhatsAppEmerald,
                                        contentColor = Color(0xFF04210F)
                                    )
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Generate Sticker", style = MaterialTheme.typography.labelLarge)
                                }

                                OutlinedButton(
                                    onClick = { onGenerateVinglishIdeas(promptText.ifBlank { captionTop }) },
                                    enabled = vinglishIdeasState !is VinglishIdeasUiState.Loading,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("generate_vinglish_ideas_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGold)
                                ) {
                                    Text("Vinglish AI", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            } else if (selectedTab == 1) {
                // TAB 1: PHOTO TO STICKER STUDIO
                item(key = "photo_picker_card") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                        border = BorderStroke(1.dp, OutlineCarbon)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Create Custom Sticker From Your Photo",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Pick any photo securely with Android Photo Picker, apply die-cut outlines, Vinglish captions & your own voice!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pick_photo_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = WhatsAppEmerald,
                                        contentColor = Color(0xFF04210F)
                                    )
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (pickedPhotoBitmap == null) "Pick Photo" else "Change Photo",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                if (pickedPhotoBitmap != null) {
                                    OutlinedButton(
                                        onClick = { onRemixPhotoWithAi(selectedAiStyle, promptText) },
                                        enabled = aiImageState !is AiImageGenUiState.Loading,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("ai_remix_photo_btn"),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, HyperMagenta.copy(alpha = 0.7f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = HyperMagenta)
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("AI Cartoonize", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // LIVE PREVIEW, AUTO-CROP & CUSTOMIZE CARDS (Tabs 1 & 2 only; Tab 0 uses AvatarMakerContent)
            if (selectedTab != 0) {
            item(key = "live_preview_card") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.dp, OutlineCarbon)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (aiImageState) {
                            is AiImageGenUiState.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .size(220.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(ElevatedCarbon),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        CircularProgressIndicator(color = WhatsAppEmerald)
                                        Text(
                                            text = aiImageState.statusLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            is AiImageGenUiState.Error -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = DangerRed.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = aiImageState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFFFB4B4),
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            else -> Unit
                        }

                        if (activeBitmap != null && aiImageState !is AiImageGenUiState.Loading) {
                            val borderColor = remember(selectedBorderColorHex) {
                                runCatching { Color(android.graphics.Color.parseColor(selectedBorderColorHex)) }
                                    .getOrDefault(Color.White)
                            }
                            val textColor = remember(selectedTextColorHex) {
                                runCatching { Color(android.graphics.Color.parseColor(selectedTextColorHex)) }
                                    .getOrDefault(Color.White)
                            }
                            val clipShape = when (selectedShape) {
                                StickerCutoutShape.CIRCLE -> CircleShape
                                StickerCutoutShape.SQUIRCLE -> RoundedCornerShape(48.dp)
                                StickerCutoutShape.ROUNDED_BADGE -> RoundedCornerShape(28.dp)
                                StickerCutoutShape.HEXAGON -> RoundedCornerShape(36.dp)
                                StickerCutoutShape.FULL_FRAME -> RoundedCornerShape(12.dp)
                            }

                            Box(
                                modifier = Modifier
                                    .size(220.dp)
                                    .clip(clipShape)
                                    .border(5.dp, borderColor, clipShape)
                                    .clickable {
                                        onPreviewVoice(
                                            voiceScript,
                                            recordedVoicePath.orEmpty(),
                                            selectedSoundEffect.key
                                        )
                                    }
                                    .testTag("studio_live_preview_box"),
                                contentAlignment = Alignment.Center
                            ) {
                                // Subtle transparency checkerboard so auto-cropped transparent backgrounds are clearly visible
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val tile = 14.dp.toPx()
                                    val cols = (size.width / tile).toInt() + 1
                                    val rows = (size.height / tile).toInt() + 1
                                    val lightTile = Color(0xFF282E3A)
                                    val darkTile = Color(0xFF1A1E27)
                                    for (r in 0 until rows) {
                                        for (c in 0 until cols) {
                                            drawRect(
                                                color = if ((r + c) % 2 == 0) lightTile else darkTile,
                                                topLeft = Offset(c * tile, r * tile),
                                                size = Size(tile, tile)
                                            )
                                        }
                                    }
                                }
                                Image(
                                    bitmap = activeBitmap.asImageBitmap(),
                                    contentDescription = "Sticker canvas preview",
                                    contentScale = if (isActiveAutoCropped) ContentScale.Fit else ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (isAutoCropping) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xAA0B0E14)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = ElectricCyan)
                                    }
                                }
                                if (captionTop.isNotBlank()) {
                                    Text(
                                        text = captionTop.uppercase(),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = textColor,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .fillMaxWidth()
                                            .background(Color(0x990B0E14))
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                                if (captionBottom.isNotBlank()) {
                                    Text(
                                        text = captionBottom.uppercase(),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = textColor,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(Color(0xB30B0E14))
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Tap sticker preview to test ${selectedSoundEffect.displayName} & voice",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberGold,
                                textAlign = TextAlign.Center
                            )
                        } else if (aiImageState !is AiImageGenUiState.Loading) {
                            Box(
                                modifier = Modifier
                                    .size(180.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(ElevatedCarbon)
                                    .border(1.dp, OutlineCarbon, RoundedCornerShape(24.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selectedTab == 0) Icons.Default.AutoAwesome else Icons.Default.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = WhatsAppEmerald,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (selectedTab == 0) {
                                            "Your AI sticker appears here"
                                        } else {
                                            "Pick a photo to turn into a sticker"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SMART EDGE-DETECTION AUTO-CROP & BACKGROUND REMOVER
            if (activeBitmap != null && aiImageState !is AiImageGenUiState.Loading) {
                item(key = "edge_auto_crop_card") {
                    val sensitivityLabel = when {
                        edgeCropSensitivity < 0.38f -> "Gentle"
                        edgeCropSensitivity <= 0.65f -> "Balanced"
                        else -> "Strong"
                    }
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                        border = BorderStroke(
                            1.dp,
                            if (isActiveAutoCropped) WhatsAppEmerald.copy(alpha = 0.65f) else ElectricCyan.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCut,
                                        contentDescription = "Edge detection auto-crop",
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Edge-Detection Auto-Crop",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                        Text(
                                            text = lastAutoCropInfo ?: "Automatically detects subject edges & removes background",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isActiveAutoCropped) WhatsAppEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isActiveAutoCropped) WhatsAppEmerald.copy(alpha = 0.18f) else ElevatedCarbon,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isActiveAutoCropped) WhatsAppEmerald else OutlineCarbon
                                    )
                                ) {
                                    Text(
                                        text = if (isActiveAutoCropped) "BG Removed" else "Original",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActiveAutoCropped) WhatsAppEmerald else CyberGold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Edge Sensitivity ($sensitivityLabel)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${(edgeCropSensitivity * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricCyan
                                    )
                                }
                                Slider(
                                    value = edgeCropSensitivity,
                                    onValueChange = onEdgeSensitivityChange,
                                    valueRange = 0.15f..0.88f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("edge_crop_sensitivity_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = ElectricCyan,
                                        activeTrackColor = ElectricCyan,
                                        inactiveTrackColor = OutlineCarbon
                                    )
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onAutoCropBackground(isAiTab, edgeCropSensitivity) },
                                    enabled = !isAutoCropping,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("auto_crop_bg_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = Color(0xFF031F24)
                                    )
                                ) {
                                    if (isAutoCropping) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = Color(0xFF031F24)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.AutoFixHigh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isActiveAutoCropped) "Re-Crop BG" else "Auto-Crop & Remove BG",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                if (isActiveAutoCropped) {
                                    OutlinedButton(
                                        onClick = { onRestoreOriginalBitmap(isAiTab) },
                                        enabled = !isAutoCropping,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("restore_original_photo_btn"),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.65f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGold)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Restore,
                                            contentDescription = "Restore original image",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Restore", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // AI VINGLISH IDEAS RESULTS
            if (vinglishIdeasState !is VinglishIdeasUiState.Idle) {
                item(key = "vinglish_ideas_card") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                        border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "AI Vinglish Meme Captions (Tap to Apply)",
                                style = MaterialTheme.typography.titleMedium,
                                color = CyberGold
                            )
                            when (vinglishIdeasState) {
                                is VinglishIdeasUiState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = CyberGold, strokeWidth = 2.dp)
                                        Text("Cooking fresh Vinglish lines...", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                    }
                                }
                                is VinglishIdeasUiState.Error -> {
                                    Text(vinglishIdeasState.message, color = DangerRed, style = MaterialTheme.typography.bodyMedium)
                                }
                                is VinglishIdeasUiState.Success -> {
                                    vinglishIdeasState.ideas.forEach { idea ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = ElevatedCarbon,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    captionTop = idea.captionTop
                                                    captionBottom = idea.captionBottom
                                                    voiceScript = idea.voiceScript
                                                    selectedAnimation = idea.animationStyle
                                                    onPreviewVoice(idea.voiceScript, "", selectedSoundEffect.key)
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${idea.captionTop} • ${idea.captionBottom}",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = Color.White
                                                    )
                                                    Text(
                                                        text = "🔊 \"${idea.voiceScript}\"",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = CyberGold
                                                    )
                                                }
                                                Text(idea.emojis.split(",").firstOrNull() ?: "🔥")
                                            }
                                        }
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            }

            // CUSTOMIZE VINGLISH TEXT, DIE-CUT SHAPE, VOICE & ANIMATION
            item(key = "customize_card") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.dp, OutlineCarbon)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Customize Vinglish Text, Voice & FX",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = captionTop,
                                onValueChange = { captionTop = it },
                                label = { Text("Top Text") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("caption_top_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = captionBottom,
                                onValueChange = { captionBottom = it },
                                label = { Text("Bottom Text") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("caption_bottom_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        // Die-cut shape selector
                        Text("Die-Cut Shape", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StickerCutoutShape.entries) { shape ->
                                FilterChip(
                                    selected = selectedShape == shape,
                                    onClick = { selectedShape = shape },
                                    label = { Text(shape.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = WhatsAppEmerald,
                                        selectedLabelColor = Color(0xFF04210F)
                                    )
                                )
                            }
                        }

                        // Text & Outline color swatches
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sticker Outline Color", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                textSwatches.forEach { (hex, color) ->
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .border(
                                                width = if (selectedBorderColorHex == hex) 3.dp else 1.dp,
                                                color = if (selectedBorderColorHex == hex) CyberGold else OutlineCarbon,
                                                shape = CircleShape
                                            )
                                            .clickable { selectedBorderColorHex = hex },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selectedBorderColorHex == hex) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.Black,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Interactive Animation FX
                        Text("Tap Animation FX", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StickerAnimationStyle.entries) { anim ->
                                FilterChip(
                                    selected = selectedAnimation == anim,
                                    onClick = { selectedAnimation = anim },
                                    label = { Text(anim.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = HyperMagenta,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        // Real Original Meme Audio Selector (Genuine MP3 clips, NO robotic AI audio)
                        Text("Original Real Meme Audio", style = MaterialTheme.typography.labelLarge, color = CyberGold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MemeSoundEffect.entries) { sfx ->
                                FilterChip(
                                    selected = selectedSoundEffect == sfx,
                                    onClick = {
                                        selectedSoundEffect = sfx
                                        onPreviewVoice("", "", sfx.key)
                                    },
                                    label = { Text(RealMemeAudioEngine.displayTitleForKey(sfx.key)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyberGold,
                                        selectedLabelColor = Color(0xFF1A1200)
                                    )
                                )
                            }
                        }

                        // Voice Drop Studio (TTS, Real MP3/WAV Import, or Custom Mic Recording)
                        Text("Voiced Drop or Import Real MP3/WAV", style = MaterialTheme.typography.labelLarge, color = CyberGold)
                        OutlinedTextField(
                            value = voiceScript,
                            onValueChange = { voiceScript = it },
                            label = { Text("Spoken Vinglish Line (TTS)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voice_script_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (isRecordingVoice) {
                                        onStopVoiceRecord()
                                    } else {
                                        val hasMic = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasMic) {
                                            onStartVoiceRecord()
                                        } else {
                                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("record_voice_btn"),
                                shape = RoundedCornerShape(13.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isRecordingVoice) DangerRed else CyberGold.copy(alpha = 0.7f)
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (isRecordingVoice) DangerRed else CyberGold
                                )
                            ) {
                                Icon(
                                    imageVector = if (isRecordingVoice) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = "Record voice",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isRecordingVoice -> "Stop Rec"
                                        !recordedVoicePath.isNullOrBlank() -> "Re-Record Voice"
                                        else -> "Record My Voice"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    audioPickerLauncher.launch(arrayOf("audio/*"))
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("import_real_audio_btn"),
                                shape = RoundedCornerShape(13.dp),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                            ) {
                                Icon(Icons.Default.AudioFile, contentDescription = "Import real audio", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("MP3/WAV", style = MaterialTheme.typography.labelMedium)
                            }

                            OutlinedButton(
                                onClick = {
                                    onPreviewVoice(voiceScript, recordedVoicePath.orEmpty(), selectedSoundEffect.key)
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("preview_voice_btn"),
                                shape = RoundedCornerShape(13.dp),
                                border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = WhatsAppEmerald)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Test voice", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Test", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        // Target Pack Selector
                        Text("Save Into Pack", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedPackId == null,
                                    onClick = { selectedPackId = null },
                                    label = { Text("+ New Pack") }
                                )
                            }
                            items(customPacks) { pws ->
                                FilterChip(
                                    selected = selectedPackId == pws.pack.id,
                                    onClick = { selectedPackId = pws.pack.id },
                                    label = { Text("${pws.pack.name} (${pws.stickers.size})") }
                                )
                            }
                        }

                        if (selectedPackId == null) {
                            OutlinedTextField(
                                value = newPackName,
                                onValueChange = { newPackName = it },
                                label = { Text("New Pack Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        Text(
                            text = "Every custom sticker is auto-stamped with 'made by SIGMAOG1' & formatted for WhatsApp (512×512 WebP).",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberGold
                        )

                        Button(
                            onClick = {
                                val bmp = activeBitmap
                                if (bmp == null) {
                                    onShowMessage(
                                        if (selectedTab == 0) {
                                            "Generate an AI sticker first!"
                                        } else {
                                            "Pick a photo from your gallery first!"
                                        }
                                    )
                                } else {
                                    onSaveAndAddToWhatsApp(
                                        bmp,
                                        selectedPackId,
                                        newPackName,
                                        selectedShape,
                                        captionTop,
                                        captionBottom,
                                        selectedTextColorHex,
                                        selectedBorderColorHex,
                                        voiceScript,
                                        recordedVoicePath.orEmpty(),
                                        "🔥,😎",
                                        selectedAnimation,
                                        selectedSoundEffect.key
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("save_and_add_wa_studio_btn"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppEmerald,
                                contentColor = Color(0xFF04210F)
                            )
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Save & Add to WhatsApp (1-Click)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val bmp = activeBitmap
                                if (bmp == null) {
                                    onShowMessage(
                                        if (selectedTab == 0) {
                                            "Generate an AI sticker first!"
                                        } else {
                                            "Pick a photo from your gallery first!"
                                        }
                                    )
                                } else {
                                    onSaveSticker(
                                        bmp,
                                        selectedPackId,
                                        newPackName,
                                        selectedShape,
                                        captionTop,
                                        captionBottom,
                                        selectedTextColorHex,
                                        selectedBorderColorHex,
                                        voiceScript,
                                        recordedVoicePath.orEmpty(),
                                        "🔥,😎",
                                        selectedAnimation,
                                        selectedSoundEffect.key
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_studio_sticker_btn"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGold)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Sticker to Pack Only", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            }
        }
    }
}
