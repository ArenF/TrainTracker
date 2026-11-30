package com.choochoo.traintracker.ui.compose

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.TransformableState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.ui.compose.etc.DisplayCalc
import com.choochoo.traintracker.ui.compose.feature.AnimatorCanvas
import com.choochoo.traintracker.ui.compose.feature.BackgroundCanvas
import com.choochoo.traintracker.ui.compose.settings.MapCanvasState
import com.choochoo.traintracker.ui.compose.settings.MapDrawingSettings
import com.choochoo.traintracker.ui.compose.feature.ResetScaleButton
import com.choochoo.traintracker.ui.compose.feature.TrackingCard
import com.choochoo.traintracker.ui.tracking.BranchPlatform
import com.choochoo.traintracker.ui.tracking.TrackingCardData
import kotlinx.coroutines.launch

/*
    데이터를 2가지로 분리.
    1. 초기 드로잉 값을 데이터 클래스로 묶기 → MapDrawingSettings
    2. 애니메이션 기능을 MapAnimator로 분리
*/
class MapCanvas(
    val context: Context,
//    역 탭 시 역 이름을 넘긴다 (StationSelectViewModel.select 로 연결)
    val onStationClick: (String) -> Unit
) {

    private val drawingSettings: MapDrawingSettings = MapDrawingSettings(context)

    private val backgroundCanvas: BackgroundCanvas = BackgroundCanvas(drawingSettings)
    private val animatorCanvas: AnimatorCanvas = AnimatorCanvas(drawingSettings)
    private val calc = DisplayCalc(drawingSettings)

    private val canvasState = MapCanvasState(drawingSettings)
    private val density = context.resources.displayMetrics.density

//    제스처와 포커스 애니메이션이 같은 상태를 쓴다. 손가락이 닿으면(UserInput) 진행 중인 카메라 이동이 취소된다
    private val focusOnTransformState: TransformableState = TransformableState { zoomChange, panChange, rotationChange ->
        canvasState.transform(zoomChange, panChange, density)
    }

//    사용자가 고른 역(지도 탭·검색·시트)으로 카메라를 옮긴다
    suspend fun focusOn(stationName: String, focusScale: Float = drawingSettings.focusScale) {
        val point: Offset = stationPoint(stationName) ?: return

//        사용자가 다른 역을 골랐으니 열차 따라가기를 멈춘다
        canvasState.unfollow()

        focusOnTransformState.transform(MutatePriority.Default) {
            canvasState.focusOn(
                point = point,
                scale = focusScale,
                density = density
            )
        }
    }

//    추적 시작·종료 때 MainScreen 에서 따라가기를 켜고 끌 수 있게 열어 둔다
    fun follow() {
        canvasState.follow()
    }

    fun unfollow() {
        canvasState.unfollow()
    }

//    추적 열차가 있는 역으로 카메라를 옮긴다. focusOn 과 달리 따라가기는 끄지 않는다
    private suspend fun followTrain(
        stationName: String,
        focusScale: Float = drawingSettings.focusScale
    ) {
        val point: Offset = stationPoint(stationName) ?: return

        focusOnTransformState.transform(MutatePriority.Default) {
            canvasState.focusOn(
                point = point,
                scale = focusScale,
                density = density
            )
        }
    }

    private suspend fun resetWithAnimate() {
        canvasState.unfollow()

        focusOnTransformState.transform(MutatePriority.Default) {
            canvasState.animateReset()
        }
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @Composable
    fun SubwayMap(
        modifier: Modifier = Modifier,
        trains: List<Train> = emptyList(),
        trackingCardData: TrackingCardData? = null,
//        카드의 "해제" · "추적 종료" 버튼 (TrackingViewModel.stop 으로 연결)
        onStopTracking: () -> Unit = {},
//        지도 아래를 덮는 탭 바 높이. 카드를 그만큼 올려서 가려지지 않게 한다
        bottomInset: Dp = 0.dp
    ) {
//        열차 파장 위상 (애니메이션 기능은 MapAnimator 담당). 값은 Canvas 그리기 블록 안에서 읽는다
        val ripple = animatorCanvas.rememberRipplePhase()

//        따라가는 중이면, 열차가 있는 역이 바뀔 때마다 카메라를 옮긴다.
//        "열차로" 를 누르면 같은 역이어도 다시 실행돼 열차로 돌아간다. followRequest를 증가시킴
        val trackedStation: String? = trackingCardData?.currentStation
        LaunchedEffect(trackedStation, canvasState.isFollowing, canvasState.followRequest) {
            if (trackedStation != null && canvasState.isFollowing) {
                followTrain(trackedStation)
            }
        }

//        카메라 애니메이션(suspend)을 시작하기 위한 범위값
        val resetScope = rememberCoroutineScope()

//        배경·열차 레이어를 Box 에 겹쳐 쌓는다. 팬/줌(transformable·graphicsLayer)은 Box 에 한 번만 걸어
//        두 레이어가 함께 움직이게 한다.
        Scaffold(
            modifier = modifier,
            topBar = {
                ResetScaleButton(
                    modifier = modifier,
                    canvasState = canvasState,
                    onReset = { resetScope.launch { resetWithAnimate() } }
                )
            }
        ) {
//            지도 Box 는 확대·이동(graphicsLayer)이 걸려 있으므로, 카드는 그 밖에 겹쳐 올린다
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .transformable(focusOnTransformState)
//                    graphicsLayer가 처음 화면을 생성할 때의 데이터를 좌표를 직접 변경함.
//                    pointerInput 앞에 두면 변환된 코드가 기존 설정 데이터와 섞여 몇몇 역이 인식이 안됨. 현재는 뒤로 배치하는 것으로 해결.
                        .pointerInput(Unit) {
                            detectTapGestures { tapOffset ->
                                val mapPoint = calc.screenToMap(
                                    screen = tapOffset,
                                    scale = canvasState.scale,
                                    offset = canvasState.offset,
                                    density = density,
                                    size = size
                                )

                                val chosen = drawingSettings.route.nodes.values.reversed()
                                    .map { it to (mapPoint - Offset(it.x, it.y)).getDistance() }
                                    .filter { it.second <= drawingSettings.nodeRadius * 2 }
                                    .minByOrNull { it.second }?.first
                                    ?: return@detectTapGestures

                                onStationClick(chosen.name)

                            }
                        }.graphicsLayer(
                            scaleX = canvasState.scale,
                            scaleY = canvasState.scale,
                            translationX = canvasState.offset.x,
                            translationY = canvasState.offset.y,
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    backgroundCanvas.Background(
                        state = canvasState,
                        density = density,
                        modifier = modifier.fillMaxSize()
                    )
                    animatorCanvas.Trains(
                        trains = trains,
                        density = density,
                        phase = ripple.trainPhase,
                        modifier = modifier.fillMaxSize(),
                        trackedTrainNo = trackingCardData?.trainNo,
                        targetStation = trackingCardData?.targetStation
                    )
                    backgroundCanvas.StationLabels(
                        density = density,
                        modifier = modifier.fillMaxSize()
                    )
                }

//                추적 중이면 오른쪽 아래에 카드 (지도 Box 의 형제라 지도와 같이 움직이지 않는다)
                if (trackingCardData != null) {
                    TrackingCard(
                        cardData = trackingCardData,
                        isFollowing = canvasState.isFollowing,
                        onFollow = { canvasState.follow() },
                        onStop = onStopTracking,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(
                                end = 12.dp,
                                bottom = bottomInset + 12.dp
                            )
                    )
                }
            }
        }
    }

//    역 이름 → 지도 좌표. "신도림지선" 같은 지선 승강장은 그 역(신도림)으로. 없는 역이면 null
    private fun stationPoint(stationName: String): Offset? {
        val nodeId: String = drawingSettings.nodeIdByName[BranchPlatform.stationOf(stationName)] ?: return null
        val node = drawingSettings.route.nodes[nodeId] ?: return null

        return Offset(node.x, node.y)
    }
}
