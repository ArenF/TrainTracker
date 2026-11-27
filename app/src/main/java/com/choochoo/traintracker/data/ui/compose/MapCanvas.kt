package com.choochoo.traintracker.data.ui.compose

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.choochoo.traintracker.data.model.Train
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.choochoo.traintracker.data.ui.compose.etc.DisplayCalc
import com.choochoo.traintracker.data.ui.compose.feature.AnimatorCanvas
import com.choochoo.traintracker.data.ui.compose.feature.BackgroundCanvas
import com.choochoo.traintracker.data.ui.compose.settings.MapCanvasState
import com.choochoo.traintracker.data.ui.compose.settings.MapDrawingSettings
import com.choochoo.traintracker.data.ui.compose.feature.MapTracker
import com.choochoo.traintracker.data.ui.compose.feature.ResetScaleButton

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

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @Composable
    fun SubwayMap(
        modifier: Modifier = Modifier,
        trains: List<Train> = emptyList(),
    ) {

//        이동 및 줌 상태값(scale·offset)과 보정 로직은 MapCanvasState 상태 홀더가 들고 있다.
//        recomposition 마다 MapCanvas 가 새로 생성되므로 remember 로 유지해야 리셋되지 않는다.
        val canvasState = remember { MapCanvasState(drawingSettings) }
//        열차 파장 위상 (애니메이션 기능은 MapAnimator 담당). 값은 Canvas 그리기 블록 안에서 읽는다
        val ripple = animatorCanvas.rememberRipplePhase()

        //        LocalDensity : 화면 정보를 담음 Compose 객체
        val density = LocalDensity.current.density

        val transformState = rememberTransformableState { zoomChange, panChange, _ ->
            canvasState.transform(zoomChange, panChange, density)
        }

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
                    .transformable(transformState)
                    .graphicsLayer(
                        scaleX = canvasState.scale,
                        scaleY = canvasState.scale,
                        translationX = canvasState.offset.x,
                        translationY = canvasState.offset.y,
                    )
//                graphicsLayer 안쪽(자식)이라 tapOffset 은 팬/줌이 되돌려진 콘텐츠 좌표로 들어온다.
//                dp -> px: node 값은 px 라 density 로 나눈 뒤 노선도 중심을 더해 map 좌표로 바꾼다.
                    .pointerInput(Unit) {
                        detectTapGestures { tapOffset ->
                            val mapPoint = calc.localToMap(
                                tapOffset, density, size
                            )

                            val chosen = drawingSettings.route.nodes.values.reversed().find {
                                (mapPoint - Offset(it.x, it.y)).getDistance() <= (drawingSettings.nodeRadius * 3.0)
                            }

                            if (chosen == null) return@detectTapGestures

                            onStationClick(chosen.name)
                            canvasState.move(
                                1.5f,
                                Offset(
                                    chosen.x.dp.toPx(),
                                    chosen.y.dp.toPx()
                                )
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                backgroundCanvas.Background(
                    canvasState, density,
                    modifier = modifier.fillMaxSize()
                )
                animatorCanvas.Trains(
                    density, trains, ripple.trainPhase,
                    modifier = modifier.fillMaxSize()
                )
            }
        }
    }
}
