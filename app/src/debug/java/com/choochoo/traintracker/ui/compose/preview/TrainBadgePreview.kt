package com.choochoo.traintracker.ui.compose.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.choochoo.traintracker.data.model.TrainStatus
import com.choochoo.traintracker.ui.compose.feature.AnimatorCanvas
import com.choochoo.traintracker.ui.compose.feature.TrainBadgeData
import com.choochoo.traintracker.ui.compose.settings.MapDrawingSettings
import com.choochoo.traintracker.ui.tracking.offsetFromStation
import kotlinx.coroutines.delay

/*
    열차 배지 미리보기 (debug 빌드 전용 — src/debug 라서 release 에는 들어가지 않는다).
    지도 없이 가로선 하나에 역 점을 찍고, AnimatorCanvas.drawTrains 로 배지를 그린다.
    좌표는 dp. 실제 지도(inMapSpace)처럼 density 배로 키워서 같은 크기로 보이게 한다.

    - 열차 배지 (정지)        : 상태별 모양 한눈에 보기 (파장 위상 고정)
    - 열차 배지 (애니메이션)  : 파장이 실제처럼 움직임 (Interactive ▶ 모드)
    - 열차 이동 (데모)        : 2.5초마다 상태를 바꿔 이동 애니메이션 확인 (Interactive ▶ 모드)
*/

private const val LINE_Y: Float = 70.0f
private const val PREVIEW_LANE: Float = 12.0f
private val PREVIEW_STATIONS: List<Float> = listOf(60.0f, 180.0f, 300.0f)

//  세 번째 줄: 같은 역에 양방향 열차가 둘 다 도착한 경우 (왼쪽 ±6, 오른쪽 ±12 비교)
private const val BOTH_Y: Float = LINE_Y + 140.0f
private val BOTH_STATIONS: List<Float> = listOf(100.0f, 260.0f)

private val RIGHT = Offset(x = 1.0f, y = 0.0f)
private val LEFT = Offset(x = -1.0f, y = 0.0f)
private val PREVIEW_LINE_COLOR = Color(0xFF00A84D)

//  미리보기용 배지 하나 (개수 · 추적 여부는 기본값 1 · false, id 는 위치로 만든다)
private fun previewBadge(
    x: Float,
    y: Float,
    heading: Offset,
    status: TrainStatus,
    count: Int = 1,
    isTracked: Boolean = false,
    isAtTarget: Boolean = false,
    id: String = "preview-$x-$y",
): TrainBadgeData = TrainBadgeData(
    id = id,
    position = Offset(x = x, y = y),
    heading = heading,
    status = status,
    count = count,
    isTracked = isTracked,
    isAtTarget = isAtTarget,
)

private val previewBadges: List<TrainBadgeData> = listOf(
//    → 방향 (선 아래): 도착(초록 파장) · 출발 +0.2(노랑 파장) · 진입 -0.2
    previewBadge(x = 60.0f, y = LINE_Y + PREVIEW_LANE, heading = RIGHT, status = TrainStatus.ARRIVED),
    previewBadge(x = 204.0f, y = LINE_Y + PREVIEW_LANE, heading = RIGHT, status = TrainStatus.DEPARTED),
    previewBadge(x = 276.0f, y = LINE_Y + PREVIEW_LANE, heading = RIGHT, status = TrainStatus.ENTERING),

//    ← 방향 (선 위): 전역출발 -0.5 · 같은 자리 2대(숫자 배지) · 추적 열차가 목표 역 도착(빨간 파장 + 링)
    previewBadge(x = 120.0f, y = LINE_Y - PREVIEW_LANE, heading = LEFT, status = TrainStatus.PREVIOUS_STATION_DEPARTED),
    previewBadge(x = 180.0f, y = LINE_Y - PREVIEW_LANE, heading = LEFT, status = TrainStatus.ARRIVED, count = 2),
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

//  미리보기용 노선 한 줄
private fun DrawScope.drawPreviewLine(lineY: Float) {
    drawLine(
        color = PREVIEW_LINE_COLOR,
        start = Offset(x = 20.0f, y = lineY),
        end = Offset(x = 340.0f, y = lineY),
        strokeWidth = 7.0f,
        cap = StrokeCap.Round
    )
}

/*
    노선(가로선)과 역 점을 깔고, 그 위에 배지를 AnimatorCanvas.drawTrains 로 그린다.
    stations 는 첫 줄(LINE_Y) 역, bothStations 는 세 번째 줄(BOTH_Y) 역.
*/
@Composable
private fun PreviewBoard(
    animator: AnimatorCanvas,
    badges: List<TrainBadgeData>,
    phase: Float,
    lines: List<Float> = listOf(LINE_Y),
    bothStations: List<Float> = emptyList(),
) {
    val icon = rememberVectorPainter(Icons.Filled.DirectionsSubway)

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            scale(scale = density, pivot = Offset.Zero) {
                lines.forEach { lineY -> drawPreviewLine(lineY = lineY) }
                PREVIEW_STATIONS.forEach { stationX ->
                    drawPreviewStation(center = Offset(x = stationX, y = LINE_Y))
                }
                bothStations.forEach { stationX ->
                    drawPreviewStation(center = Offset(x = stationX, y = BOTH_Y))
                }

                with(animator) {
                    drawTrains(
                        badges = badges,
                        phase = phase,
                        icon = icon
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberPreviewAnimator(): AnimatorCanvas {
    val context = LocalContext.current
    return remember { AnimatorCanvas(MapDrawingSettings(context)) }
}

//  정지 화면: 파장이 보이도록 위상을 고정
@Preview(name = "열차 배지 (정지)", widthDp = 360, heightDp = 250, showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun TrainBadgePreview() {
    PreviewBoard(
        animator = rememberPreviewAnimator(),
        badges = previewBadges,
        phase = 0.4f,
        lines = listOf(LINE_Y, LINE_Y + 70.0f, BOTH_Y),
        bothStations = BOTH_STATIONS,
    )
}

//  움직이는 화면: Interactive(▶) 모드에서 파장이 실제처럼 움직인다
@Preview(name = "열차 배지 (애니메이션)", widthDp = 360, heightDp = 250, showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun TrainBadgeAnimatedPreview() {
    val animator: AnimatorCanvas = rememberPreviewAnimator()
    PreviewBoard(
        animator = animator,
        badges = previewBadges,
        phase = animator.rememberRipplePhase().trainPhase,
        lines = listOf(LINE_Y, LINE_Y + 70.0f, BOTH_Y),
        bothStations = BOTH_STATIONS,
    )
}

// ---------------- 이동 애니메이션 데모 ----------------
//  데이터가 멈춰 있어 앱에서는 움직임을 볼 수 없으므로, 가짜 상태를 2.5초마다 바꿔 확인한다.
//  → 방향 열차 한 대가 도착 → 출발 → 전역출발 → 진입 → 다음 역 도착 순서로 진행한다.
//  (역 간격 120, 오프셋은 TrainStatusOffset 과 같음)

private const val DEMO_STEP_MS: Long = 2500L
private const val DEMO_GAP: Float = 120.0f

//  (기준 역 x, 상태). → 방향이라 이전 역은 왼쪽, 다음 역은 오른쪽이다
private val DEMO_STEPS: List<Pair<Float, TrainStatus>> = listOf(
    60.0f to TrainStatus.ARRIVED,
    60.0f to TrainStatus.DEPARTED,
    180.0f to TrainStatus.PREVIOUS_STATION_DEPARTED,
    180.0f to TrainStatus.ENTERING,
    180.0f to TrainStatus.ARRIVED,
    180.0f to TrainStatus.DEPARTED,
    300.0f to TrainStatus.PREVIOUS_STATION_DEPARTED,
    300.0f to TrainStatus.ENTERING,
    300.0f to TrainStatus.ARRIVED,
)

@Preview(name = "열차 이동 (데모)", widthDp = 360, heightDp = 160, showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun TrainMovePreview() {
    val animator: AnimatorCanvas = rememberPreviewAnimator()
    var stepIndex: Int by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(DEMO_STEP_MS)
            stepIndex = (stepIndex + 1) % DEMO_STEPS.size
        }
    }

    val (stationX, status) = DEMO_STEPS[stepIndex]
    val badges: List<TrainBadgeData> = remember(stepIndex) {
        listOf(
            previewBadge(
                x = stationX + status.offsetFromStation() * DEMO_GAP,
                y = LINE_Y + PREVIEW_LANE,
                heading = RIGHT,
                status = status,
                id = "DEMO",
            )
        )
    }
//    AnimatorCanvas 의 이동 애니메이션을 그대로 쓴다
    val movingBadges: List<TrainBadgeData> by animator.rememberBadgesMove(badges)

    PreviewBoard(
        animator = animator,
        badges = movingBadges,
        phase = animator.rememberRipplePhase().trainPhase,
    )
}
