package com.choochoo.traintracker.data.ui.compose

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.choochoo.traintracker.data.model.Train
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity

class MapCanvas(
    val context: Context,
) {

//    노선도 좌표 배율. 역 사이 간격만 넓히고 원·선·글자 크기는 그대로 둔다.
    val mapScale: Float = 2.2f
//    팬/줌 배율 설정 변수
    val scaleLimit: ClosedFloatingPointRange<Float> = 0.5f..5.0f
    val movementLimit: ClosedFloatingPointRange<Float> = -2000.0f..2000.0f

    val route: RouteMap = RouteAdapter().load(context).let { map ->
        map.copy(nodes = map.nodes.mapValues { (_, n) -> n.copy(x = n.x * mapScale, y = n.y * mapScale) })
    }
//    본선 역 이름 (간선 순서 = 외선 진행 방향, 시청 → 을지로입구 → …)
    val ringStationNames: List<String> = route.lines.maxBy { it.edges.size }.edges
        .mapNotNull { route.nodes[it.first]?.name }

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

//    파장 이펙트
    val rippleColor = Color(0xFF00A84D)

//    같은 역에 있는 열차 수 배지
    val countBadgeRadius: Float = 6f
    val countBadgeColor = Color(0xFFE5484D)
    val countTextStyle = TextStyle(
        fontSize = 7.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White
    )
    val rippleMaxRadius: Float = 26f

//    추적 모드 확대 배율과 이동 시간
    val focusScale: Float = 2.5f
    val focusDurationMs: Int = 700
    val rippleDurationMs: Int = 1600

//    열차 위치 계산용: 역 이름 → 역 ID
    private val nodeIdByName: Map<String, String> = route.nodes.values.associate { it.name to it.id }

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
        trains: List<Train> = emptyList(),
//        추적 모드: focusKey 가 바뀔 때마다 focusStation 위치로 확대 이동한다
        focusStation: String? = null,
        focusKey: Int = 0,
//        포커스한 역을 화면 가운데보다 위로 올리는 양(dp). 하단 시트가 올라올 때 역이 가려지지 않게 한다
        focusShiftDp: Float = 0f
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
//        열차 파장 관련 변수와 animate 함수
        val ripple = rememberInfiniteTransition(label = "trainRipple")
        val ripplePhase by ripple.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(rippleDurationMs, easing = LinearEasing), RepeatMode.Restart),
            label = "ripplePhase"
        )

        val nodesX = nodes.values.map { it.x }
        val nodesY = nodes.values.map { it.y }
        val midX = (nodesX.min() + nodesX.max()) / 2f
        val midY = (nodesY.min() + nodesY.max()) / 2f

        val halfW = nodesX.max() - midX
        val halfH = nodesY.max() - midY

        //        LocalDensity : 화면 정보를 담음 Compose 객체
        val density = LocalDensity.current.density

        val transformState = rememberTransformableState { zoomChange, panChange, rotationChange ->

            scale = (scale * zoomChange).coerceIn(scaleLimit)

//            여기서 계산해야 매 반영마다 거리가 재계산됨.
            val maxX = halfW * density * scale
            val maxY = halfH * density * scale

            offset = Offset(
                (offset.x + panChange.x).coerceIn(-maxX, maxX),
                (offset.y + panChange.y).coerceIn(-maxY, maxY)
            )
        }

//        추적 모드 포커스: 역 좌표 p 가 화면 가운데
        LaunchedEffect(focusKey) {
            val name = focusStation ?: return@LaunchedEffect
            val node = nodeIdByName[name.substringBefore("(").trim()]?.let { nodes[it] } ?: return@LaunchedEffect
            val startScale = scale
            val startOffset = offset
            val endOffset = Offset(
                -(node.x - midX) * density * focusScale,
                -(node.y - midY) * density * focusScale - focusShiftDp * density
            )
            animate(0f, 1f, animationSpec = tween(focusDurationMs, easing = FastOutSlowInEasing)) { t, _ ->
                scale = startScale + (focusScale - startScale) * t
                offset = startOffset + (endOffset - startOffset) * t
            }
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
                    drawTrains(trains, trainIcon, ripplePhase, textMeasurer)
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

//    열차가 있는 역 ID (괄호가 붙은 역명은 괄호 앞부분만 사용)
    fun trainStationId(train: Train): String? =
        nodeIdByName[train.statnNm.substringBefore("(").trim()]

    fun DrawScope.drawTrains(trains: List<Train>, icon: Painter, phase: Float, textMeasurer: TextMeasurer) {
//        같은 역에 있는 열차는 상태·방향과 상관없이 역 점 위 한 자리에 묶는다. 값 = 그 역의 열차 수
        val groups: Map<Offset, Int> = trains
            .mapNotNull { trainStationId(it) }
            .groupingBy { it }
            .eachCount()
            .mapNotNull { (id, count) -> route.nodes[id]?.let { Offset(it.x, it.y) to count } }
            .toMap()
        val positions = groups.keys

//        1) 파장 먼저 전부: 반 박자 어긋난 원 두 개가 커지면서 점점 투명해진다
        for (p in positions) {
            for (shift in floatArrayOf(0f, 0.5f)) {
                val f = (phase + shift) % 1f
                drawCircle(
                    color = rippleColor.copy(alpha = 0.35f * (1f - f)),
                    radius = trainBadgeRadius + (rippleMaxRadius - trainBadgeRadius) * f,
                    center = p
                )
            }
        }

//        2) 아이콘은 파장 위에
        for (p in positions) {
            drawCircle(Color.White, radius = trainBadgeRadius + 2f, center = p)
            drawCircle(trainColor, radius = trainBadgeRadius, center = p)
            translate(p.x - trainIconSize / 2f, p.y - trainIconSize / 2f) {
                with(icon) {
                    draw(Size(trainIconSize, trainIconSize), colorFilter = ColorFilter.tint(Color.White))
                }
            }
        }

//        3) 2대 이상 겹친 자리는 오른쪽 위에 숫자 배지
        val pxToDp = 1f / density
        for ((p, count) in groups) {
            if (count < 2) continue
            val c = p + Offset(trainBadgeRadius * 0.8f, -trainBadgeRadius * 0.8f)
            drawCircle(Color.White, radius = countBadgeRadius + 1.5f, center = c)
            drawCircle(countBadgeColor, radius = countBadgeRadius, center = c)
            val text = textMeasurer.measure(count.toString(), countTextStyle)
            withTransform({
                translate(c.x, c.y)
                scale(pxToDp, pxToDp, pivot = Offset.Zero)
            }) {
                drawText(text, topLeft = Offset(-text.size.width / 2f, -text.size.height / 2f))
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