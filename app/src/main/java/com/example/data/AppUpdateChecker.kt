package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.example.firebase.CloudAppReleaseConfig
import com.example.security.SecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "AppUpdateChecker"

data class AppUpdateInfo(
    val currentVersionCode: Int,
    val currentVersionName: String,
    val latestVersionCode: Int,
    val latestVersionName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val websiteUrl: String,
    val forceUpdate: Boolean,
    val sourceLabel: String
) {
    val isUpdateAvailable: Boolean
        get() = latestVersionCode > currentVersionCode ||
            compareVersionStrings(latestVersionName, currentVersionName) > 0

    companion object {
        private fun normalizeVersionSegments(raw: String): List<Int> {
            val cleaned = raw.trim()
                .removePrefix("OG").removePrefix("og").removePrefix("Og").removePrefix("oG")
                .removePrefix("v").removePrefix("V")
                .trim()
            return cleaned.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        }

        fun compareVersionStrings(latest: String, current: String): Int {
            val lParts = normalizeVersionSegments(latest)
            val cParts = normalizeVersionSegments(current)
            val maxLen = maxOf(lParts.size, cParts.size)
            for (i in 0 until maxLen) {
                val lv = lParts.getOrElse(i) { 0 }
                val cv = cParts.getOrElse(i) { 0 }
                if (lv != cv) return lv.compareTo(cv)
            }
            return 0
        }

        fun suggestNextOgVersion(currentVersionName: String): String {
            val parts = normalizeVersionSegments(currentVersionName)
            val major = parts.getOrElse(0) { 1 }
            val minor = parts.getOrElse(1) { 1 }
            val patch = parts.getOrElse(2) { 1 } + 1
            return "OG$major.$minor.$patch"
        }
    }
}

/**
 * Pulls latest app release metadata automatically from Cloud Firestore (`app_config/release`)
 * with automatic failover to GitHub Releases API + the official website download link.
 */
object AppUpdateChecker {

    const val OFFICIAL_WEBSITE_URL = "https://sigmaog-wa-stickers.vercel.app/"
    const val PRIMARY_GITHUB_APK_URL =
        "https://github.com/sigmatrickspk-tech/SIGMAOG-WA-STICKERS/releases/download/latest/SigmaOG-WA-Stickers.apk"
    const val CDN_MIRROR_APK_URL =
        "https://ghfast.top/https://github.com/sigmatrickspk-tech/SIGMAOG-WA-STICKERS/releases/download/latest/SigmaOG-WA-Stickers.apk"
    const val GITHUB_RELEASES_PAGE_URL =
        "https://github.com/sigmatrickspk-tech/SIGMAOG-WA-STICKERS/releases/latest"
    private const val GITHUB_LATEST_RELEASE_API =
        "https://api.github.com/repos/sigmatrickspk-tech/SIGMAOG-WA-STICKERS/releases/latest"

    /**
     * Checks whether the primary GitHub download URL is reachable and automatically fails over
     * to the fast CDN mirror or Releases page if GitHub is blocked or returning errors.
     */
    suspend fun resolveHealthyApkMirror(primaryUrl: String = PRIMARY_GITHUB_APK_URL): String =
        withContext(Dispatchers.IO) {
            val candidates = listOf(primaryUrl, CDN_MIRROR_APK_URL, GITHUB_RELEASES_PAGE_URL).distinct()
            for (candidate in candidates) {
                val safe = SecurityUtils.validateSafeHttpsUrl(candidate) ?: continue
                val startMs = System.currentTimeMillis()
                val ok = runCatching {
                    val conn = (URL(safe).openConnection() as HttpURLConnection).apply {
                        requestMethod = "HEAD"
                        connectTimeout = 3_000
                        readTimeout = 3_500
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "SigmaOGStickers/3.0")
                    }
                    try {
                        val code = conn.responseCode
                        DownloadPerformanceMonitor.recordAttempt(
                            sourceTag = "APK Mirror Check",
                            url = safe,
                            latencyMs = System.currentTimeMillis() - startMs,
                            succeeded = code in 200..399,
                            httpCode = code,
                            errorMessage = if (code in 200..399) null else "HTTP $code"
                        )
                        code in 200..399
                    } finally {
                        conn.disconnect()
                    }
                }.onFailure { err ->
                    DownloadPerformanceMonitor.recordAttempt(
                        sourceTag = "APK Mirror Check",
                        url = safe,
                        latencyMs = System.currentTimeMillis() - startMs,
                        succeeded = false,
                        errorMessage = err.localizedMessage ?: err.javaClass.simpleName
                    )
                }.getOrDefault(false)
                if (ok) return@withContext safe
            }
            GITHUB_RELEASES_PAGE_URL
        }

    fun getInstalledVersion(context: Context): Pair<Int, String> {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                info.versionCode
            }
            code to (info.versionName ?: "1.0")
        }.getOrDefault(1 to "1.0")
    }

    fun evaluateFromCloudConfig(
        context: Context,
        config: CloudAppReleaseConfig
    ): AppUpdateInfo {
        val (curCode, curName) = getInstalledVersion(context)
        val safeDownloadUrl = SecurityUtils.validateSafeHttpsUrl(config.downloadUrl)
            ?.takeIf { it.isNotBlank() } ?: OFFICIAL_WEBSITE_URL
        ResilientApiManager.recordSuccess("update_firestore", latencyMs = 45L)
        return AppUpdateInfo(
            currentVersionCode = curCode,
            currentVersionName = curName,
            latestVersionCode = config.latestVersionCode,
            latestVersionName = config.latestVersionName.ifBlank { "${config.latestVersionCode}.0" },
            releaseNotes = config.releaseNotes.ifBlank {
                "Fresh sticker packs, improved WhatsApp export, and faster performance."
            },
            downloadUrl = safeDownloadUrl,
            websiteUrl = OFFICIAL_WEBSITE_URL,
            forceUpdate = config.forceUpdate,
            sourceLabel = "Live Update Pull"
        )
    }

    suspend fun pullLatestUpdateFromGitHub(context: Context): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val (curCode, curName) = getInstalledVersion(context)
        val start = System.currentTimeMillis()
        runCatching {
            val conn = (URL(GITHUB_LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "SigmaOGStickers/$curName")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    ResilientApiManager.recordFailure("update_github_api", "HTTP ${conn.responseCode}")
                    return@runCatching null
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val tag = root.optString("tag_name", "").trim()
                val releaseName = root.optString("name", tag).trim().ifBlank { tag }
                val rawNotes = root.optString("body", "").trim().take(360)
                val ogMatch = Regex("OG\\d+(?:\\.\\d+)+", RegexOption.IGNORE_CASE)
                    .find("$tag $releaseName")?.value?.uppercase()
                val cleanVersion = ogMatch
                    ?: tag.removePrefix("v").removePrefix("V")
                        .takeIf { it.any(Char::isDigit) }
                    ?: curName

                // Prefer direct website URL (which starts instant APK download) or release APK URL
                var directApkUrl = ""
                val assets = root.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "").lowercase()
                        if (name.endsWith(".apk")) {
                            val candidate = asset.optString("browser_download_url", "")
                            val safe = SecurityUtils.validateSafeHttpsUrl(candidate)
                            if (!safe.isNullOrBlank()) {
                                directApkUrl = safe
                                break
                            }
                        }
                    }
                }

                val inferredCode = if (AppUpdateInfo.compareVersionStrings(cleanVersion, curName) > 0) {
                    curCode + 1
                } else {
                    curCode
                }

                ResilientApiManager.recordSuccess(
                    "update_github_api",
                    latencyMs = System.currentTimeMillis() - start,
                    isBackupFailover = true
                )

                AppUpdateInfo(
                    currentVersionCode = curCode,
                    currentVersionName = curName,
                    latestVersionCode = inferredCode,
                    latestVersionName = cleanVersion,
                    releaseNotes = rawNotes.ifBlank {
                        "New version $cleanVersion available with fresh sticker packs and improvements!"
                    },
                    downloadUrl = directApkUrl.ifBlank { OFFICIAL_WEBSITE_URL },
                    websiteUrl = OFFICIAL_WEBSITE_URL,
                    forceUpdate = false,
                    sourceLabel = "Auto Update Pull"
                )
            } finally {
                conn.disconnect()
            }
        }.onFailure { err ->
            Log.w(TAG, "GitHub release pull skipped: ${err.message}")
            ResilientApiManager.recordFailure("update_github_api", err.message ?: "Network error")
        }.getOrNull()
    }
}
