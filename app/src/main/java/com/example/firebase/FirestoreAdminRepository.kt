package com.example.firebase

import android.content.Context
import com.example.R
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
import java.util.UUID

/**
 * Cloud Firestore repository targeting the provisioned named database ID (`R.string.firestore_database_id`).
 * Manages admin sticker packs, AutoCarouselBanner ad slides, and user support tickets.
 */
class FirestoreAdminRepository(context: Context) {

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "flyerup11hannan1@gmail.com"
        private const val COL_PACKS = "sticker_packs"
        private const val COL_BANNERS = "ad_banners"
        private const val COL_TICKETS = "support_tickets"
        private const val COL_FAVORITES = "favorites"
        private const val COL_ADMINS = "admins"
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
        userName: String,
        category: String,
        subject: String,
        message: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val id = "tkt_${UUID.randomUUID().toString().take(8)}"
        val path = "$COL_TICKETS/$id"
        val payload = mapOf(
            "userId" to uid,
            "userName" to userName.trim().ifBlank { "SigmaOG User" }.take(60),
            "category" to category.trim().ifBlank { "General" }.take(40),
            "subject" to subject.trim().take(120),
            "message" to message.trim().take(1000),
            "adminReply" to "",
            "status" to "OPEN",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            db.collection(COL_TICKETS).document(id).set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun replyToTicket(ticketId: String, reply: String, status: String): Result<Unit> = runCatching {
        val safeId = sanitizeDocId(ticketId)
        val path = "$COL_TICKETS/$safeId"
        val safeStatus = if (status in listOf("OPEN", "REPLIED", "RESOLVED")) status else "REPLIED"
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

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(96)
        return if (cleaned.length >= 3) cleaned else "doc_${UUID.randomUUID().toString().take(8)}"
    }
}
