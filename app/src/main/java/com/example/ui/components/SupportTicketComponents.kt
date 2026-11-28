package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.TicketStatus
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private val TicketStoppedOrange = Color(0xFFFF8A3D)

fun ticketStatusColor(status: TicketStatus): Color = when (status) {
    TicketStatus.OPEN -> CyberGold
    TicketStatus.IN_PROGRESS -> ElectricCyan
    TicketStatus.REPLIED -> Color(0xFF7C8CFF)
    TicketStatus.CONFIRMED -> WhatsAppEmerald
    TicketStatus.STOPPED -> TicketStoppedOrange
    TicketStatus.CANCELLED -> DangerRed
}

/**
 * 4-stage visual progress bar & timeline shown on both User and Admin ticket cards:
 * Submitted -> In Progress -> Replied -> Confirmed / Stopped / Cancelled.
 */
@Composable
fun TicketStatusProgressBar(
    status: TicketStatus,
    modifier: Modifier = Modifier
) {
    val activeColor = ticketStatusColor(status)
    val finalStageLabel = when (status) {
        TicketStatus.STOPPED -> "Stopped"
        TicketStatus.CANCELLED -> "Cancelled"
        else -> "Confirmed"
    }
    val stages = remember(finalStageLabel) {
        listOf("Open", "In Progress", "Replied", finalStageLabel)
    }
    val currentStep = status.stepIndex.coerceIn(0, 3)
    val progress = when (currentStep) {
        0 -> 0.14f
        1 -> 0.45f
        2 -> 0.74f
        else -> 1f
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCarbon,
        border = BorderStroke(1.dp, activeColor.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = activeColor,
                trackColor = OutlineCarbon
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                stages.forEachIndexed { idx, label ->
                    val reached = idx <= currentStep
                    val isCurrent = idx == currentStep
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (reached) activeColor else OutlineCarbon)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium
                            ),
                            color = if (reached) {
                                if (isCurrent) activeColor else Color.White.copy(alpha = 0.88f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Renders an attached support ticket screenshot from local disk or synced Firestore base64,
 * with a tap-to-zoom full preview dialog.
 */
@Composable
fun TicketScreenshotPreview(
    attachmentPath: String,
    attachmentBase64: String,
    modifier: Modifier = Modifier
) {
    if (attachmentPath.isBlank() && attachmentBase64.isBlank()) return

    val bitmap by produceState<Bitmap?>(initialValue = null, attachmentPath, attachmentBase64) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val localFile = attachmentPath.takeIf { it.isNotBlank() }?.let(::File)
                if (localFile != null && localFile.exists() && localFile.length() > 0L) {
                    BitmapFactory.decodeFile(localFile.absolutePath)
                } else if (attachmentBase64.isNotBlank()) {
                    val bytes = Base64.decode(attachmentBase64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } else {
                    null
                }
            }.getOrNull()
        }
    }

    val bmp = bitmap ?: return
    var showZoomDialog by remember { mutableStateOf(false) }

    if (showZoomDialog) {
        Dialog(onDismissRequest = { showZoomDialog = false }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CarbonSurface,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Attached Issue Screenshot",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        IconButton(onClick = { showZoomDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close preview", tint = Color.White)
                        }
                    }
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Full ticket screenshot",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 460.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ElevatedCarbon)
            .clickable { showZoomDialog = true }
    ) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Attached screenshot thumbnail",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(140.dp)
        )
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
            shape = RoundedCornerShape(8.dp),
            color = Color.Black.copy(alpha = 0.72f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ZoomIn,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Tap to view screenshot",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
    }
}
