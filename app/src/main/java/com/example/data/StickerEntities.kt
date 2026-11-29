package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class StickerAnimationStyle(val displayName: String, val badgeText: String) {
    BOUNCE("Pop Bounce", "Bounce"),
    WOBBLE("Desi Wobble", "Wobble"),
    PULSE("Neon Pulse", "Pulse"),
    SPIN_POP("Spin Pop", "Spin"),
    NEON_GLOW("Sigma Glow", "Glow"),
    GLITCH_SHAKE("Meme Slam", "Slam");

    companion object {
        fun fromString(value: String): StickerAnimationStyle =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: BOUNCE
    }
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromString(raw: String): AppThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

enum class StickerCutoutShape(val label: String) {
    CLEAN_BORDERLESS("Clean (No Border)"),
    ROUNDED_BADGE("Sticker Badge"),
    CIRCLE("Circle Cut"),
    SQUIRCLE("Squircle"),
    HEXAGON("Hex Pop"),
    FULL_FRAME("Full Frame")
}

enum class StickerAiStyle(val label: String, val promptDirective: String) {
    CARTOON_3D(
        "3D Cartoon",
        "Pixar and Disney style expressive 3D cartoon character sticker, smooth cel shading, big lively eyes, vibrant colors, clean isolated transparent silhouette without square frame"
    ),
    CHIBI_ANIME(
        "Chibi Anime",
        "cute expressive anime chibi reaction sticker, crisp dark ink outlines, sparkling eyes, dynamic manga shading, clean isolated silhouette"
    ),
    DESI_COMIC(
        "Desi Comic",
        "vibrant Indian Pakistani pop-art comic illustration sticker, expressive caricature, bold comic ink outlines, punchy bright colors, clean isolated subject"
    ),
    NEON_3D(
        "Neon 3D",
        "glossy 3D stylized vinyl sticker with neon emerald and cyber gold rim lighting, centered subject, clean isolated background"
    ),
    PIXEL_ART(
        "Pixel Art",
        "crisp retro 16-bit pixel art cartoon game sprite sticker, vivid arcade palette, clean isolated edges"
    ),
    WATERCOLOR(
        "Watercolor",
        "dreamy hand-painted gouache and watercolor storybook illustration sticker, crisp contour, expressive charm, clean isolated subject"
    ),
    RETRO_BOLLY(
        "Retro Filmi",
        "colorful vintage South Asian hand-painted truck art and retro filmi poster illustration sticker, bold ink lines"
    ),
    SIGMA_MINIMAL(
        "Sigma Bold",
        "sleek high-contrast streetwear reaction illustration with cool shades, electric emerald accents, crisp bold vector lines"
    )
}

enum class BannerNetworkType(val label: String, val badgeLabel: String) {
    TEXT_PROMO("Text Promo & Link", "SPONSORED"),
    ADSENSE("Google AdSense Slot", "ADSENSE AD"),
    MONETAG("Monetag Ad Zone", "MONETAG AD");

    companion object {
        fun fromString(value: String): BannerNetworkType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: TEXT_PROMO
    }
}

enum class TicketStatus(val label: String, val stepIndex: Int) {
    OPEN("Open", 0),
    IN_PROGRESS("In Progress", 1),
    REPLIED("Admin Replied", 2),
    CONFIRMED("Confirmed", 3),
    STOPPED("Stopped", 3),
    CANCELLED("Cancelled", 3);

    companion object {
        fun fromString(value: String): TicketStatus {
            val upper = value.trim().uppercase()
            if (upper == "RESOLVED") return CONFIRMED
            return entries.firstOrNull { it.name == upper } ?: OPEN
        }
    }
}

@Entity(tableName = "sticker_packs")
data class StickerPackEntity(
    @PrimaryKey val id: String,
    val name: String,
    val publisher: String,
    val category: String,
    val description: String,
    val isAnimated: Boolean = true,
    val isVoiced: Boolean = true,
    val isTrending: Boolean = false,
    val trendSource: String = "Desi Viral",
    val trendHeatScore: Int = 92,
    val isDownloadedOffline: Boolean = false,
    val isAddedToWhatsApp: Boolean = false,
    val isUserCreated: Boolean = false,
    val isPublished: Boolean = true,
    val trayIconPath: String = "",
    val coverDrawableName: String = "",
    val imageDataVersion: String = "1",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "stickers",
    foreignKeys = [
        ForeignKey(
            entity = StickerPackEntity::class,
            parentColumns = ["id"],
            childColumns = ["packId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["packId"])]
)
data class StickerEntity(
    @PrimaryKey val id: String,
    val packId: String,
    val fileName: String,
    val imagePath: String = "",
    val captionTop: String,
    val captionBottom: String = "",
    val voiceText: String = "",
    val voiceAudioPath: String = "",
    val soundEffectKey: String = "VINE_BOOM",
    val emojis: String = "🔥,😎",
    val animationStyle: String = StickerAnimationStyle.BOUNCE.name,
    val accentColorHex: String = "#25D366",
    val bgDrawableName: String = "",
    val isPublished: Boolean = true,
    val orderIndex: Int = 0
)

data class PackWithStickers(
    @Embedded val pack: StickerPackEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "packId"
    )
    val stickers: List<StickerEntity>
) {
    val orderedStickers: List<StickerEntity>
        get() = stickers.sortedBy { it.orderIndex }

    val publishedStickers: List<StickerEntity>
        get() = stickers.filter { it.isPublished }.sortedBy { it.orderIndex }
}

@Entity(tableName = "ad_banners")
data class AdBannerEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val ctaText: String = "Open",
    val clickUrl: String = "",
    val networkType: String = BannerNetworkType.TEXT_PROMO.name,
    val adUnitOrZoneId: String = "",
    val accentColorHex: String = "#25D366",
    val isActive: Boolean = true,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "support_tickets")
data class SupportTicketEntity(
    @PrimaryKey val id: String,
    val userName: String,
    val userEmail: String = "",
    val category: String,
    val subject: String,
    val message: String,
    val attachmentPath: String = "",
    val attachmentBase64: String = "",
    val adminReply: String = "",
    val status: String = TicketStatus.OPEN.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
