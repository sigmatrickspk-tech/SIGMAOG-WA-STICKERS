package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.audio.MemeSoundEffect
import com.example.data.StickerAnimationStyle
import com.example.data.StickerEntity
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald
import kotlinx.coroutines.delay
import java.io.File

/**
 * Interactive dark WhatsApp-style chat preview modal with REAL live physics animations,
 * shockwave ring burst, floating reaction emojis, and real WAV meme SFX + voice drop!
 */
@Composable
fun InteractiveStickerDialog(
    sticker: StickerEntity,
    isPlayingVoice: Boolean,
    onPlayVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onShareSticker: (includeVoice: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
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

    val infinite = rememberInfiniteTransition(label = "dialog_live_anim")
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
        label = "continuous_wave"
    )

    val burstScale by animateFloatAsState(
        targetValue = when {
            animActive && animStyle == StickerAnimationStyle.GLITCH_SHAKE -> 1.24f
            animActive && animStyle == StickerAnimationStyle.BOUNCE -> 1.20f
            animActive && animStyle == StickerAnimationStyle.PULSE -> 1.16f
            animActive -> 1.14f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "chat_sticker_scale"
    )
    val burstRotation by animateFloatAsState(
        targetValue = when {
            animActive && animStyle == StickerAnimationStyle.WOBBLE -> if (tapCount % 2 == 0) 14f else -14f
            animActive && animStyle == StickerAnimationStyle.SPIN_POP -> 360f * tapCount
            animActive && animStyle == StickerAnimationStyle.GLITCH_SHAKE -> if (tapCount % 2 == 0) -10f else 10f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "chat_sticker_rot"
    )
    val ringScale by animateFloatAsState(
        targetValue = if (animActive || isPlayingVoice) 1.28f else 0.92f,
        animationSpec = tween(420),
        label = "ring_scale"
    )
    val ringAlpha by animateFloatAsState(
        targetValue = if (animActive || isPlayingVoice) 0.75f else 0f,
        animationSpec = tween(360),
        label = "ring_alpha"
    )

    val context = LocalContext.current
    val stickerFile = remember(sticker.imagePath) {
        if (sticker.imagePath.isNotBlank()) File(sticker.imagePath) else null
    }
    val primaryEmoji = remember(sticker.emojis) {
        sticker.emojis.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "🔥" }
    }

    Dialog(
        onDismissRequest = {
            onStopVoice()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, OutlineCarbon),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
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

                    IconButton(
                        onClick = {
                            onStopVoice()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("close_sticker_preview_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close preview",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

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
                        Surface(
                            modifier = Modifier.align(Alignment.Start),
                            shape = RoundedCornerShape(14.dp, 14.dp, 14.dp, 4.dp),
                            color = ElevatedCarbon
                        ) {
                            Text(
                                text = "Bro scene kya hai aaj ka? 👀",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Box(
                            modifier = Modifier.size(228.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Animated shockwave neon ring behind sticker
                            Box(
                                modifier = Modifier
                                    .size(196.dp)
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

                            // Floating reaction emoji accents
                            Text(
                                text = primaryEmoji,
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-6).dp, y = (continuousWave * -8f).dp)
                            )
                            Text(
                                text = primaryEmoji,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .offset(x = 6.dp, y = (continuousWave * 8f).dp)
                            )

                            Box(
                                modifier = Modifier
                                    .size(204.dp)
                                    .graphicsLayer {
                                        val liveScale = 1f + continuousWave * 0.045f
                                        scaleX = burstScale * liveScale
                                        scaleY = burstScale * (if (animStyle == StickerAnimationStyle.BOUNCE) 1f - continuousWave * 0.045f else liveScale)
                                        rotationZ = burstRotation + if (animStyle == StickerAnimationStyle.WOBBLE) continuousWave * 7f else 0f
                                        translationX = if (animStyle == StickerAnimationStyle.GLITCH_SHAKE && (animActive || isPlayingVoice)) {
                                            continuousWave * 11f
                                        } else 0f
                                        translationY = if (animStyle == StickerAnimationStyle.BOUNCE) continuousWave * -9f else 0f
                                        cameraDistance = 12f * density
                                        rotationY = if (animStyle == StickerAnimationStyle.NEON_GLOW) continuousWave * 14f else 0f
                                    }
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable {
                                        tapCount++
                                        onPlayVoice()
                                    }
                                    .testTag("interactive_chat_sticker"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (stickerFile != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(stickerFile)
                                            .size(512)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = sticker.captionTop,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(198.dp)
                                    )
                                } else {
                                    Text(
                                        text = primaryEmoji,
                                        style = MaterialTheme.typography.displayLarge
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ObsidianBg.copy(alpha = 0.7f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TouchApp,
                                contentDescription = null,
                                tint = WhatsAppEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Tap to slam FX & replay real audio ($tapCount)",
                                style = MaterialTheme.typography.labelMedium,
                                color = WhatsAppEmerald
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCarbon
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                    "Real Imported / Recorded Audio"
                                } else {
                                    "${sfxInfo.displayName} + Vinglish Drop"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberGold
                            )
                            Text(
                                text = "\"${sticker.voiceText.ifBlank { sticker.captionTop }}\"",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 2
                            )
                        }

                        VoiceWaveformBars(isPlaying = isPlayingVoice)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onShareSticker(sticker.voiceAudioPath.isNotBlank()) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dialog_share_sticker_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppEmerald,
                            contentColor = Color(0xFF04210F)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (sticker.voiceAudioPath.isNotBlank()) "Share + Audio" else "Share Sticker",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            tapCount++
                            onPlayVoice()
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dialog_replay_fx_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HyperMagenta.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = HyperMagenta)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Slam FX", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
