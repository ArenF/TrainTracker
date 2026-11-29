package com.choochoo.traintracker.ui.compose

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.TransformableState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.ui.compose.etc.DisplayCalc
import com.choochoo.traintracker.ui.compose.feature.AnimatorCanvas
import com.choochoo.traintracker.ui.compose.feature.BackgroundCanvas
import com.choochoo.traintracker.ui.compose.settings.MapCanvasState
import com.choochoo.traintracker.ui.compose.settings.MapDrawingSettings
import com.choochoo.traintracker.ui.compose.feature.MapTracker
import com.choochoo.traintracker.ui.compose.feature.ResetScaleButton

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
    private val mapTracker: MapTracker = MapTracker()

    private val backgroundCanvas: BackgroundCanvas = BackgroundCanvas(drawingSettings)
    private val animatorCanvas: AnimatorCanvas = AnimatorCanvas(drawingSettings)
    private val calc = DisplayCalc(drawingSettings)

    private val canvasState = MapCanvasState(drawingSettings)
    private val density = context.resources.displayMetrics.density

    private val focusOnTransformState: TransformableState = TransformableState { zoomChange, panChange, rotationChange ->
        canvasState.transform(zoomChange, panChange, density)
    }

    suspend fun focusOn(stationName: String, focusScale: Float = drawingSettings.focusScale) {
        val node = drawingSettings.nodeIdByName[stationName] ?.let {
            drawingSettings.route.nodes[it]
        }?: return

        focusOnTransformState.transform(MutatePriority.Default) {
            canvasState.focusOn(
                point = Offset(node.x, node.y),
                scale = focusScale,
                density = density
            )
        }
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @Composable
    fun SubwayMap(
        modifier: Modifier = Modifier,
        trains: List<Train> = emptyList(),
    ) {
//        열차 파장 위상 (애니메이션 기능은 MapAnimator 담당). 값은 Canvas 그리기 블록 안에서 읽는다
        val ripple = animatorCanvas.rememberRipplePhase()

//        배경·열차 레이어를 Box 에 겹쳐 쌓는다. 팬/줌(transformable·graphicsLayer)은 Box 에 한 번만 걸어
//        두 레이어가 함께 움직이게 한다.
        Scaffold(
            modifier = modifier,
            topBar = {
                ResetScaleButton(
                    modifier = modifier,
                    canvasState = canvasState
                )
            },
            bottomBar = {
                mapTracker.CancelButton()
            }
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
                    modifier = modifier.fillMaxSize()
                )
                backgroundCanvas.StationLabels(
                    density = density,
                    modifier = modifier.fillMaxSize()
                )
            }
        }
    }
}
