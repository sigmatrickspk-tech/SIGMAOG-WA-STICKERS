package com.example.data

import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Core user interest topics powering the SigmaOG personalized "For You" recommendation engine.
 * Users can explicitly pick topics AND the engine automatically learns topic affinities from
 * previews, favorites, shares, offline saves, edits, and searches.
 */
enum class UserInterestTopic(
    val label: String,
    val shortBadge: String,
    val keywords: List<String>
) {
    DESI_MEMES(
        label = "Desi Memes",
        shortBadge = "Desi",
        keywords = listOf(
            "desi", "india", "pak", "chai", "bhai", "yaar", "bolly", "filmi",
            "cricket", "vinglish", "moye", "gajab", "public", "paisa", "meme", "reddit"
        )
    ),
    ROAST_SIGMA(
        label = "Roast & Sigma",
        shortBadge = "Sigma",
        keywords = listOf(
            "sigma", "roast", "beizzatti", "savage", "chad", "boss", "attitude",
            "heavy driver", "destroy", "burn", "flex", "og", "toxic", "smug"
        )
    ),
    VOICED_SFX(
        label = "Voiced SFX",
        shortBadge = "Voiced",
        keywords = listOf(
            "voice", "voiced", "sfx", "sound", "audio", "vine", "boom", "bruh",
            "airhorn", "moye", "clap", "laugh", "scream"
        )
    ),
    ANIMATED_POP(
        label = "Animated",
        shortBadge = "Animated",
        keywords = listOf(
            "animated", "bounce", "wobble", "pulse", "spin", "glow", "glitch",
            "slam", "gif", "motion", "pop"
        )
    ),
    REACTION_VIBE(
        label = "Reactions",
        shortBadge = "React",
        keywords = listOf(
            "shocked", "cry", "laugh", "sus", "awkward", "wtf", "wait", "bro",
            "reaction", "dead", "skull", "face", "bruh", "cringe", "omg"
        )
    ),
    CHAI_BANTER(
        label = "Daily Banter",
        shortBadge = "Banter",
        keywords = listOf(
            "chai", "friends", "fraands", "scene", "chill", "mood", "vibe",
            "good morning", "night", "group", "chat", "squad", "bestie", "bro"
        )
    ),
    VIRAL_TRENDS(
        label = "Viral Trends",
        shortBadge = "Viral",
        keywords = listOf(
            "viral", "trend", "trending", "reel", "reels", "shorts", "tiktok",
            "hot", "radar", "classic", "global", "dank"
        )
    );

    companion object {
        fun fromKey(key: String): UserInterestTopic? =
            entries.firstOrNull { it.name.equals(key.trim(), ignoreCase = true) }
    }
}

enum class InterestSignalType(val weight: Int) {
    PREVIEW(2),
    SEARCH(3),
    SAVE_OFFLINE(6),
    EDIT(7),
    FAVORITE(8),
    SHARE(10),
    WHATSAPP_EXPORT(10)
}

data class UserInterestProfile(
    val selectedTopics: Set<String> = emptySet(),
    val topicWeights: Map<String, Int> = emptyMap(),
    val categoryWeights: Map<String, Int> = emptyMap(),
    val sfxWeights: Map<String, Int> = emptyMap()
) {
    val hasPersonalizationData: Boolean
        get() = selectedTopics.isNotEmpty() || topicWeights.isNotEmpty() || categoryWeights.isNotEmpty()
}

data class RecommendedSticker(
    val sticker: StickerEntity,
    val packWithStickers: PackWithStickers,
    val score: Double,
    val matchPercent: Int,
    val reasonLabel: String
)

/**
 * Multi-signal content-based & behavioral recommendation engine.
 * Combines explicit user interest selections, implicit interaction affinity (with log-dampening
 * so binge interactions don't drown out variety), sound/animation preferences, trend heat,
 * recency freshness, novelty exploration, and pack-diversity re-ranking.
 */
object InterestRecommendationEngine {

    /**
     * Infers matching interest topics from a sticker and its parent pack.
     */
    fun inferTopicsForSticker(sticker: StickerEntity, pack: StickerPackEntity): Set<UserInterestTopic> {
        val corpus = buildString {
            append(pack.name).append(' ')
            append(pack.category).append(' ')
            append(pack.description).append(' ')
            append(pack.trendSource).append(' ')
            append(sticker.captionTop).append(' ')
            append(sticker.captionBottom).append(' ')
            append(sticker.voiceText).append(' ')
            append(sticker.soundEffectKey).append(' ')
            append(sticker.animationStyle)
        }.lowercase()

        val topics = mutableSetOf<UserInterestTopic>()
        if (pack.isVoiced || sticker.voiceText.isNotBlank() || sticker.soundEffectKey.isNotBlank()) {
            topics.add(UserInterestTopic.VOICED_SFX)
        }
        if (pack.isAnimated || sticker.animationStyle.isNotBlank()) {
            topics.add(UserInterestTopic.ANIMATED_POP)
        }
        if (pack.isTrending || pack.trendHeatScore >= 90) {
            topics.add(UserInterestTopic.VIRAL_TRENDS)
        }
        for (topic in UserInterestTopic.entries) {
            if (topic.keywords.any { kw -> corpus.contains(kw) }) {
                topics.add(topic)
            }
        }
        if (topics.isEmpty()) {
            topics.add(UserInterestTopic.DESI_MEMES)
        }
        return topics
    }

    /**
     * Infers matching interest topics from a free-text search query.
     */
    fun inferTopicsForQuery(query: String): Set<UserInterestTopic> {
        val normalized = query.trim().lowercase()
        if (normalized.length < 3) return emptySet()
        return UserInterestTopic.entries.filter { topic ->
            topic.keywords.any { kw -> normalized.contains(kw) || kw.contains(normalized) }
        }.toSet()
    }

    /**
     * Infers matching interest topics from a live social media trending meme.
     */
    fun inferTopicsForMeme(meme: RealInternetMeme): Set<UserInterestTopic> {
        val corpus = "${meme.title} ${meme.source} ${meme.suggestedVinglish} ${meme.suggestedSfx.key}".lowercase()
        val topics = mutableSetOf<UserInterestTopic>()
        if (meme.isAnimatedFormat) topics.add(UserInterestTopic.ANIMATED_POP)
        if (meme.heatScore >= 88) topics.add(UserInterestTopic.VIRAL_TRENDS)
        for (topic in UserInterestTopic.entries) {
            if (topic.keywords.any { kw -> corpus.contains(kw) }) {
                topics.add(topic)
            }
        }
        if (topics.isEmpty()) topics.add(UserInterestTopic.DESI_MEMES)
        return topics
    }

    /**
     * Scores a single sticker for a user based on explicit interests, implicit behavior,
     * audio/style preference, trend heat, recency, and novelty.
     */
    fun scoreSticker(
        sticker: StickerEntity,
        packWithStickers: PackWithStickers,
        profile: UserInterestProfile,
        favoriteStickerIds: Set<String>,
        usageCounts: Map<String, Int>,
        recentlyUsedIds: List<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): RecommendedSticker {
        val pack = packWithStickers.pack
        val stickerTopics = inferTopicsForSticker(sticker, pack)
        val selectedTopicSet = profile.selectedTopics.mapNotNull { UserInterestTopic.fromKey(it) }.toSet()

        // 1. Explicit interest match (0..42 pts)
        val matchedExplicitTopics = stickerTopics.intersect(selectedTopicSet)
        val explicitScore = if (selectedTopicSet.isEmpty()) {
            0.0
        } else {
            val matchRatio = matchedExplicitTopics.size.toDouble() / selectedTopicSet.size.coerceAtMost(3)
            (matchRatio.coerceAtMost(1.0) * 42.0)
        }

        // 2. Implicit topic affinity with log-dampening (0..26 pts)
        val maxTopicWeight = (profile.topicWeights.values.maxOrNull() ?: 0).coerceAtLeast(1)
        val rawTopicAffinity = stickerTopics.sumOf { topic ->
            val w = profile.topicWeights[topic.name] ?: 0
            if (w > 0) ln(1.0 + w) / ln(1.0 + maxTopicWeight) else 0.0
        }
        val implicitTopicScore = (rawTopicAffinity / stickerTopics.size.coerceAtLeast(1)).coerceAtMost(1.0) * 26.0

        // 3. Implicit pack category affinity (0..14 pts)
        val normalizedCat = pack.category.trim().lowercase()
        val catWeight = profile.categoryWeights[normalizedCat] ?: 0
        val maxCatWeight = (profile.categoryWeights.values.maxOrNull() ?: 0).coerceAtLeast(1)
        val categoryScore = if (catWeight > 0) {
            (ln(1.0 + catWeight) / ln(1.0 + maxCatWeight)) * 14.0
        } else {
            0.0
        }

        // 4. Sound effect affinity (0..10 pts)
        val sfxWeight = profile.sfxWeights[sticker.soundEffectKey] ?: 0
        val maxSfxWeight = (profile.sfxWeights.values.maxOrNull() ?: 0).coerceAtLeast(1)
        val sfxScore = if (sfxWeight > 0) {
            (ln(1.0 + sfxWeight) / ln(1.0 + maxSfxWeight)) * 10.0
        } else {
            0.0
        }

        // 5. Viral heat + recency freshness (0..16 pts)
        val heatScore = (pack.trendHeatScore.coerceIn(0, 100) / 100.0) * 11.0
        val ageDays = ((nowMillis - pack.createdAt).coerceAtLeast(0L) / 86_400_000.0)
        val freshnessScore = (5.0 / (1.0 + ageDays / 7.0))

        // 6. Engagement & Novelty balance (-6..+10 pts)
        val isFav = sticker.id in favoriteStickerIds
        val uses = usageCounts[sticker.id] ?: 0
        val recentlyUsedIndex = recentlyUsedIds.indexOf(sticker.id)
        val noveltyBonus = when {
            isFav -> 6.0
            uses == 0 && (explicitScore > 12.0 || implicitTopicScore > 8.0) -> 8.5 // Fresh discovery boost
            recentlyUsedIndex in 0..1 -> -4.0 // Mild cooldown so feed stays fresh
            uses in 1..4 -> 3.0
            else -> 1.0
        }

        val totalScore = (explicitScore + implicitTopicScore + categoryScore + sfxScore + heatScore + freshnessScore + noveltyBonus)
            .coerceAtLeast(1.0)

        // Normalize to a friendly 62%..99% match display
        val maxPossible = if (profile.hasPersonalizationData) 96.0 else 28.0
        val normalizedPercent = (62.0 + ((totalScore / maxPossible).coerceIn(0.0, 1.0) * 37.0))
            .roundToInt()
            .coerceIn(62, 99)

        val reason = when {
            matchedExplicitTopics.isNotEmpty() -> matchedExplicitTopics.first().shortBadge
            catWeight >= 6 -> pack.category.take(14)
            sfxWeight >= 6 -> "Loved SFX"
            isFav -> "Favorite"
            pack.isTrending -> "Trending"
            else -> stickerTopics.first().shortBadge
        }

        return RecommendedSticker(
            sticker = sticker,
            packWithStickers = packWithStickers,
            score = totalScore,
            matchPercent = normalizedPercent,
            reasonLabel = reason
        )
    }

    /**
     * Ranks all candidate stickers by user interest score and applies pack-diversity interleaving
     * so top results showcase variety across matching packs.
     */
    fun rankStickersForUser(
        candidates: List<Pair<StickerEntity, PackWithStickers>>,
        profile: UserInterestProfile,
        favoriteStickerIds: Set<String>,
        usageCounts: Map<String, Int>,
        recentlyUsedIds: List<String>
    ): List<RecommendedSticker> {
        if (candidates.isEmpty()) return emptyList()
        val scored = candidates.map { (sticker, pws) ->
            scoreSticker(
                sticker = sticker,
                packWithStickers = pws,
                profile = profile,
                favoriteStickerIds = favoriteStickerIds,
                usageCounts = usageCounts,
                recentlyUsedIds = recentlyUsedIds
            )
        }.sortedByDescending { it.score }

        // Diversity pass: prevent more than 2 stickers from the same pack appearing consecutively
        val remaining = scored.toMutableList()
        val diverse = ArrayList<RecommendedSticker>(scored.size)
        while (remaining.isNotEmpty()) {
            val lastPackId = diverse.lastOrNull()?.packWithStickers?.pack?.id
            val secondLastPackId = if (diverse.size >= 2) diverse[diverse.size - 2].packWithStickers.pack.id else null
            val avoidPackId = if (lastPackId != null && lastPackId == secondLastPackId) lastPackId else null

            val pickIndex = if (avoidPackId != null) {
                remaining.indexOfFirst { it.packWithStickers.pack.id != avoidPackId }.takeIf { it >= 0 } ?: 0
            } else {
                0
            }
            diverse.add(remaining.removeAt(pickIndex))
        }
        return diverse
    }

    /**
     * Scores a pack as a whole using its top stickers' personalized affinity scores.
     */
    fun scorePackForUser(
        packWithStickers: PackWithStickers,
        profile: UserInterestProfile,
        favoriteStickerIds: Set<String>,
        usageCounts: Map<String, Int>,
        recentlyUsedIds: List<String>
    ): Double {
        val stickers = packWithStickers.publishedStickers.ifEmpty { packWithStickers.orderedStickers }
        if (stickers.isEmpty()) return packWithStickers.pack.trendHeatScore.toDouble()
        val topScores = stickers.map { sticker ->
            scoreSticker(
                sticker = sticker,
                packWithStickers = packWithStickers,
                profile = profile,
                favoriteStickerIds = favoriteStickerIds,
                usageCounts = usageCounts,
                recentlyUsedIds = recentlyUsedIds
            ).score
        }.sortedDescending().take(3)
        return topScores.average()
    }

    /**
     * Ranks live social media trending memes according to user interests + viral heatScore.
     */
    fun rankTrendingMemesForUser(
        memes: List<RealInternetMeme>,
        profile: UserInterestProfile
    ): List<RealInternetMeme> {
        if (!profile.hasPersonalizationData || memes.size <= 1) {
            return memes.sortedByDescending { it.heatScore }
        }
        val selectedTopics = profile.selectedTopics.mapNotNull { UserInterestTopic.fromKey(it) }.toSet()
        val maxTopicW = (profile.topicWeights.values.maxOrNull() ?: 0).coerceAtLeast(1)
        val maxSfxW = (profile.sfxWeights.values.maxOrNull() ?: 0).coerceAtLeast(1)

        return memes.sortedByDescending { meme ->
            val memeTopics = inferTopicsForMeme(meme)
            val explicitBoost = memeTopics.intersect(selectedTopics).size * 16.0
            val implicitBoost = memeTopics.sumOf { t ->
                val w = profile.topicWeights[t.name] ?: 0
                if (w > 0) (ln(1.0 + w) / ln(1.0 + maxTopicW)) * 10.0 else 0.0
            }
            val sfxW = profile.sfxWeights[meme.suggestedSfx.key] ?: 0
            val sfxBoost = if (sfxW > 0) (ln(1.0 + sfxW) / ln(1.0 + maxSfxW)) * 6.0 else 0.0
            meme.heatScore.toDouble() + explicitBoost + implicitBoost + sfxBoost
        }
    }
}
