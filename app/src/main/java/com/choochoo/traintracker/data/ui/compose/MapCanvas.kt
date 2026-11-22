package com.choochoo.traintracker.data.ui.compose

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import com.choochoo.traintracker.data.model.Train
import androidx.compose.ui.platform.LocalDensity
import com.choochoo.traintracker.R
import com.choochoo.traintracker.data.ui.SCREEN
import com.choochoo.traintracker.data.ui.ScreenMananger
import com.choochoo.traintracker.data.ui.compose.settings.MapAnimator
import com.choochoo.traintracker.data.ui.compose.settings.MapDrawingSettings
import com.choochoo.traintracker.data.ui.sheet.StationDetailSheet

/*
    데이터를 2가지로 분리.
    1. 초기 드로잉 값을 데이터 클래스로 묶기 → MapDrawingSettings
    2. 애니메이션 기능을 MapAnimator로 분리
*/

class MapCanvas(
    val context: Context
) {

    private val drawingSettings: MapDrawingSettings = MapDrawingSettings(context)
    private val mapAnimator: MapAnimator = MapAnimator(drawingSettings)

    @Composable
    fun SubwayMap(
        modifier: Modifier = Modifier,
        trains: List<Train> = emptyList(),
    ) {

        val (nodes, lines) = drawingSettings.route

//        이동 및 줌 환경 구현을 위한 변수.
//        offset = 이동 Position, scale = 확대 비율.
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        val textMeasurer = rememberTextMeasurer(cacheSize = 64)
        val trainIcon = rememberVectorPainter(Icons.Filled.DirectionsSubway)
//        열차 파장 위상 (애니메이션 기능은 MapAnimator 담당)
        val trainPhase = mapAnimator.rememberRipplePhase(label = "trainPhase")
        val arrivalPhase = mapAnimator.rememberRipplePhase(label = "arrivalPhase")

//        노선도 경계·중심은 route 기준 상수라 MapDrawingSettings 에서 가져온다
        val midX = drawingSettings.routeCenter.x
        val midY = drawingSettings.routeCenter.y
        val halfW = drawingSettings.routeHalfExtent.x
        val halfH = drawingSettings.routeHalfExtent.y

        //        LocalDensity : 화면 정보를 담음 Compose 객체
        val density = LocalDensity.current.density

        val transformState = rememberTransformableState { zoomChange, panChange, _ ->

            scale = (scale * zoomChange).coerceIn(drawingSettings.scaleLimit)

//            여기서 계산해야 매 반영마다 거리가 재계산됨.
            val maxX = halfW * density * scale
            val maxY = halfH * density * scale

            offset = Offset(
                (offset.x + panChange.x).coerceIn(-maxX, maxX),
                (offset.y + panChange.y).coerceIn(-maxY, maxY)
            )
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
                .pointerInput(Unit) {
                    detectTapGestures { tapOffset ->
//                        dp -> px 공식
//                        node에 기록된 값들이 dp가 아닌 px로 기록되어 있음.
//                        TODO: 추후에 calc 관련 클래스 제작하여 통합 처리할 것.
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val mapPoint = Offset(
                            (tapOffset.x - center.x) / density + midX,
                            (tapOffset.y - center.y) / density + midY
                        )

                        val chosen = nodes.values.reversed().find { it ->
                            val nodeOffset = Offset(it.x, it.y)
                            (mapPoint - nodeOffset).getDistance() <= (drawingSettings.nodeRadius * 1.5)
                        }

                        if (chosen == null) return@detectTapGestures

                        val fm = (context as? androidx.appcompat.app.AppCompatActivity)?.supportFragmentManager
                            ?: return@detectTapGestures
                        StationDetailSheet.show(fm, chosen.name)
                    }
                }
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
                        colorMap = drawingSettings.colorMap,
                        textMeasurer = textMeasurer
                    )
                    drawTrains(trains, trainIcon, trainPhase, textMeasurer)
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
                radius = drawingSettings.nodeRadius,
                center = Offset(x, y)
            )
//            내원
            drawCircle(
                color = Color.White,
                radius = drawingSettings.nodeRadius - drawingSettings.nodeBorder,
                center = Offset(x, y)
            )

//            역 이름: labelDirs 방향으로 원 바깥에 둔다. 글자는 px 로 측정되므로 1/density 로 되돌려 그린다.
            val dir = drawingSettings.labelDirs[id] ?: Offset(0f, 1f)
            val anchor = Offset(x, y) + dir * (drawingSettings.nodeRadius + drawingSettings.labelGap)
            val label = textMeasurer.measure(name, drawingSettings.labelStyle)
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

    fun DrawScope.drawTrains(trains: List<Train>, icon: Painter, phase: Float, textMeasurer: TextMeasurer) {
//        같은 역에 있는 열차는 상태·방향과 상관없이 역 점 위 한 자리에 묶는다. 값 = 그 역의 열차 수
        val groups: Map<Offset, Int> = trains
            .mapNotNull { drawingSettings.trainStationId(it) }
            .groupingBy { it }
            .eachCount()
            .mapNotNull { (id, count) -> drawingSettings.route.nodes[id]?.let { Offset(it.x, it.y) to count } }
            .toMap()
        val positions = groups.keys

//        1) 파장 먼저 전부: 반 박자 어긋난 원 두 개가 커지면서 점점 투명해진다
        for (p in positions) {
            for (shift in floatArrayOf(0f, 0.5f)) {
                val f = (phase + shift) % 1f
                drawCircle(
                    color = drawingSettings.rippleColor.copy(alpha = 0.35f * (1f - f)),
                    radius = drawingSettings.trainBadgeRadius + (drawingSettings.rippleMaxRadius - drawingSettings.trainBadgeRadius) * f,
                    center = p
                )
            }
        }

//        2) 아이콘은 파장 위에
        for (p in positions) {
            drawCircle(Color.White, radius = drawingSettings.trainBadgeRadius + 2f, center = p)
            drawCircle(drawingSettings.trainColor, radius = drawingSettings.trainBadgeRadius, center = p)
            translate(p.x - drawingSettings.trainIconSize / 2f, p.y - drawingSettings.trainIconSize / 2f) {
                with(icon) {
                    draw(Size(drawingSettings.trainIconSize, drawingSettings.trainIconSize), colorFilter = ColorFilter.tint(Color.White))
                }
            }
        }

//        3) 2대 이상 겹친 자리는 오른쪽 위에 숫자 배지
        val pxToDp = 1f / density
        for ((p, count) in groups) {
            if (count < 2) continue
            val c = p + Offset(drawingSettings.trainBadgeRadius * 0.8f, -drawingSettings.trainBadgeRadius * 0.8f)
            drawCircle(Color.White, radius = drawingSettings.countBadgeRadius + 1.5f, center = c)
            drawCircle(drawingSettings.countBadgeColor, radius = drawingSettings.countBadgeRadius, center = c)
            val text = textMeasurer.measure(count.toString(), drawingSettings.countTextStyle)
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
                        strokeWidth = drawingSettings.lineStroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
