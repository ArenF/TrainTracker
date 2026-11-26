package com.choochoo.traintracker.data.ui.compose.feature

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import kotlin.random.Random


data class BackgroundConstants(
    val MAP_COLORS: Map<Char, Color> = mapOf(
        '0' to Color(0xFFECEEE6),
        '1' to Color(0xFFFFFFFF),
        '2' to Color(0xFFD9E8CF),
        '3' to Color(0xFFBCD8EC),
    ),
    val BLOCK_OFFSET: Offset = Offset(36f, 30f),
    val BLOCK_SIZE: Size = Size(26f, 24f),
    val TILE:Float = 120f,
    val VERTICAL_ROADS:List<Pair<Float, Float>> = listOf(0f to 5f, 34f to 1.5f, 68f to 3f, 98f to 1.5f),
    val HORIZONTAL_ROADS: List<Pair<Float, Float>> = listOf(0f to 5f, 28f to 1.5f, 60f to 1.5f, 88f to 3f),
    val THIN_ROAD_MIN_TILE_PX:Float = 90f,
    val MAX_TILES_PER_AXIS: Int = 200,
    val CHUNK: Int = 4,
    val WORLD_SEED: Long = 20261113L,
    val CHUNK_PATTERNS: List<List<String>> = listOf(
        listOf(
            "2...",
            "....",
            "..3.",
            "....",
        ),
        listOf(
            "....",
            ".2..",
            "....",
            "3..2",
        ),
        listOf(
            "....",
            ".22.",
            ".22.",
            "....",
        ),
        listOf(
            "....",
            ".33.",
            ".33.",
            "....",
        ),
        listOf(
            "..2.",
            "....",
            "2...",
            "....",
        ),
        listOf(
            "....",
            "...3",
            "2...",
            "....",
        ),
        listOf(
            "....",
            "....",
            "....",
            "..2.",
        ),
    )
) {
    fun patternOf(chunkX: Int, chunkY: Int): List<String> {
        val chunkKey = (chunkX.toLong() shl 32) or (chunkY.toLong() and 0xFFFFFFFFL)
        val random = Random(WORLD_SEED xor chunkKey)
        return CHUNK_PATTERNS[random.nextInt(CHUNK_PATTERNS.size)]
    }

    fun tileSizePx(worldToPx: Float): Float = TILE * worldToPx
}



