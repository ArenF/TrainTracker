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
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import com.choochoo.traintracker.data.model.Train
import androidx.compose.ui.platform.LocalDensity
import com.choochoo.traintracker.data.ui.compose.feature.BackgroundCanvas
import com.choochoo.traintracker.data.ui.compose.feature.MapAnimator
import com.choochoo.traintracker.data.ui.compose.settings.MapDrawingSettings
import com.choochoo.traintracker.data.ui.compose.feature.MapTracker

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
    private val mapAnimator: MapAnimator = MapAnimator(drawingSettings)
    private val mapTracker: MapTracker = MapTracker()
    private val backgroundCanvas: BackgroundCanvas = BackgroundCanvas(drawingSettings)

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
//        열차 파장 위상 (애니메이션 기능은 MapAnimator 담당). 값은 Canvas 그리기 블록 안에서 읽는다
        val ripple = mapAnimator.rememberRipplePhase()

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

                        onStationClick(chosen.name)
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
                    backgroundCanvas.Background(scale, density, offset, modifier)
                    with(mapAnimator) { drawTrains(trains, ripple.trainPhase, trainIcon) }
                }
            }
        }
    }

}
