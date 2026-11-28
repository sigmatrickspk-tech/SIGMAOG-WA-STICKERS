package com.example.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudStickerPack(
    @DocumentId val id: String = "",
    val name: String = "",
    val publisher: String = "SigmaOG Official",
    val category: String = "Real Memes",
    val description: String = "",
    val published: Boolean = true,
    val voiced: Boolean = true,
    val animated: Boolean = true,
    val trending: Boolean = true,
    val trendSource: String = "Admin Drop",
    val trendHeatScore: Int = 95,
    val stickerCount: Int = 0,
    val sampleCaption: String = "",
    val soundEffectKey: String = "VINE_BOOM",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudAdBanner(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val ctaText: String = "Visit Site",
    val clickUrl: String = "",
    val networkType: String = "TEXT_PROMO",
    val adUnitOrZoneId: String = "",
    val accentColorHex: String = "#25D366",
    val active: Boolean = true,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudSupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val category: String = "General",
    val subject: String = "",
    val message: String = "",
    val attachmentBase64: String = "",
    val adminReply: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudFavoriteSticker(
    @DocumentId val id: String = "",
    val userId: String = "",
    val stickerId: String = "",
    val packId: String = "",
    val captionTop: String = "",
    val category: String = "Memes",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudTrendingMeme(
    @DocumentId val id: String = "",
    val title: String = "",
    val imageUrl: String = "",
    val source: String = "Social Feed",
    val animatedFormat: Boolean = false,
    val suggestedSfxKey: String = "VINE_BOOM",
    val suggestedVinglish: String = "",
    val syncedByUid: String = "",
    val heatScore: Int = 90,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudUserInterestProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val selectedTopics: List<String> = emptyList(),
    val topicWeightsJson: String = "{}",
    val categoryWeightsJson: String = "{}",
    val sfxWeightsJson: String = "{}",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudStickerFolder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorHex: String = "#25D366",
    val packIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val whatsappExportsCount: Int = 0,
    val customStickersCount: Int = 0,
    val savedPacksCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastLoginAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudDailyDrop(
    @DocumentId val id: String = "",
    val packName: String = "",
    val publisher: String = "SigmaOG Auto Studio",
    val category: String = "Daily Drop",
    val description: String = "",
    val dropDate: String = "",
    val heatScore: Int = 96,
    val published: Boolean = true,
    val syncedByUid: String = "",
    val stickersJson: String = "[]",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudAppReleaseConfig(
    @DocumentId val id: String = "",
    val latestVersionCode: Int = 1,
    val latestVersionName: String = "1.0",
    val releaseNotes: String = "",
    val downloadUrl: String = "https://sigmaog-wa-stickers.vercel.app/",
    val forceUpdate: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudUserRecoveryVaultRecord(
    @DocumentId val id: String = "",
    val email: String = "",
    val username: String = "",
    val authProvider: String = "Email",
    val passwordHashMethod: String = "PBKDF2-HMAC-SHA256",
    val recoveryTokenHash: String = "",
    val recoveryTokenExpiresAt: Long = 0L,
    val resetCount: Int = 0,
    val recoveryStatus: String = "ACTIVE",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
