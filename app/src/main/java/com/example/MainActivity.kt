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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // Parse any incoming online sticker pack deep link (?pack=<id> or sigmaog://pack/<id>)
        pendingDeepLinkPackId = extractPackIdFromIntent(intent)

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
                        onDeepLinkConsumed = { pendingDeepLinkPackId = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val packId = extractPackIdFromIntent(intent)
        if (!packId.isNullOrBlank()) {
            pendingDeepLinkPackId = packId
        }
    }

    private fun extractPackIdFromIntent(launchIntent: Intent?): String? {
        val uri = launchIntent?.data ?: return null
        val queryPack = uri.getQueryParameter("pack")?.trim()
        if (!queryPack.isNullOrBlank()) return queryPack
        if (uri.scheme.equals("sigmaog", ignoreCase = true) && uri.host.equals("pack", ignoreCase = true)) {
            return uri.pathSegments.firstOrNull()?.trim()?.takeIf { it.isNotBlank() }
        }
        return null
    }
}
