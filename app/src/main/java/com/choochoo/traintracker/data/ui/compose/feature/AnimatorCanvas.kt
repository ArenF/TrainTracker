package com.choochoo.traintracker.data.ui.compose.feature

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.drawText
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.data.ui.compose.settings.MapDrawingSettings

/*
    애니메이션 기능 분리.
    열차 파장(ripple) 이펙트에 쓰이는 0f..1f 반복 위상 값을 만들어 준다.
*/
class AnimatorCanvas(
    private val settings: MapDrawingSettings,
) {
    private val rippleDurationMs = settings.rippleDurationMs

//    파장 위상: rippleDurationMs 주기로 0f → 1f 를 무한 반복한다
//    값(Float)이 아니라 State 를 담아 돌려주므로, 읽는 쪽(Canvas 그리기 블록)에서만 다시 그려진다
    @Composable
    fun rememberRipplePhase(): RipplePhase {
        val transition = rememberInfiniteTransition(label = "mapRipple")
        val spec = infiniteRepeatable<Float>(
            tween(
                durationMillis = rippleDurationMs,
                easing = LinearEasing
            ),
            RepeatMode.Restart
        )
        val train = transition.animateFloat(0f, 1f, spec, label = "trainPhase")
        val arrival = transition.animateFloat(0f, 1f, spec, label = "arrivalPhase")
        return remember { RipplePhase(train, arrival) }
    }

    /*
        열차 레이어. BackgroundCanvas.Background 와 같은 꼴 — 배경 위에 겹치는 Canvas 로,
        같은 density·중심 보정 변환 안에서 drawTrains 를 그린다. 팬/줌은 바깥 Box 의 graphicsLayer 가 함께 적용한다.
    */
    @Composable
    fun Trains(
        density: Float,
        trains: List<Train>,
        phase: Float,
        modifier: Modifier = Modifier,
    ) {
        val icon = rememberVectorPainter(Icons.Filled.DirectionsSubway)
        Canvas(
            modifier = modifier.fillMaxSize()
        ) {
            val midX = settings.routeCenter.x
            val midY = settings.routeCenter.y
            val center = Offset(size.width / 2f, size.height / 2f)
            scale(density, pivot = Offset.Zero) {
                translate(
                    left = center.x / density - midX,
                    top = center.y / density - midY
                ) {
                    drawTrains(trains, phase, icon)
                }
            }
        }
    }

    /*
        열차 마커 그리기. drawNodes 와 같은 꼴 — settings 는 멤버에서 바로 쓰고,
        호출마다 바뀌는 값(열차 목록·파장 위상·아이콘)만 매개변수로 받는다.
        같은 역의 열차는 역 점 위 한 자리에 묶고, 2대 이상이면 숫자 배지를 올린다.
    */
    fun DrawScope.drawTrains(trains: List<Train>, phase: Float, icon: Painter) {
//        같은 역에 있는 열차는 상태·방향과 상관없이 역 점 위 한 자리에 묶는다. 값 = 그 역의 열차 수
        val groups: Map<Offset, Int> = trains
            .mapNotNull { settings.trainStationId(it) }
            .groupingBy { it }
            .eachCount()
            .mapNotNull { (id, count) -> settings.route.nodes[id]?.let { Offset(it.x, it.y) to count } }
            .toMap()

        for ((pos, count) in groups) {
//            1) 파장: 반 박자 어긋난 원 두 개가 커지며 투명해진다
            for (shift in floatArrayOf(0f, 0.5f)) {
                val phaseRound = (phase + shift) % 1f
                drawCircle(
                    color = settings.rippleColor.copy(alpha = 0.35f * (1f - phaseRound)),
                    radius = settings.trainBadgeRadius + (settings.rippleMaxRadius - settings.trainBadgeRadius) * phaseRound,
                    center = pos
                )
            }

//            2) 아이콘 배지: 흰 테두리원 + 남색원 + 흰 지하철 아이콘
            drawCircle(Color.White, radius = settings.trainBadgeRadius + 2f, center = pos)
            drawCircle(settings.trainColor, radius = settings.trainBadgeRadius, center = pos)
            val s = settings.trainIconSize
            translate(pos.x - s / 2f, pos.y - s / 2f) {
                with(icon) { draw(Size(s, s), colorFilter = ColorFilter.tint(Color.White)) }
            }

//            3) 2대 이상 겹친 자리는 오른쪽 위에 숫자 배지
            if (count >= 2) {
                val c = pos + Offset(settings.trainBadgeRadius * 0.8f, -settings.trainBadgeRadius * 0.8f)
                drawCircle(Color.White, radius = settings.countBadgeRadius + 1.5f, center = c)
                drawCircle(settings.countBadgeColor, radius = settings.countBadgeRadius, center = c)
//                글자는 px 로 측정되므로 1/density 로 되돌려 그린다
                val text = settings.countLabel(count)
                val pxToDp = 1f / density
                withTransform({
                    translate(c.x, c.y)
                    scale(pxToDp, pxToDp, pivot = Offset.Zero)
                }) {
                    drawText(text, topLeft = Offset(-text.size.width / 2f, -text.size.height / 2f))
                }
            }
        }
    }
}

// Stable 객체
// 안의 값은 계속 바뀌지만 State 를 통해 Compose 가 추적하므로, 같은 인스턴스는 안정적으로 취급된다.
@Stable
class RipplePhase(
    private val train: State<Float>,
    private val arrival: State<Float>
) {
//    두 phase 값을 하나로 묶기 train과 arrival
    val trainPhase get() = train.value
    val arrivalPhase get() = arrival.value
}
