package com.choochoo.traintracker.data.ui.compose

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.choochoo.traintracker.data.route.Line
import com.choochoo.traintracker.data.route.Node
import com.choochoo.traintracker.data.route.RouteAdapter
import com.choochoo.traintracker.data.route.RouteMap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.collections.mutableMapOf
import kotlin.math.hypot
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.choochoo.traintracker.data.model.Train

class MapCanvas(
    val context: Context,
) {

//    노선도 좌표 배율. 역 사이 간격만 넓히고 원·선·글자 크기는 그대로 둔다.
    val mapScale: Float = 2.2f

    val route: RouteMap = RouteAdapter().load(context).let { map ->
        map.copy(nodes = map.nodes.mapValues { (_, n) -> n.copy(x = n.x * mapScale, y = n.y * mapScale) })
    }
    val lineStroke: Float = 7f;
    val nodeRadius: Float = 8f;
    val nodeBorder: Float = 3.5f

//    역 이름 라벨
    val labelStyle = TextStyle(
        fontSize = 8.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF17302A)
    )
    val labelGap: Float = 2f

//    열차 아이콘 (남색 배지 + 흰 지하철 아이콘)
    val trainBadgeRadius: Float = 10f
    val trainIconSize: Float = 13f
    val trainColor = Color(0xFF173A52)
    val trainSideOffset: Float = 6f

//    열차 위치 계산용: 역 이름 → ID, 간선 순서상 다음/이전 역
//    본선(간선이 가장 많은 노선)을 먼저 넣어서 성수·신도림에서는 본선 방향이 우선되게 한다.
    private val nodeIdByName: Map<String, String> = route.nodes.values.associate { it.name to it.id }
    private val nextOf = mutableMapOf<String, String>()
    private val prevOf = mutableMapOf<String, String>()
    private val ringCenter: Offset

    init {
        route.lines.sortedByDescending { it.edges.size }.forEach { ln ->
            ln.edges.forEach { (a, b) ->
                nextOf.putIfAbsent(a, b)
                prevOf.putIfAbsent(b, a)
            }
        }
        val main = route.lines.maxBy { it.edges.size }
        val ringNodes = main.edges.mapNotNull { route.nodes[it.first] }
        ringCenter = Offset(ringNodes.map { it.x }.average().toFloat(), ringNodes.map { it.y }.average().toFloat())
    }

//    역마다 이름을 놓을 방향 (처음 한 번만 계산)
    val labelDirs: Map<String, Offset> = computeLabelDirs()

//    연결된 Edge 들의 각도 사이 빈 공간 중 가장 넓은 곳의 가운데 방향을 고른다.
//    넓이가 비슷하면 아래쪽(+y)을 조금 더 우선한다.
    private fun computeLabelDirs(): Map<String, Offset> {
        val neighbors = mutableMapOf<String, MutableList<String>>()
        route.lines.forEach { ln ->
            ln.edges.forEach { (a, b) ->
                neighbors.getOrPut(a) { mutableListOf() }.add(b)
                neighbors.getOrPut(b) { mutableListOf() }.add(a)
            }
        }

        return route.nodes.mapValues { (id, node) ->
            val angles = neighbors[id].orEmpty()
                .mapNotNull { route.nodes[it] }
                .map { atan2(it.y - node.y, it.x - node.x) }
                .sorted()
            if (angles.isEmpty()) return@mapValues Offset(0f, 1f)

            var bestAngle = 0f
            var bestScore = Float.NEGATIVE_INFINITY
            for (i in angles.indices) {
                val start = angles[i]
                val end = if (i + 1 < angles.size) angles[i + 1] else angles[0] + 2 * PI.toFloat()
                val gap = end - start
                val mid = start + gap / 2
                val score = gap + 0.1f * sin(mid)
                if (score > bestScore) {
                    bestScore = score
                    bestAngle = mid
                }
            }
            Offset(cos(bestAngle), sin(bestAngle))
        }
    }

    //        노드 ID별 노선 컬러 매핑
    val colorMap: MutableMap<String, Color> = mutableMapOf()

    @Composable
    fun SubwayMap(
        modifier: Modifier = Modifier,

        lines: List<Line> = route.lines,
        nodes: Map<String, Node> = route.nodes,
        trains: List<Train> = emptyList()
    ) {

        lines.forEach { ln ->
            val edgeSet: Set<String> = ln.edges.flatMap { setOf(it.first, it.second) }.toSet()
            edgeSet.forEach { ed -> colorMap[ed] = ln.color }
        }

//        이동 및 줌 환경 구현을 위한 변수.
//        offset = 이동 Position, scale = 확대 비율.
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        val textMeasurer = rememberTextMeasurer(cacheSize = 64)
        val trainIcon = rememberVectorPainter(Icons.Filled.DirectionsSubway)

        val nodesX = nodes.values.map { it.x }
        val nodesY = nodes.values.map { it.y }
        val midX = (nodesX.min() + nodesX.max()) / 2f
        val midY = (nodesY.min() + nodesY.max()) / 2f

        val transformState = rememberTransformableState { zoomChange, panChange, rotationChange ->
            scale *= zoomChange
            offset += panChange
        }

        Canvas(
            modifier = modifier
                .fillMaxSize()
                .clipToBounds()
                .transformable(transformState)
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
        ) {
            val k = scale * density
            val visible = Rect(
                left = (-center.x - offset.x) / k + midX,
                top = (-center.y - offset.y) / k + midY,
                right = (size.width - center.x - offset.x) / k + midX,
                bottom = (size.height - center.y - offset.y) / k + midY,
            )

//            좌표·반지름·선 굵기를 dp 단위로 해석 (1 단위 = 1dp)
            scale(density, pivot = Offset.Zero) {
                translate(
                    left = center.x / density - midX,
                    top = center.y / density - midY
                ) {
                    drawMapBackground(visible, tileSizePx(k))
                    drawEdges(lines, nodes)
                    drawNodes(
                        nodes.map { (_, node) -> node },
                        colorMap = colorMap,
                        textMeasurer = textMeasurer
                    )
                    drawTrains(trains, trainIcon)
                }
            }
        }
    }

    fun DrawScope.drawNodes(nodes:List<Node>, colorMap:Map<String, Color>, textMeasurer: TextMeasurer) {
        for ((id, name, x, y) in nodes) {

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
//            역 이름: labelDirs 방향으로 원 바깥에 둔다. 글자는 px 로 측정되므로 1/density 로 되돌려 그린다.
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

//    설계서 7.4 열차 상태 → 노선도 위치
//    0 진입: 이전 역→기준역 구간 끝 / 1 도착: 기준역 위 / 2 출발: 기준역→다음 역 구간 앞 / 3 전역출발: 이전 역→기준역 구간 앞
//    updnLine 1(외선·하행) 은 간선 순서대로(시청→을지로입구, 시계 방향), 0(내선·상행) 은 반대로 진행한다.
//    아이콘은 외선이면 선로 바깥쪽, 내선이면 안쪽으로 살짝 띄운다.
    fun trainPosition(train: Train): Offset? {
        val id = nodeIdByName[train.statnNm.substringBefore("(").trim()] ?: return null
        val outer = train.updnLine == 1
        val next = if (outer) nextOf[id] else prevOf[id]
        val prev = if (outer) prevOf[id] else nextOf[id]

        val (fromId, toId, t) = when (train.trainSttus) {
            0 -> Triple(prev ?: id, id, 0.8f)
            1 -> Triple(prev ?: id, id, 1f)
            2 -> Triple(id, next ?: id, 0.2f)
            3 -> Triple(prev ?: id, id, 0.25f)
            else -> return null
        }
        val a = route.nodes[fromId] ?: return null
        val b = route.nodes[toId] ?: return null
        val p = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

        val dx = b.x - a.x
        val dy = b.y - a.y
        val len = hypot(dx, dy)
        if (len == 0f) return p
        var normal = Offset(-dy / len, dx / len)
        val awayFromCenter = (normal.x * (p.x - ringCenter.x) + normal.y * (p.y - ringCenter.y)) > 0
        if (awayFromCenter != outer) normal = -normal
        return p + normal * trainSideOffset
    }

    fun DrawScope.drawTrains(trains: List<Train>, icon: Painter) {
        for (train in trains) {
            val p = trainPosition(train) ?: continue
            drawCircle(Color.White, radius = trainBadgeRadius + 2f, center = p)
            drawCircle(trainColor, radius = trainBadgeRadius, center = p)
            translate(p.x - trainIconSize / 2f, p.y - trainIconSize / 2f) {
                with(icon) {
                    draw(Size(trainIconSize, trainIconSize), colorFilter = ColorFilter.tint(Color.White))
                }
            }
        }
    }

    fun DrawScope.drawEdges(lines:List<Line>, nodes:Map<String, Node>) {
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