package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.EditorTextPosition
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

private val editorTextSwatches = listOf(
    "#FFFFFF" to Color.White,
    "#FFB300" to CyberGold,
    "#25D366" to WhatsAppEmerald,
    "#FF3B8D" to HyperMagenta,
    "#00E5FF" to ElectricCyan
)

/**
 * Interactive sticker canvas editor launched from StickerPreviewDialog.
 * Lets users add custom text (color, size, position) and resize the sticker
 * via pinch-to-zoom or precision slider before exporting to WhatsApp or sharing.
 */
@Composable
fun StickerEditorDialog(
    sticker: StickerEntity,
    packName: String,
    onExportToWhatsApp: (
        stickerScale: Float,
        overlayText: String,
        textColorHex: String,
        textSizePx: Float,
        textPosition: EditorTextPosition,
        onDone: () -> Unit
    ) -> Unit,
    onShareEdited: (
        stickerScale: Float,
        overlayText: String,
        textColorHex: String,
        textSizePx: Float,
        textPosition: EditorTextPosition,
        onDone: () -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var entered by remember { mutableStateOf(false) }
    var isExiting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entered = true
    }

    val isVisible = entered && !isExiting
    val dialogAlpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(durationMillis = if (isExiting) 190 else 240, easing = FastOutSlowInEasing),
        label = "editor_dialog_alpha"
    )
    val dialogScale by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0.86f,
        animationSpec = if (isExiting) {
            tween(durationMillis = 190, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        },
        label = "editor_dialog_scale"
    )

    fun dismissWithAnimation() {
        if (isExiting) return
        isExiting = true
        scope.launch {
            delay(200L)
            onDismiss()
        }
    }

    var stickerScale by remember(sticker.id) { mutableFloatStateOf(1f) }
    var overlayText by remember(sticker.id) { mutableStateOf("") }
    var textColorHex by remember(sticker.id) { mutableStateOf("#FFFFFF") }
    var textSizePx by remember(sticker.id) { mutableFloatStateOf(52f) }
    var textPosition by remember(sticker.id) { mutableStateOf(EditorTextPosition.BOTTOM) }
    var isExporting by remember { mutableStateOf(false) }

    val fallbackResId = remember(sticker.bgDrawableName) {
        resolveStickerDrawableResId(sticker.bgDrawableName)
    }
    val stickerFile = remember(sticker.imagePath) {
        sticker.imagePath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() && it.length() > 0L }
    }
    val activeTextColor = remember(textColorHex) {
        runCatching { Color(android.graphics.Color.parseColor(textColorHex)) }.getOrDefault(Color.White)
    }

    Dialog(
        onDismissRequest = { if (!isExporting) dismissWithAnimation() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .graphicsLayer {
                    alpha = dialogAlpha
                    scaleX = dialogScale
                    scaleY = dialogScale
                }
                .testTag("sticker_editor_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(ElectricCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Edit Sticker Canvas",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$packName • Pinch or slide to resize",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = { if (!isExporting) dismissWithAnimation() },
                        modifier = Modifier.testTag("close_sticker_editor_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close sticker editor",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Interactive Sticker Canvas with Checkered Transparency Grid
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(256.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.5.dp, OutlineCarbon, RoundedCornerShape(22.dp))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, _, zoom, _ ->
                                stickerScale = (stickerScale * zoom).coerceIn(0.55f, 1.45f)
                            }
                        }
                        .testTag("sticker_editor_canvas"),
                    contentAlignment = Alignment.Center
                ) {
                    // Classic transparent sticker checkerboard canvas
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cellPx = 18.dp.toPx()
                        val cols = (size.width / cellPx).toInt() + 1
                        val rows = (size.height / cellPx).toInt() + 1
                        val darkCell = Color(0xFF10161F)
                        val lightCell = Color(0xFF1A2330)
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                drawRect(
                                    color = if ((r + c) % 2 == 0) darkCell else lightCell,
                                    topLeft = Offset(c * cellPx, r * cellPx),
                                    size = Size(cellPx, cellPx)
                                )
                            }
                        }
                    }

                    // Scaled Sticker Artwork
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(stickerFile ?: fallbackResId)
                            .placeholder(fallbackResId)
                            .error(fallbackResId)
                            .fallback(fallbackResId)
                            .size(512)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Editable sticker artwork",
                        contentScale = if (stickerFile != null) ContentScale.Fit else ContentScale.Crop,
                        modifier = Modifier
                            .size(210.dp)
                            .graphicsLayer {
                                scaleX = stickerScale
                                scaleY = stickerScale
                            }
                            .clip(RoundedCornerShape(20.dp))
                    )

                    // Live Custom Text Overlay
                    if (overlayText.isNotBlank()) {
                        val textAlignPos = when (textPosition) {
                            EditorTextPosition.TOP -> Alignment.TopCenter
                            EditorTextPosition.CENTER -> Alignment.Center
                            EditorTextPosition.BOTTOM -> Alignment.BottomCenter
                        }
                        val previewSp = ((textSizePx / 52f) * 22f).coerceIn(14f, 34f).sp
                        Text(
                            text = overlayText.uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = previewSp,
                                fontWeight = FontWeight.ExtraBold,
                                shadow = Shadow(
                                    color = Color(0xEE0B0E14),
                                    offset = Offset(2f, 2f),
                                    blurRadius = 6f
                                )
                            ),
                            color = activeTextColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(textAlignPos)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianBg.copy(alpha = 0.52f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    // Scale badge indicator
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(50),
                        color = ObsidianBg.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "${(stickerScale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Resize Controls
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCarbon
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Resize Sticker (${(stickerScale * 100).roundToInt()}%)",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Surface(
                                onClick = {
                                    stickerScale = 1f
                                    textSizePx = 52f
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = ObsidianBg,
                                border = BorderStroke(1.dp, OutlineCarbon),
                                modifier = Modifier.testTag("editor_reset_scale_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Reset size",
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Reset",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan
                                    )
                                }
                            }
                        }

                        Slider(
                            value = stickerScale,
                            onValueChange = { stickerScale = it },
                            valueRange = 0.55f..1.45f,
                            modifier = Modifier.testTag("editor_resize_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = WhatsAppEmerald,
                                activeTrackColor = WhatsAppEmerald,
                                inactiveTrackColor = ObsidianBg
                            )
                        )
                    }
                }

                // Add Text Controls
                OutlinedTextField(
                    value = overlayText,
                    onValueChange = { if (it.length <= 42) overlayText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_text_input"),
                    label = { Text("Add Text Overlay (Optional)") },
                    placeholder = { Text("e.g. FULL SIGMA VIBES 🔥") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WhatsAppEmerald,
                        unfocusedBorderColor = OutlineCarbon,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = WhatsAppEmerald,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                // Text Position & Color Swatches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EditorTextPosition.entries.forEach { pos ->
                            FilterChip(
                                selected = textPosition == pos,
                                onClick = { textPosition = pos },
                                label = { Text(pos.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("editor_pos_${pos.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WhatsAppEmerald,
                                    selectedLabelColor = Color(0xFF04210F),
                                    containerColor = ElevatedCarbon,
                                    labelColor = Color.White
                                )
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        editorTextSwatches.forEach { (hex, swatchColor) ->
                            val selected = textColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else OutlineCarbon,
                                        shape = CircleShape
                                    )
                                    .clickable { textColorHex = hex }
                                    .testTag("editor_color_${hex.removePrefix("#")}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected color",
                                        tint = if (hex == "#FFFFFF") Color.Black else Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (overlayText.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Text Size",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = textSizePx,
                            onValueChange = { textSizePx = it },
                            valueRange = 32f..76f,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_text_size_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = CyberGold,
                                activeTrackColor = CyberGold,
                                inactiveTrackColor = ElevatedCarbon
                            )
                        )
                    }
                }

                // Export / Share Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (isExporting) return@Button
                            isExporting = true
                            onExportToWhatsApp(
                                stickerScale,
                                overlayText,
                                textColorHex,
                                textSizePx,
                                textPosition
                            ) {
                                isExporting = false
                                dismissWithAnimation()
                            }
                        },
                        enabled = !isExporting,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("editor_export_whatsapp_btn"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppEmerald,
                            contentColor = Color(0xFF04210F)
                        )
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF04210F)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export to WA", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (isExporting) return@OutlinedButton
                            isExporting = true
                            onShareEdited(
                                stickerScale,
                                overlayText,
                                textColorHex,
                                textSizePx,
                                textPosition
                            ) {
                                isExporting = false
                            }
                        },
                        enabled = !isExporting,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("editor_share_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share edited sticker",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Share", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
