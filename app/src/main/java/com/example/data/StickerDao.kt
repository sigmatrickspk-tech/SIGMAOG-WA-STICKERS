package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StickerDao {
    @Transaction
    @Query("SELECT * FROM sticker_packs ORDER BY isUserCreated DESC, isTrending DESC, createdAt DESC")
    fun observeAllPacks(): Flow<List<PackWithStickers>>

    @Transaction
    @Query("SELECT * FROM sticker_packs WHERE id = :packId")
    fun observePackById(packId: String): Flow<PackWithStickers?>

    @Transaction
    @Query("SELECT * FROM sticker_packs WHERE isPublished = 1 ORDER BY createdAt DESC")
    fun getPublishedPacksSync(): List<PackWithStickers>

    @Transaction
    @Query("SELECT * FROM sticker_packs ORDER BY createdAt DESC")
    fun getAllPacksSync(): List<PackWithStickers>

    @Transaction
    @Query("SELECT * FROM sticker_packs WHERE id = :packId")
    fun getPackByIdSync(packId: String): PackWithStickers?

    @Query("SELECT * FROM stickers WHERE packId = :packId AND isPublished = 1 ORDER BY orderIndex ASC")
    fun getPublishedStickersForPackSync(packId: String): List<StickerEntity>

    @Query("SELECT * FROM stickers WHERE packId = :packId ORDER BY orderIndex ASC")
    fun getStickersForPackSync(packId: String): List<StickerEntity>

    @Query("SELECT COUNT(*) FROM sticker_packs")
    suspend fun getPackCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPack(pack: StickerPackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPacks(packs: List<StickerPackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSticker(sticker: StickerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStickers(stickers: List<StickerEntity>)

    @Update
    suspend fun updatePack(pack: StickerPackEntity)

    @Query("UPDATE sticker_packs SET isPublished = :published WHERE id = :packId")
    suspend fun setPackPublished(packId: String, published: Boolean)

    @Query("UPDATE stickers SET isPublished = :published WHERE id = :stickerId")
    suspend fun setStickerPublished(stickerId: String, published: Boolean)

    @Query("UPDATE sticker_packs SET isDownloadedOffline = :downloaded, trayIconPath = :trayIconPath WHERE id = :packId")
    suspend fun markPackDownloaded(packId: String, downloaded: Boolean, trayIconPath: String)

    @Query("UPDATE sticker_packs SET isAddedToWhatsApp = :added WHERE id = :packId")
    suspend fun markPackAddedToWhatsApp(packId: String, added: Boolean)

    @Query("UPDATE sticker_packs SET imageDataVersion = :version WHERE id = :packId")
    suspend fun updatePackVersion(packId: String, version: String)

    @Query("UPDATE stickers SET imagePath = :imagePath WHERE id = :stickerId")
    suspend fun updateStickerImagePath(stickerId: String, imagePath: String)

    @Query("DELETE FROM sticker_packs WHERE id = :packId")
    suspend fun deletePackById(packId: String)

    @Query("DELETE FROM stickers WHERE id = :stickerId")
    suspend fun deleteStickerById(stickerId: String)

    @Query("DELETE FROM stickers WHERE packId = :packId")
    suspend fun deleteStickersForPack(packId: String)
}

@Dao
interface AdBannerDao {
    @Query("SELECT * FROM ad_banners ORDER BY sortOrder ASC, createdAt DESC")
    fun observeAllBanners(): Flow<List<AdBannerEntity>>

    @Query("SELECT * FROM ad_banners WHERE isActive = 1 ORDER BY sortOrder ASC, createdAt DESC")
    fun observeActiveBanners(): Flow<List<AdBannerEntity>>

    @Query("SELECT COUNT(*) FROM ad_banners")
    suspend fun getBannerCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBanner(banner: AdBannerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBanners(banners: List<AdBannerEntity>)

    @Query("UPDATE ad_banners SET isActive = :active WHERE id = :bannerId")
    suspend fun setBannerActive(bannerId: String, active: Boolean)

    @Query("DELETE FROM ad_banners WHERE id = :bannerId")
    suspend fun deleteBannerById(bannerId: String)

    @Query("UPDATE ad_banners SET clickUrl = '' WHERE clickUrl LIKE :pattern")
    suspend fun clearBannerLinksMatching(pattern: String)
}

@Dao
interface SupportTicketDao {
    @Query("SELECT * FROM support_tickets ORDER BY updatedAt DESC, createdAt DESC")
    fun observeAllTickets(): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets WHERE id = :ticketId")
    suspend fun getTicketByIdSync(ticketId: String): SupportTicketEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTicket(ticket: SupportTicketEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTickets(tickets: List<SupportTicketEntity>)

    @Query("UPDATE support_tickets SET adminReply = :reply, status = :status, updatedAt = :updatedAt WHERE id = :ticketId")
    suspend fun replyToTicket(
        ticketId: String,
        reply: String,
        status: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM support_tickets WHERE id = :ticketId")
    suspend fun deleteTicketById(ticketId: String)
}
