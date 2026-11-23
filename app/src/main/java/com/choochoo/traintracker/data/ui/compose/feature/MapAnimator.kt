package com.choochoo.traintracker.data.ui.compose.feature

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
    @Composable
    fun rememberRipplePhase(
        initialValue: Float = 0f,
        targetValue:Float = 1f,
        label:String = "ripplePhase"
    ): Float {
        val ripple = rememberInfiniteTransition(label = "trainRipple")
        val ripplePhase by ripple.animateFloat(
            initialValue = initialValue,
            targetValue = targetValue,
            animationSpec = infiniteRepeatable(
                tween(rippleDurationMs, easing = LinearEasing),
                RepeatMode.Restart
            ),
            label = label
        )
        return ripplePhase
    }
}