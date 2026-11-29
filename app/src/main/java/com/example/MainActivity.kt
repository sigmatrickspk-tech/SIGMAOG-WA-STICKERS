package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.ai.configureAppCheck
import com.example.data.AppSettings
import com.example.data.AppThemeMode
import com.example.data.PreferencesManager
import com.example.ui.SigmaOGApp
import com.example.ui.theme.SigmaOGTheme
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    private var pendingDeepLinkPackId by mutableStateOf<String?>(null)
    private var pendingDeepLinkAutoAdd by mutableStateOf(false)
    private var pendingDeepLinkNonce by mutableIntStateOf(0)
    private var pendingWastickersUri by mutableStateOf<Uri?>(null)
    private var pendingWastickersNonce by mutableIntStateOf(0)
    private var pendingResetEmail by mutableStateOf<String?>(null)
    private var pendingResetCode by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 0: Configure high-speed global Coil ImageLoader (25% RAM + 150MB Disk Cache + 12x parallel host connections)
        configureFastImageLoader()

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // Parse incoming deep links (pack import, .wastickers file, or password reset link)
        consumeIntentLinks(intent)

        // STEP 2: Enable Edge-to-Edge
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        // STEP 3: Render Compose UI with live Light / Dark / System theme switching
        setContent {
            val prefs = remember { PreferencesManager(applicationContext) }
            val appSettings by prefs.settingsFlow.collectAsState(initial = AppSettings())
            val systemDark = isSystemInDarkTheme()
            val themeMode = remember(appSettings.appThemeMode) {
                AppThemeMode.fromString(appSettings.appThemeMode)
            }
            val isDarkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }

            SigmaOGTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SigmaOGApp(
                        deepLinkPackId = pendingDeepLinkPackId,
                        deepLinkAutoAdd = pendingDeepLinkAutoAdd,
                        deepLinkNonce = pendingDeepLinkNonce,
                        pendingWastickersUri = pendingWastickersUri,
                        wastickersNonce = pendingWastickersNonce,
                        deepLinkResetEmail = pendingResetEmail,
                        deepLinkResetCode = pendingResetCode,
                        onDeepLinkConsumed = {
                            pendingDeepLinkPackId = null
                            pendingDeepLinkAutoAdd = false
                        },
                        onWastickersConsumed = {
                            pendingWastickersUri = null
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
            pendingDeepLinkNonce++
        }
        val wastickersUri = extractWastickersUriFromIntent(launchIntent)
        if (wastickersUri != null) {
            pendingWastickersUri = wastickersUri
            pendingWastickersNonce++
        }
        val reset = extractResetLinkFromIntent(launchIntent)
        if (reset != null) {
            pendingResetEmail = reset.first
            pendingResetCode = reset.second
        }
    }

    private fun extractDeepLinkFromIntent(launchIntent: Intent?): Pair<String, Boolean>? {
        val uri = launchIntent?.data ?: return null
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "sigmaog" && scheme != "https" && scheme != "http") return null

        val autoAdd = uri.getQueryParameter("action")?.equals("add", ignoreCase = true) == true
        val rawPackId = uri.getQueryParameter("pack")?.trim()?.takeIf { it.isNotBlank() }
            ?: if (scheme == "sigmaog" && uri.host.equals("pack", ignoreCase = true)) {
                uri.pathSegments.firstOrNull()?.trim()?.takeIf { it.isNotBlank() }
            } else null

        if (rawPackId.isNullOrBlank()) return null
        if (!PACK_ID_PATTERN.matches(rawPackId)) return null
        return rawPackId to autoAdd
    }

    private fun extractWastickersUriFromIntent(launchIntent: Intent?): Uri? {
        if (launchIntent?.action != Intent.ACTION_VIEW) return null
        val uri = launchIntent.data ?: return null
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "content" && scheme != "file") return null
        val path = uri.toString().lowercase()
        val mime = launchIntent.type?.lowercase().orEmpty()
        val looksLikeWastickers = path.contains(".wastickers") ||
            mime == "application/octet-stream" ||
            mime == "application/zip" ||
            mime == "application/x-zip-compressed"
        return if (looksLikeWastickers) uri else null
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

    private fun configureFastImageLoader() {
        if (isImageLoaderConfigured) return
        isImageLoaderConfigured = true
        val appCtx = applicationContext
        val fastClient = OkHttpClient.Builder()
            .dispatcher(
                Dispatcher().apply {
                    maxRequests = 48
                    maxRequestsPerHost = 12
                }
            )
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
                    )
                    .header("Accept", "image/webp,image/png,image/jpeg,image/*,*/*;q=0.8")
                    .build()
                val startNs = System.nanoTime()
                try {
                    val response = chain.proceed(req)
                    val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                    com.example.data.DownloadPerformanceMonitor.recordAttempt(
                        sourceTag = "Coil Image Fetch",
                        url = req.url.toString(),
                        latencyMs = elapsedMs,
                        succeeded = response.isSuccessful,
                        httpCode = response.code,
                        bytes = response.body?.contentLength()?.coerceAtLeast(0L) ?: 0L,
                        errorMessage = if (response.isSuccessful) null else "HTTP ${response.code}"
                    )
                    response
                } catch (e: Exception) {
                    val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                    com.example.data.DownloadPerformanceMonitor.recordAttempt(
                        sourceTag = "Coil Image Fetch",
                        url = req.url.toString(),
                        latencyMs = elapsedMs,
                        succeeded = false,
                        httpCode = 0,
                        errorMessage = e.localizedMessage ?: e.javaClass.simpleName
                    )
                    throw e
                }
            }
            .build()

        Coil.setImageLoader(
            ImageLoader.Builder(appCtx)
                .okHttpClient(fastClient)
                .memoryCache {
                    MemoryCache.Builder(appCtx)
                        .maxSizePercent(0.25)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(appCtx.cacheDir.resolve("sigmaog_sticker_img_cache"))
                        .maxSizeBytes(150L * 1024L * 1024L)
                        .build()
                }
                .respectCacheHeaders(false)
                .crossfade(false)
                .build()
        )
    }

    companion object {
        @Volatile
        private var isImageLoaderConfigured = false
        private val PACK_ID_PATTERN = Regex("^[a-zA-Z0-9_-]{1,64}$")
        private val RESET_TOKEN_PATTERN = Regex("^[A-Z0-9]{6,24}$")
    }
}
