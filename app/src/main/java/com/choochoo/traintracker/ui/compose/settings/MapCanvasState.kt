package com.choochoo.traintracker.ui.compose.settings

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.choochoo.traintracker.ui.compose.etc.DisplayCalc
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp

/*
    Canvas 팬·줌 상태 홀더.
    안 바뀌는 그리기 상수는 MapDrawingSettings 가 맡고, 여기는 제스처마다 바뀌는 뷰 상태(scale·offset)와
    그 값을 한계 안으로 보정하는 로직을 함께 들고 있다.
    State 로 들고 있어 읽는 쪽(Canvas 그리기 블록)에서만 다시 그려진다.
    주의: recomposition 마다 유지되도록 remember { MapCanvasState(settings) } 로 만들어 쓸 것.
*/
@Stable
class MapCanvasState(
    private val settings: MapDrawingSettings,
) {
    private val calc = DisplayCalc(settings)

//    scale = 확대 비율, offset = 이동 Position. 상태는 transform 으로만 바꾼다
    var scale by mutableFloatStateOf(settings.initialScale)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

//    "처음으로" 버튼을 숨길지 정할 때 쓴다
    val isAtStart: Boolean
        get() = scale == settings.initialScale && offset == Offset.Zero

//    추적 중 카메라가 열차를 따라가는지. 지도를 직접 만지면 멈추고, "열차로" 버튼으로 다시 켠다
    var isFollowing: Boolean by mutableStateOf(false)
        private set

//    "열차로" 를 누른 횟수.
    var followRequest: Int by mutableIntStateOf(0)
        private set

//    제스처(확대·이동)를 받아 한계(scaleLimit·노선도 크기) 안으로 보정해 상태를 갱신한다.
//    density 는 화면마다 달라 매번 받는다.
    fun transform(zoomChange: Float, panChange: Offset, density: Float) {

        scale = (scale * zoomChange).coerceIn(settings.scaleLimit)

        offset = calc.clampOffset(
            offset = offset + panChange,
            scale = scale,
            density = density,
        )
    }

    suspend fun focusOn(point: Offset, scale: Float, density: Float) {
        val limitedScale = scale.coerceIn(settings.scaleLimit)
        animateMove(
            scale = limitedScale,
            moveTo = calc.clampOffset(
                offset = calc.centerOn(point, limitedScale, density),
                scale = limitedScale,
                density = density
            )
        )
    }

    private suspend fun animateMove(
        scale: Float,
        moveTo: Offset
    ) {
        val startScale: Float = this.scale
        val startOffset: Offset = this.offset

        animate(
            initialValue = 0.0f,
            targetValue = 1.0f,
            animationSpec = tween(
                durationMillis = settings.focusMoveDurationMs,
                easing = FastOutSlowInEasing
            )
        ) { fraction, _ ->
            move(
                scale = lerp(
                    start = startScale,
                    stop = scale,
                    fraction = fraction
                ),
                moveTo = lerp(
                    start = startOffset,
                    stop = moveTo,
                    fraction = fraction
                )
            )
        }

    }

    fun move(scale: Float, moveTo: Offset) {
        this.scale = scale
        this.offset = moveTo
    }

    suspend fun animateReset() {
        unfollow()
        animateMove(
            scale = settings.initialScale,
            moveTo = Offset.Zero
        )
    }

//    따라가기 켜기 (추적 시작 · "열차로" 버튼)
    fun follow() {
        isFollowing = true
        followRequest += 1
    }

//    따라가기 끄기 (추적 종료 · 다른 역 선택 · "처음으로")
    fun unfollow() {
        isFollowing = false
    }
}
