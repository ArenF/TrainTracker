package com.choochoo.traintracker.ui.compose.feature

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.choochoo.traintracker.ui.compose.settings.MapCanvasState

@Composable
fun ResetScaleButton(
    modifier:Modifier = Modifier,
    canvasState: MapCanvasState
) {
//
//    처음 화면(시작 배율, 이동 없음)에서 벗어났을 때만 버튼을 보여준다
    if (!canvasState.isAtStart) {
//        버튼
        Button(
            modifier = modifier,
            onClick = { canvasState.reset() }
        ) {
            Text("처음으로")
        }
    } else {
//        빈 박스
        Box {}
    }
}