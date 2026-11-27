package com.example.security

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityUtils {

    private const val PBKDF2_ITERATIONS = 65_536
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    private val AD_ID_REGEX = Regex("^[A-Za-z0-9_/:.-]{3,64}$")

    fun generateSaltBase64(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
    }

    fun hashPasscode(passcode: String, saltBase64: String): String {
        val salt = android.util.Base64.decode(saltBase64, android.util.Base64.NO_WRAP)
        val spec = PBEKeySpec(passcode.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val derived = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return android.util.Base64.encodeToString(derived, android.util.Base64.NO_WRAP)
    }

    fun verifyPasscode(passcode: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        val actual = runCatching {
            android.util.Base64.decode(hashPasscode(passcode, saltBase64), android.util.Base64.NO_WRAP)
        }.getOrNull() ?: return false
        val expected = runCatching {
            android.util.Base64.decode(expectedHashBase64, android.util.Base64.NO_WRAP)
        }.getOrNull() ?: return false
        return MessageDigest.isEqual(actual, expected)
    }

    /**
     * Validates banner/support click URLs strictly:
     * - Only allows HTTPS scheme (blocks javascript:, file:, data:, intent:, http:)
     * - Requires a valid public hostname (blocks localhost, loopback, private metadata IPs)
     */
    fun validateSafeHttpsUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "https") return null
        val host = uri.host?.lowercase() ?: return null
        if (host.isBlank() || !host.contains(".")) return null

        val blockedPrefixes = listOf(
            "localhost",
            "127.",
            "10.",
            "169.254.",
            "192.168.",
            "0.",
            "[::1]"
        )
        if (blockedPrefixes.any { host.startsWith(it) || host == it }) return null
        if (host.startsWith("172.")) {
            val secondOctet = host.split(".").getOrNull(1)?.toIntOrNull()
            if (secondOctet != null && secondOctet in 16..31) return null
        }
        return uri.toString()
    }

    fun isValidAdUnitOrZoneId(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.isEmpty() || AD_ID_REGEX.matches(trimmed)
    }

    fun openSafeExternalUrl(context: Context, rawUrl: String): Boolean {
        val safeUrl = validateSafeHttpsUrl(rawUrl)
        if (safeUrl.isNullOrBlank()) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /**
     * Ensures a resolved file stays strictly inside its intended base directory (prevents path traversal).
     */
    fun isFileConfinedToDir(baseDir: File, candidateFile: File): Boolean {
        return runCatching {
            val baseCanonical = baseDir.canonicalPath
            val candidateCanonical = candidateFile.canonicalPath
            candidateCanonical.startsWith(baseCanonical + File.separator)
        }.getOrDefault(false)
    }
}
