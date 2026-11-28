package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.AdminResetEmailLaunch
import com.example.ui.ManagedUserItem
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminUsersOverviewSection(
    users: List<ManagedUserItem>,
    onSendResetLink: (email: String, displayName: String) -> Unit,
    onCopyText: (label: String, text: String) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedProvider by rememberSaveable { mutableStateOf("ALL") } // ALL, Google, Email

    val totalExports = remember(users) { users.sumOf { it.whatsappExportsCount } }
    val totalCustomStickers = remember(users) { users.sumOf { it.customStickersCount } }
    val googleCount = remember(users) { users.count { it.authProvider == "Google" } }
    val emailCount = remember(users) { users.count { it.authProvider == "Email" } }

    val filteredUsers = remember(users, searchQuery, selectedProvider) {
        val q = searchQuery.trim().lowercase()
        users.filter { u ->
            val matchesProvider = selectedProvider == "ALL" ||
                u.authProvider.equals(selectedProvider, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                u.displayName.lowercase().contains(q) ||
                u.email.lowercase().contains(q)
            matchesProvider && matchesQuery
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // KPI Summary Card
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
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "User Directory & Live Stats",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Review usernames, emails, activity & send secure password reset links",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UserKpiTile(label = "Total Users", value = "${users.size}", accent = WhatsAppEmerald, modifier = Modifier.weight(1f))
                    UserKpiTile(label = "Google", value = "$googleCount", accent = ElectricCyan, modifier = Modifier.weight(1f))
                    UserKpiTile(label = "Email", value = "$emailCount", accent = CyberGold, modifier = Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UserKpiTile(label = "WA Exports", value = "$totalExports", accent = WhatsAppEmerald, modifier = Modifier.weight(1f))
                    UserKpiTile(label = "Custom Art", value = "$totalCustomStickers", accent = CyberGold, modifier = Modifier.weight(1f))
                    UserKpiTile(
                        label = "Tickets",
                        value = "${users.sumOf { it.ticketCount }}",
                        accent = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElevatedCarbon,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Passwords are protected with one-way PBKDF2 hashing (never stored in plain text). Tap 'Send Reset Link' on any user to email them a secure password reset link.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Search & Provider Filter
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search by username or email...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyan) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_users_search_input"),
            shape = RoundedCornerShape(14.dp)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ALL" to "All (${users.size})", "Google" to "Google ($googleCount)", "Email" to "Email ($emailCount)").forEach { (key, label) ->
                FilterChip(
                    selected = selectedProvider == key,
                    onClick = { selectedProvider = key },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyberGold,
                        selectedLabelColor = Color(0xFF1A1200)
                    )
                )
            }
        }

        if (filteredUsers.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = CarbonSurface,
                border = BorderStroke(1.dp, OutlineCarbon)
            ) {
                Text(
                    text = if (users.isEmpty()) {
                        "No registered users found yet. Users who sign in via Google or Email will appear here with their username, email, and stats."
                    } else {
                        "No users match \"$searchQuery\"."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredUsers.forEach { user ->
                    AdminUserReviewCard(
                        user = user,
                        onSendResetLink = { onSendResetLink(user.email, user.displayName) },
                        onCopyEmail = { onCopyText("Email", user.email) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminUserReviewCard(
    user: ManagedUserItem,
    onSendResetLink: () -> Unit,
    onCopyEmail: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    val joinedText = remember(user.createdAtMillis) {
        if (user.createdAtMillis > 0L) dateFmt.format(Date(user.createdAtMillis)) else "Recently"
    }
    val lastActiveText = remember(user.lastLoginAtMillis) {
        if (user.lastLoginAtMillis > 0L) dateFmt.format(Date(user.lastLoginAtMillis)) else "Active"
    }
    val providerColor = if (user.authProvider == "Google") WhatsAppEmerald else CyberGold

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.dp, OutlineCarbon),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_user_card_${user.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (user.photoUrl.isNotBlank()) {
                    AsyncImage(
                        model = user.photoUrl,
                        contentDescription = user.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(providerColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = user.displayName.take(2).uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = providerColor
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = providerColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = user.authProvider.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = providerColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = user.email.ifBlank { "No email provided" },
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (user.email.isNotBlank()) {
                    IconButton(onClick = onCopyEmail) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy user email",
                            tint = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Per-user stats row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ElevatedCarbon
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniUserStat("WA Exports", "${user.whatsappExportsCount}", WhatsAppEmerald)
                    MiniUserStat("Custom", "${user.customStickersCount}", CyberGold)
                    MiniUserStat("Saved", "${user.savedPacksCount}", ElectricCyan)
                    MiniUserStat("Tickets", "${user.ticketCount}", Color.White)
                }
            }

            Text(
                text = "Joined: $joinedText  •  Last active: $lastActiveText",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (user.hasActiveResetToken) {
                Text(
                    text = "Active 24h password reset link issued for this account",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CyberGold
                )
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSendResetLink,
                    enabled = user.email.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("admin_send_reset_link_${user.id}"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberGold,
                        contentColor = Color(0xFF1A1200)
                    )
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Send Password Reset Link", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
fun AdminResetLinkDispatchDialog(
    payload: AdminResetEmailLaunch,
    onCopyText: (label: String, text: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val emailBody = remember(payload) {
        buildString {
            appendLine("Hi ${payload.displayName},")
            appendLine()
            appendLine("Here is your secure one-time SigmaOG WA Stickers password reset link (valid for 24 hours):")
            appendLine(payload.resetDeepLink)
            appendLine()
            appendLine("Or enter this 1-time Reset Code in the app's 'Forgot Password?' screen:")
            appendLine("Reset Code: ${payload.resetCode}")
            appendLine()
            appendLine("— SigmaOG Admin Support")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        icon = {
            Icon(Icons.Default.Key, contentDescription = null, tint = CyberGold)
        },
        title = {
            Text("Password Reset Link Ready", color = Color.White, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (payload.firebaseResetTriggered) {
                        "Firebase password reset email was triggered AND a secure one-time app reset link was generated for ${payload.email}."
                    } else {
                        "A secure one-time 24-hour password reset link was generated for ${payload.email} (stored as SHA-256 hash only)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElevatedCarbon,
                    border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("1-Time Reset Code", style = MaterialTheme.typography.labelSmall, color = CyberGold)
                        Text(
                            text = payload.resetCode,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color.White
                        )
                        Text(
                            text = payload.resetDeepLink,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCopyText("Reset Code & Link", "${payload.resetDeepLink}\nCode: ${payload.resetCode}") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "SigmaOG WA Stickers - Password Reset Link")
                                putExtra(Intent.EXTRA_TEXT, emailBody)
                            }
                            runCatching { context.startActivity(Intent.createChooser(shareIntent, "Send Reset Link")) }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:${Uri.encode(payload.email)}")
                        putExtra(Intent.EXTRA_SUBJECT, "SigmaOG WA Stickers - Reset Your Password")
                        putExtra(Intent.EXTRA_TEXT, emailBody)
                    }
                    runCatching { context.startActivity(mailIntent) }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppEmerald,
                    contentColor = Color(0xFF04210F)
                )
            ) {
                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Email User Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = CyberGold)
            }
        }
    )
}

@Composable
private fun UserKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCarbon,
        border = BorderStroke(1.dp, OutlineCarbon)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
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

@Composable
private fun MiniUserStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
