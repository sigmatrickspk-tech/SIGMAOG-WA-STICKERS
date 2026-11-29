package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.PackWithStickers
import com.example.data.SeedPacksCatalog
import com.example.data.StickerAnimationStyle
import com.example.data.StickerEntity
import com.example.data.StickerRepository
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.WhatsAppEmerald
import kotlinx.coroutines.delay
import java.io.File

/**
 * Resolves a bundled sticker drawable resource ID cleanly without reflection,
 * falling back to the signature Sigma Boss artwork so stickers never render blank.
 */
fun resolveStickerDrawableResId(bgDrawableName: String): Int {
    return when (bgDrawableName) {
        SeedPacksCatalog.DRAWABLE_SHOCKED_BRO -> R.drawable.meme_shocked_bro_1795778955452
        SeedPacksCatalog.DRAWABLE_SMUG_SIGMA -> R.drawable.meme_smug_sigma_1795778957265
        SeedPacksCatalog.DRAWABLE_SAD_MOYE -> R.drawable.meme_sad_moye_1795778958472
        SeedPacksCatalog.DRAWABLE_LAUGHING_ROAST -> R.drawable.meme_laughing_roast_1795778959721
        SeedPacksCatalog.DRAWABLE_CHAI_UNCLE -> R.drawable.meme_chai_uncle_1795778960553
        SeedPacksCatalog.DRAWABLE_CRICKET_HYPE -> R.drawable.meme_cricket_hype_1795778964339
        SeedPacksCatalog.DRAWABLE_BIRYANI_BOSS -> R.drawable.meme_biryani_boss_1795778997048
        SeedPacksCatalog.DRAWABLE_PAISA_BARBAAD -> R.drawable.meme_paisa_barbaad_1795779026934
        "img_pack_chai_vibes_1795769906084" -> R.drawable.img_pack_chai_vibes_1795769906084
        "img_pack_sigma_roast_1795769907118" -> R.drawable.img_pack_sigma_roast_1795769907118
        "img_pack_street_hype_1795769905113" -> R.drawable.img_pack_street_hype_1795769905113
        else -> R.drawable.meme_smug_sigma_1795778957265
    }
}

@Composable
fun StickerThumbnailTile(
    sticker: StickerEntity,
    isPlayingVoice: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorited: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null
) {
    val animStyle = remember(sticker.animationStyle) {
        StickerAnimationStyle.fromString(sticker.animationStyle)
    }
    var tapPulseCount by remember { mutableIntStateOf(0) }
    var isBouncing by remember { mutableIntStateOf(0) }

    LaunchedEffect(tapPulseCount) {
        if (tapPulseCount > 0) {
            isBouncing = 1
            delay(340)
            isBouncing = 0
        }
    }

    val isAnimatedActive = isBouncing == 1 || isPlayingVoice

    val tapScale by animateFloatAsState(
        targetValue = if (isAnimatedActive) 1.13f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sticker_scale"
    )
    val tapRotation by animateFloatAsState(
        targetValue = when {
            !isAnimatedActive -> 0f
            animStyle == StickerAnimationStyle.WOBBLE -> if (tapPulseCount % 2 == 0) 8f else -8f
            animStyle == StickerAnimationStyle.SPIN_POP -> if (tapPulseCount % 2 == 0) 14f else -14f
            animStyle == StickerAnimationStyle.GLITCH_SHAKE -> if (tapPulseCount % 2 == 0) -6f else 6f
            else -> 0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sticker_rotation"
    )
    val tapOffsetY by animateFloatAsState(
        targetValue = if (isAnimatedActive && animStyle == StickerAnimationStyle.BOUNCE) -6f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "sticker_offset_y"
    )

    val context = LocalContext.current
    val fallbackResId = remember(sticker.bgDrawableName) {
        resolveStickerDrawableResId(sticker.bgDrawableName)
    }
    val existingFile = remember(sticker.id, sticker.imagePath) {
        sticker.imagePath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() && it.length() > 0L }
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = tapScale
                scaleY = tapScale
                translationY = tapOffsetY
                rotationZ = tapRotation
            }
            .then(
                if (isPlayingVoice) {
                    Modifier.border(
                        width = 2.dp,
                        color = CyberGold,
                        shape = RoundedCornerShape(14.dp)
                    )
                } else {
                    Modifier
                }
            )
            .clickable {
                tapPulseCount++
                onClick()
            }
            .testTag("sticker_tile_${sticker.id}"),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(existingFile ?: fallbackResId)
                .size(220)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .crossfade(false)
                .build(),
            contentDescription = sticker.captionTop.ifBlank { "Sticker" },
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
        )

        if (onToggleFavorite != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC0B0E14))
                    .clickable(onClick = onToggleFavorite)
                    .testTag("favorite_btn_${sticker.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorited) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavorited) "Remove from favorites" else "Add to favorites",
                    tint = if (isFavorited) HyperMagenta else Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        if (sticker.voiceText.isNotBlank() || sticker.voiceAudioPath.isNotBlank() || sticker.soundEffectKey.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (isPlayingVoice) CyberGold else Color(0xCC0B0E14)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlayingVoice) Icons.Default.GraphicEq else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Voiced & SFX sticker",
                    tint = if (isPlayingVoice) Color(0xFF1A1200) else CyberGold,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
fun StickerPackCard(
    packWithStickers: PackWithStickers,
    downloadProgress: Float?,
    playingStickerId: String?,
    onOpenPack: () -> Unit,
    onAddToWhatsApp: () -> Unit,
    onDownloadOffline: () -> Unit,
    onStickerTap: (StickerEntity) -> Unit,
    modifier: Modifier = Modifier,
    favoriteStickerIds: Set<String> = emptySet(),
    onToggleFavorite: ((StickerEntity, String) -> Unit)? = null,
    onCopyPackLink: (() -> Unit)? = null
) {
    val pack = packWithStickers.pack
    val isMasterPack = pack.id == StickerRepository.ALL_STICKERS_MASTER_PACK_ID
    val previewStickers = remember(packWithStickers) { packWithStickers.orderedStickers.take(4) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPack)
            .testTag("pack_card_${pack.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isMasterPack) 1.5.dp else 1.dp,
            color = when {
                isMasterPack -> CyberGold.copy(alpha = 0.7f)
                pack.isTrending -> WhatsAppEmerald.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = pack.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (pack.isAddedToWhatsApp) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Added to WhatsApp",
                                tint = WhatsAppEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${pack.publisher} • ${packWithStickers.stickers.size} stickers • ${pack.trendSource}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (pack.isTrending) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CyberGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Whatshot,
                                contentDescription = "Trend score",
                                tint = CyberGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${pack.trendHeatScore}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberGold
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isMasterPack) {
                    FeatureBadge(
                        text = "ALL STICKERS AUTO-SYNC",
                        color = CyberGold,
                        icon = Icons.Default.AutoAwesome
                    )
                }
                if (pack.isVoiced) {
                    FeatureBadge(
                        text = "AUDIO SFX",
                        color = CyberGold,
                        icon = Icons.AutoMirrored.Filled.VolumeUp
                    )
                }
                if (pack.isAnimated) {
                    FeatureBadge(
                        text = "ANIMATED",
                        color = HyperMagenta,
                        icon = Icons.Default.Bolt
                    )
                }
                if (pack.isDownloadedOffline) {
                    FeatureBadge(
                        text = "OFFLINE",
                        color = ElectricCyan,
                        icon = Icons.Default.DownloadDone
                    )
                }
            }

            if (previewStickers.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    previewStickers.forEach { sticker ->
                        StickerThumbnailTile(
                            sticker = sticker,
                            isPlayingVoice = playingStickerId == sticker.id,
                            onClick = { onStickerTap(sticker) },
                            modifier = Modifier.weight(1f),
                            isFavorited = sticker.id in favoriteStickerIds,
                            onToggleFavorite = onToggleFavorite?.let { toggle ->
                                { toggle(sticker, pack.category) }
                            }
                        )
                    }
                    repeat((4 - previewStickers.size).coerceAtLeast(0)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAddToWhatsApp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_whatsapp_btn_${pack.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppEmerald,
                        contentColor = Color(0xFF04210F)
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (pack.isAddedToWhatsApp) "Added to WA" else "Add to WhatsApp",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onDownloadOffline,
                    enabled = downloadProgress == null,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("offline_btn_${pack.id}"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (pack.isDownloadedOffline) ElectricCyan.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (pack.isDownloadedOffline) ElectricCyan else MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp)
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
                            imageVector = if (pack.isDownloadedOffline) {
                                Icons.Default.DownloadDone
                            } else {
                                Icons.Default.Download
                            },
                            contentDescription = "Save offline",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (pack.isDownloadedOffline) "Saved" else "Offline",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (onCopyPackLink != null) {
                    OutlinedButton(
                        onClick = onCopyPackLink,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("copy_link_btn_${pack.id}"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGold),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = "Copy online WhatsApp sticker pack link",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FeatureBadge(
    text: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = color,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun VoiceWaveformBars(
    isPlaying: Boolean,
    accentColor: Color = CyberGold,
    modifier: Modifier = Modifier
) {
    val barFactors: List<Float> = if (isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "voice_wave")
        List(7) { index ->
            infiniteTransition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 240 + index * 48, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar_$index"
            ).value
        }
    } else {
        listOf(0.3f, 0.45f, 0.65f, 0.4f, 0.7f, 0.5f, 0.35f)
    }

    Row(
        modifier = modifier.height(26.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        barFactors.forEach { factor ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((24f * factor).dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accentColor, WhatsAppEmerald)
                        )
                    )
            )
        }
    }
}
