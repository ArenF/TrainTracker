package com.choochoo.traintracker.data.ui.compose.feature

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.data.ui.compose.settings.MapDrawingSettings

/*
    열차 마커 그리기.
    클래스 멤버가 아닌 최상위 DrawScope 확장 함수라서 Canvas 안에서 with 없이 바로 부를 수 있다.
    애니메이션 값(phase)과 아이콘(Painter)은 컴포저블 쪽에서 만들어 넘겨 받는다.
*/
fun DrawScope.drawTrains(
    trains: List<Train>,
    icon: Painter,
    phase: Float,
    textMeasurer: TextMeasurer,
    settings: MapDrawingSettings,
) {
//    같은 역에 있는 열차는 상태·방향과 상관없이 역 점 위 한 자리에 묶는다. 값 = 그 역의 열차 수
    val groups: Map<Offset, Int> = trains
        .mapNotNull { settings.trainStationId(it) }
        .groupingBy { it }
        .eachCount()
        .mapNotNull { (id, count) -> settings.route.nodes[id]?.let { Offset(it.x, it.y) to count } }
        .toMap()

//    1) 파장 먼저 전부 그려야 옆 역 아이콘을 덮지 않는다
    for (p in groups.keys) drawTrainRipple(p, phase, settings)
//    2) 아이콘은 파장 위에
    for (p in groups.keys) drawTrainBadge(p, icon, settings)
//    3) 2대 이상 겹친 자리는 오른쪽 위에 숫자 배지
    for ((p, count) in groups) {
        if (count >= 2) drawCountBadge(p, count, textMeasurer, settings)
    }
}

// shift를 통해서 반 박자 어긋난 원 두 개가 커지면서 점점 투명해진다
private fun DrawScope.drawTrainRipple(pos: Offset, phase: Float, settings: MapDrawingSettings) {
    for (shift in floatArrayOf(0f, 0.5f)) {
        val phaseRound = (phase + shift) % 1f
        drawCircle(
            color = settings.rippleColor.copy(alpha = 0.35f * (1f - phaseRound)),
            radius = settings.trainBadgeRadius + (settings.rippleMaxRadius - settings.trainBadgeRadius) * phaseRound,
            center = pos
        )
    }
}

private fun DrawScope.drawTrainBadge(pos: Offset, icon: Painter, settings: MapDrawingSettings) {
//    테두리용 원
    drawCircle(Color.White, radius = settings.trainBadgeRadius + 2f, center = pos)
//    아이콘 뱃지가 담긴 원
    drawCircle(settings.trainColor, radius = settings.trainBadgeRadius, center = pos)
    val s = settings.trainIconSize
    translate(pos.x - s / 2f, pos.y - s / 2f) {
        with(icon) {
            draw(Size(s, s), colorFilter = ColorFilter.tint(Color.White))
        }
    }
}

private fun DrawScope.drawCountBadge(pos: Offset, count: Int, textMeasurer: TextMeasurer, settings: MapDrawingSettings) {
    val c = pos + Offset(settings.trainBadgeRadius * 0.8f, -settings.trainBadgeRadius * 0.8f)
    drawCircle(Color.White, radius = settings.countBadgeRadius + 1.5f, center = c)
    drawCircle(settings.countBadgeColor, radius = settings.countBadgeRadius, center = c)
//    글자는 px 로 측정되므로 1/density 로 되돌려 그린다
    val text = textMeasurer.measure(count.toString(), settings.countTextStyle)
    val pxToDp = 1f / density
    withTransform({
        translate(c.x, c.y)
        scale(pxToDp, pxToDp, pivot = Offset.Zero)
    }) {
        drawText(text, topLeft = Offset(-text.size.width / 2f, -text.size.height / 2f))
    }
}
