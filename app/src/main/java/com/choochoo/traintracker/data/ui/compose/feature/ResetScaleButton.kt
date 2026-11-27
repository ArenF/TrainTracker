package com.choochoo.traintracker.data.ui.compose.feature

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.choochoo.traintracker.data.ui.compose.settings.MapCanvasState

@Composable
fun ResetScaleButton(
    modifier:Modifier = Modifier,
    canvasState: MapCanvasState
) {
//
    if (canvasState.scale != 1f || canvasState.offset != Offset.Zero) {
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