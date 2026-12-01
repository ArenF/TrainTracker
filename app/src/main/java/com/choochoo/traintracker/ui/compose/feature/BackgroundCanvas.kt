package com.choochoo.traintracker.ui.compose.feature

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import com.choochoo.traintracker.data.route.Line
import com.choochoo.traintracker.data.route.Node
import com.choochoo.traintracker.ui.compose.etc.DisplayCalc
import com.choochoo.traintracker.ui.compose.settings.BackgroundConstants
import com.choochoo.traintracker.ui.compose.settings.MapCanvasState
import com.choochoo.traintracker.ui.compose.settings.MapDrawingSettings
import kotlin.collections.getValue
import kotlin.math.abs
import kotlin.math.floor



class BackgroundCanvas(
    val settings: MapDrawingSettings,
) {

    val calc = DisplayCalc(settings)
    val constants: BackgroundConstants = BackgroundConstants()

    @Composable
    fun StationLabels(
        density: Float,
        modifier: Modifier = Modifier
    ) {
        Canvas(
            modifier = modifier.fillMaxSize()
        ) {
            with (calc) {
                inMapSpace(density) {
                    drawLabels()
                }
            }
        }
    }

    @Composable
    fun Background(
        state: MapCanvasState,
        density: Float,
        modifier: Modifier = Modifier,
    ) {
        Canvas(
            modifier = modifier
                .fillMaxSize()
        ) {
            val viewScale = state.scale * density
            val visibleRect = Rect(
                topLeft = calc.screenToMap(
                    screen = Offset.Zero,
                    scale = state.scale,
                    offset = state.offset,
                    density = density,
                    size = size
                ),
                bottomRight = calc.screenToMap(
                    screen = Offset(size.width, size.height),
                    scale = state.scale,
                    offset = state.offset,
                    density = density,
                    size = size
                )
            )

            with (calc) {
                inMapSpace(density) {
                    drawMapBackground(
                        visible = visibleRect,
                        tilePx = constants.tileSizePx(viewScale)
                    )
                    drawEdges(settings.route.lines, settings.route.nodes)
                    drawNodes()
                }
            }
        }
    }

    private fun DrawScope.drawMapBackground(visible: Rect, tilePx: Float) {
        val MAP_COLORS = constants.MAP_COLORS
        val TILE = constants.TILE
        val MAX_TILES_PER_AXIS = constants.MAX_TILES_PER_AXIS
        val CHUNK = constants.CHUNK
        val THIN_ROAD_MIN_TILE_PX = constants.THIN_ROAD_MIN_TILE_PX
        val BLOCK_OFFSET = constants.BLOCK_OFFSET
        val BLOCK_SIZE = constants.BLOCK_SIZE
        val VERTICAL_ROADS = constants.VERTICAL_ROADS
        val HORIZONTAL_ROADS = constants.HORIZONTAL_ROADS

        val firstCol = floor(visible.left / TILE).toInt()
        val lastCol = floor(visible.right / TILE).toInt()
        val firstRow = floor(visible.top / TILE).toInt()
        val lastRow = floor(visible.bottom / TILE).toInt()
        if (lastCol - firstCol > MAX_TILES_PER_AXIS || lastRow - firstRow > MAX_TILES_PER_AXIS) return

        drawRect(MAP_COLORS.getValue('0'), topLeft = visible.topLeft, size = visible.size)

        val showThin = tilePx >= THIN_ROAD_MIN_TILE_PX

        for (chunkY in firstRow.floorDiv(CHUNK)..lastRow.floorDiv(
            CHUNK
        )) {
            for (chunkX in firstCol.floorDiv(CHUNK)..lastCol.floorDiv(
                CHUNK
            )) {
                val pattern = constants.patternOf(chunkX, chunkY)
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


    private fun DrawScope.drawNodes() {
        val (nodes, _) = settings.route
        val nodeList = nodes.values.toList()
        val colorMap = settings.colorMap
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
        }
    }

    private fun DrawScope.drawEdges(lines:List<Line>, nodes:Map<String, Node>) {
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

//    역 이름: labelDirs(선이 안 지나가는 안쪽 틈새 방향)로 둔다. 글자는 px 로 측정되므로 1/density 로 되돌려 그린다.
//    흰 테두리(halo)를 먼저 굵게 그리고 그 위에 글자를 그려서, 열차 배지 위에서도 읽히게 한다.
    private fun DrawScope.drawLabels() {
        val textMeasurer = settings.textMeasurer
        val labelDirs = settings.labelDirs
        val labelGap = settings.labelGap
        val labelStyle = settings.labelStyle
        val nodeRadius = settings.nodeRadius
        val haloWidth: Float = 3.dp.toPx()

        for ((id, name, x, y) in settings.route.nodes.values) {
            val dir = labelDirs[id] ?: Offset(0f, 1f)
            val anchor = Offset(x, y) + dir * (nodeRadius + labelGap)
            val label = textMeasurer.measure(name, labelStyle)
            val width = label.size.width.toFloat()
            val height = label.size.height.toFloat()

            val topLeft = Offset(
                x = (dir.x * width / 2f) - (width / 2f),
                y = (dir.y * height / 2f) - (height / 2f)
            )

            val pxToDp = 1f / density

            withTransform({
                translate(
                    left = anchor.x,
                    top = anchor.y
                )
                scale(
                    scaleX = pxToDp,
                    scaleY = pxToDp,
                    pivot = Offset.Zero
                )
            }) {
                drawText(
                    textLayoutResult = label,
                    color = Color.White,
                    topLeft = topLeft,
                    drawStyle = Stroke(
                        width = haloWidth,
                        join = StrokeJoin.Round
                    )
                )
                drawText(
                    textLayoutResult = label,
                    color = labelStyle.color,
                    topLeft = topLeft,
                    drawStyle = Fill
                )
            }
        }
    }
}