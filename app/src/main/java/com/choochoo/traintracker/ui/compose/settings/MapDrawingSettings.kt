package com.choochoo.traintracker.ui.compose.settings

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.data.route.RouteAdapter
import com.choochoo.traintracker.data.route.RouteMap
import com.choochoo.traintracker.ui.tracking.BranchPlatform
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class MapDrawingSettings(
//    안드로이드 기본 context
    val context: Context,
//    노선도 좌표 배율. 역 사이 간격만 넓히고 원·선·글자 크기는 그대로 둔다.
    val mapScale: Float = 3.6f,
//    타원 비율. x·y 축을 다르게 늘려 원을 타원으로 만든다 (둘 다 1.0 = 정원).
//    예: X=1.3, Y=1.0 → 가로로 긴 타원 / X=1.0, Y=1.3 → 세로로 긴 타원
    val ellipseRatioX: Float = 1.3f,
    val ellipseRatioY: Float = 1.0f,
//    팬/줌 배율 설정 변수.
//    기준 노선도(mapScale 2.2)에서 맞춰 둔 값(시작 1배, 0.5 ~ 5배)을 지금 mapScale 에 맞춰 환산한다.
//    → mapScale 을 바꿔도 처음 화면과 확대·축소 범위에서 노선도 전체가 보이는 크기는 그대로다.
//    (mapScale 3.6 이면 시작 약 0.61배, 범위 약 0.31 ~ 3.06배)
    val initialScale: Float = BASE_MAP_SCALE / mapScale,
    val scaleLimit: ClosedFloatingPointRange<Float> =
        (0.5f * BASE_MAP_SCALE / mapScale)..(5.0f * BASE_MAP_SCALE / mapScale),
//    역 탭·검색으로 그 역에 초점을 맞출 때의 확대 배율 (기준 2배를 같은 방식으로 환산, mapScale 3.6 이면 약 1.22배)
    val focusScale: Float = 2.0f * BASE_MAP_SCALE / mapScale,
    val movementLimit: ClosedFloatingPointRange<Float> = -2000.0f..2000.0f,

//    선 크기(lineStroke), 역 크기(nodeRadius), 역 테두리(nodeBorder
    val lineStroke: Float = 7f,
    val nodeRadius: Float = 8f,
    val nodeBorder: Float = 3.5f,

//    역 이름 라벨
    val labelStyle: TextStyle = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF17302A)
    ),
    val labelGap: Float = 8f,

//    열차 아이콘 (남색 배지 + 흰 지하철 아이콘)
    val trainBadgeRadius: Float = 10f,
    val trainIconSize: Float = 13f,
    val trainColor: Color = Color(0xFF173A52),
    val trainMoveDurationMs: Int = 2000,

//    파장 이펙트
    val rippleGreenColor: Color = Color(0xFF00A84D),
    val rippleYellowColor: Color = Color(0xFFFFEA00),
    val rippleRedColor: Color = Color(0xFFFF746C),

//    추적 열차 테두리 설정
    val trackRingColor: Color = Color(0xFF006863),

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
        map.copy(nodes = map.nodes.mapValues { (_, n) ->
            n.copy(x = n.x * mapScale * ellipseRatioX, y = n.y * mapScale * ellipseRatioY)
        })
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

    //    텍스트 측정기. composition 없이 context 로 한 번 만들어 둔다 (열차 수 배지 측정용)
    val textMeasurer: TextMeasurer = TextMeasurer(
        createFontFamilyResolver(context),
        Density(
            context.resources.displayMetrics.density,
            context.resources.configuration.fontScale
        ),
        LayoutDirection.Ltr,
    )

    //    열차 수(2,3,…) 배지 텍스트. 값이 몇 안 되니 측정 결과를 캐시한다
    private val countLabels = mutableMapOf<Int, TextLayoutResult>()
    fun countLabel(count: Int): TextLayoutResult =
        countLabels.getOrPut(count) { textMeasurer.measure(count.toString(), countTextStyle) }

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

    //    열차가 있는 역 ID (괄호가 붙은 역명은 괄호 앞부분만 사용,
    //    "신도림지선" 처럼 분기역의 지선 승강장은 그 역(신도림)으로)
    fun trainStationId(train: Train): String? {
        val platformName: String = train.statnNm.substringBefore("(").trim()
        return nodeIdByName[BranchPlatform.stationOf(platformName)]
    }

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

//            노선도 중심(안쪽)을 향하는 각도
            val toCenter = routeCenter - Offset(node.x, node.y)
            val inwardAngle = atan2(toCenter.y, toCenter.x)
            bestLabelDir(angles, inwardAngle)
        }
    }

    //    연결선 각도들 사이의 빈 틈새(gap) 중, 안쪽(inwardAngle)을 향하고(cos 항)
    //    충분히 넓은(gap 항) 쪽을 골라 라벨 방향 단위 벡터로 돌려준다.
    private fun bestLabelDir(angles: List<Float>, inwardAngle: Float): Offset {
        var bestAngle = 0f
        var bestScore = Float.NEGATIVE_INFINITY
        for (i in angles.indices) {
            val start = angles[i]
            val end = if (i + 1 < angles.size) angles[i + 1] else angles[0] + 2 * PI.toFloat()
            val gap = end - start
            val mid = start + gap / 2
            val score = cos(mid - inwardAngle) + 0.2f * gap
            if (score > bestScore) {
                bestScore = score
                bestAngle = mid
            }
        }
        return Offset(cos(bestAngle), sin(bestAngle))
    }

    companion object {
//        확대 범위를 처음 맞춘 때의 노선도 배율 (initialScale · scaleLimit 환산 기준)
        const val BASE_MAP_SCALE: Float = 2.2f
    }
}