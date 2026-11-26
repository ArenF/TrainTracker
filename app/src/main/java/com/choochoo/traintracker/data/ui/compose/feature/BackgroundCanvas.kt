package com.choochoo.traintracker.data.ui.compose.feature

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import com.choochoo.traintracker.data.route.Line
import com.choochoo.traintracker.data.route.Node
import com.choochoo.traintracker.data.ui.compose.BLOCK_OFFSET
import com.choochoo.traintracker.data.ui.compose.BLOCK_SIZE
import com.choochoo.traintracker.data.ui.compose.CHUNK
import com.choochoo.traintracker.data.ui.compose.HORIZONTAL_ROADS
import com.choochoo.traintracker.data.ui.compose.MAP_COLORS
import com.choochoo.traintracker.data.ui.compose.MAX_TILES_PER_AXIS
import com.choochoo.traintracker.data.ui.compose.THIN_ROAD_MIN_TILE_PX
import com.choochoo.traintracker.data.ui.compose.TILE
import com.choochoo.traintracker.data.ui.compose.VERTICAL_ROADS
import com.choochoo.traintracker.data.ui.compose.drawMapBackground
import com.choochoo.traintracker.data.ui.compose.patternOf
import com.choochoo.traintracker.data.ui.compose.settings.MapDrawingSettings
import com.choochoo.traintracker.data.ui.compose.tileSizePx
import kotlin.div
import kotlin.math.floor
import kotlin.unaryMinus


private val TILE = 25.0f
private val VERTICAL_ROADS = 25.0f
private val THIN_ROAD_MIN_TILE_PX = 25.0f
private val MAX_TILES_PER_AXIS = 25.0f
private val MAP_COLORS = Color.White
private val HORIZONTAL_ROADS = 25.0f
private val CHUNK = 12
private val BLOCK_SIZE = 25.0f
private val BLOCK_OFFSET = 12.0f

class BackgroundCanvas(
    val settings: MapDrawingSettings
) {

    @Composable
    fun Background(
        scale: Float,
        density:Float,
        offset: Offset,
        modifier: Modifier = Modifier,
    ) {
        Canvas(
            modifier = modifier.fillMaxSize()
        ) {
            val k = scale * density
            val midX = settings.routeCenter.x
            val midY = settings.routeCenter.y
            val center = Offset(size.width / 2f, size.height / 2f)
            val visibleRect = Rect(
                left = (-center.x - offset.x) / k + midX,
                right = (size.width - center.x - offset.x) / k + midX,
                top = (-center.y - offset.y) / k + midY,
                bottom = (size.height - center.y - offset.y) / k + midY
            )

            drawMapBackground(
                visible = visibleRect,
                tilePx = tileSizePx(k)
            )
            drawEdges(settings.route.lines, settings.route.nodes)
            drawNodes()
        }
    }

    private fun DrawScope.drawMapBackground(visible: Rect, tilePx: Float) {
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


    fun DrawScope.drawNodes() {
        val (nodes, _) = settings.route
        val nodeList = nodes.values.toList()

        val colorMap = settings.colorMap

        val textMeasurer = settings.textMeasurer

        val labelDirs = settings.labelDirs
        val labelGap = settings.labelGap
        val labelStyle = settings.labelStyle

        val nodeRadius = settings.nodeRadius
        val nodeBorder = settings.nodeBorder

        for ((id, name, x, y) in nodeList) {

            val color: Color = colorMap[id] ?: Color.Green
//            외원
            drawCircle(
                color = color,
                radius = nodeRadius,
                center = Offset(x, y)
            )
//            내원
            drawCircle(
                color = Color.White,
                radius = nodeRadius - nodeBorder,
                center = Offset(x, y)
            )

//            역 이름: labelDirs(선이 안 지나가는 안쪽 틈새 방향)로 둔다. 글자는 px 로 측정되므로 1/density 로 되돌려 그린다.
            val dir = labelDirs[id] ?: Offset(0f, 1f)
            val anchor = Offset(x, y) + dir * (nodeRadius + labelGap)
            val label = textMeasurer.measure(name, labelStyle)
            val w = label.size.width.toFloat()
            val h = label.size.height.toFloat()
            val pxToDp = 1f / density
            withTransform({
                translate(anchor.x, anchor.y)
                scale(pxToDp, pxToDp, pivot = Offset.Zero)
            }) {
//                글자 상자의 가장자리가 anchor 에 닿도록 방향만큼 밀어낸다
                drawText(label, topLeft = Offset(
                    dir.x * w / 2f - w / 2f,
                    dir.y * h / 2f - h / 2f
                ))
            }
        }
    }

    fun DrawScope.drawEdges(lines:List<Line>, nodes:Map<String, Node>) {
        val lineStroke = settings.lineStroke

        for ((_, _, color, edges) in lines) {
            for ((first, second) in edges) {
                val a = nodes[first]
                val b = nodes[second]

                if (a != null && b != null) {
                    drawLine(
                        color = color,
                        start = Offset(a.x, a.y),
                        end = Offset(b.x, b.y),
                        strokeWidth = lineStroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}