package com.choochoo.traintracker.ui.compose.feature

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.choochoo.traintracker.ui.compose.settings.MapCanvasState

//  버튼 글자 · 아이콘 색 (앱 기본 남색, 추적 카드 · 열차 배지와 같은 색)
private val ResetButtonContent = Color(0xFF173A52)

@Composable
fun ResetScaleButton(
    modifier: Modifier = Modifier,
    canvasState: MapCanvasState,
    onReset: () -> Unit
) {
//    처음 화면(시작 배율, 이동 없음)에서 벗어났을 때만 버튼을 보여준다
    if (!canvasState.isAtStart) {
//        추적 카드와 같은 계열: 흰 바탕 · 둥근 모서리 · 옅은 그림자 · 남색 글자
        Surface(
            onClick = onReset,
            modifier = modifier.padding(all = 12.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = 14.dp,
                    vertical = 8.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ZoomOutMap,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = ResetButtonContent
                )
                Text(
                    text = "처음으로",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ResetButtonContent
                )
            }
        }
    }
}
