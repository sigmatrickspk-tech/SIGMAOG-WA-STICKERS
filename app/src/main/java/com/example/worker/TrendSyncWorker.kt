package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.ai.GeminiStickerService
import com.example.data.AppDatabase
import com.example.data.PreferencesManager
import com.example.data.StickerRepository
import kotlinx.coroutines.CancellationException

private const val TAG = "TrendSyncWorker"

/**
 * Play-policy compliant background WorkManager worker that periodically discovers
 * new viral Indian/Pakistani and global social media sticker trends using Gemini AI
 * and saves them offline ready for 1-click WhatsApp export.
 */
class TrendSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val repository = StickerRepository(applicationContext)
            val dao = AppDatabase.getInstance(applicationContext).stickerDao()
            val prefs = PreferencesManager(applicationContext)
            val aiService = GeminiStickerService()

            val existingNames = dao.getAllPacksSync().map { it.pack.name }
            val discovered = aiService.discoverTrendingStickerPacks(existingNames)
            if (discovered.isNotEmpty()) {
                val added = repository.ingestDiscoveredTrends(discovered)
                prefs.recordTrendSyncTimestamp()
                Log.d(TAG, "Background TrendSyncWorker added $added viral sticker packs.")
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Background trend sync failed, will retry later", e)
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}
