package com.choochoo.traintracker.data.ui.compose.settings

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.data.route.RouteAdapter
import com.choochoo.traintracker.data.route.RouteMap
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class MapDrawingSettings(
//    안드로이드 기본 context
    val context: Context,
//    노선도 좌표 배율. 역 사이 간격만 넓히고 원·선·글자 크기는 그대로 둔다.
    val mapScale: Float = 2.2f,
//    팬/줌 배율 설정 변수
    val scaleLimit: ClosedFloatingPointRange<Float> = 0.5f..5.0f,
    val movementLimit: ClosedFloatingPointRange<Float> = -2000.0f..2000.0f,

//    선 크기(lineStroke), 역 크기(nodeRadius), 역 테두리(nodeBorder
    val lineStroke: Float = 7f,
    val nodeRadius: Float = 8f,
    val nodeBorder: Float = 3.5f,

//    역 이름 라벨
    val labelStyle: TextStyle = TextStyle(
        fontSize = 8.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF17302A)
    ),
    val labelGap: Float = 2f,

//    열차 아이콘 (남색 배지 + 흰 지하철 아이콘)
    val trainBadgeRadius: Float = 10f,
    val trainIconSize: Float = 13f,
    val trainColor: Color = Color(0xFF173A52),

//    파장 이펙트
    val rippleColor: Color = Color(0xFF00A84D),

//    같은 역에 있는 열차 수 배지
    val countBadgeRadius: Float = 6f,
    val countBadgeColor: Color = Color(0xFFE5484D),
    val countTextStyle: TextStyle = TextStyle(
        fontSize = 7.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White
    ),
    val rippleMaxRadius: Float = 26f,

    val rippleDurationMs: Int = 1600,

) {
    val route: RouteMap = RouteAdapter().load(context).let { map ->
        map.copy(nodes = map.nodes.mapValues { (_, n) -> n.copy(x = n.x * mapScale, y = n.y * mapScale) })
    }
    //    본선 역 이름 (간선 순서 = 외선 진행 방향, 시청 → 을지로입구 → …)
    val ringStationNames: List<String> = route.lines.maxBy { it.edges.size }.edges
        .mapNotNull { route.nodes[it.first]?.name }

    //    열차 위치 계산용: 역 이름 → 역 ID
    val nodeIdByName: Map<String, String> = route.nodes.values.associate { it.name to it.id }

    //    노드 ID별 노선 컬러 매핑 (route 기준이라 한 번만 계산)
    val colorMap: Map<String, Color> = buildMap {
        route.lines.forEach { ln ->
            ln.edges.flatMap { setOf(it.first, it.second) }.forEach { ed -> put(ed, ln.color) }
        }
    }

    //    노선도 전체 경계 (한 번만 계산해 팬/줌·화면 계산에서 재사용)
    val routeCenter: Offset = run {
        val xs = route.nodes.values.map { it.x }
        val ys = route.nodes.values.map { it.y }
        Offset((xs.min() + xs.max()) / 2f, (ys.min() + ys.max()) / 2f)
    }
    val routeHalfExtent: Offset = Offset(
        route.nodes.values.maxOf { it.x } - routeCenter.x,
        route.nodes.values.maxOf { it.y } - routeCenter.y,
    )

    //    열차가 있는 역 ID (괄호가 붙은 역명은 괄호 앞부분만 사용)
    fun trainStationId(train: Train): String? =
        nodeIdByName[train.statnNm.substringBefore("(").trim()]

    val labelDirs = computeLabelDirs()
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
}