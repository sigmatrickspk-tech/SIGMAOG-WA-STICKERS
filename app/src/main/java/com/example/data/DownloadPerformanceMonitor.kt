package com.example.data

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CopyOnWriteArrayList

data class DownloadAttemptLog(
    val timestampMillis: Long,
    val sourceTag: String,
    val host: String,
    val urlSnippet: String,
    val latencyMs: Long,
    val bytes: Long,
    val httpCode: Int,
    val succeeded: Boolean,
    val errorMessage: String? = null
)

data class SourceDownloadStat(
    val sourceKey: String,
    val host: String,
    val attempts: Int,
    val successes: Int,
    val failures: Int,
    val successRatePct: Int,
    val avgLatencyMs: Long,
    val p95LatencyMs: Long,
    val maxLatencyMs: Long,
    val lastError: String?
)

data class DownloadPerformanceSnapshot(
    val totalAttempts: Int = 0,
    val totalSuccesses: Int = 0,
    val totalFailures: Int = 0,
    val overallSuccessRatePct: Int = 100,
    val avgLatencyMs: Long = 0L,
    val p95LatencyMs: Long = 0L,
    val maxLatencyMs: Long = 0L,
    val bottleneckSummary: String = "No sticker downloads recorded yet. Browse or sync packs to collect latency telemetry.",
    val sourceStats: List<SourceDownloadStat> = emptyList(),
    val recentLogs: List<DownloadAttemptLog> = emptyList()
)

/**
 * Hidden Admin-Only Performance-Monitoring Utility.
 * Tracks every sticker/API/image download attempt's success rate and latency in memory
 * so administrators can identify slow hosts, failing CDNs, and fetching bottlenecks
 * exclusively inside the PIN-locked Admin Panel.
 */
object DownloadPerformanceMonitor {

    private const val MAX_STORED_LOGS = 200
    private val lock = Any()
    private val logs = CopyOnWriteArrayList<DownloadAttemptLog>()

    private val _snapshot = MutableStateFlow(DownloadPerformanceSnapshot())
    val snapshot: StateFlow<DownloadPerformanceSnapshot> = _snapshot.asStateFlow()

    fun recordAttempt(
        sourceTag: String,
        url: String,
        latencyMs: Long,
        succeeded: Boolean,
        httpCode: Int = if (succeeded) 200 else 0,
        bytes: Long = 0L,
        errorMessage: String? = null
    ) {
        val safeLatency = latencyMs.coerceAtLeast(1L)
        val parsedHost = runCatching { Uri.parse(url).host.orEmpty() }
            .getOrDefault("")
            .ifBlank { "unknown" }
            .lowercase()
        val snippet = url.removePrefix("https://").removePrefix("http://").take(64)

        val entry = DownloadAttemptLog(
            timestampMillis = System.currentTimeMillis(),
            sourceTag = sourceTag.ifBlank { "Sticker Fetch" },
            host = parsedHost,
            urlSnippet = snippet,
            latencyMs = safeLatency,
            bytes = bytes.coerceAtLeast(0L),
            httpCode = httpCode,
            succeeded = succeeded,
            errorMessage = errorMessage?.take(90)
        )

        synchronized(lock) {
            logs.add(0, entry)
            while (logs.size > MAX_STORED_LOGS) {
                logs.removeAt(logs.lastIndex)
            }
            _snapshot.value = computeSnapshotLocked()
        }
    }

    fun reset() {
        synchronized(lock) {
            logs.clear()
            _snapshot.value = DownloadPerformanceSnapshot()
        }
    }

    private fun computeSnapshotLocked(): DownloadPerformanceSnapshot {
        if (logs.isEmpty()) return DownloadPerformanceSnapshot()

        val all = logs.toList()
        val total = all.size
        val successes = all.count { it.succeeded }
        val failures = total - successes
        val overallRate = ((successes * 100.0) / total).toInt().coerceIn(0, 100)
        val sortedLatencies = all.map { it.latencyMs }.sorted()
        val avgMs = (sortedLatencies.sum() / total).coerceAtLeast(1L)
        val p95Idx = ((sortedLatencies.size - 1) * 0.95).toInt().coerceIn(0, sortedLatencies.lastIndex)
        val p95Ms = sortedLatencies[p95Idx]
        val maxMs = sortedLatencies.last()

        val grouped = all.groupBy { "${it.sourceTag} • ${it.host}" }.map { (key, list) ->
            val ok = list.count { it.succeeded }
            val fail = list.size - ok
            val rate = ((ok * 100.0) / list.size).toInt().coerceIn(0, 100)
            val lats = list.map { it.latencyMs }.sorted()
            val sAvg = (lats.sum() / list.size).coerceAtLeast(1L)
            val sP95 = lats[((lats.size - 1) * 0.95).toInt().coerceIn(0, lats.lastIndex)]
            SourceDownloadStat(
                sourceKey = key,
                host = list.first().host,
                attempts = list.size,
                successes = ok,
                failures = fail,
                successRatePct = rate,
                avgLatencyMs = sAvg,
                p95LatencyMs = sP95,
                maxLatencyMs = lats.last(),
                lastError = list.firstOrNull { !it.succeeded }?.errorMessage
            )
        }.sortedWith(
            compareBy<SourceDownloadStat> { it.successRatePct }
                .thenByDescending { it.avgLatencyMs }
        )

        val worstFailure = grouped.firstOrNull { it.failures > 0 && it.successRatePct < 85 }
        val slowestSource = grouped.maxByOrNull { it.avgLatencyMs }
        val bottleneck = when {
            worstFailure != null ->
                "Failure bottleneck: ${worstFailure.sourceKey} (${worstFailure.successRatePct}% success, ${worstFailure.failures} failed, avg ${worstFailure.avgLatencyMs}ms)"
            slowestSource != null && slowestSource.avgLatencyMs >= 1_200L ->
                "Latency bottleneck: ${slowestSource.sourceKey} averaging ${slowestSource.avgLatencyMs}ms (P95 ${slowestSource.p95LatencyMs}ms)"
            else ->
                "Healthy pipeline: $overallRate% success across $total attempts (avg ${avgMs}ms, P95 ${p95Ms}ms)."
        }

        return DownloadPerformanceSnapshot(
            totalAttempts = total,
            totalSuccesses = successes,
            totalFailures = failures,
            overallSuccessRatePct = overallRate,
            avgLatencyMs = avgMs,
            p95LatencyMs = p95Ms,
            maxLatencyMs = maxMs,
            bottleneckSummary = bottleneck,
            sourceStats = grouped.take(12),
            recentLogs = all.take(25)
        )
    }
}
