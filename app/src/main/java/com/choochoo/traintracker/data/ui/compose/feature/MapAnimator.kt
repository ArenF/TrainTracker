package com.choochoo.traintracker.data.ui.compose.feature

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import com.choochoo.traintracker.data.ui.compose.settings.MapDrawingSettings

/*
    애니메이션 기능 분리.
    열차 파장(ripple) 이펙트에 쓰이는 0f..1f 반복 위상 값을 만들어 준다.
*/
class MapAnimator(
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
        return remember(train, arrival) { RipplePhase(train, arrival) }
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
