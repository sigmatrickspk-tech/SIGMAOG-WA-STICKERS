package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.audio.MemeSoundEffect
import com.example.audio.RealMemeAudioEngine
import com.example.data.AudioTrimRange
import com.example.data.RealInternetMeme
import com.example.data.StickerAnimationStyle
import com.example.data.StickerEntity
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

/**
 * Full-size interactive sticker preview dialog with smooth scale & fade entrance/exit animations,
 * live physics animation, real WAV meme SFX + voice playback, Firestore favorite heart toggle,
 * Sigma Face offline download progress bar, Edit Sticker canvas launcher, Share, and Add to WhatsApp.
 */
@Composable
fun StickerPreviewDialog(
    sticker: StickerEntity,
    packName: String,
    isFavorited: Boolean,
    isSavedOffline: Boolean,
    offlineDownloadProgress: Float?,
    isPlayingVoice: Boolean,
    audioTrimRange: AudioTrimRange = AudioTrimRange(),
    onSaveAudioTrim: (startFraction: Float, endFraction: Float) -> Unit = { _, _ -> },
    onPreviewTrimmedAudio: (startFraction: Float, endFraction: Float) -> Unit = { _, _ -> },
    onToggleFavorite: () -> Unit,
    onSaveOffline: () -> Unit,
    onAddToWhatsApp: () -> Unit,
    onEditSticker: () -> Unit,
    onPlayVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onShareSticker: (includeVoice: Boolean) -> Unit,
    onShareAudioToWhatsApp: (() -> Unit)? = null,
    onCopyPackLink: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var entered by remember { mutableStateOf(false) }
    var isExiting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entered = true
    }

    val isDialogVisible = entered && !isExiting
    val dialogAlpha by animateFloatAsState(
        targetValue = if (isDialogVisible) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isExiting) 190 else 250,
            easing = FastOutSlowInEasing
        ),
        label = "preview_dialog_alpha"
    )
    val dialogScale by animateFloatAsState(
        targetValue = if (isDialogVisible) 1f else 0.85f,
        animationSpec = if (isExiting) {
            tween(durationMillis = 190, easing = FastOutSlowInEasing)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "preview_dialog_scale"
    )

    fun dismissWithAnimation(afterClose: () -> Unit = {}) {
        if (isExiting) return
        isExiting = true
        onStopVoice()
        scope.launch {
            delay(200L)
            afterClose()
            onDismiss()
        }
    }
    val animStyle = remember(sticker.animationStyle) {
        StickerAnimationStyle.fromString(sticker.animationStyle)
    }
    val sfxInfo = remember(sticker.soundEffectKey) {
        MemeSoundEffect.fromKey(sticker.soundEffectKey)
    }
    var tapCount by remember { mutableIntStateOf(1) }
    var animActive by remember { mutableStateOf(false) }

    LaunchedEffect(tapCount) {
        animActive = true
        delay(480)
        animActive = false
    }

    LaunchedEffect(sticker.id) {
        onPlayVoice()
    }

    DisposableEffect(Unit) {
        onDispose { onStopVoice() }
    }

    val infinite = rememberInfiniteTransition(label = "preview_live_anim")
    val continuousWave by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (animStyle == StickerAnimationStyle.GLITCH_SHAKE) 240 else 820,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "preview_continuous_wave"
    )

    val burstScale by animateFloatAsState(
        targetValue = when {
            animActive && animStyle == StickerAnimationStyle.GLITCH_SHAKE -> 1.22f
            animActive && animStyle == StickerAnimationStyle.BOUNCE -> 1.18f
            animActive && animStyle == StickerAnimationStyle.PULSE -> 1.15f
            animActive -> 1.12f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "preview_sticker_scale"
    )
    val burstRotation by animateFloatAsState(
        targetValue = when {
            animActive && animStyle == StickerAnimationStyle.WOBBLE -> if (tapCount % 2 == 0) 14f else -14f
            animActive && animStyle == StickerAnimationStyle.SPIN_POP -> 360f * tapCount
            animActive && animStyle == StickerAnimationStyle.GLITCH_SHAKE -> if (tapCount % 2 == 0) -10f else 10f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "preview_sticker_rot"
    )
    val ringScale by animateFloatAsState(
        targetValue = if (animActive || isPlayingVoice) 1.24f else 0.92f,
        animationSpec = tween(420),
        label = "preview_ring_scale"
    )
    val ringAlpha by animateFloatAsState(
        targetValue = if (animActive || isPlayingVoice) 0.72f else 0f,
        animationSpec = tween(360),
        label = "preview_ring_alpha"
    )

    val context = LocalContext.current
    val fallbackResId = remember(sticker.bgDrawableName) {
        resolveStickerDrawableResId(sticker.bgDrawableName)
    }
    val stickerFile = remember(sticker.imagePath) {
        sticker.imagePath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() && it.length() > 0L }
    }
    val primaryEmoji = remember(sticker.emojis) {
        sticker.emojis.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "🔥" }
    }

    Dialog(
        onDismissRequest = { dismissWithAnimation() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .graphicsLayer {
                    alpha = dialogAlpha
                    scaleX = dialogScale
                    scaleY = dialogScale
                }
                .testTag("sticker_preview_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, OutlineCarbon),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sticker.captionTop.ifBlank { "Sticker Preview" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = packName,
                            style = MaterialTheme.typography.labelMedium,
                            color = WhatsAppEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (onCopyPackLink != null) {
                            IconButton(
                                onClick = onCopyPackLink,
                                modifier = Modifier.testTag("preview_copy_pack_link_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = "Copy online WhatsApp pack link",
                                    tint = CyberGold
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("preview_favorite_btn")
                        ) {
                            Icon(
                                imageVector = if (isFavorited) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFavorited) "Remove from favorites" else "Add to favorites",
                                tint = if (isFavorited) HyperMagenta else Color.White
                            )
                        }

                        IconButton(
                            onClick = { dismissWithAnimation() },
                            modifier = Modifier.testTag("close_sticker_preview_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close preview",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeatureBadge(
                        text = animStyle.displayName.uppercase(),
                        color = HyperMagenta,
                        icon = Icons.Default.Bolt
                    )
                    FeatureBadge(
                        text = if (sticker.voiceAudioPath.isNotBlank()) "CUSTOM AUDIO" else sfxInfo.badge.uppercase(),
                        color = CyberGold,
                        icon = Icons.AutoMirrored.Filled.VolumeUp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Full-size interactive sticker preview stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF0A141A), Color(0xFF0E1F26))
                            )
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier.size(248.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(216.dp)
                                    .graphicsLayer {
                                        scaleX = ringScale
                                        scaleY = ringScale
                                    }
                                    .alpha(ringAlpha)
                                    .clip(CircleShape)
                                    .border(
                                        width = 3.dp,
                                        brush = Brush.sweepGradient(
                                            listOf(WhatsAppEmerald, CyberGold, HyperMagenta, WhatsAppEmerald)
                                        ),
                                        shape = CircleShape
                                    )
                            )

                            Text(
                                text = primaryEmoji,
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-4).dp, y = (continuousWave * -7f).dp)
                            )
                            Text(
                                text = primaryEmoji,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .offset(x = 4.dp, y = (continuousWave * 7f).dp)
                            )

                            Box(
                                modifier = Modifier
                                    .size(232.dp)
                                    .graphicsLayer {
                                        val liveScale = 1f + continuousWave * 0.04f
                                        scaleX = burstScale * liveScale
                                        scaleY = burstScale * (if (animStyle == StickerAnimationStyle.BOUNCE) 1f - continuousWave * 0.04f else liveScale)
                                        rotationZ = burstRotation + if (animStyle == StickerAnimationStyle.WOBBLE) continuousWave * 7f else 0f
                                        translationX = if (animStyle == StickerAnimationStyle.GLITCH_SHAKE && (animActive || isPlayingVoice)) {
                                            continuousWave * 10f
                                        } else 0f
                                        translationY = if (animStyle == StickerAnimationStyle.BOUNCE) continuousWave * -8f else 0f
                                        cameraDistance = 12f * density
                                        rotationY = if (animStyle == StickerAnimationStyle.NEON_GLOW) continuousWave * 14f else 0f
                                    }
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable {
                                        tapCount++
                                        onPlayVoice()
                                    }
                                    .testTag("preview_full_size_sticker"),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(stickerFile ?: fallbackResId)
                                        .placeholder(fallbackResId)
                                        .error(fallbackResId)
                                        .fallback(fallbackResId)
                                        .size(512)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = sticker.captionTop.ifBlank { "Sticker preview" },
                                    contentScale = if (stickerFile != null) ContentScale.Fit else ContentScale.Crop,
                                    modifier = Modifier
                                        .size(226.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ObsidianBg.copy(alpha = 0.72f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TouchApp,
                                contentDescription = null,
                                tint = WhatsAppEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Tap sticker to replay animation & audio",
                                style = MaterialTheme.typography.labelMedium,
                                color = WhatsAppEmerald
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Real Audio / SFX playback control bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCarbon
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (isPlayingVoice) HyperMagenta else CyberGold)
                                .clickable {
                                    if (isPlayingVoice) onStopVoice() else onPlayVoice()
                                }
                                .testTag("dialog_voice_play_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlayingVoice) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Toggle sticker audio",
                                tint = if (isPlayingVoice) Color.White else Color(0xFF1A1200)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (sticker.voiceAudioPath.isNotBlank()) {
                                    "Custom Audio Clip"
                                } else {
                                    "Original Meme Audio (No AI Voice)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberGold
                            )
                            Text(
                                text = if (sticker.voiceAudioPath.isNotBlank()) {
                                    sticker.captionTop.ifBlank { "Custom Sound" }
                                } else {
                                    RealMemeAudioEngine.displayTitleForKey(sticker.soundEffectKey)
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        VoiceWaveformBars(isPlaying = isPlayingVoice)
                    }
                }

                // Simple Audio Trimming UI for Voiced Stickers
                val isVoicedSticker = sticker.soundEffectKey.isNotBlank() ||
                    sticker.voiceAudioPath.isNotBlank() ||
                    sticker.voiceText.isNotBlank()
                if (isVoicedSticker) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AudioTrimControlCard(
                        stickerId = sticker.id,
                        savedRange = audioTrimRange,
                        onSaveRange = onSaveAudioTrim,
                        onPreviewSegment = onPreviewTrimmedAudio
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Sigma Face Offline Download Progress Indicator
                val targetProgress = when {
                    offlineDownloadProgress != null -> offlineDownloadProgress.coerceIn(0f, 1f)
                    isSavedOffline -> 1f
                    else -> 0f
                }
                val isDownloading = offlineDownloadProgress != null && offlineDownloadProgress < 1f
                SigmaFaceDownloadStatusBar(
                    progress = targetProgress,
                    isDownloading = isDownloading,
                    isCompleted = targetProgress >= 1f,
                    onSaveOffline = onSaveOffline
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Primary Add to WhatsApp CTA
                Button(
                    onClick = {
                        dismissWithAnimation { onAddToWhatsApp() }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("preview_add_to_whatsapp_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppEmerald,
                        contentColor = Color(0xFF04210F)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Add Pack to WhatsApp (1 Click)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (onShareAudioToWhatsApp != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onShareAudioToWhatsApp() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("preview_send_audio_whatsapp_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, HyperMagenta.copy(alpha = 0.8f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = HyperMagenta.copy(alpha = 0.12f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = CyberGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Send Audio Sticker to WhatsApp",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Edit Sticker (Canvas Editor) & Share via WhatsApp / Social Media row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            dismissWithAnimation { onEditSticker() }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_edit_sticker_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit sticker on canvas",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Sticker", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = { onShareSticker(false) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_share_sticker_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGold)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Export sticker image via native share sheet",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/**
 * Compact audio trimming control inside StickerPreviewDialog allowing users to select
 * the exact start and end segment of the meme audio that plays when the sticker is tapped.
 */
@Composable
private fun AudioTrimControlCard(
    stickerId: String,
    savedRange: AudioTrimRange,
    onSaveRange: (Float, Float) -> Unit,
    onPreviewSegment: (Float, Float) -> Unit
) {
    var trimSlider by remember(stickerId, savedRange) {
        mutableStateOf(savedRange.startFraction.coerceIn(0f, 0.9f)..savedRange.endFraction.coerceIn(0.1f, 1f))
    }
    val startPct = (trimSlider.start * 100f).roundToInt().coerceIn(0, 90)
    val endPct = (trimSlider.endInclusive * 100f).roundToInt().coerceIn(10, 100)
    val isTrimmed = startPct > 0 || endPct < 100

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audio_trim_section"),
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCarbon,
        border = BorderStroke(
            width = 1.dp,
            color = if (isTrimmed) CyberGold.copy(alpha = 0.65f) else OutlineCarbon
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        imageVector = Icons.Default.ContentCut,
                        contentDescription = null,
                        tint = CyberGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Trim Meme Audio",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianBg,
                    border = BorderStroke(1.dp, if (isTrimmed) CyberGold.copy(alpha = 0.6f) else OutlineCarbon)
                ) {
                    Text(
                        text = if (isTrimmed) "$startPct% – $endPct%" else "Full Clip (0% – 100%)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isTrimmed) CyberGold else ElectricCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            RangeSlider(
                value = trimSlider,
                onValueChange = { rawRange ->
                    val s = rawRange.start.coerceIn(0f, 0.90f)
                    val e = rawRange.endInclusive.coerceIn((s + 0.10f).coerceAtMost(1f), 1f)
                    trimSlider = s..e
                },
                onValueChangeFinished = {
                    onSaveRange(trimSlider.start, trimSlider.endInclusive)
                },
                valueRange = 0f..1f,
                modifier = Modifier.testTag("audio_trim_range_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = CyberGold,
                    activeTrackColor = WhatsAppEmerald,
                    inactiveTrackColor = ObsidianBg
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        onSaveRange(trimSlider.start, trimSlider.endInclusive)
                        onPreviewSegment(trimSlider.start, trimSlider.endInclusive)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = WhatsAppEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("audio_trim_preview_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Preview trimmed audio segment",
                            tint = WhatsAppEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Preview Trim",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = WhatsAppEmerald
                        )
                    }
                }

                if (isTrimmed) {
                    Surface(
                        onClick = {
                            trimSlider = 0f..1f
                            onSaveRange(0f, 1f)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, OutlineCarbon),
                        modifier = Modifier.testTag("audio_trim_reset_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset audio trim",
                                tint = ElectricCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Drag handles to trim SFX",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Custom offline download status bar featuring the Sigma Face sticker gliding along the
 * progress track from 0% all the way to the end when the offline download completes (100%).
 */
@Composable
private fun SigmaFaceDownloadStatusBar(
    progress: Float,
    isDownloading: Boolean,
    isCompleted: Boolean,
    onSaveOffline: () -> Unit
) {
    val context = LocalContext.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "sigma_download_progress"
    )
    val percent = (animatedProgress * 100f).roundToInt().coerceIn(0, 100)
    val sigmaTilt by animateFloatAsState(
        targetValue = if (isDownloading) 8f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "sigma_face_tilt"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sigma_offline_download_bar"),
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCarbon,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isCompleted -> WhatsAppEmerald.copy(alpha = 0.65f)
                isDownloading -> CyberGold.copy(alpha = 0.7f)
                else -> OutlineCarbon
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        imageVector = when {
                            isCompleted -> Icons.Default.DownloadDone
                            else -> Icons.Default.Download
                        },
                        contentDescription = null,
                        tint = when {
                            isCompleted -> WhatsAppEmerald
                            isDownloading -> CyberGold
                            else -> ElectricCyan
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            isDownloading -> "Saving Offline... $percent%"
                            isCompleted -> "Saved Offline • 100%"
                            else -> "Offline Vault • 0%"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            isCompleted -> WhatsAppEmerald
                            isDownloading -> CyberGold
                            else -> Color.White
                        }
                    )
                }

                BadgedBox(
                    badge = {
                        if (isCompleted && !isDownloading) {
                            Badge(
                                containerColor = WhatsAppEmerald,
                                contentColor = Color(0xFF04210F),
                                modifier = Modifier.testTag("save_sticker_cached_badge")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Pack cached for offline use",
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                ) {
                    OutlinedButton(
                        onClick = onSaveOffline,
                        enabled = !isDownloading,
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("preview_save_offline_btn"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isCompleted) WhatsAppEmerald.copy(alpha = 0.75f) else ElectricCyan.copy(alpha = 0.7f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isCompleted) WhatsAppEmerald else ElectricCyan
                        )
                    ) {
                        Text(
                            text = when {
                                isDownloading -> "Saving..."
                                isCompleted -> "Save Sticker"
                                else -> "Save Sticker"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            // Notification pill informing the user once the sticker pack is cached for offline use
            AnimatedVisibility(
                visible = isCompleted && !isDownloading,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_cached_notice"),
                    shape = RoundedCornerShape(10.dp),
                    color = WhatsAppEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OfflinePin,
                            contentDescription = null,
                            tint = WhatsAppEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Pack cached & available for offline use",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = WhatsAppEmerald
                        )
                    }
                }
            }

            // Track + Sliding Sigma Face Sticker traveling to the right end at 100%
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                val avatarSize = 38.dp
                val maxTravel = (maxWidth - avatarSize).coerceAtLeast(0.dp)
                val xOffset = maxTravel * animatedProgress

                // Background rail
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianBg)
                        .border(1.dp, OutlineCarbon, RoundedCornerShape(50))
                ) {
                    // Active glowing progress fill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                            .height(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(WhatsAppEmerald, CyberGold, HyperMagenta)
                                )
                            )
                    )
                }

                // Sigma Face sticker riding along the progress bar to the end
                Box(
                    modifier = Modifier
                        .offset(x = xOffset)
                        .size(avatarSize)
                        .graphicsLayer {
                            rotationZ = sigmaTilt
                            val pop = if (isCompleted) 1.08f else 1f
                            scaleX = pop
                            scaleY = pop
                        }
                        .clip(CircleShape)
                        .background(ObsidianBg)
                        .border(
                            width = 2.dp,
                            color = if (isCompleted) WhatsAppEmerald else CyberGold,
                            shape = CircleShape
                        )
                        .testTag("sigma_face_progress_sticker"),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(R.drawable.meme_smug_sigma_1795778957265)
                            .size(128)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Sigma face download progress indicator",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Download complete",
                            tint = WhatsAppEmerald,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(ObsidianBg)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-size interactive preview dialog for Live Real Internet Memes tapped from the top feed,
 * allowing users to inspect the full meme, replay its suggested real WAV SFX, and convert it
 * into a saved offline WhatsApp sticker in one tap.
 */
@Composable
fun RealMemePreviewDialog(
    meme: RealInternetMeme,
    isPlayingAudio: Boolean,
    isSaving: Boolean,
    isExportingPack: Boolean = false,
    onPlayAudio: () -> Unit,
    onStopAudio: () -> Unit,
    onAddToWhatsAppPack: () -> Unit = {},
    onSaveAsSticker: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entered by remember { mutableStateOf(false) }
    var isExiting by remember { mutableStateOf(false) }
    var tapCount by remember { mutableIntStateOf(1) }
    var animActive by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entered = true
    }

    val isDialogVisible = entered && !isExiting
    val dialogAlpha by animateFloatAsState(
        targetValue = if (isDialogVisible) 1f else 0f,
        animationSpec = tween(durationMillis = if (isExiting) 190 else 250, easing = FastOutSlowInEasing),
        label = "real_meme_dialog_alpha"
    )
    val dialogScale by animateFloatAsState(
        targetValue = if (isDialogVisible) 1f else 0.85f,
        animationSpec = if (isExiting) {
            tween(durationMillis = 190, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        },
        label = "real_meme_dialog_scale"
    )

    fun dismissWithAnimation() {
        if (isExiting) return
        isExiting = true
        onStopAudio()
        scope.launch {
            delay(200L)
            onDismiss()
        }
    }

    LaunchedEffect(tapCount) {
        animActive = true
        delay(380)
        animActive = false
    }

    LaunchedEffect(meme.id) {
        onPlayAudio()
    }

    DisposableEffect(Unit) {
        onDispose { onStopAudio() }
    }

    val previewScale by animateFloatAsState(
        targetValue = if (animActive) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "real_meme_preview_scale"
    )

    Dialog(
        onDismissRequest = { dismissWithAnimation() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .graphicsLayer {
                    alpha = dialogAlpha
                    scaleX = dialogScale
                    scaleY = dialogScale
                }
                .testTag("real_meme_preview_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = meme.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${meme.source} • Live Internet Meme",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                    IconButton(
                        onClick = { dismissWithAnimation() },
                        modifier = Modifier.testTag("close_real_meme_preview_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close meme preview",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeatureBadge(
                        text = "LIVE FEED",
                        color = ElectricCyan,
                        icon = Icons.Default.Public
                    )
                    FeatureBadge(
                        text = meme.suggestedSfx.badge.uppercase(),
                        color = CyberGold,
                        icon = Icons.AutoMirrored.Filled.VolumeUp
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(264.dp)
                        .graphicsLayer {
                            scaleX = previewScale
                            scaleY = previewScale
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .background(ElevatedCarbon)
                        .border(2.dp, WhatsAppEmerald.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                        .clickable {
                            tapCount++
                            onPlayAudio()
                        }
                        .testTag("real_meme_full_image"),
                    contentAlignment = Alignment.Center
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(meme.imageUrl)
                            .size(512)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .crossfade(false)
                            .build(),
                        contentDescription = meme.title,
                        contentScale = ContentScale.Crop,
                        loading = {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(30.dp),
                                    strokeWidth = 2.5.dp,
                                    color = WhatsAppEmerald
                                )
                            }
                        },
                        error = {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Image unavailable — try another sticker",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth(),
                        color = ObsidianBg.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = meme.suggestedVinglish,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ObsidianBg.copy(alpha = 0.82f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = WhatsAppEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Tap meme to replay ${meme.suggestedSfx.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = WhatsAppEmerald
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCarbon
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (isPlayingAudio) HyperMagenta else CyberGold)
                                .clickable {
                                    if (isPlayingAudio) onStopAudio() else onPlayAudio()
                                }
                                .testTag("real_meme_audio_toggle_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlayingAudio) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Toggle meme SFX audio",
                                tint = if (isPlayingAudio) Color.White else Color(0xFF1A1200)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = meme.suggestedSfx.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberGold
                            )
                            Text(
                                text = "Sticker Caption: \"${meme.suggestedVinglish}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        VoiceWaveformBars(isPlaying = isPlayingAudio)
                    }
                }

                Button(
                    onClick = onAddToWhatsAppPack,
                    enabled = !isExportingPack && !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("real_meme_preview_add_whatsapp_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppEmerald,
                        contentColor = Color(0xFF04210F)
                    )
                ) {
                    if (isExportingPack) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF04210F)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Preparing WhatsApp Pack...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add to WhatsApp (1-Click Pack)", style = MaterialTheme.typography.labelLarge)
                    }
                }

                OutlinedButton(
                    onClick = {
                        onSaveAsSticker()
                    },
                    enabled = !isSaving && !isExportingPack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("real_meme_preview_make_sticker_btn"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ElectricCyan
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving as WA Sticker...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Default.AddCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Only to Library", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
