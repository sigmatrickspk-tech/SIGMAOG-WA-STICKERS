package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.SupportTicketEntity
import com.example.data.TicketStatus
import com.example.ui.auth.DirectSupportContactCard
import com.example.ui.components.TicketScreenshotPreview
import com.example.ui.components.TicketStatusProgressBar
import com.example.ui.components.ticketStatusColor
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class FaqItem(
    val question: String,
    val answer: String
)

private val faqList = listOf(
    FaqItem(
        question = "How do I add a sticker pack to WhatsApp in 1 click?",
        answer = "Tap 'Add to WhatsApp' on any pack card or inside Pack Details. SigmaOG automatically prepares WhatsApp-compliant 512x512 WebP stickers and launches WhatsApp's native importer. Note: custom packs need at least 3 stickers to import into WhatsApp."
    ),
    FaqItem(
        question = "How do Live Internet Stickers auto-pack work?",
        answer = "Fresh memes and stickers from multiple live feeds appear at the top of Discover. As newer stickers arrive, older ones automatically move below into permanent 12-sticker WhatsApp packs so you never lose older stickers!"
    ),
    FaqItem(
        question = "How do I track my Support Ticket status?",
        answer = "Submit a ticket below with your subject, description, and optional screenshot. You can track live status progress (Open → In Progress → Admin Replied → Confirmed / Stopped / Cancelled) and read Admin's reply directly on this screen."
    ),
    FaqItem(
        question = "How can I create custom stickers from my own photos or AI?",
        answer = "Open the AI Studio tab. Choose 'Avatar Maker' or 'Photo to Sticker' to pick any gallery image securely with zero storage permissions, add die-cut frames, meme captions, and record your voice."
    ),
    FaqItem(
        question = "Do I stay signed in when I reopen the app?",
        answer = "Yes! Once signed in with Google or Email, your session stays active across app restarts. You only need to sign in again if you sign out manually or install a fresh APK update."
    )
)

private val supportCategories = listOf(
    "WhatsApp Export",
    "Bug Report",
    "Sticker Request",
    "Account & Login",
    "AI Studio",
    "Other"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpSupportScreen(
    tickets: List<SupportTicketEntity>,
    onSubmitTicket: (userName: String, category: String, subject: String, message: String, screenshotUri: Uri?) -> Boolean,
    onOpenAdminPanel: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var expandedIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var userName by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(supportCategories.first()) }
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var selectedScreenshotUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Android Photo Picker for issue screenshots
    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedScreenshotUri = uri
        }
    }

    val dateFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Support Tickets & FAQ",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("help_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    OutlinedButton(
                        onClick = onOpenAdminPanel,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("open_admin_from_help_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberGold),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Admin Portal",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Admin", style = MaterialTheme.typography.labelMedium)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 44.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 0. DIRECT WHATSAPP / PHONE (+923308158770) & TELEGRAM (@SIGMAXGEMINI) SUPPORT
                item(key = "direct_support_contacts") {
                    DirectSupportContactCard(
                        prefillMessage = "Assalamualaikum SigmaOG Support, I need assistance with SigmaOG WA Stickers."
                    )
                }

                // 1. SUBMIT A SUPPORT TICKET CARD (TOP PRIORITY)
                item(key = "support_form") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SupportAgent,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column {
                                    Text(
                                        text = "Open a Support Ticket",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Attach a screenshot, describe your issue & track live admin replies",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = userName,
                                onValueChange = { userName = it },
                                label = { Text("Your Name (auto-filled if empty)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("support_name_input"),
                                shape = RoundedCornerShape(12.dp)
                            )

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(supportCategories) { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = { Text(cat) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricCyan,
                                            selectedLabelColor = Color(0xFF031F24)
                                        )
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = subject,
                                onValueChange = { subject = it.take(120) },
                                label = { Text("Subject *") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("support_subject_input"),
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = message,
                                onValueChange = { message = it.take(1000) },
                                label = { Text("Description * (explain your issue or request)") },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("support_message_input"),
                                shape = RoundedCornerShape(12.dp)
                            )

                            // Optional Screenshot / Issue Photo Attachment (Zero-Permission Photo Picker)
                            if (selectedScreenshotUri != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ElevatedCarbon,
                                    border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.5f))
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        AsyncImage(
                                            model = selectedScreenshotUri,
                                            contentDescription = "Selected issue screenshot",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(150.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color.Black.copy(alpha = 0.72f)
                                        ) {
                                            IconButton(
                                                onClick = { selectedScreenshotUri = null },
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .testTag("support_remove_screenshot_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove screenshot",
                                                    tint = DangerRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(8.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            color = WhatsAppEmerald.copy(alpha = 0.9f)
                                        ) {
                                            Text(
                                                text = "Screenshot Attached ✓",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFF04210F),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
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
                                    .height(46.dp)
                                    .testTag("support_attach_screenshot_btn"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (selectedScreenshotUri == null) {
                                        "Attach Issue Screenshot / Picture (Optional)"
                                    } else {
                                        "Change Attached Picture"
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            Button(
                                onClick = {
                                    val sent = onSubmitTicket(
                                        userName,
                                        selectedCategory,
                                        subject,
                                        message,
                                        selectedScreenshotUri
                                    )
                                    if (sent) {
                                        subject = ""
                                        message = ""
                                        selectedScreenshotUri = null
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("submit_support_ticket_btn"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppEmerald,
                                    contentColor = Color(0xFF04210F)
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Submit Support Ticket", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }

                // 2. USER'S SUPPORT TICKETS & LIVE STATUS / ADMIN REPLIES
                item(key = "tickets_heading") {
                    Text(
                        text = "Your Support Tickets (${tickets.size})",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }

                if (tickets.isEmpty()) {
                    item(key = "empty_user_tickets") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = CarbonSurface,
                            border = BorderStroke(1.dp, OutlineCarbon)
                        ) {
                            Text(
                                text = "You haven't submitted any support tickets yet. When you submit one above, its live progress (Open → In Progress → Admin Replied → Confirmed / Stopped / Cancelled) and Admin's reply will appear right here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(tickets, key = { it.id }) { ticket ->
                        val status = remember(ticket.status) { TicketStatus.fromString(ticket.status) }
                        val statusColor = ticketStatusColor(status)
                        val updatedLabel = remember(ticket.updatedAt) {
                            dateFormatter.format(Date(if (ticket.updatedAt > 0L) ticket.updatedAt else ticket.createdAt))
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("user_ticket_card_${ticket.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ticket.subject,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = statusColor.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = status.label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "${ticket.category} • Updated $updatedLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                // Live 4-step progress tracker (Open -> In Progress -> Replied -> Confirmed/Stopped/Cancelled)
                                TicketStatusProgressBar(status = status)

                                Text(
                                    text = ticket.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )

                                TicketScreenshotPreview(
                                    attachmentPath = ticket.attachmentPath,
                                    attachmentBase64 = ticket.attachmentBase64
                                )

                                if (ticket.adminReply.isNotBlank()) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        color = ElevatedCarbon,
                                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "SigmaOG Admin Reply (${status.label}):",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = statusColor
                                            )
                                            Text(
                                                text = ticket.adminReply,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. FREQUENTLY ASKED QUESTIONS
                item(key = "faq_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = null,
                            tint = WhatsAppEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Frequently Asked Questions",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                }

                items(faqList.size, key = { "faq_$it" }) { idx ->
                    val item = faqList[idx]
                    val isExpanded = expandedIndex == idx
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedIndex = if (isExpanded) null else idx }
                            .testTag("faq_item_$idx"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                        border = BorderStroke(
                            1.dp,
                            if (isExpanded) WhatsAppEmerald.copy(alpha = 0.5f) else OutlineCarbon
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.question,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (isExpanded) "Collapse FAQ" else "Expand FAQ",
                                    tint = WhatsAppEmerald
                                )
                            }
                            AnimatedVisibility(visible = isExpanded) {
                                Text(
                                    text = item.answer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
