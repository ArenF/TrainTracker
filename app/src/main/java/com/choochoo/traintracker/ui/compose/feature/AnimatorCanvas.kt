package com.choochoo.traintracker.ui.compose.feature

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.drawText
import androidx.compose.ui.tooling.preview.Preview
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
        density: Float,
        trains: List<Train>,
        phase: Float,
        modifier: Modifier = Modifier,
    ) {
        val icon = rememberVectorPainter(Icons.Filled.DirectionsSubway)

//        위치·방향·묶기 계산은 열차 목록이 바뀔 때(30초마다)만 한다.
//        파장 애니메이션 때문에 Canvas 는 매 프레임 다시 그려지므로, 그리기 안에서 계산하지 않는다.
//        TODO: 추적 모드를 연결하면 추적 열차 번호·목표 역을 넘겨 링·빨간 파장을 켠다
        val badges: List<TrainBadgeData> = remember(trains) {
            placer.place(
                trains = trains,
                trackedTrainNo = null,
                targetStation = null,
            )
        }

        Canvas(
            modifier = modifier.fillMaxSize()
        ) {
            with(calc) {
                inMapSpace(density) {
                    drawTrains(
                        badges = badges,
                        phase = phase,
                        icon = icon
                    )
                }
            }
        }
    }

    /*
        미리보기용: 지도 없이 배지 목록만 바로 그린다.
        inMapSpace 처럼 density 배로 키워서, 좌표를 dp 로 주면 실제 지도와 같은 크기로 보인다.
    */
    @Composable
    fun Badges(
        badges: List<TrainBadgeData>,
        phase: Float,
        modifier: Modifier = Modifier,
    ) {
        val icon = rememberVectorPainter(Icons.Filled.DirectionsSubway)
        Canvas(modifier = modifier) {
            scale(density, pivot = Offset.Zero) {
                badges.forEach { badge ->
                    drawTrainBadge(
                        data = badge,
                        phase = phase,
                        icon = icon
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
        for (badge in badges) {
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
        )

        drawBadge(
            pos = data.position,
            icon = icon
        )
        drawArrow(
            pos = data.position,
            head = data.heading
        )

        if (data.isTracked) drawTrackRing(data.position)
        if (data.count > 1) drawCountBadge(data.position, data.count)
    }

    private fun DrawScope.drawRipple(
        pos: Offset,
        phase: Float,
        color: Color
    ) {
        for (shift in floatArrayOf(0f, 0.5f)) {
            val phaseRound = (phase + shift) % 1f
            drawCircle(
                color = color.copy(alpha = 0.35f * (1f - phaseRound)),
                radius = settings.trainBadgeRadius + (settings.rippleMaxRadius - settings.trainBadgeRadius) * phaseRound,
                center = pos
            )
        }
    }

    private fun DrawScope.drawBadge(
        pos: Offset,
        icon: Painter,
    ) {
//        아이콘 배지: 흰 테두리원 + 남색원 + 흰 지하철 아이콘
        drawCircle(Color.White, radius = settings.trainBadgeRadius + 2f, center = pos)
        drawCircle(settings.trainColor, radius = settings.trainBadgeRadius, center = pos)
        val s = settings.trainIconSize
        translate(pos.x - s / 2f, pos.y - s / 2f) {
            with(icon) { draw(Size(s, s), colorFilter = ColorFilter.tint(Color.White)) }
        }
    }

    private fun DrawScope.drawArrow(
        pos: Offset,
        head: Offset
    ) {
        if (head == Offset.Zero) return

        val radius = settings.trainBadgeRadius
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
            color = settings.trainColor
        )
    }

    private fun DrawScope.drawTrackRing(pos: Offset) {
        val ringRadius = settings.trainBadgeRadius + 9.0f

        drawCircle(
            color = Color.White,
            radius = ringRadius,
            center = pos,
            style = Stroke(width = 4.5f)
        )
        drawCircle(
            color = settings.trackRingColor,
            radius = ringRadius,
            center = pos,
            style = Stroke(width = 2.5f)
        )
    }

    private fun DrawScope.drawCountBadge(
        pos: Offset,
        count: Int
    ) {
        if (count >= 2) {
            val centerOffset = pos + Offset(settings.trainBadgeRadius * 0.8f, -settings.trainBadgeRadius * 0.8f)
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

// ---------------- 프리뷰: 열차 배지 상태별 ----------------
//  좌표는 dp. 가로선이 노선, 첫 줄의 역은 x = 60 / 180 / 300.
//  오른쪽(→)으로 가는 열차는 선 아래, 왼쪽(←)으로 가는 열차는 선 위로 비켜 그린다 (TrainPlacer 의 LANE_GAP = 12).

private const val LINE_Y: Float = 70.0f
private const val PREVIEW_LANE: Float = 12.0f
private val PREVIEW_STATIONS: List<Float> = listOf(60.0f, 180.0f, 300.0f)

//  세 번째 줄: 같은 역에 양방향 열차가 둘 다 도착한 경우. 비켜 그리는 간격별로 비교
//  왼쪽 역(x = 100): ±6  /  오른쪽 역(x = 260): ±12
private const val BOTH_Y: Float = LINE_Y + 140.0f
private val BOTH_STATIONS: List<Float> = listOf(100.0f, 260.0f)

private val RIGHT = Offset(x = 1.0f, y = 0.0f)
private val LEFT = Offset(x = -1.0f, y = 0.0f)
private val PREVIEW_LINE_COLOR = Color(0xFF00A84D)

//  미리보기용 배지 하나 (개수 · 추적 여부는 기본값 1 · false)
private fun previewBadge(
    x: Float,
    y: Float,
    heading: Offset,
    status: TrainStatus,
    count: Int = 1,
    isTracked: Boolean = false,
    isAtTarget: Boolean = false,
): TrainBadgeData = TrainBadgeData(
    position = Offset(x = x, y = y),
    heading = heading,
    status = status,
    count = count,
    isTracked = isTracked,
    isAtTarget = isAtTarget,
)

private val previewBadges: List<TrainBadgeData> = listOf(
//    → 방향 (선 아래)
//    도착: 초록 파장
    previewBadge(x = 60.0f, y = LINE_Y + PREVIEW_LANE, heading = RIGHT, status = TrainStatus.ARRIVED),
//    출발(+0.2): 노랑 파장
    previewBadge(x = 204.0f, y = LINE_Y + PREVIEW_LANE, heading = RIGHT, status = TrainStatus.DEPARTED),
//    진입(-0.2)
    previewBadge(x = 276.0f, y = LINE_Y + PREVIEW_LANE, heading = RIGHT, status = TrainStatus.ENTERING),

//    ← 방향 (선 위)
//    전역출발(-0.5)
    previewBadge(x = 120.0f, y = LINE_Y - PREVIEW_LANE, heading = LEFT, status = TrainStatus.PREVIOUS_STATION_DEPARTED),
//    같은 자리 2대: 숫자 배지
    previewBadge(x = 180.0f, y = LINE_Y - PREVIEW_LANE, heading = LEFT, status = TrainStatus.ARRIVED, count = 2),
//    추적 열차가 목표 역 도착: 빨간 파장 + 링
    previewBadge(x = 300.0f, y = LINE_Y - PREVIEW_LANE, heading = LEFT, status = TrainStatus.ARRIVED, isTracked = true, isAtTarget = true),

//    두 번째 줄: 추적 중이지만 목표 역이 아님 (링만), 방향 모름 (화살표 없음)
    previewBadge(x = 120.0f, y = LINE_Y + 70.0f, heading = RIGHT, status = TrainStatus.DEPARTED, isTracked = true),
    previewBadge(x = 240.0f, y = LINE_Y + 70.0f, heading = Offset.Zero, status = TrainStatus.ARRIVED),

//    세 번째 줄: 같은 역 양방향 동시 도착 (→ 는 선 아래, ← 는 선 위)
    previewBadge(x = 100.0f, y = BOTH_Y + 6.0f, heading = RIGHT, status = TrainStatus.ARRIVED),
    previewBadge(x = 100.0f, y = BOTH_Y - 6.0f, heading = LEFT, status = TrainStatus.ARRIVED),
    previewBadge(x = 260.0f, y = BOTH_Y + 12.0f, heading = RIGHT, status = TrainStatus.ARRIVED),
    previewBadge(x = 260.0f, y = BOTH_Y - 12.0f, heading = LEFT, status = TrainStatus.ARRIVED),
)

//  미리보기용 역 점 (흰 바탕 + 초록 테두리)
private fun DrawScope.drawPreviewStation(center: Offset) {
    drawCircle(
        color = Color.White,
        radius = 8.0f,
        center = center
    )
    drawCircle(
        color = PREVIEW_LINE_COLOR,
        radius = 8.0f,
        center = center,
        style = Stroke(width = 3.5f)
    )
}

@Composable
private fun BadgePreviewContent(phase: Float) {
    val context = LocalContext.current
    val animator = remember { AnimatorCanvas(MapDrawingSettings(context)) }

    Box(modifier = Modifier.fillMaxSize()) {
//        노선과 역 (배경 대신 간단히)
        Canvas(modifier = Modifier.fillMaxSize()) {
            scale(scale = density, pivot = Offset.Zero) {
                for (lineY in listOf(LINE_Y, LINE_Y + 70.0f, BOTH_Y)) {
                    drawLine(
                        color = PREVIEW_LINE_COLOR,
                        start = Offset(x = 20.0f, y = lineY),
                        end = Offset(x = 340.0f, y = lineY),
                        strokeWidth = 7.0f,
                        cap = StrokeCap.Round
                    )
                }
                PREVIEW_STATIONS.forEach { stationX ->
                    drawPreviewStation(center = Offset(x = stationX, y = LINE_Y))
                }
                BOTH_STATIONS.forEach { stationX ->
                    drawPreviewStation(center = Offset(x = stationX, y = BOTH_Y))
                }
            }
        }

        animator.Badges(
            badges = previewBadges,
            phase = phase,
            modifier = Modifier.fillMaxSize()
        )
    }
}

//  정지 화면: 파장이 보이도록 위상을 고정
@Preview(name = "열차 배지 (정지)", widthDp = 360, heightDp = 250, showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun TrainBadgePreview() {
    BadgePreviewContent(phase = 0.4f)
}

//  움직이는 화면: Preview 의 Interactive(▶) 모드에서 파장이 실제처럼 움직인다
@Preview(name = "열차 배지 (애니메이션)", widthDp = 360, heightDp = 250, showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun TrainBadgeAnimatedPreview() {
    val context = LocalContext.current
    val animator = remember { AnimatorCanvas(MapDrawingSettings(context)) }
    BadgePreviewContent(phase = animator.rememberRipplePhase().trainPhase)
}
