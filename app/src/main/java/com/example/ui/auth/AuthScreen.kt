package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillNode
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalAutofill
import androidx.compose.ui.platform.LocalAutofillTree
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.flow.first
import com.example.R
import com.example.data.PreferencesManager
import com.example.security.SecurityUtils
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineCarbon
import com.example.ui.theme.WhatsAppEmerald
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.random.Random

private const val TAG = "Auth"

fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/**
 * Synchronous persistent login session store so users never have to re-login repeatedly after
 * signing in once, and fresh preview/emulator launches stay signed in automatically unless
 * the user explicitly taps Sign Out.
 */
object PersistentSessionStore {
    private const val PREFS_NAME = "sigmaog_persistent_session_v1"
    private const val KEY_UID = "saved_uid"
    private const val KEY_EMAIL = "saved_email"
    private const val KEY_DISPLAY_NAME = "saved_display_name"
    private const val KEY_EXPLICIT_SIGNOUT = "explicit_sign_out"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isExplicitlySignedOut(context: Context): Boolean =
        prefs(context).getBoolean(KEY_EXPLICIT_SIGNOUT, false)

    fun getSavedUid(context: Context): String? =
        prefs(context).getString(KEY_UID, null)?.takeIf { it.isNotBlank() }

    fun saveSignedInSession(context: Context, uid: String, email: String = "", displayName: String = "") {
        prefs(context).edit()
            .putString(KEY_UID, uid)
            .putString(KEY_EMAIL, email)
            .putString(KEY_DISPLAY_NAME, displayName)
            .putBoolean(KEY_EXPLICIT_SIGNOUT, false)
            .apply()
    }

    fun markExplicitlySignedOut(context: Context) {
        prefs(context).edit()
            .remove(KEY_UID)
            .putBoolean(KEY_EXPLICIT_SIGNOUT, true)
            .apply()
    }
}

suspend fun signOutGoogleAndFirebase(context: Context) {
    withContext(NonCancellable) {
        runCatching {
            PersistentSessionStore.markExplicitlySignedOut(context)
        }
        runCatching {
            PreferencesManager(context.applicationContext).clearActiveLocalUserSession()
        }.onFailure { Log.w(TAG, "Local email session clear failed", it) }
        runCatching {
            FirebaseAuth.getInstance().signOut()
        }.onFailure { Log.w(TAG, "Firebase signOut failed", it) }
        runCatching {
            CredentialManager.create(context.applicationContext)
                .clearCredentialState(ClearCredentialStateRequest())
        }.onFailure { Log.w(TAG, "ClearCredentialState failed", it) }
    }
}

private suspend fun signInWithGoogleCredentialManager(
    activity: Activity,
    silentAuto: Boolean
): Result<Unit> {
    val auth = FirebaseAuth.getInstance()
    val serverClientId = runCatching {
        activity.getString(R.string.default_web_client_id)
    }.getOrDefault("").trim()
    val hasValidClientId = serverClientId.isNotBlank() &&
        !serverClientId.contains("cibuildplaceholder", ignoreCase = true)

    val credentialManager = CredentialManager.create(activity)

    suspend fun attemptCredentialOption(option: androidx.credentials.CredentialOption): Result<Unit> {
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        val response = credentialManager.getCredential(activity, request)
        val credential = response.credential
        return if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken, null)
            auth.signInWithCredential(firebaseCred).await()
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Unsupported credential type returned."))
        }
    }

    if (silentAuto) {
        if (!hasValidClientId) return Result.failure(NoCredentialException())
        return try {
            val silentOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(serverClientId)
                .setAutoSelectEnabled(true)
                .build()
            attemptCredentialOption(silentOption)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Check if a previous browser OAuth redirect already completed
    runCatching {
        auth.pendingAuthResult?.await()
    }.onSuccess { pending ->
        if (pending?.user != null || auth.currentUser != null) {
            return Result.success(Unit)
        }
    }

    // Interactive Step 1 & 2: Native Google Sign-In via Jetpack Credential Manager (when client ID is configured)
    if (hasValidClientId) {
        try {
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId).build()
            return attemptCredentialOption(signInOption)
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "User cancelled Google Sign-In", e)
            return Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "GetSignInWithGoogleOption failed (${e.javaClass.simpleName}): ${e.message}")
        }

        try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(serverClientId)
                .setAutoSelectEnabled(false)
                .build()
            return attemptCredentialOption(googleIdOption)
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "User cancelled Google ID Sign-In", e)
            return Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "GetGoogleIdOption failed (${e.javaClass.simpleName}), launching Firebase Google OAuth browser flow: ${e.message}")
        }
    }

    // Interactive Step 3: Official Firebase Auth Google OAuth browser flow (Chrome Custom Tab)
    // Works reliably on all devices & custom-signed APKs even when Play Services SHA-1 blocks Credential Manager!
    return try {
        val provider = OAuthProvider.newBuilder("google.com")
            .addCustomParameter("prompt", "select_account")
            .build()
        auth.startActivityForSignInWithProvider(activity, provider).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Firebase Google OAuth fallback failed: ${e.message}", e)
        Result.failure(e)
    }
}

private suspend fun savePasswordToAndroidCredentialManager(
    activity: Activity?,
    email: String,
    password: String
) {
    if (activity == null || email.isBlank() || password.isBlank()) return
    try {
        val credentialManager = CredentialManager.create(activity)
        val request = CreatePasswordRequest(id = email, password = password)
        credentialManager.createCredential(activity, request)
    } catch (e: CreateCredentialCancellationException) {
        Log.d(TAG, "User dismissed OS password save prompt")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Android Password Manager save unavailable on this device: ${e.message}")
    }
}

private suspend fun fetchSavedPasswordFromCredentialManager(
    activity: Activity?
): Pair<String, String>? {
    if (activity == null) return null
    return try {
        val credentialManager = CredentialManager.create(activity)
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetPasswordOption())
            .build()
        val response = credentialManager.getCredential(activity, request)
        val cred = response.credential
        if (cred is PasswordCredential) {
            cred.id to cred.password
        } else {
            null
        }
    } catch (e: GetCredentialCancellationException) {
        null
    } catch (e: NoCredentialException) {
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Saved password autofill unavailable: ${e.message}")
        null
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AuthScreen(
    modifier: Modifier = Modifier,
    initialResetEmail: String? = null,
    initialResetCode: String? = null,
    onResetLinkConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val preferences = remember(context) { PreferencesManager(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val autofill = LocalAutofill.current
    val autofillTree = LocalAutofillTree.current

    var isGoogleLoading by remember { mutableStateOf(false) }
    var isEmailLoading by remember { mutableStateOf(false) }
    var isCreateAccountMode by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(initialResetEmail.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMeChecked by remember { mutableStateOf(true) }
    var captchaChallenge by remember { mutableStateOf(SecurityUtils.generateCaptchaChallenge()) }
    var captchaInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showForgotPasswordDialog by remember { mutableStateOf(!initialResetCode.isNullOrBlank()) }
    var showPreLoginTicketDialog by remember { mutableStateOf(false) }
    var ticketPrefillEmail by remember { mutableStateOf(initialResetEmail.orEmpty()) }
    var resetEmailInput by remember { mutableStateOf(initialResetEmail.orEmpty()) }
    var resetCodeInput by remember { mutableStateOf(initialResetCode.orEmpty()) }

    // Load Remember Me preference & remembered email on startup
    LaunchedEffect(preferences) {
        val settings = preferences.settingsFlow.first()
        rememberMeChecked = settings.rememberMeEnabled
        if (email.isBlank() && settings.rememberMeEnabled && settings.rememberedLoginEmail.isNotBlank()) {
            email = settings.rememberedLoginEmail
        }
    }

    // Register Android Autofill nodes so Gboard / Samsung Keyboard / Google Password Manager
    // offer saved login credentials directly on the keyboard suggestion strip and auto-fill them
    val emailAutofillNode = remember {
        AutofillNode(
            autofillTypes = listOf(AutofillType.EmailAddress, AutofillType.Username),
            onFill = { filled ->
                email = filled.trim()
                errorMessage = null
            }
        )
    }
    val passwordAutofillNode = remember {
        AutofillNode(
            autofillTypes = listOf(AutofillType.Password),
            onFill = { filled ->
                password = filled
                errorMessage = null
            }
        )
    }
    LaunchedEffect(autofillTree, emailAutofillNode, passwordAutofillNode) {
        autofillTree += emailAutofillNode
        autofillTree += passwordAutofillNode
    }

    LaunchedEffect(initialResetEmail, initialResetCode) {
        if (!initialResetCode.isNullOrBlank()) {
            resetEmailInput = initialResetEmail.orEmpty()
            resetCodeInput = initialResetCode.orEmpty()
            email = initialResetEmail.orEmpty()
            showForgotPasswordDialog = true
            onResetLinkConsumed()
        }
    }

    val anyLoading = isGoogleLoading || isEmailLoading

    if (showForgotPasswordDialog) {
        AuthForgotPasswordDialog(
            initialEmail = resetEmailInput.ifBlank { email.trim() },
            initialCode = resetCodeInput,
            preferences = preferences,
            onPasswordResetSuccess = { target ->
                email = target
                password = ""
                resetCodeInput = ""
                showForgotPasswordDialog = false
                infoMessage = "Password reset successfully! Sign in with your new password."
            },
            onOpenSupportTicket = { prefill ->
                ticketPrefillEmail = prefill.ifBlank { email.trim() }
                showForgotPasswordDialog = false
                showPreLoginTicketDialog = true
            },
            onDismiss = { showForgotPasswordDialog = false }
        )
    }

    if (showPreLoginTicketDialog) {
        PreLoginSupportTicketDialog(
            initialEmail = ticketPrefillEmail.ifBlank { email.trim() },
            onDismiss = { showPreLoginTicketDialog = false },
            onTicketSubmitted = { msg -> infoMessage = msg }
        )
    }

    // Complete any pending Firebase OAuth browser sign-in result immediately on launch/resume,
    // then attempt silent Google auto-sign-in after initial frame
    LaunchedEffect(activity) {
        val auth = FirebaseAuth.getInstance()
        val pendingTask = auth.pendingAuthResult
        if (pendingTask != null) {
            isGoogleLoading = true
            runCatching { pendingTask.await() }
                .onFailure { err ->
                    Log.w(TAG, "Pending OAuth sign-in result error: ${err.message}")
                }
            isGoogleLoading = false
        }
        if (activity != null && auth.currentUser == null) {
            withFrameNanos { }
            delay(450L)
            if (auth.currentUser == null) {
                isGoogleLoading = true
                val result = signInWithGoogleCredentialManager(activity, silentAuto = true)
                isGoogleLoading = false
                result.exceptionOrNull()?.let { err ->
                    if (err !is NoCredentialException && err !is GetCredentialCancellationException) {
                        Log.w(TAG, "Silent auto sign-in skipped: ${err.message}")
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.45f)),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(R.drawable.ic_sigmaog_icon_art_1795769901077)
                            .size(256)
                            .crossfade(true)
                            .build(),
                        contentDescription = "SigmaOG WA Stickers logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "SigmaOG WA Stickers",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Online Sticker Packs • Avatar Studio • 1-Click WhatsApp Export",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Primary Google Sign-In Button (Cloud Firestore + Favorites Sync)
                Button(
                    onClick = {
                        if (activity == null || anyLoading) return@Button
                        errorMessage = null
                        isGoogleLoading = true
                        scope.launch {
                            val result = signInWithGoogleCredentialManager(activity, silentAuto = false)
                            isGoogleLoading = false
                            result.exceptionOrNull()?.let { err ->
                                if (err !is GetCredentialCancellationException) {
                                    errorMessage = if (err is NoCredentialException) {
                                        "No Google account found on this device. Sign in below using Email & Password + CAPTCHA."
                                    } else {
                                        err.localizedMessage?.takeIf { it.isNotBlank() && !it.equals("Unknown error", ignoreCase = true) }
                                            ?: "Google Sign-In is unavailable right now. Use Email & Password + CAPTCHA below."
                                    }
                                }
                            }
                        }
                    },
                    enabled = !anyLoading && activity != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_btn"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppEmerald,
                        contentColor = Color(0xFF04210F)
                    )
                ) {
                    if (isGoogleLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF04210F)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Signing in with Google...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign in with Google", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Text(
                    text = "Cloud Sync • Permanently saves your account, favorites & packs in Firebase Database",
                    style = MaterialTheme.typography.labelSmall,
                    color = WhatsAppEmerald.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )

                // Divider between Google Sign-In and Email + Password + CAPTCHA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = OutlineCarbon)
                    Text(
                        text = "OR EMAIL & PASSWORD",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = OutlineCarbon)
                }

                // Sign In / Create Account Toggle (No OTP needed)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf("Email Login", "Create Account")
                    modes.forEachIndexed { index, label ->
                        val selected = (index == 1) == isCreateAccountMode
                        SegmentedButton(
                            selected = selected,
                            onClick = {
                                isCreateAccountMode = (index == 1)
                                errorMessage = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                            modifier = Modifier.testTag(if (index == 0) "auth_mode_login" else "auth_mode_signup"),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = CyberGold,
                                activeContentColor = Color(0xFF1A1200),
                                inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                inactiveContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (isCreateAccountMode) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it.take(40)
                            errorMessage = null
                        },
                        label = { Text("Username / Display Name") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = WhatsAppEmerald
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("username_auth_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                    },
                    label = { Text("Email Address") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = ElectricCyan
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            emailAutofillNode.boundingBox = coords.boundsInWindow()
                        }
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                autofill?.requestAutofillForNode(emailAutofillNode)
                            } else {
                                autofill?.cancelAutofillForNode(emailAutofillNode)
                            }
                        }
                        .testTag("email_auth_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    label = { Text("Password (min 6 chars)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = CyberGold
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            passwordAutofillNode.boundingBox = coords.boundsInWindow()
                        }
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                autofill?.requestAutofillForNode(passwordAutofillNode)
                            } else {
                                autofill?.cancelAutofillForNode(passwordAutofillNode)
                            }
                        }
                        .testTag("password_auth_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                // Remember Me (Android Password Manager & Keyboard Auto-Fill) + Forgot Password Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val next = !rememberMeChecked
                                rememberMeChecked = next
                                scope.launch {
                                    preferences.saveRememberMePreference(next, email)
                                }
                            }
                            .padding(end = 6.dp)
                            .testTag("remember_me_checkbox_row")
                    ) {
                        Checkbox(
                            checked = rememberMeChecked,
                            onCheckedChange = { checked ->
                                rememberMeChecked = checked
                                scope.launch {
                                    preferences.saveRememberMePreference(checked, email)
                                }
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = WhatsAppEmerald,
                                checkmarkColor = Color(0xFF04210F),
                                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("remember_me_checkbox")
                        )
                        Column {
                            Text(
                                text = "Remember Me",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Save for keyboard autofill",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            resetEmailInput = email.trim()
                            showForgotPasswordDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("forgot_password_btn")
                    ) {
                        Text(
                            text = "Forgot Password?",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan
                        )
                    }
                }

                // 1-Tap Autofill from Android / Google Password Manager (Keyboard Saved Credentials)
                if (!isCreateAccountMode && activity != null) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val saved = fetchSavedPasswordFromCredentialManager(activity)
                                if (saved != null) {
                                    email = saved.first
                                    password = saved.second
                                    errorMessage = null
                                    infoMessage = "Saved login credentials auto-filled!"
                                } else {
                                    infoMessage = "Tap Email/Password to use Keyboard Autofill, or sign in once with Remember Me checked to save."
                                }
                            }
                        },
                        enabled = !anyLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .testTag("autofill_saved_credentials_btn"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, OutlineCarbon),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Auto-Fill Saved Password (Keyboard / Manager)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                // Little Interactive Visual CAPTCHA (No OTP needed!)
                CaptchaChallengeCard(
                    challenge = captchaChallenge,
                    answerInput = captchaInput,
                    onAnswerChange = {
                        captchaInput = it.filter { ch -> ch.isDigit() || ch == '-' }.take(4)
                        errorMessage = null
                    },
                    onRefresh = {
                        captchaChallenge = SecurityUtils.generateCaptchaChallenge()
                        captchaInput = ""
                        errorMessage = null
                    }
                )

                infoMessage?.let { msg ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = WhatsAppEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = WhatsAppEmerald,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                errorMessage?.let { msg ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = DangerRed.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerRed,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (anyLoading) return@OutlinedButton
                        val cleanEmail = email.trim().lowercase()
                        val cleanPassword = password
                        val parsedAnswer = captchaInput.trim().toIntOrNull()

                        when {
                            !SecurityUtils.isValidEmail(cleanEmail) -> {
                                errorMessage = "Please enter a valid email address."
                                return@OutlinedButton
                            }
                            cleanPassword.length < 6 -> {
                                errorMessage = "Password must be at least 6 characters."
                                return@OutlinedButton
                            }
                            parsedAnswer == null || parsedAnswer != captchaChallenge.expectedAnswer -> {
                                errorMessage = "Wrong CAPTCHA answer. Solve the new quick check below."
                                captchaChallenge = SecurityUtils.generateCaptchaChallenge()
                                captchaInput = ""
                                return@OutlinedButton
                            }
                        }

                        errorMessage = null
                        isEmailLoading = true
                        scope.launch {
                            try {
                                val existingCreds = preferences.getLocalAccountCredentials(cleanEmail)
                                if (isCreateAccountMode) {
                                    if (existingCreds != null) {
                                        errorMessage = "An account with this email already exists. Switch to Email Login."
                                        captchaChallenge = SecurityUtils.generateCaptchaChallenge()
                                        captchaInput = ""
                                    } else {
                                        val (salt, hash) = withContext(Dispatchers.Default) {
                                            val s = SecurityUtils.generateSaltBase64()
                                            val h = SecurityUtils.hashPasscode(cleanPassword, s)
                                            s to h
                                        }
                                        preferences.saveRememberMePreference(rememberMeChecked, cleanEmail)
                                        if (rememberMeChecked) {
                                            savePasswordToAndroidCredentialManager(activity, cleanEmail, cleanPassword)
                                        }
                                        preferences.registerLocalEmailAccount(cleanEmail, salt, hash, username)
                                    }
                                } else {
                                    if (existingCreds == null) {
                                        // Smoothly create & sign in on fresh installs instead of trapping user in an account-not-found loop
                                        val (salt, hash) = withContext(Dispatchers.Default) {
                                            val s = SecurityUtils.generateSaltBase64()
                                            val h = SecurityUtils.hashPasscode(cleanPassword, s)
                                            s to h
                                        }
                                        preferences.saveRememberMePreference(rememberMeChecked, cleanEmail)
                                        if (rememberMeChecked) {
                                            savePasswordToAndroidCredentialManager(activity, cleanEmail, cleanPassword)
                                        }
                                        preferences.registerLocalEmailAccount(cleanEmail, salt, hash, username)
                                    } else {
                                        val verified = withContext(Dispatchers.Default) {
                                            SecurityUtils.verifyPasscode(
                                                passcode = cleanPassword,
                                                saltBase64 = existingCreds.first,
                                                expectedHashBase64 = existingCreds.second
                                            )
                                        }
                                        if (verified) {
                                            preferences.saveRememberMePreference(rememberMeChecked, cleanEmail)
                                            if (rememberMeChecked) {
                                                savePasswordToAndroidCredentialManager(activity, cleanEmail, cleanPassword)
                                            }
                                            preferences.setActiveLocalUserEmail(cleanEmail)
                                        } else {
                                            errorMessage = "Incorrect password for this email. Tap 'Forgot Password?' above or contact Support."
                                            captchaChallenge = SecurityUtils.generateCaptchaChallenge()
                                            captchaInput = ""
                                        }
                                    }
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.e(TAG, "Email auth failed", e)
                                errorMessage = "Could not complete email sign-in. Please retry."
                            } finally {
                                isEmailLoading = false
                            }
                        }
                    },
                    enabled = !anyLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("email_sign_in_submit_btn"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, CyberGold),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CyberGold.copy(alpha = 0.14f),
                        contentColor = CyberGold
                    )
                ) {
                    if (isEmailLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = CyberGold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verifying...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isCreateAccountMode) "Verify CAPTCHA & Create Account" else "Verify CAPTCHA & Login",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Direct Support & Support Ticket Access right on Login Screen
                HorizontalDivider(color = OutlineCarbon)

                DirectSupportContactCard(
                    prefillMessage = buildString {
                        append("Assalamualaikum SigmaOG Support! I need login / account help")
                        if (email.isNotBlank()) append(" for ${email.trim()}")
                        append(".")
                    },
                    onOpenSupportTicket = {
                        ticketPrefillEmail = email.trim()
                        showPreLoginTicketDialog = true
                    }
                )

                Text(
                    text = "No OTP required • Passwords are salted & hashed locally with PBKDF2-HMAC-SHA256 • Stay signed in until sign-out",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun CaptchaChallengeCard(
    challenge: SecurityUtils.CaptchaChallenge,
    answerInput: String,
    onAnswerChange: (String) -> Unit,
    onRefresh: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("captcha_card"),
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCarbon,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Quick Human Check (No OTP)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ElectricCyan
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("captcha_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Generate new CAPTCHA",
                        tint = CyberGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Distorted visual CAPTCHA canvas box
                Box(
                    modifier = Modifier
                        .weight(0.56f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF101926), Color(0xFF1A1424), Color(0xFF0E1D1B))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val rng = Random(challenge.noiseSeed)
                        repeat(6) {
                            drawLine(
                                color = Color(0x4400E5FF),
                                start = Offset(rng.nextFloat() * size.width, rng.nextFloat() * size.height),
                                end = Offset(rng.nextFloat() * size.width, rng.nextFloat() * size.height),
                                strokeWidth = 1.5f
                            )
                        }
                        repeat(18) {
                            drawCircle(
                                color = Color(0x44FFB300),
                                radius = 1.8f,
                                center = Offset(rng.nextFloat() * size.width, rng.nextFloat() * size.height)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        challenge.promptExpression.forEachIndexed { idx, ch ->
                            val angle = challenge.rotationAngles.getOrElse(idx) { 0f }
                            Text(
                                text = ch.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 21.sp
                                ),
                                color = if (ch.isDigit()) CyberGold else WhatsAppEmerald,
                                modifier = Modifier.graphicsLayer { rotationZ = angle }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = answerInput,
                    onValueChange = onAnswerChange,
                    label = { Text("Answer") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier
                        .weight(0.44f)
                        .testTag("captcha_answer_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }
    }
}
