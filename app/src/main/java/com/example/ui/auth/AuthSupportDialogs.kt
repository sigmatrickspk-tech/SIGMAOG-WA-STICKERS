package com.example.ui.auth

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.PreferencesManager
import com.example.data.StickerRepository
import com.example.security.SecurityUtils
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

const val SUPPORT_PHONE_DISPLAY = "+923308158770"
const val SUPPORT_WHATSAPP_DIGITS = "923308158770"
const val SUPPORT_TELEGRAM_HANDLE = "@SIGMAXGEMINI"
const val SUPPORT_TELEGRAM_URL = "https://t.me/SIGMAXGEMINI"

fun openSupportWhatsApp(context: Context, prefillMessage: String) {
    val encoded = Uri.encode(prefillMessage)
    val uri = Uri.parse("https://wa.me/$SUPPORT_WHATSAPP_DIGITS?text=$encoded")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        copySupportContact(context, "Support Phone", SUPPORT_PHONE_DISPLAY)
    }
}

fun openSupportPhoneDialer(context: Context) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$SUPPORT_PHONE_DISPLAY")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        copySupportContact(context, "Support Phone", SUPPORT_PHONE_DISPLAY)
    }
}

fun openSupportTelegram(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(SUPPORT_TELEGRAM_URL)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        copySupportContact(context, "Telegram", SUPPORT_TELEGRAM_HANDLE)
    }
}

fun copySupportContact(context: Context, label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "Copied $label: $value", Toast.LENGTH_SHORT).show()
}

/**
 * Reusable direct support card showing WhatsApp / Phone (+923308158770), Telegram (@SIGMAXGEMINI),
 * and an optional "Open Support Ticket" action. Used in Forgot Password, Login, and HelpSupportScreen.
 */
@Composable
fun DirectSupportContactCard(
    prefillMessage: String = "Assalamualaikum SigmaOG Support, I need help with my account.",
    onOpenSupportTicket: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("direct_support_contact_card"),
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCarbon,
        border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SupportAgent,
                    contentDescription = null,
                    tint = WhatsAppEmerald,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Contact SigmaOG Support Directly",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Phone / WhatsApp: $SUPPORT_PHONE_DISPLAY • Telegram: $SUPPORT_TELEGRAM_HANDLE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // WhatsApp + Call row for +923308158770
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { openSupportWhatsApp(context, prefillMessage) },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("support_whatsapp_contact_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppEmerald,
                        contentColor = Color(0xFF04210F)
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("WA $SUPPORT_PHONE_DISPLAY", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }

                IconButton(
                    onClick = { openSupportPhoneDialer(context) },
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("support_call_contact_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Call $SUPPORT_PHONE_DISPLAY",
                        tint = CyberGold
                    )
                }

                IconButton(
                    onClick = { copySupportContact(context, "Support Phone", SUPPORT_PHONE_DISPLAY) },
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("support_copy_phone_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy $SUPPORT_PHONE_DISPLAY",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Telegram row for @SIGMAXGEMINI
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { openSupportTelegram(context) },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("support_telegram_contact_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Telegram: $SUPPORT_TELEGRAM_HANDLE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }

                IconButton(
                    onClick = { copySupportContact(context, "Telegram", SUPPORT_TELEGRAM_HANDLE) },
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("support_copy_telegram_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy $SUPPORT_TELEGRAM_HANDLE",
                        tint = ElectricCyan
                    )
                }
            }

            if (onOpenSupportTicket != null) {
                OutlinedButton(
                    onClick = onOpenSupportTicket,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("open_prelogin_support_ticket_btn"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.75f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CyberGold.copy(alpha = 0.12f),
                        contentColor = CyberGold
                    )
                ) {
                    Icon(Icons.Default.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Support Ticket (With Screenshot)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

/**
 * Forgot Password Dialog containing:
 * 1) Official Firebase Reset Email
 * 2) Admin 1-Time Reset Code entry
 * 3) Direct Contact Support (+923308158770 WhatsApp/Call & @SIGMAXGEMINI Telegram) + Open Support Ticket
 */
@Composable
fun AuthForgotPasswordDialog(
    initialEmail: String,
    initialCode: String,
    preferences: PreferencesManager,
    onPasswordResetSuccess: (resetEmail: String) -> Unit,
    onOpenSupportTicket: (prefillEmail: String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var resetEmailInput by remember(initialEmail) { mutableStateOf(initialEmail) }
    var resetCodeInput by remember(initialCode) { mutableStateOf(initialCode) }
    var resetNewPasswordInput by remember { mutableStateOf("") }
    var resetStatusMsg by remember { mutableStateOf<String?>(null) }
    var isResetWorking by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isResetWorking) onDismiss() },
        containerColor = CarbonSurface,
        icon = { Icon(Icons.Default.Key, contentDescription = null, tint = CyberGold) },
        title = {
            Text(
                text = "Forgot Password & Support",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Reset via official email link, apply an Admin 1-Time Reset Code, or contact SigmaOG Support directly below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = resetEmailInput,
                    onValueChange = { resetEmailInput = it; resetStatusMsg = null },
                    label = { Text("Account Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forgot_email_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedButton(
                    onClick = {
                        val target = resetEmailInput.trim().lowercase()
                        if (!SecurityUtils.isValidEmail(target)) {
                            resetStatusMsg = "Enter a valid email address first."
                            return@OutlinedButton
                        }
                        isResetWorking = true
                        scope.launch {
                            val sent = runCatching {
                                FirebaseAuth.getInstance().sendPasswordResetEmail(target).await()
                                true
                            }.getOrDefault(false)
                            isResetWorking = false
                            resetStatusMsg = if (sent) {
                                "Password reset link sent to $target! Check your inbox."
                            } else {
                                "For Email-only accounts, contact Support ($SUPPORT_PHONE_DISPLAY / $SUPPORT_TELEGRAM_HANDLE) or open a Support Ticket to receive a 1-time Reset Code."
                            }
                        }
                    },
                    enabled = !isResetWorking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("send_firebase_reset_email_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                ) {
                    Text("Send Password Reset Email", style = MaterialTheme.typography.labelMedium)
                }

                HorizontalDivider(color = OutlineCarbon)

                OutlinedTextField(
                    value = resetCodeInput,
                    onValueChange = { resetCodeInput = it.uppercase().take(16); resetStatusMsg = null },
                    label = { Text("Admin 1-Time Reset Code") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forgot_reset_code_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = resetNewPasswordInput,
                    onValueChange = { resetNewPasswordInput = it; resetStatusMsg = null },
                    label = { Text("New Password (min 6 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forgot_new_password_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                resetStatusMsg?.let { st ->
                    Text(
                        text = st,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberGold
                    )
                }

                HorizontalDivider(color = OutlineCarbon)

                DirectSupportContactCard(
                    prefillMessage = buildString {
                        append("Assalamualaikum SigmaOG Support! I forgot my login password")
                        if (resetEmailInput.isNotBlank()) {
                            append(" for email: ${resetEmailInput.trim()}")
                        }
                        append(". Please help me reset my account.")
                    },
                    onOpenSupportTicket = {
                        onOpenSupportTicket(resetEmailInput.trim())
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = resetEmailInput.trim().lowercase()
                    val code = resetCodeInput.trim().uppercase()
                    val newPass = resetNewPasswordInput
                    when {
                        !SecurityUtils.isValidEmail(target) -> resetStatusMsg = "Enter a valid email address."
                        code.length < 6 -> resetStatusMsg = "Enter the 1-time Reset Code from Admin."
                        newPass.length < 6 -> resetStatusMsg = "New password must be at least 6 characters."
                        else -> {
                            isResetWorking = true
                            scope.launch {
                                val (salt, hash) = withContext(Dispatchers.Default) {
                                    val s = SecurityUtils.generateSaltBase64()
                                    val h = SecurityUtils.hashPasscode(newPass, s)
                                    s to h
                                }
                                val ok = preferences.verifyAndResetLocalPassword(target, code, salt, hash)
                                isResetWorking = false
                                if (ok) {
                                    onPasswordResetSuccess(target)
                                } else {
                                    resetStatusMsg = "Invalid or expired reset code. Contact Admin via $SUPPORT_PHONE_DISPLAY or $SUPPORT_TELEGRAM_HANDLE."
                                }
                            }
                        }
                    }
                },
                enabled = !isResetWorking,
                modifier = Modifier.testTag("forgot_apply_new_password_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppEmerald,
                    contentColor = Color(0xFF04210F)
                )
            ) {
                Text("Set New Password")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = CyberGold)
            }
        }
    )
}

/**
 * Support Ticket submission dialog accessible directly from the Login / Forgot Password screen
 * so locked-out users can file a ticket (with optional screenshot) and optionally forward it
 * directly to WhatsApp (+923308158770) or Telegram (@SIGMAXGEMINI).
 */
@Composable
fun PreLoginSupportTicketDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onTicketSubmitted: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) { StickerRepository(context.applicationContext) }

    val categories = remember { listOf("Password Reset", "Account & Login", "Bug Report", "Other") }
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var userEmail by remember(initialEmail) { mutableStateOf(initialEmail) }
    var userName by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Password Reset / Login Help") }
    var description by remember { mutableStateOf("") }
    var selectedScreenshotUri by remember { mutableStateOf<Uri?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var submittedTicketId by remember { mutableStateOf<String?>(null) }

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedScreenshotUri = uri
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = CarbonSurface,
        icon = { Icon(Icons.Default.ConfirmationNumber, contentDescription = null, tint = ElectricCyan) },
        title = {
            Text(
                text = if (submittedTicketId == null) "Open Support Ticket" else "Ticket Submitted ✓",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (submittedTicketId != null) {
                    val ticketId = submittedTicketId!!
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WhatsAppEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Ticket #$ticketId saved for SigmaOG Admin!",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = WhatsAppEmerald
                            )
                            Text(
                                text = "For fastest password reset help before logging in, tap below to send your Ticket ID straight to Admin on WhatsApp or Telegram:",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }

                    val forwardMsg = buildString {
                        append("SigmaOG Support Ticket #$ticketId\n")
                        append("Category: $selectedCategory\n")
                        if (userEmail.isNotBlank()) append("Email: ${userEmail.trim()}\n")
                        if (userName.isNotBlank()) append("Name: ${userName.trim()}\n")
                        append("Subject: ${subject.trim()}\n")
                        append("Issue: ${description.trim()}")
                    }

                    Button(
                        onClick = { openSupportWhatsApp(context, forwardMsg) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prelogin_ticket_send_wa_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppEmerald,
                            contentColor = Color(0xFF04210F)
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send Ticket on WhatsApp ($SUPPORT_PHONE_DISPLAY)", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            copySupportContact(context, "Support Ticket", forwardMsg)
                            openSupportTelegram(context)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prelogin_ticket_send_tg_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy & Open Telegram ($SUPPORT_TELEGRAM_HANDLE)")
                    }
                } else {
                    Text(
                        text = "Explain your login or password issue and optionally attach a screenshot.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.take(2).forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = Color(0xFF031F24)
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = userEmail,
                        onValueChange = { userEmail = it; errorMsg = null },
                        label = { Text("Your Email *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prelogin_ticket_email_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = userName,
                        onValueChange = { userName = it.take(40) },
                        label = { Text("Your Name / Username") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prelogin_ticket_name_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it.take(120); errorMsg = null },
                        label = { Text("Subject *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prelogin_ticket_subject_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(900); errorMsg = null },
                        label = { Text("Describe your issue *") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prelogin_ticket_desc_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (selectedScreenshotUri != null) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            AsyncImage(
                                model = selectedScreenshotUri,
                                contentDescription = "Attached issue screenshot",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            IconButton(
                                onClick = { selectedScreenshotUri = null },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove screenshot", tint = DangerRed)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            screenshotPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prelogin_ticket_screenshot_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (selectedScreenshotUri == null) "Attach Screenshot (Optional)" else "Change Screenshot",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    errorMsg?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = DangerRed
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (submittedTicketId != null) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberGold,
                        contentColor = Color(0xFF1A1200)
                    )
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = {
                        val cleanEmail = userEmail.trim()
                        val cleanSubj = subject.trim()
                        val cleanDesc = description.trim()
                        when {
                            !SecurityUtils.isValidEmail(cleanEmail) -> errorMsg = "Enter a valid email address."
                            cleanSubj.isBlank() -> errorMsg = "Please enter a subject."
                            cleanDesc.length < 5 -> errorMsg = "Please describe your issue."
                            else -> {
                                isSubmitting = true
                                scope.launch {
                                    val ticketId = "tkt_${UUID.randomUUID().toString().take(8)}"
                                    val (localPath, b64) = if (selectedScreenshotUri != null) {
                                        repository.prepareTicketScreenshot(selectedScreenshotUri!!, ticketId)
                                    } else {
                                        "" to ""
                                    }
                                    val resolvedName = userName.trim().ifBlank {
                                        cleanEmail.substringBefore("@").ifBlank { "SigmaOG User" }
                                    }
                                    repository.submitSupportTicket(
                                        ticketId = ticketId,
                                        userName = resolvedName,
                                        userEmail = cleanEmail,
                                        category = selectedCategory,
                                        subject = cleanSubj,
                                        message = cleanDesc,
                                        attachmentPath = localPath,
                                        attachmentBase64 = b64
                                    )
                                    isSubmitting = false
                                    submittedTicketId = ticketId
                                    onTicketSubmitted("Support Ticket #$ticketId submitted! Admin can also be reached on $SUPPORT_PHONE_DISPLAY or $SUPPORT_TELEGRAM_HANDLE.")
                                }
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier.testTag("prelogin_ticket_submit_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppEmerald,
                        contentColor = Color(0xFF04210F)
                    )
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Submit Ticket", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = {
            if (submittedTicketId == null) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = CyberGold)
                }
            }
        }
    )
}
