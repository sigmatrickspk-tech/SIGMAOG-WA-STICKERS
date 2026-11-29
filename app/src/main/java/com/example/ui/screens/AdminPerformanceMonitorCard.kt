package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DownloadPerformanceSnapshot
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.WhatsAppEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Hidden Admin-Only Performance Monitoring Card (rendered ONLY inside the PIN-locked Admin Panel).
 * Displays live sticker download attempt success rates, average & P95 latency, automatic bottleneck
 * identification, per-source breakdown, and recent download attempt logs.
 */
@Composable
fun AdminPerformanceMonitorCard(
    snapshot: DownloadPerformanceSnapshot,
    onResetMetrics: () -> Unit
) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_hidden_perf_monitor_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Sticker Fetch Performance",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CyberGold.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "ADMIN ONLY",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = CyberGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Tracks download success rates, latency & fetching bottlenecks",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedButton(
                    onClick = onResetMetrics,
                    modifier = Modifier.testTag("admin_perf_reset_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset telemetry", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", style = MaterialTheme.typography.labelSmall)
                }
            }

            // 4 KPI Metric Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PerfKpiBox(
                    label = "Success Rate",
                    value = "${snapshot.overallSuccessRatePct}%",
                    accent = if (snapshot.overallSuccessRatePct >= 85) WhatsAppEmerald else DangerRed,
                    modifier = Modifier.weight(1f)
                )
                PerfKpiBox(
                    label = "Avg Latency",
                    value = "${snapshot.avgLatencyMs}ms",
                    accent = if (snapshot.avgLatencyMs <= 900L) ElectricCyan else CyberGold,
                    modifier = Modifier.weight(1f)
                )
                PerfKpiBox(
                    label = "P95 Latency",
                    value = "${snapshot.p95LatencyMs}ms",
                    accent = if (snapshot.p95LatencyMs <= 1800L) CyberGold else DangerRed,
                    modifier = Modifier.weight(1f)
                )
                PerfKpiBox(
                    label = "Attempts",
                    value = "${snapshot.totalAttempts}",
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            // Bottleneck Detector Banner
            val hasBottleneck = snapshot.bottleneckSummary.startsWith("Failure") ||
                snapshot.bottleneckSummary.startsWith("Latency")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = if (hasBottleneck) DangerRed.copy(alpha = 0.12f) else WhatsAppEmerald.copy(alpha = 0.12f),
                border = BorderStroke(
                    1.dp,
                    if (hasBottleneck) DangerRed.copy(alpha = 0.45f) else WhatsAppEmerald.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (hasBottleneck) Icons.Default.Warning else Icons.Default.Speed,
                        contentDescription = null,
                        tint = if (hasBottleneck) DangerRed else WhatsAppEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = snapshot.bottleneckSummary,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Per-Source Breakdown
            if (snapshot.sourceStats.isNotEmpty()) {
                Text(
                    text = "Per-Source Success & Latency (${snapshot.sourceStats.size} hosts)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snapshot.sourceStats.take(8).forEach { stat ->
                        val barColor = when {
                            stat.successRatePct < 75 -> DangerRed
                            stat.avgLatencyMs > 1_200L -> CyberGold
                            else -> WhatsAppEmerald
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stat.sourceKey,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${stat.successRatePct}% • ${stat.avgLatencyMs}ms (${stat.successes}/${stat.attempts})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = barColor
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (stat.successRatePct / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp),
                                    color = barColor,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )
                                if (!stat.lastError.isNullOrBlank()) {
                                    Text(
                                        text = "Last error: ${stat.lastError}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DangerRed,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Attempt Latency Logs
            if (snapshot.recentLogs.isNotEmpty()) {
                Text(
                    text = "Recent Download Latency Log (Latest ${minOf(10, snapshot.recentLogs.size)})",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    snapshot.recentLogs.take(10).forEach { entry ->
                        val timeStr = timeFormatter.format(Date(entry.timestampMillis))
                        val statusColor = if (entry.succeeded) WhatsAppEmerald else DangerRed
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$timeStr • ${entry.sourceTag} (${entry.host})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = entry.errorMessage ?: entry.urlSnippet,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.succeeded) MaterialTheme.colorScheme.onSurfaceVariant else DangerRed,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (entry.succeeded) "${entry.latencyMs}ms OK" else "${entry.latencyMs}ms ERR",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = statusColor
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
private fun PerfKpiBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
