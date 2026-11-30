package com.choochoo.traintracker.ui.compose.feature

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.drawText
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.data.model.TrainStatus
import com.choochoo.traintracker.ui.compose.etc.DisplayCalc
import com.choochoo.traintracker.ui.compose.etc.TrainPlacer
import com.choochoo.traintracker.ui.compose.settings.MapDrawingSettings

/*
    애니메이션 기능 분리.
    열차 파장(ripple) 이펙트에 쓰이는 0f..1f 반복 위상 값을 만들어 준다.
*/
class AnimatorCanvas(
    private val settings: MapDrawingSettings,
) {
    private val rippleDurationMs = settings.rippleDurationMs
    private val calc = DisplayCalc(settings)
//    열차를 어디에 어느 방향으로 놓을지 계산 (상태 오프셋 · 방향 · 비켜 그리기 · 묶기)
    private val placer = TrainPlacer(settings)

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
        trains: List<Train>,
        density: Float,
        phase: Float,
        modifier: Modifier = Modifier,
        trackedTrainNo: String? = null,
        targetStation: String? = null
    ) {
        val icon = rememberVectorPainter(Icons.Filled.DirectionsSubway)

//        위치·방향·묶기 계산은 열차 목록이 바뀔 때(30초마다)만 한다.
//        파장 애니메이션 때문에 Canvas 는 매 프레임 다시 그려지므로, 그리기 안에서 계산하지 않는다.
        val badges: List<TrainBadgeData> = remember(trains, trackedTrainNo, targetStation) {
            placer.place(
                trains = trains,
                trackedTrainNo = trackedTrainNo,
                targetStation = targetStation,
            )
        }

        val movingBadges: List<TrainBadgeData> by rememberBadgesMove(badges)

        Canvas(
            modifier = modifier.fillMaxSize()
        ) {
            with(calc) {
                inMapSpace(density) {
                    drawTrains(
                        badges = movingBadges,
                        phase = phase,
                        icon = icon
                    )
                }
            }
        }
    }

    @Composable
    fun rememberBadgesMove(
        badges: List<TrainBadgeData>
    ): State<List<TrainBadgeData>> {
        val track: MoveTrack = remember { MoveTrack() }

        val progress: Animatable<Float, AnimationVector1D> = remember(badges) {
            track.retarget(badges)
        }

        LaunchedEffect(progress) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = settings.trainMoveDurationMs,
                    easing = FastOutSlowInEasing
                )
            )
        }

        return remember(badges) {
            derivedStateOf {
                val fraction: Float = progress.value
                badges.map { badge ->
                    badge.copy(
                        position = MoveTrack.positionAt(
                            badge = badge,
                            from = track.from,
                            fraction = fraction
                        )
                    )
                }
            }
        }
    }

    /*
        열차 마커 그리기. drawNodes 와 같은 꼴 — settings 는 멤버에서 바로 쓰고,
        호출마다 바뀌는 값(열차 목록·파장 위상·아이콘)만 매개변수로 받는다.
        위치·방향·묶기는 TrainPlacer 가 계산하고(Trains 에서 remember), 여기서는 그 결과를 그리기만 한다.
    */
    fun DrawScope.drawTrains(badges: List<TrainBadgeData>, phase: Float, icon: Painter) {
//        badges.sortedBy { it -> it.isTracked } - 추적 열차를 맨 위로 정렬.
//        sortedBy 는 기본 ascending(오름차순)
        for (badge in badges.sortedBy { badge -> badge.isTracked }) {
            drawTrainBadge(
                data = badge,
                phase = phase,
                icon = icon
            )
        }
    }

    private fun DrawScope.drawTrainBadge(
        data: TrainBadgeData,
        phase: Float,
        icon: Painter
    ) {

        val trackedScale = if (data.isTracked) settings.trackedBadgeScale else 1.0f
        val radius: Float = settings.trainBadgeRadius * trackedScale
        val badgeColor: Color = if (data.isTracked) settings.trackedTrainColor else settings.trainColor

//        추적 중이고, 목표 역에 위치해 있고, 진입(ENTERING) 중 또는 도착(ARRIVED) 중이면 급한 상황
        val hurry = (data.isTracked) &&
                (data.isAtTarget) &&
                (data.status == TrainStatus.ENTERING || data.status == TrainStatus.ARRIVED)

        val rippleColor: Color = when {
            hurry -> settings.rippleRedColor
            data.status == TrainStatus.ARRIVED -> settings.rippleGreenColor
            data.status == TrainStatus.DEPARTED -> settings.rippleYellowColor
            else -> settings.rippleGreenColor
        }
        drawRipple(
            pos = data.position,
            phase = if (hurry) (phase * 2) % 1f else phase,
            color = rippleColor,
            radius = radius,
            maxRadius = settings.rippleMaxRadius * trackedScale
        )

        drawBadge(
            pos = data.position,
            icon = icon,
            radius = radius,
            color = badgeColor,
            iconSize = settings.trainIconSize * trackedScale
        )
        drawArrow(
            pos = data.position,
            head = data.heading,
            radius = radius,
            color = badgeColor
        )

        if (data.count > 1) drawCountBadge(data.position, data.count, radius)
    }

    private fun DrawScope.drawRipple(
        pos: Offset,
        phase: Float,
        color: Color,
        radius: Float,
        maxRadius: Float
    ) {
        for (shift in floatArrayOf(0f, 0.5f)) {
            val phaseRound = (phase + shift) % 1f
            drawCircle(
                color = color.copy(alpha = 0.35f * (1f - phaseRound)),
                radius = radius + (maxRadius - radius) * phaseRound,
                center = pos
            )
        }
    }

    private fun DrawScope.drawBadge(
        pos: Offset,
        icon: Painter,
        radius: Float,
        color: Color,
        iconSize: Float
    ) {
//        아이콘 배지: 흰 테두리원 + 배지색 원(일반 남색 · 추적 보라) + 흰 지하철 아이콘
        drawCircle(Color.White, radius = radius + 2f, center = pos)
        drawCircle(color, radius = radius, center = pos)

        //        (VectorPainter 는 마지막에 그린 크기를 저장해 재사용하므로, 크기를 바꿔 그리면 다른 배지 아이콘까지 커진다)
        val baseSize: Float = settings.trainIconSize
        scale(scale = iconSize / baseSize, pivot = pos) {
            translate(pos.x - baseSize / 2f, pos.y - baseSize / 2f) {
                with(icon) { draw(Size(baseSize, baseSize), colorFilter = ColorFilter.tint(Color.White)) }
            }
        }
    }

    private fun DrawScope.drawArrow(
        pos: Offset,
        head: Offset,
        radius: Float,
        color: Color
    ) {
        if (head == Offset.Zero) return

        val side = Offset(-head.y, head.x) //진행 방향에 수직이 되도록
        val arrowDirection = pos + head * (radius + 7.0f)
        val base = pos + head * (radius + 1.0f)
        val halfWidth = 4.5f

        val arrow = Path().apply {
//            삼각형 만들기
            moveTo(arrowDirection.x, arrowDirection.y)
            lineTo(base.x + (side.x * halfWidth), base.y + (side.y * halfWidth))
            lineTo(base.x - (side.x * halfWidth), base.y - (side.y * halfWidth))
            close()
        }

        drawPath(
            path = arrow,
            color = Color.White,
            style = Stroke(
                width = 2.5f,
                join = StrokeJoin.Round
            )
        )
        drawPath(
            path = arrow,
            color = color
        )
    }

    private fun DrawScope.drawCountBadge(
        pos: Offset,
        count: Int,
        radius: Float
    ) {
        if (count >= 2) {
            val centerOffset = pos + Offset(radius * 0.8f, -radius * 0.8f)
            drawCircle(Color.White, radius = settings.countBadgeRadius + 1.5f, center = centerOffset)
            drawCircle(settings.countBadgeColor, radius = settings.countBadgeRadius, center = centerOffset)

//                글자는 px 로 측정되므로 1/density 로 되돌려 그린다
            val text = settings.countLabel(count)
            val pxToDp = 1f / density
            withTransform({
                translate(
                    left = centerOffset.x,
                    top = centerOffset.y
                )
                scale(
                    scaleX = pxToDp,
                    scaleY = pxToDp,
                    pivot = Offset.Zero
                )
            }) {
                drawText(
                    textLayoutResult = text,
                    topLeft = Offset(
                        x = -text.size.width / 2f,
                        y = -text.size.height / 2f
                    )
                )
            }
        }
    }
}

data class TrainBadgeData(
    val id: String,
    val position: Offset,
    val heading: Offset,
    val status: TrainStatus,
    val count: Int,
    val isTracked: Boolean,
    val isAtTarget: Boolean
)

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

private class MoveTrack {

//    목표 데이터 & 애니메이션 진행률
    private var target: List<TrainBadgeData> = emptyList()
    private var progress: Animatable<Float, AnimationVector1D> = Animatable(1f)

//    열차를 따로 저장하는 방식
    var from:Map<String, Offset> = emptyMap()

//    재갱신된 데이터로 최신화.
    fun retarget(badges: List<TrainBadgeData>): Animatable<Float, AnimationVector1D> {
        val fraction: Float = progress.value
        from = target.associate { badge -> badge.id to positionAt(badge, from, fraction) }
        target = badges
        progress = Animatable(0f)
        return progress
    }

    companion object {
        //    갱신되면 위치, 목표 위치 이대로.
        fun positionAt(
            badge: TrainBadgeData,
            from: Map<String, Offset>,
            fraction: Float
        ): Offset {
            val start: Offset = from[badge.id] ?: return badge.position
            return lerp(
                start = start,
                stop = badge.position,
                fraction = fraction
            )
        }
    }

}
