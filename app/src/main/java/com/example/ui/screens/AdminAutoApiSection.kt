package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ApiEndpointHealth
import com.example.data.ApiFailoverSummary
import com.example.data.AppUpdateChecker
import com.example.data.AppUpdateInfo
import com.example.firebase.CloudAppReleaseConfig
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald

@Composable
fun AdminAutoApiAndReleaseSection(
    cloudUsersCount: Int,
    cloudPacksCount: Int,
    cloudDropsCount: Int,
    apiSummary: ApiFailoverSummary,
    cloudReleaseConfig: CloudAppReleaseConfig?,
    isRunningJob: Boolean,
    onRunApiHealthCheck: () -> Unit,
    onTriggerAutoPackNow: () -> Unit,
    onPublishUpdate: (
        versionCodeText: String,
        versionName: String,
        releaseNotes: String,
        downloadUrl: String,
        forceUpdate: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val (installedCode, installedName) = remember(context) {
        AppUpdateChecker.getInstalledVersion(context)
    }
    val suggestedNextCode = remember(installedCode, cloudReleaseConfig) {
        maxOf(installedCode + 1, (cloudReleaseConfig?.latestVersionCode ?: installedCode) + 1)
    }
    val suggestedNextName = remember(installedName, cloudReleaseConfig) {
        val base = cloudReleaseConfig?.latestVersionName?.takeIf { it.isNotBlank() } ?: installedName
        AppUpdateInfo.suggestNextOgVersion(base)
    }

    var versionCodeInput by remember { mutableStateOf(suggestedNextCode.toString()) }
    var versionNameInput by remember { mutableStateOf(suggestedNextName) }
    var releaseNotesInput by remember {
        mutableStateOf(
            "New daily auto-stickers, faster 1-click WhatsApp packs, and fresh famous memes!"
        )
    }
    var downloadUrlInput by remember {
        mutableStateOf(
            cloudReleaseConfig?.downloadUrl?.takeIf { it.isNotBlank() }
                ?: AppUpdateChecker.OFFICIAL_WEBSITE_URL
        )
    }
    var forceUpdate by remember { mutableStateOf(cloudReleaseConfig?.forceUpdate ?: false) }

    LaunchedEffect(cloudReleaseConfig) {
        cloudReleaseConfig?.let { cfg ->
            if (cfg.downloadUrl.isNotBlank()) downloadUrlInput = cfg.downloadUrl
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. CLOUD DATABASE OVERVIEW
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CarbonSurface),
            border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.People,
                        contentDescription = null,
                        tint = WhatsAppEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Firebase Cloud Database",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminStatTile(
                        label = "Cloud Users",
                        value = cloudUsersCount.toString(),
                        accent = WhatsAppEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatTile(
                        label = "Cloud Packs",
                        value = cloudPacksCount.toString(),
                        accent = CyberGold,
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatTile(
                        label = "OTA Drops",
                        value = cloudDropsCount.toString(),
                        accent = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. SELF-HEALING MULTI-API FAILOVER MONITOR
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CarbonSurface),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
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
                            imageVector = Icons.Default.Hub,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Self-Healing API Failover",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Auto-replaces failing APIs • Failovers: ${apiSummary.totalAutoFailovers}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElevatedCarbon
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Active Meme API: ${apiSummary.activeMemeProviderName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = WhatsAppEmerald
                        )
                        Text(
                            text = "Active AI Image: ${apiSummary.activeAiImageModel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberGold
                        )
                        Text(
                            text = "Active AI Text: ${apiSummary.activeAiTextModel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    apiSummary.providers.take(8).forEach { provider ->
                        val (badgeText, badgeColor) = when (provider.health) {
                            ApiEndpointHealth.HEALTHY -> "HEALTHY" to WhatsAppEmerald
                            ApiEndpointHealth.FAILOVER_ACTIVE -> "BACKUP ON" to CyberGold
                            ApiEndpointHealth.DEGRADED -> "SWITCHING" to CyberGold
                            ApiEndpointHealth.OFFLINE -> "BYPASSED" to DangerRed
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ElevatedCarbon
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = provider.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (provider.lastLatencyMs > 0L) {
                                        Text(
                                            text = "${provider.lastLatencyMs}ms",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = badgeColor.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = badgeColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRunApiHealthCheck,
                        enabled = !isRunningJob,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("admin_test_failover_apis_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                    ) {
                        if (isRunningJob) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ElectricCyan)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test & Switch APIs", style = MaterialTheme.typography.labelMedium)
                    }

                    Button(
                        onClick = onTriggerAutoPackNow,
                        enabled = !isRunningJob,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("admin_auto_create_pack_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppEmerald,
                            contentColor = Color(0xFF04210F)
                        )
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Auto-Drop Now", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // 3. PUSH APP UPDATE PULL NOTICE (OG1.1.1 -> OG1.1.2 -> OG1.1.3 ...)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CarbonSurface),
            border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = CyberGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Push App Update Notice (Auto-Pull)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Current APK: $installedName (code $installedCode) • Live Cloud: ${cloudReleaseConfig?.latestVersionName ?: "Not pushed"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberGold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = versionCodeInput,
                        onValueChange = { versionCodeInput = it.filter(Char::isDigit).take(6) },
                        label = { Text("Version Code") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(0.45f)
                            .testTag("admin_update_version_code"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = versionNameInput,
                        onValueChange = { versionNameInput = it.take(24) },
                        label = { Text("Version (e.g. OG1.1.2)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.55f)
                            .testTag("admin_update_version_name"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                OutlinedTextField(
                    value = downloadUrlInput,
                    onValueChange = { downloadUrlInput = it.take(300) },
                    label = { Text("Website / APK Download Link") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_update_download_url"),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = releaseNotesInput,
                    onValueChange = { releaseNotesInput = it.take(400) },
                    label = { Text("What's New (User-facing only)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_update_release_notes"),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Force Update Dialog (No 'Later' button)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                    Switch(
                        checked = forceUpdate,
                        onCheckedChange = { forceUpdate = it },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = CyberGold,
                            checkedThumbColor = Color(0xFF1A1200)
                        )
                    )
                }

                Button(
                    onClick = {
                        onPublishUpdate(
                            versionCodeInput,
                            versionNameInput,
                            releaseNotesInput,
                            downloadUrlInput,
                            forceUpdate
                        )
                    },
                    enabled = !isRunningJob,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_push_update_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberGold,
                        contentColor = Color(0xFF1A1200)
                    )
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Push Live Update Alert to All Users", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun AdminStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCarbon,
        border = BorderStroke(1.dp, OutlineCarbon)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = accent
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
