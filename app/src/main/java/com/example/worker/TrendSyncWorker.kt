package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.ai.GeminiStickerService
import com.example.data.AppDatabase
import com.example.data.PreferencesManager
import com.example.data.RealMemeApiService
import com.example.data.StickerRepository
import com.example.firebase.FirestoreAdminRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException

private const val TAG = "TrendSyncWorker"

/**
 * Play-policy compliant background WorkManager worker that periodically:
 * 1. Fetches live trending meme data from social media APIs (Reddit & Imgflip)
 *    and syncs them automatically to the Firestore `trending_memes` collection when signed in.
 * 2. Discovers new viral Desi & global sticker pack trends via Gemini AI and
 *    caches them offline ready for 1-click WhatsApp export (mirroring to Firestore if admin).
 */
class TrendSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = PreferencesManager(applicationContext)
        val cloudRepo = FirestoreAdminRepository(applicationContext)
        val isSignedIn = FirebaseAuth.getInstance().currentUser != null

        var socialFeedSucceeded = false
        var aiDiscoverySucceeded = false

        // 1. Fetch latest trending memes from social media APIs, auto-archive into 12-sticker packs & sync Firestore
        try {
            val memeApi = RealMemeApiService()
            val liveMemes = memeApi.fetchLiveRealMemes()
            if (liveMemes.isNotEmpty()) {
                socialFeedSucceeded = true
                val repository = StickerRepository(applicationContext)
                val rolling = com.example.data.AutoStickerEngine.autoPackLiveInternetStream(
                    context = applicationContext,
                    repository = repository,
                    realMemeApi = memeApi,
                    incomingMemes = liveMemes,
                    maxNewPacksPerRun = 2
                )
                if (rolling.packsCreated > 0) {
                    Log.d(TAG, "Autonomous rolling archive created ${rolling.packsCreated} pack(s) (${rolling.stickersArchived} stickers).")
                }
                if (isSignedIn) {
                    cloudRepo.syncTrendingMemesToFirestore(liveMemes)
                        .onSuccess { synced ->
                            Log.d(TAG, "Synced $synced trending social memes to Firestore.")
                        }
                        .onFailure { err ->
                            Log.w(TAG, "Firestore trending_memes sync warning: ${err.message}")
                        }
                } else {
                    Log.d(TAG, "Fetched ${liveMemes.size} trending memes (Firestore sync skipped: user signed out).")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Social media trending meme fetch failed: ${e.message}")
        }

        // 2. Discover new viral voiced sticker packs via Gemini AI & save offline (+ mirror if admin)
        try {
            val repository = StickerRepository(applicationContext)
            val dao = AppDatabase.getInstance(applicationContext).stickerDao()
            val aiService = GeminiStickerService()

            val existingNames = dao.getAllPacksSync().map { it.pack.name }
            val discovered = aiService.discoverTrendingStickerPacks(existingNames)
            if (discovered.isNotEmpty()) {
                val added = repository.ingestDiscoveredTrends(discovered)
                aiDiscoverySucceeded = true
                Log.d(TAG, "Background TrendSyncWorker added $added viral sticker packs.")

                if (isSignedIn && cloudRepo.checkIsAdmin()) {
                    for (trend in discovered.take(3)) {
                        val slug = trend.packName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)
                        if (slug.length >= 3) {
                            cloudRepo.upsertStickerPack(
                                packId = "trend_$slug",
                                name = trend.packName,
                                publisher = "SigmaOG Trend Radar",
                                category = trend.category,
                                description = trend.description,
                                published = true,
                                voiced = true,
                                animated = true,
                                trending = true,
                                trendSource = trend.trendSource,
                                trendHeatScore = trend.heatScore,
                                stickerCount = trend.stickers.size,
                                sampleCaption = trend.stickers.firstOrNull()?.captionTop.orEmpty(),
                                soundEffectKey = "VINE_BOOM"
                            ).onFailure { err ->
                                Log.w(TAG, "Admin pack mirror warning: ${err.message}")
                            }
                        }
                    }
                }
            } else {
                aiDiscoverySucceeded = true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Gemini trend pack discovery failed: ${e.message}")
        }

        // 3. Auto-create today's custom studio pack & categorized online WhatsApp meme packs
        try {
            val repository = StickerRepository(applicationContext)
            val memeApi = RealMemeApiService()
            val aiService = GeminiStickerService()
            val autoResult = com.example.data.AutoStickerEngine.runDailyAutoStickerDrop(
                context = applicationContext,
                repository = repository,
                realMemeApi = memeApi,
                aiService = aiService,
                cloudRepo = cloudRepo,
                forceNow = false
            )
            if (autoResult.packsCreatedOrUpdated > 0) {
                socialFeedSucceeded = true
                Log.d(TAG, "AutoStickerEngine daily drop: ${autoResult.summaryMessage}")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "AutoStickerEngine background drop warning: ${e.message}")
        }

        return if (socialFeedSucceeded || aiDiscoverySucceeded) {
            prefs.recordTrendSyncTimestamp()
            Result.success()
        } else {
            Log.e(TAG, "Both social meme sync and AI trend discovery failed (attempt $runAttemptCount)")
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}

