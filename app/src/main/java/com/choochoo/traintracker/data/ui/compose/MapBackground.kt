package com.choochoo.traintracker.data.ui.compose

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.floor
import kotlin.random.Random

private val MAP_COLORS = mapOf(
    '0' to Color(0xFFECEEE6),
    '1' to Color(0xFFFFFFFF),
    '2' to Color(0xFFD9E8CF),
    '3' to Color(0xFFBCD8EC),
)
private val BLOCK_OFFSET = Offset(36f, 30f)
private val BLOCK_SIZE = Size(26f, 24f)

private const val TILE = 120f

private val VERTICAL_ROADS = listOf(0f to 5f, 34f to 1.5f, 68f to 3f, 98f to 1.5f)
private val HORIZONTAL_ROADS = listOf(0f to 5f, 28f to 1.5f, 60f to 1.5f, 88f to 3f)

private const val THIN_ROAD_MIN_TILE_PX = 90f

private const val MAX_TILES_PER_AXIS = 200

private const val CHUNK = 4

private const val WORLD_SEED = 20261113L

private val CHUNK_PATTERNS: List<List<String>> = listOf(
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

private fun patternOf(chunkX: Int, chunkY: Int): List<String> {
    val chunkKey = (chunkX.toLong() shl 32) or (chunkY.toLong() and 0xFFFFFFFFL)
    val random = Random(WORLD_SEED xor chunkKey)
    return CHUNK_PATTERNS[random.nextInt(CHUNK_PATTERNS.size)]
}

fun DrawScope.drawMapBackground(visible: Rect, tilePx: Float) {
    drawRect(MAP_COLORS.getValue('0'), topLeft = visible.topLeft, size = visible.size)

    val firstCol = floor(visible.left / TILE).toInt()
    val lastCol = floor(visible.right / TILE).toInt()
    val firstRow = floor(visible.top / TILE).toInt()
    val lastRow = floor(visible.bottom / TILE).toInt()
    if (lastCol - firstCol > MAX_TILES_PER_AXIS || lastRow - firstRow > MAX_TILES_PER_AXIS) return

    val showThin = tilePx >= THIN_ROAD_MIN_TILE_PX

    for (chunkY in firstRow.floorDiv(CHUNK)..lastRow.floorDiv(CHUNK)) {
        for (chunkX in firstCol.floorDiv(CHUNK)..lastCol.floorDiv(CHUNK)) {
            val pattern = patternOf(chunkX, chunkY)
            for (localRow in 0 until CHUNK) {
                for (localCol in 0 until CHUNK) {
                    val color = MAP_COLORS[pattern[localRow][localCol]] ?: continue
                    val col = chunkX * CHUNK + localCol
                    val row = chunkY * CHUNK + localRow
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(col * TILE, row * TILE) + BLOCK_OFFSET,
                        size = BLOCK_SIZE,
                        cornerRadius = CornerRadius(6f),
                    )
                }
            }
        }
    }

    for (col in firstCol..lastCol) {
        val base = col * TILE
        for ((pos, width) in VERTICAL_ROADS) {
            if (!showThin && width < 2f) continue
            val x = base + pos
            drawLine(MAP_COLORS.getValue('1'), Offset(x, visible.top), Offset(x, visible.bottom), width)
        }
    }

    for (row in firstRow..lastRow) {
        val base = row * TILE
        for ((pos, width) in HORIZONTAL_ROADS) {
            if (!showThin && width < 2f) continue
            val y = base + pos
            drawLine(MAP_COLORS.getValue('1'), Offset(visible.left, y), Offset(visible.right, y), width)
        }
    }
}

fun tileSizePx(worldToPx: Float): Float = TILE * worldToPx
