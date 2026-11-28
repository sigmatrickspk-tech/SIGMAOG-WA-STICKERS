package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ai.configureAppCheck
import com.example.ui.SigmaOGApp
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SigmaOGTheme

class MainActivity : ComponentActivity() {
    private var pendingDeepLinkPackId by mutableStateOf<String?>(null)
    private var pendingDeepLinkAutoAdd by mutableStateOf(false)
    private var pendingResetEmail by mutableStateOf<String?>(null)
    private var pendingResetCode by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // Parse incoming deep links (pack import or password reset link)
        consumeIntentLinks(intent)

        // STEP 2: Enable Edge-to-Edge with dark status/navigation bar contrast
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        // STEP 3: Render Compose UI
        setContent {
            SigmaOGTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ObsidianBg
                ) {
                    SigmaOGApp(
                        deepLinkPackId = pendingDeepLinkPackId,
                        deepLinkAutoAdd = pendingDeepLinkAutoAdd,
                        deepLinkResetEmail = pendingResetEmail,
                        deepLinkResetCode = pendingResetCode,
                        onDeepLinkConsumed = {
                            pendingDeepLinkPackId = null
                            pendingDeepLinkAutoAdd = false
                        },
                        onResetLinkConsumed = {
                            pendingResetEmail = null
                            pendingResetCode = null
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntentLinks(intent)
    }

    private fun consumeIntentLinks(launchIntent: Intent?) {
        val parsed = extractDeepLinkFromIntent(launchIntent)
        if (parsed != null) {
            pendingDeepLinkPackId = parsed.first
            pendingDeepLinkAutoAdd = parsed.second
        }
        val reset = extractResetLinkFromIntent(launchIntent)
        if (reset != null) {
            pendingResetEmail = reset.first
            pendingResetCode = reset.second
        }
    }

    private fun extractDeepLinkFromIntent(launchIntent: Intent?): Pair<String, Boolean>? {
        val uri = launchIntent?.data ?: return null
        val autoAdd = uri.getQueryParameter("action")?.equals("add", ignoreCase = true) == true
        val rawPackId = uri.getQueryParameter("pack")?.trim()?.takeIf { it.isNotBlank() }
            ?: if (uri.scheme.equals("sigmaog", ignoreCase = true) && uri.host.equals("pack", ignoreCase = true)) {
                uri.pathSegments.firstOrNull()?.trim()?.takeIf { it.isNotBlank() }
            } else null

        if (rawPackId.isNullOrBlank()) return null
        if (!PACK_ID_PATTERN.matches(rawPackId)) return null
        return rawPackId to autoAdd
    }

    private fun extractResetLinkFromIntent(launchIntent: Intent?): Pair<String, String>? {
        val uri = launchIntent?.data ?: return null
        if (!uri.scheme.equals("sigmaog", ignoreCase = true) ||
            !uri.host.equals("reset-password", ignoreCase = true)
        ) return null
        val email = uri.getQueryParameter("email")?.trim()?.lowercase().orEmpty()
        val token = uri.getQueryParameter("token")?.trim()?.uppercase().orEmpty()
        if (email.length !in 5..120 || token.length !in 6..24) return null
        if (!RESET_TOKEN_PATTERN.matches(token)) return null
        return email to token
    }

    companion object {
        private val PACK_ID_PATTERN = Regex("^[a-zA-Z0-9_-]{1,64}$")
        private val RESET_TOKEN_PATTERN = Regex("^[A-Z0-9]{6,24}$")
    }
}
