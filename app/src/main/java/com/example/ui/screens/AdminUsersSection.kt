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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.security.SecurityUtils
import com.example.ui.AdminResetEmailLaunch
import com.example.ui.ManagedUserItem
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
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
    onSaveUserToVault: (email: String, username: String, authProvider: String, notes: String) -> Unit,
    onSendResetLink: (email: String, displayName: String) -> Unit,
    onRevokeResetLink: (email: String) -> Unit,
    onCopyText: (label: String, text: String) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedProvider by rememberSaveable { mutableStateOf("ALL") } // ALL, Google, Email, PENDING
    var showVaultDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<ManagedUserItem?>(null) }

    val totalExports = remember(users) { users.sumOf { it.whatsappExportsCount } }
    val totalCustomStickers = remember(users) { users.sumOf { it.customStickersCount } }
    val googleCount = remember(users) { users.count { it.authProvider == "Google" } }
    val emailCount = remember(users) { users.count { it.authProvider == "Email" } }
    val pendingResetCount = remember(users) { users.count { it.hasActiveResetToken } }
    val cloudVaultCount = remember(users) { users.count { it.savedInCloudVault } }

    val filteredUsers = remember(users, searchQuery, selectedProvider) {
        val q = searchQuery.trim().lowercase()
        users.filter { u ->
            val matchesProvider = when (selectedProvider) {
                "ALL" -> true
                "PENDING" -> u.hasActiveResetToken
                else -> u.authProvider.equals(selectedProvider, ignoreCase = true)
            }
            val matchesQuery = q.isEmpty() ||
                u.displayName.lowercase().contains(q) ||
                u.email.lowercase().contains(q) ||
                u.notes.lowercase().contains(q)
            matchesProvider && matchesQuery
        }
    }

    if (showVaultDialog || editingUser != null) {
        AdminSaveUserVaultDialog(
            initialUser = editingUser,
            onDismiss = {
                showVaultDialog = false
                editingUser = null
            },
            onConfirm = { email, username, provider, notes ->
                onSaveUserToVault(email, username, provider, notes)
                showVaultDialog = false
                editingUser = null
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // KPI Summary & Secure User Vault Card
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
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.People,
                            contentDescription = null,
                            tint = WhatsAppEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Secure User Vault & Stats",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Profiles, emails & hashed PBKDF2/SHA-256 recovery links",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = {
                            editingUser = null
                            showVaultDialog = true
                        },
                        modifier = Modifier.testTag("admin_add_user_vault_btn"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppEmerald,
                            contentColor = Color(0xFF04210F)
                        )
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save User", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UserKpiTile(label = "Total Users", value = "${users.size}", accent = WhatsAppEmerald, modifier = Modifier.weight(1f))
                    UserKpiTile(label = "Cloud Vault", value = "$cloudVaultCount", accent = ElectricCyan, modifier = Modifier.weight(1f))
                    UserKpiTile(label = "Reset Active", value = "$pendingResetCount", accent = CyberGold, modifier = Modifier.weight(1f))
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
                            text = "Zero-plaintext protection: passwords use salted PBKDF2-HMAC-SHA256 and recovery links store only 24h SHA-256 token hashes in Firestore & local storage.",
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
            label = { Text("Search by username, email, or notes...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyan) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_users_search_input"),
            shape = RoundedCornerShape(14.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "ALL" to "All (${users.size})",
                "Google" to "Google ($googleCount)",
                "Email" to "Email ($emailCount)",
                "PENDING" to "Reset ($pendingResetCount)"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = selectedProvider == key,
                    onClick = { selectedProvider = key },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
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
                        "No registered users found yet. Tap 'Save User' above or wait for users to sign in via Google or Email."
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
                        onEditProfile = { editingUser = user },
                        onSendResetLink = { onSendResetLink(user.email, user.displayName) },
                        onRevokeResetLink = { onRevokeResetLink(user.email) },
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
    onEditProfile: () -> Unit,
    onSendResetLink: () -> Unit,
    onRevokeResetLink: () -> Unit,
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

    val hashBadgeLabel = when (user.passwordHashMethod) {
        "PBKDF2-HMAC-SHA256" -> "PBKDF2-SHA256"
        "GOOGLE_OAUTH" -> "Google OAuth"
        else -> "Reset Required"
    }
    val statusColor = when (user.recoveryStatus) {
        "RESET_PENDING" -> CyberGold
        "REVOKED" -> DangerRed
        "RECOVERED" -> ElectricCyan
        else -> WhatsAppEmerald
    }
    val statusLabel = when (user.recoveryStatus) {
        "RESET_PENDING" -> "Reset Link Active"
        "REVOKED" -> "Link Revoked"
        "RECOVERED" -> "Recovered"
        else -> "Active"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(
            1.dp,
            if (user.hasActiveResetToken) CyberGold.copy(alpha = 0.55f) else OutlineCarbon
        ),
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

                IconButton(
                    onClick = onEditProfile,
                    modifier = Modifier.testTag("admin_edit_user_${user.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit user vault profile",
                        tint = CyberGold,
                        modifier = Modifier.size(18.dp)
                    )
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

            // Security Hash & Recovery Status Badges Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ElevatedCarbon,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(12.dp))
                        Text(
                            text = hashBadgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ElectricCyan
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = if (user.resetCount > 0) "$statusLabel (${user.resetCount})" else statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }

                if (user.savedInCloudVault) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WhatsAppEmerald.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Default.CloudDone, contentDescription = null, tint = WhatsAppEmerald, modifier = Modifier.size(12.dp))
                            Text(
                                text = "Vault",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = WhatsAppEmerald
                            )
                        }
                    }
                }
            }

            if (user.notes.isNotBlank()) {
                Text(
                    text = "Admin Note: ${user.notes}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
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
                val expiryText = if (user.resetTokenExpiresAtMillis > 0L) {
                    "Valid until ${dateFmt.format(Date(user.resetTokenExpiresAtMillis))}"
                } else {
                    "Active 24h hashed recovery token issued"
                }
                Text(
                    text = "SHA-256 Recovery Token Active • $expiryText",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CyberGold
                )
            }

            // Action row: Send Password Reset Link + Revoke Link (when active)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSendResetLink,
                    enabled = user.email.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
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
                    Text(
                        text = if (user.hasActiveResetToken) "Re-Issue Reset Link" else "Send Reset Link",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (user.hasActiveResetToken && user.email.isNotBlank()) {
                    OutlinedButton(
                        onClick = onRevokeResetLink,
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("admin_revoke_reset_link_${user.id}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Revoke", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSaveUserVaultDialog(
    initialUser: ManagedUserItem?,
    onDismiss: () -> Unit,
    onConfirm: (email: String, username: String, authProvider: String, notes: String) -> Unit
) {
    val isEditing = initialUser != null
    var email by rememberSaveable(initialUser?.email) { mutableStateOf(initialUser?.email.orEmpty()) }
    var username by rememberSaveable(initialUser?.displayName) { mutableStateOf(initialUser?.displayName.orEmpty()) }
    var authProvider by rememberSaveable(initialUser?.authProvider) {
        mutableStateOf(initialUser?.authProvider?.takeIf { it == "Google" || it == "Email" } ?: "Email")
    }
    var notes by rememberSaveable(initialUser?.notes) { mutableStateOf(initialUser?.notes.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        icon = { Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = WhatsAppEmerald) },
        title = {
            Text(
                text = if (isEditing) "Update Vault Profile" else "Save User to Secure Vault",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Stores user email, username & hashed recovery metadata securely in Cloud Firestore and local vault (no plaintext passwords).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorText = null
                    },
                    enabled = !isEditing,
                    label = { Text("User Email Address *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_email_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        errorText = null
                    },
                    label = { Text("Username / Display Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_username_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Email", "Google").forEach { provider ->
                        FilterChip(
                            selected = authProvider == provider,
                            onClick = { authProvider = provider },
                            label = { Text(provider) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WhatsAppEmerald,
                                selectedLabelColor = Color(0xFF04210F)
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(200) },
                    label = { Text("Admin Notes (Optional)") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_notes_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = DangerRed
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanEmail = email.trim().lowercase()
                    if (!SecurityUtils.isValidEmail(cleanEmail)) {
                        errorText = "Enter a valid email address."
                    } else if (username.trim().length < 2) {
                        errorText = "Enter a username (min 2 chars)."
                    } else {
                        onConfirm(cleanEmail, username.trim(), authProvider, notes.trim())
                    }
                },
                modifier = Modifier.testTag("vault_save_confirm_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppEmerald,
                    contentColor = Color(0xFF04210F)
                )
            ) {
                Text(if (isEditing) "Update Vault" else "Save to Vault", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CyberGold)
            }
        }
    )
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
            appendLine("App Direct Link: ${payload.resetDeepLink}")
            appendLine("Web Fallback Link: ${payload.webResetLink}")
            appendLine()
            appendLine("Or enter this 1-time Reset Code inside the app's 'Forgot Password?' screen:")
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
            Text("Recovery Link Ready", color = Color.White, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = buildString {
                        if (payload.firebaseResetTriggered) {
                            append("Firebase password reset email was triggered AND ")
                        }
                        append("a one-time 24-hour recovery link was generated for ${payload.email} (stored strictly as a SHA-256 hash")
                        if (payload.syncedToCloudVault) append(" in Cloud Vault + device")
                        append(").")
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
                        Text("1-Time Reset Code (24h TTL)", style = MaterialTheme.typography.labelSmall, color = CyberGold)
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
                        Text(
                            text = payload.webResetLink,
                            style = MaterialTheme.typography.labelSmall,
                            color = WhatsAppEmerald
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onCopyText(
                                "Reset Link & Code",
                                "${payload.resetDeepLink}\n${payload.webResetLink}\nCode: ${payload.resetCode}"
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            val waIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                setPackage("com.whatsapp")
                                putExtra(Intent.EXTRA_TEXT, emailBody)
                            }
                            runCatching {
                                context.startActivity(waIntent)
                            }.onFailure {
                                val fallback = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, emailBody)
                                }
                                runCatching { context.startActivity(Intent.createChooser(fallback, "Send via WhatsApp")) }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WhatsAppEmerald)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("WhatsApp", style = MaterialTheme.typography.labelMedium)
                    }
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
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share via Telegram / Other Apps", style = MaterialTheme.typography.labelMedium)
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
