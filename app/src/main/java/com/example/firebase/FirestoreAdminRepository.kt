package com.example.firebase

import android.content.Context
import com.example.R
import com.example.data.RealInternetMeme
import com.example.data.StickerPackFolder
import com.example.data.UserInterestProfile
import com.example.security.SecurityUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.util.UUID

/**
 * Cloud Firestore repository targeting the provisioned named database ID (`R.string.firestore_database_id`).
 * Manages admin sticker packs, AutoCarouselBanner ad slides, user support tickets, favorites, trending memes, and user interests.
 */
class FirestoreAdminRepository(context: Context) {

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "flyerup11hannan1@gmail.com"
        private const val COL_PACKS = "sticker_packs"
        private const val COL_BANNERS = "ad_banners"
        private const val COL_TICKETS = "support_tickets"
        private const val COL_FAVORITES = "favorites"
        private const val COL_ADMINS = "admins"
        private const val COL_TRENDING_MEMES = "trending_memes"
        private const val COL_USER_INTERESTS = "user_interests"
        private const val COL_FOLDERS = "sticker_folders"
        private const val COL_USERS = "users"
        private const val COL_DAILY_DROPS = "daily_drops"
        private const val COL_APP_CONFIG = "app_config"
        private const val COL_USER_RECOVERY_VAULT = "user_recovery_vault"
        private const val DOC_RELEASE_CONFIG = "release"
        private val RULES_HTTPS_REGEX = Regex("^https://[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}(/.*)?$")
    }

    private val appContext = context.applicationContext
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        appContext.getString(R.string.firestore_database_id)
    )
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in")

    fun isCurrentUserBootstrapAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (isCurrentUserBootstrapAdmin()) return true
        return try {
            val snap = db.collection(COL_ADMINS).document(user.uid).get().await()
            snap.exists() && snap.getString("role") == "admin"
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // --- Real-Time Streams ---

    fun observeStickerPacks(isAdminMode: Boolean): Flow<List<CloudStickerPack>> = callbackFlow {
        if (auth.currentUser == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val base = db.collection(COL_PACKS)
        val query = if (isAdminMode && isCurrentUserBootstrapAdmin()) {
            base.orderBy("createdAt", Query.Direction.DESCENDING)
        } else {
            base.whereEqualTo("published", true)
        }
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val items = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(CloudStickerPack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.orEmpty().sortedByDescending { it.createdAt?.seconds ?: 0L }
            trySend(items)
        }
        awaitClose { registration.remove() }
    }

    fun observeAdBanners(isAdminMode: Boolean): Flow<List<CloudAdBanner>> = callbackFlow {
        if (auth.currentUser == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val base = db.collection(COL_BANNERS)
        val query = if (isAdminMode && isCurrentUserBootstrapAdmin()) {
            base
        } else {
            base.whereEqualTo("active", true)
        }
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val items = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(CloudAdBanner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.orEmpty().sortedWith(compareBy<CloudAdBanner> { it.sortOrder }.thenByDescending { it.createdAt?.seconds ?: 0L })
            trySend(items)
        }
        awaitClose { registration.remove() }
    }

    fun observeSupportTickets(isAdminMode: Boolean): Flow<List<CloudSupportTicket>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = if (isAdminMode && isCurrentUserBootstrapAdmin()) {
            db.collection(COL_TICKETS)
        } else {
            db.collection(COL_TICKETS).whereEqualTo("userId", uid)
        }
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val items = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(CloudSupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.orEmpty().sortedByDescending { it.createdAt?.seconds ?: 0L }
            trySend(items)
        }
        awaitClose { registration.remove() }
    }

    fun observeFavoriteStickerIds(): Flow<Set<String>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        val registration = db.collection(COL_FAVORITES)
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val ids = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(CloudFavoriteSticker::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.stickerId
                        ?.takeIf { it.isNotBlank() }
                }?.toSet().orEmpty()
                trySend(ids)
            }
        awaitClose { registration.remove() }
    }

    suspend fun toggleFavoriteSticker(
        stickerId: String,
        packId: String,
        captionTop: String,
        category: String,
        currentlyFavorited: Boolean
    ): Result<Boolean> = runCatching {
        val uid = requireUserId()
        val safeStickerId = stickerId.trim().take(100)
        val safePackId = packId.trim().take(100)
        val favDocId = sanitizeDocId("${uid}_${safeStickerId}")
        val path = "$COL_FAVORITES/$favDocId"
        try {
            val docRef = db.collection(COL_FAVORITES).document(favDocId)
            if (currentlyFavorited) {
                docRef.delete().await()
                false
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "stickerId" to safeStickerId,
                    "packId" to safePackId,
                    "captionTop" to captionTop.trim().take(120),
                    "category" to category.trim().ifBlank { "Memes" }.take(50),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (currentlyFavorited) OperationType.DELETE else OperationType.CREATE,
                path
            )
        }
    }

    // --- Admin Pack CRUD ---

    suspend fun upsertStickerPack(
        packId: String,
        name: String,
        publisher: String,
        category: String,
        description: String,
        published: Boolean,
        voiced: Boolean = true,
        animated: Boolean = true,
        trending: Boolean = true,
        trendSource: String = "Admin Drop",
        trendHeatScore: Int = 96,
        stickerCount: Int = 6,
        sampleCaption: String = "",
        soundEffectKey: String = "VINE_BOOM"
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val safeId = sanitizeDocId(packId)
        val path = "$COL_PACKS/$safeId"
        try {
            val docRef = db.collection(COL_PACKS).document(safeId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf(
                    "name" to name.trim().take(60),
                    "publisher" to publisher.trim().ifBlank { "SigmaOG Official" }.take(60),
                    "category" to category.trim().ifBlank { "Real Memes" }.take(40),
                    "description" to description.trim().take(240),
                    "published" to published,
                    "voiced" to voiced,
                    "animated" to animated,
                    "trending" to trending,
                    "trendSource" to trendSource.trim().take(40),
                    "trendHeatScore" to trendHeatScore.coerceIn(0, 100),
                    "stickerCount" to stickerCount.coerceIn(0, 60),
                    "sampleCaption" to sampleCaption.trim().take(80),
                    "soundEffectKey" to soundEffectKey.trim().take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "name" to name.trim().take(60),
                    "publisher" to publisher.trim().ifBlank { "SigmaOG Official" }.take(60),
                    "category" to category.trim().ifBlank { "Real Memes" }.take(40),
                    "description" to description.trim().take(240),
                    "published" to published,
                    "voiced" to voiced,
                    "animated" to animated,
                    "trending" to trending,
                    "trendSource" to trendSource.trim().take(40),
                    "trendHeatScore" to trendHeatScore.coerceIn(0, 100),
                    "stickerCount" to stickerCount.coerceIn(0, 60),
                    "sampleCaption" to sampleCaption.trim().take(80),
                    "soundEffectKey" to soundEffectKey.trim().take(40),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun togglePackPublished(packId: String, published: Boolean): Result<Unit> = runCatching {
        val safeId = sanitizeDocId(packId)
        val path = "$COL_PACKS/$safeId"
        try {
            db.collection(COL_PACKS).document(safeId).update(
                mapOf(
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun deleteStickerPack(packId: String): Result<Unit> = runCatching {
        val safeId = sanitizeDocId(packId)
        val path = "$COL_PACKS/$safeId"
        try {
            db.collection(COL_PACKS).document(safeId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    // --- Admin Ad Banner CRUD ---

    suspend fun createAdBanner(
        bannerId: String = "bnr_${UUID.randomUUID().toString().take(8)}",
        title: String,
        subtitle: String,
        ctaText: String,
        clickUrl: String,
        networkType: String,
        adUnitOrZoneId: String,
        accentColorHex: String,
        active: Boolean,
        sortOrder: Int
    ): Result<Unit> = runCatching {
        requireUserId()
        val safeId = sanitizeDocId(bannerId)
        val path = "$COL_BANNERS/$safeId"
        val cleanHex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(accentColorHex)) accentColorHex else "#25D366"
        val cleanNetwork = if (networkType in listOf("TEXT_PROMO", "ADSENSE", "MONETAG")) networkType else "TEXT_PROMO"
        val payload = mapOf(
            "title" to title.trim().take(100),
            "subtitle" to subtitle.trim().take(240),
            "ctaText" to ctaText.trim().ifBlank { "Visit Site" }.take(30),
            "clickUrl" to clickUrl.trim().take(500),
            "networkType" to cleanNetwork,
            "adUnitOrZoneId" to adUnitOrZoneId.trim().take(120),
            "accentColorHex" to cleanHex,
            "active" to active,
            "sortOrder" to sortOrder.coerceIn(0, 1000),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            db.collection(COL_BANNERS).document(safeId).set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun toggleBannerActive(bannerId: String, active: Boolean): Result<Unit> = runCatching {
        val safeId = sanitizeDocId(bannerId)
        val path = "$COL_BANNERS/$safeId"
        try {
            db.collection(COL_BANNERS).document(safeId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun deleteAdBanner(bannerId: String): Result<Unit> = runCatching {
        val safeId = sanitizeDocId(bannerId)
        val path = "$COL_BANNERS/$safeId"
        try {
            db.collection(COL_BANNERS).document(safeId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    // --- Support Tickets ---

    suspend fun submitSupportTicket(
        ticketId: String = "tkt_${UUID.randomUUID().toString().take(8)}",
        userName: String,
        userEmail: String = "",
        category: String,
        subject: String,
        message: String,
        attachmentBase64: String = ""
    ): Result<String> = runCatching {
        val uid = requireUserId()
        val id = sanitizeDocId(ticketId)
        val path = "$COL_TICKETS/$id"
        val resolvedEmail = userEmail.trim().ifBlank { auth.currentUser?.email.orEmpty().trim() }.take(120)
        val safeAttachment = attachmentBase64.trim().take(78_000)
        val payload = mapOf(
            "userId" to uid,
            "userName" to userName.trim().ifBlank { "SigmaOG User" }.take(60),
            "userEmail" to resolvedEmail,
            "category" to category.trim().ifBlank { "General" }.take(40),
            "subject" to subject.trim().take(120),
            "message" to message.trim().take(1000),
            "attachmentBase64" to safeAttachment,
            "adminReply" to "",
            "status" to "OPEN",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            db.collection(COL_TICKETS).document(id).set(payload).await()
            id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun replyToTicket(ticketId: String, reply: String, status: String): Result<Unit> = runCatching {
        val safeId = sanitizeDocId(ticketId)
        val path = "$COL_TICKETS/$safeId"
        val allowedStatuses = listOf("OPEN", "IN_PROGRESS", "REPLIED", "CONFIRMED", "STOPPED", "CANCELLED", "RESOLVED")
        val safeStatus = if (status in allowedStatuses) status else "REPLIED"
        try {
            db.collection(COL_TICKETS).document(safeId).update(
                mapOf(
                    "adminReply" to reply.trim().take(1000),
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun deleteTicket(ticketId: String): Result<Unit> = runCatching {
        val safeId = sanitizeDocId(ticketId)
        val path = "$COL_TICKETS/$safeId"
        try {
            db.collection(COL_TICKETS).document(safeId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    // --- Trending Memes Sync ---

    fun observeTrendingMemes(): Flow<List<CloudTrendingMeme>> = callbackFlow {
        if (auth.currentUser == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = db.collection(COL_TRENDING_MEMES)
            .limit(40)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        CloudTrendingMeme::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.orEmpty().sortedWith(
                    compareByDescending<CloudTrendingMeme> { it.heatScore }
                        .thenByDescending { it.updatedAt?.seconds ?: 0L }
                )
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    suspend fun syncTrendingMemesToFirestore(memes: List<RealInternetMeme>): Result<Int> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching 0
        if (memes.isEmpty()) return@runCatching 0
        val isAdmin = checkIsAdmin()
        var syncedCount = 0

        for (meme in memes.take(25)) {
            val safeUrl = SecurityUtils.validateSafeHttpsUrl(meme.imageUrl) ?: continue
            if (safeUrl.length !in 10..500 || !RULES_HTTPS_REGEX.matches(safeUrl)) continue

            val safeId = sanitizeDocId(meme.id)
            val path = "$COL_TRENDING_MEMES/$safeId"
            val safeTitle = meme.title.trim().ifBlank { "Viral Meme" }.take(120)
            val safeSource = meme.source.trim().ifBlank { "Social Feed" }.take(40)
            val safeSfxKey = meme.suggestedSfx.key.trim().ifBlank { "VINE_BOOM" }.take(40)
            val safeVinglish = meme.suggestedVinglish.trim().take(120)
            val safeHeat = meme.heatScore.coerceIn(0, 100)

            try {
                val docRef = db.collection(COL_TRENDING_MEMES).document(safeId)
                val existing = docRef.get().await()
                if (!existing.exists()) {
                    val createPayload = mapOf(
                        "title" to safeTitle,
                        "imageUrl" to safeUrl,
                        "source" to safeSource,
                        "animatedFormat" to meme.isAnimatedFormat,
                        "suggestedSfxKey" to safeSfxKey,
                        "suggestedVinglish" to safeVinglish,
                        "syncedByUid" to uid,
                        "heatScore" to safeHeat,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createPayload).await()
                    syncedCount++
                } else {
                    val ownerUid = existing.getString("syncedByUid")
                    if (ownerUid == uid || isAdmin) {
                        val updatePayload = mapOf(
                            "title" to safeTitle,
                            "imageUrl" to safeUrl,
                            "source" to safeSource,
                            "animatedFormat" to meme.isAnimatedFormat,
                            "suggestedSfxKey" to safeSfxKey,
                            "suggestedVinglish" to safeVinglish,
                            "heatScore" to safeHeat,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        docRef.update(updatePayload).await()
                        syncedCount++
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, path)
            }
        }
        syncedCount
    }

    // --- User Interest Profile Sync (Owner-Only) ---

    fun observeUserInterestProfile(): Flow<CloudUserInterestProfile?> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val registration = db.collection(COL_USER_INTERESTS)
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val profile = if (snapshot != null && snapshot.exists()) {
                    snapshot.toObject(
                        CloudUserInterestProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
                trySend(profile)
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveUserInterestProfile(profile: UserInterestProfile): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching
        val path = "$COL_USER_INTERESTS/$uid"
        val cleanTopics = profile.selectedTopics
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(10)
        val topicJson = encodeIntMapJson(profile.topicWeights, maxChars = 3900)
        val catJson = encodeIntMapJson(profile.categoryWeights, maxChars = 3900)
        val sfxJson = encodeIntMapJson(profile.sfxWeights, maxChars = 1900)
        val payload = mapOf(
            "userId" to uid,
            "selectedTopics" to cleanTopics,
            "topicWeightsJson" to topicJson,
            "categoryWeightsJson" to catJson,
            "sfxWeightsJson" to sfxJson,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            db.collection(COL_USER_INTERESTS).document(uid).set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    // --- Custom User Sticker Pack Folders (Owner-Only) ---

    fun observeStickerFolders(): Flow<List<CloudStickerFolder>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = db.collection(COL_FOLDERS)
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val folders = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        CloudStickerFolder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.orEmpty().sortedByDescending { it.updatedAt?.seconds ?: 0L }
                trySend(folders)
            }
        awaitClose { registration.remove() }
    }

    suspend fun upsertStickerFolder(folder: StickerPackFolder): Result<Unit> = runCatching {
        val uid = requireUserId()
        val safeId = sanitizeDocId(folder.id)
        val path = "$COL_FOLDERS/$safeId"
        val cleanName = folder.name.trim().ifBlank { "My Folder" }.take(40)
        val cleanHex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(folder.colorHex)) folder.colorHex else "#25D366"
        val cleanPackIds = folder.packIds
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(50)

        try {
            val docRef = db.collection(COL_FOLDERS).document(safeId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf(
                    "name" to cleanName,
                    "colorHex" to cleanHex,
                    "packIds" to cleanPackIds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "colorHex" to cleanHex,
                    "packIds" to cleanPackIds,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun deleteStickerFolder(folderId: String): Result<Unit> = runCatching {
        requireUserId()
        val safeId = sanitizeDocId(folderId)
        val path = "$COL_FOLDERS/$safeId"
        try {
            db.collection(COL_FOLDERS).document(safeId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    // --- Cloud User Profiles (Persistent Accounts) ---

    suspend fun upsertCurrentUserProfile(
        whatsappExportsCount: Int,
        customStickersCount: Int,
        savedPacksCount: Int,
        overrideDisplayName: String? = null
    ): Result<Unit> = runCatching {
        val user = auth.currentUser ?: return@runCatching
        val uid = user.uid
        val path = "$COL_USERS/$uid"
        val cleanName = (overrideDisplayName?.trim()?.takeIf { it.isNotBlank() }
            ?: user.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "SigmaOG User").take(80)
        val cleanEmail = user.email.orEmpty().trim().take(120)
        val rawPhoto = user.photoUrl?.toString().orEmpty().trim()
        val cleanPhoto = if (rawPhoto.length in 10..500 && RULES_HTTPS_REGEX.matches(rawPhoto)) rawPhoto else ""

        try {
            val docRef = db.collection(COL_USERS).document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf(
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "photoUrl" to cleanPhoto,
                    "whatsappExportsCount" to whatsappExportsCount.coerceIn(0, 1_000_000),
                    "customStickersCount" to customStickersCount.coerceIn(0, 1_000_000),
                    "savedPacksCount" to savedPacksCount.coerceIn(0, 100_000),
                    "lastLoginAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "photoUrl" to cleanPhoto,
                    "whatsappExportsCount" to whatsappExportsCount.coerceIn(0, 1_000_000),
                    "customStickersCount" to customStickersCount.coerceIn(0, 1_000_000),
                    "savedPacksCount" to savedPacksCount.coerceIn(0, 100_000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    fun observeAllUsersForAdmin(): Flow<List<CloudUserProfile>> = callbackFlow {
        if (!isCurrentUserBootstrapAdmin()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = db.collection(COL_USERS)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val users = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        CloudUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.orEmpty().sortedByDescending { it.lastLoginAt?.seconds ?: 0L }
                trySend(users)
            }
        awaitClose { registration.remove() }
    }

    // --- OTA Daily Sticker Drops (Zero-APK-Update Live Packs) ---

    fun observeDailyDrops(isAdminMode: Boolean = false): Flow<List<CloudDailyDrop>> = callbackFlow {
        if (auth.currentUser == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val base = db.collection(COL_DAILY_DROPS)
        val query = if (isAdminMode && isCurrentUserBootstrapAdmin()) {
            base.limit(30)
        } else {
            base.whereEqualTo("published", true).limit(20)
        }
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val drops = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(
                    CloudDailyDrop::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }.orEmpty().sortedByDescending { it.updatedAt?.seconds ?: 0L }
            trySend(drops)
        }
        awaitClose { registration.remove() }
    }

    suspend fun publishDailyDrop(
        dropId: String,
        packName: String,
        publisher: String,
        category: String,
        description: String,
        dropDate: String,
        heatScore: Int,
        stickersJson: String,
        published: Boolean = true
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val safeId = sanitizeDocId(dropId)
        val path = "$COL_DAILY_DROPS/$safeId"
        val safeJson = stickersJson.trim().ifBlank { "[]" }.take(15_800)
        val safeName = packName.trim().ifBlank { "Daily Drop" }.take(60)
        val safePub = publisher.trim().ifBlank { "SigmaOG Auto Studio" }.take(60)
        val safeCat = category.trim().ifBlank { "Daily Drop" }.take(40)
        val safeDesc = description.trim().take(240)
        val safeDate = dropDate.trim().ifBlank { "2026-01-01" }.take(20)
        val safeHeat = heatScore.coerceIn(0, 100)

        try {
            val docRef = db.collection(COL_DAILY_DROPS).document(safeId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val ownerUid = existing.getString("syncedByUid")
                if (ownerUid == uid || checkIsAdmin()) {
                    docRef.update(
                        mapOf(
                            "packName" to safeName,
                            "publisher" to safePub,
                            "category" to safeCat,
                            "description" to safeDesc,
                            "dropDate" to safeDate,
                            "heatScore" to safeHeat,
                            "published" to published,
                            "stickersJson" to safeJson,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                docRef.set(
                    mapOf(
                        "packName" to safeName,
                        "publisher" to safePub,
                        "category" to safeCat,
                        "description" to safeDesc,
                        "dropDate" to safeDate,
                        "heatScore" to safeHeat,
                        "published" to published,
                        "syncedByUid" to uid,
                        "stickersJson" to safeJson,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun deleteDailyDrop(dropId: String): Result<Unit> = runCatching {
        requireUserId()
        val safeId = sanitizeDocId(dropId)
        val path = "$COL_DAILY_DROPS/$safeId"
        try {
            db.collection(COL_DAILY_DROPS).document(safeId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
        }
    }

    // --- Auto-Update Pull Release Config (app_config/release) ---

    fun observeAppReleaseConfig(): Flow<CloudAppReleaseConfig?> = callbackFlow {
        if (auth.currentUser == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val registration = db.collection(COL_APP_CONFIG)
            .document(DOC_RELEASE_CONFIG)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val config = if (snapshot != null && snapshot.exists()) {
                    snapshot.toObject(
                        CloudAppReleaseConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
                trySend(config)
            }
        awaitClose { registration.remove() }
    }

    suspend fun publishAppReleaseConfig(
        latestVersionCode: Int,
        latestVersionName: String,
        releaseNotes: String,
        downloadUrl: String,
        forceUpdate: Boolean = false
    ): Result<Unit> = runCatching {
        requireUserId()
        val safeUrl = SecurityUtils.validateSafeHttpsUrl(downloadUrl)
            ?.takeIf { it.length in 10..500 && RULES_HTTPS_REGEX.matches(it) }
            ?: "https://sigmaog-wa-stickers.vercel.app/"
        val path = "$COL_APP_CONFIG/$DOC_RELEASE_CONFIG"
        val payload = mapOf(
            "latestVersionCode" to latestVersionCode.coerceIn(1, 999_999),
            "latestVersionName" to latestVersionName.trim().ifBlank { "2.0" }.take(30),
            "releaseNotes" to releaseNotes.trim().take(500),
            "downloadUrl" to safeUrl,
            "forceUpdate" to forceUpdate,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            db.collection(COL_APP_CONFIG).document(DOC_RELEASE_CONFIG).set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    // --- Admin-Only User Recovery Vault (user_recovery_vault) ---
    // Strictly stores user profile details + SHA-256 recovery token hashes ONLY (zero plaintext passwords or raw tokens).

    fun observeRecoveryVaultForAdmin(): Flow<List<CloudUserRecoveryVaultRecord>> = callbackFlow {
        if (!isCurrentUserBootstrapAdmin()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = db.collection(COL_USER_RECOVERY_VAULT)
            .limit(200)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val records = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        CloudUserRecoveryVaultRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.orEmpty().sortedByDescending { it.updatedAt?.seconds ?: 0L }
                trySend(records)
            }
        awaitClose { registration.remove() }
    }

    private fun recoveryVaultDocId(email: String): String =
        "usr_${SecurityUtils.sha256ShortId(email.trim().lowercase())}"

    suspend fun upsertRecoveryVaultProfile(
        email: String,
        username: String,
        authProvider: String,
        passwordHashMethod: String,
        notes: String = ""
    ): Result<Unit> = runCatching {
        requireUserId()
        val cleanEmail = email.trim().lowercase().take(120)
        if (!SecurityUtils.isValidEmail(cleanEmail)) {
            throw IllegalArgumentException("Invalid email address")
        }
        val safeUsername = username.trim()
            .ifBlank { cleanEmail.substringBefore("@").ifBlank { "SigmaOG User" } }
            .take(60)
        val safeProvider = if (authProvider.equals("Google", ignoreCase = true)) "Google" else "Email"
        val safeMethod = when (passwordHashMethod) {
            "PBKDF2-HMAC-SHA256", "GOOGLE_OAUTH", "RESET_REQUIRED" -> passwordHashMethod
            else -> if (safeProvider == "Google") "GOOGLE_OAUTH" else "PBKDF2-HMAC-SHA256"
        }
        val safeNotes = notes.trim().take(200)
        val docId = recoveryVaultDocId(cleanEmail)
        val path = "$COL_USER_RECOVERY_VAULT/$docId"
        val docRef = db.collection(COL_USER_RECOVERY_VAULT).document(docId)

        try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf(
                    "username" to safeUsername,
                    "authProvider" to safeProvider,
                    "passwordHashMethod" to safeMethod,
                    "notes" to safeNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "email" to cleanEmail,
                    "username" to safeUsername,
                    "authProvider" to safeProvider,
                    "passwordHashMethod" to safeMethod,
                    "recoveryTokenHash" to "",
                    "recoveryTokenExpiresAt" to 0L,
                    "resetCount" to 0,
                    "recoveryStatus" to "ACTIVE",
                    "notes" to safeNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun recordRecoveryLinkIssuedInVault(
        email: String,
        username: String,
        authProvider: String,
        passwordHashMethod: String,
        tokenHash: String,
        expiresAtMillis: Long
    ): Result<Unit> = runCatching {
        requireUserId()
        val cleanEmail = email.trim().lowercase().take(120)
        if (!SecurityUtils.isValidEmail(cleanEmail)) {
            throw IllegalArgumentException("Invalid email address")
        }
        val safeUsername = username.trim()
            .ifBlank { cleanEmail.substringBefore("@").ifBlank { "SigmaOG User" } }
            .take(60)
        val safeProvider = if (authProvider.equals("Google", ignoreCase = true)) "Google" else "Email"
        val safeMethod = when (passwordHashMethod) {
            "PBKDF2-HMAC-SHA256", "GOOGLE_OAUTH", "RESET_REQUIRED" -> passwordHashMethod
            else -> if (safeProvider == "Google") "GOOGLE_OAUTH" else "PBKDF2-HMAC-SHA256"
        }
        val safeTokenHash = tokenHash.trim().take(128)
        val safeExpiresAt = expiresAtMillis.coerceAtLeast(0L)
        val docId = recoveryVaultDocId(cleanEmail)
        val path = "$COL_USER_RECOVERY_VAULT/$docId"
        val docRef = db.collection(COL_USER_RECOVERY_VAULT).document(docId)

        try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                val currentCount = (existing.getLong("resetCount") ?: 0L).toInt().coerceIn(0, 999)
                val updates = mapOf(
                    "username" to safeUsername,
                    "authProvider" to safeProvider,
                    "passwordHashMethod" to safeMethod,
                    "recoveryTokenHash" to safeTokenHash,
                    "recoveryTokenExpiresAt" to safeExpiresAt,
                    "resetCount" to (currentCount + 1),
                    "recoveryStatus" to "RESET_PENDING",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "email" to cleanEmail,
                    "username" to safeUsername,
                    "authProvider" to safeProvider,
                    "passwordHashMethod" to safeMethod,
                    "recoveryTokenHash" to safeTokenHash,
                    "recoveryTokenExpiresAt" to safeExpiresAt,
                    "resetCount" to 1,
                    "recoveryStatus" to "RESET_PENDING",
                    "notes" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun revokeRecoveryTokenInVault(email: String): Result<Unit> = runCatching {
        requireUserId()
        val cleanEmail = email.trim().lowercase().take(120)
        if (!SecurityUtils.isValidEmail(cleanEmail)) return@runCatching
        val docId = recoveryVaultDocId(cleanEmail)
        val path = "$COL_USER_RECOVERY_VAULT/$docId"
        val docRef = db.collection(COL_USER_RECOVERY_VAULT).document(docId)
        try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf(
                    "recoveryTokenHash" to "",
                    "recoveryTokenExpiresAt" to 0L,
                    "recoveryStatus" to "REVOKED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    private fun encodeIntMapJson(map: Map<String, Int>, maxChars: Int): String {
        val root = JSONObject()
        map.entries
            .sortedByDescending { it.value }
            .take(40)
            .forEach { (k, v) ->
                if (k.isNotBlank() && v > 0) {
                    root.put(k.take(40), v.coerceAtMost(10_000))
                }
            }
        val raw = root.toString()
        return if (raw.length <= maxChars) raw else "{}"
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(96)
        return if (cleaned.length >= 3) cleaned else "doc_${UUID.randomUUID().toString().take(8)}"
    }
}
