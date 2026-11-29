package com.choochoo.traintracker.ui.compose.etc

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import com.choochoo.traintracker.ui.compose.settings.MapDrawingSettings

/*
    맵 좌표(dp) ↔ 화면 px 변환 공식 모음.
    기본 공식: screen = scale·density·(point − routeCenter) + canvasCenter + offset
    point 는 맵 좌표, canvasCenter 는 Canvas 중심(size / 2), offset 은 팬 이동량(px).
    local = graphicsLayer 적용 전 좌표, screen = 팬/줌까지 적용된 좌표.
*/
class DisplayCalc(
    private val settings: MapDrawingSettings,
) {
    private val routeCenter: Offset get() = settings.routeCenter

    // 맵 → 로컬 px : local = density·(point − routeCenter) + canvasCenter
    fun mapToLocal(point: Offset, density: Float, size: Size): Offset =
        (point - routeCenter) * density + size.center

    //  의 IntSize 를 바로 받는 버전
    fun mapToLocal(point: Offset, density: Float, size: IntSize): Offset =
        mapToLocal(point, density, size.toSize())

    // 로컬 px → 맵 : point = (local − canvasCenter) / density + routeCenter
    // graphicsLayer 안쪽 탭 좌표를 맵 좌표로 바꿀 때 쓴다
    fun localToMap(point: Offset, density: Float, size: Size): Offset =
        (point - size.center) / density + routeCenter

    // pointerInput 의 IntSize 를 바로 받는 버전
    fun localToMap(point: Offset, density: Float, size: IntSize): Offset =
        localToMap(point, density, size.toSize())

    // 맵 → 화면 px : screen = scale·density·(point − routeCenter) + canvasCenter + offset
    fun mapToScreen(point: Offset, scale: Float, offset: Offset, density: Float, size: Size): Offset =
        (point - routeCenter) * (scale * density) + size.center + offset

    // 화면 px → 맵 : point = (screen − canvasCenter − offset) / (scale·density) + routeCenter
    // 화면 모서리를 넣으면 보이는 영역(visibleRect)이 된다
    fun screenToMap(screen: Offset, scale: Float, offset: Offset, density: Float, size: Size): Offset =
        (screen - size.center - offset) / (scale * density) + routeCenter

    fun screenToMap(screen: Offset, scale: Float, offset: Offset, density: Float, size: IntSize): Offset =
        screenToMap(screen, scale, offset, density, size.toSize())

    // 맵 길이 → 화면 px 길이 : length × scale·density (타일 크기 등)
    fun mapLenToPx(length: Float, scale: Float, density: Float): Float =
        length * scale * density

    // 화면 px 길이 → 맵 길이 : pixels / (scale·density) (화면 기준 일정한 터치 반경 등)
    fun pxLenToMap(pixels: Float, scale: Float, density: Float): Float =
        pixels / (scale * density)

    // point 를 화면 중앙에 두는 offset : offset = −scale * density * (point − routeCenter)
    fun centerOn(point: Offset, scale: Float, density: Float): Offset =
        (point - routeCenter) * (-scale * density)

    // offset 을 노선도 범위 안으로 보정 : |offset| ≤ scale * density * routeHalfExtent
    fun clampOffset(offset: Offset, scale: Float, density: Float): Offset {
        //        scale 이 커질수록 이동 가능한 거리도 넓어지므로 매번 다시 계산한다.
        val max = settings.routeHalfExtent * (scale * density)
        return Offset(
            offset.x.coerceIn(-max.x, max.x),
            offset.y.coerceIn(-max.y, max.y),
        )
    }

    // block 안에서 맵 좌표(dp)로 바로 그리도록 맵 → 로컬 변환을 건다
    // 호출: with(displayCalc) { inMapSpace(density) { ... } }
    fun DrawScope.inMapSpace(density: Float, block: DrawScope.() -> Unit) {
        scale(density, pivot = Offset.Zero) {
            translate(
                left = center.x / density - routeCenter.x,
                top = center.y / density - routeCenter.y,
                block = block,
            )
        }
    }
}
