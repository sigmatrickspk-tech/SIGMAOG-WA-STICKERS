package com.example.data

/**
 * User-defined folder for grouping sticker packs in My Packs & Favorites.
 */
data class StickerPackFolder(
    val id: String,
    val name: String,
    val colorHex: String = "#25D366",
    val packIds: List<String> = emptyList(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

val FOLDER_COLOR_PRESETS: List<Pair<String, String>> = listOf(
    "#25D366" to "Emerald",
    "#00E5FF" to "Cyan",
    "#FFB300" to "Gold",
    "#FF3B8D" to "Magenta",
    "#A855F7" to "Violet",
    "#FF6D00" to "Flame"
)
