package com.choochoo.traintracker.ui.tracking

import com.choochoo.traintracker.data.model.TrainStatus

/*
    열차 상태 → 현재 역 기준 위치 (역 간격 1.0).
    추적 카드(PathLine)와 지도(TrainPlacer)가 같이 쓴다. 값을 바꾸면 두 곳이 함께 바뀐다.
    전역출발 -0.5 (이전 역과 현재 역 가운데) · 진입 -0.2 · 도착 0 · 출발 +0.2 (다음 역 쪽)
*/
fun TrainStatus?.offsetFromStation(): Float = when (this) {
    TrainStatus.PREVIOUS_STATION_DEPARTED -> -0.5f
    TrainStatus.ENTERING -> -0.2f
    TrainStatus.DEPARTED -> 0.2f
    else -> 0f
}
