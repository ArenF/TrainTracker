package com.choochoo.traintracker.ui.tracking

/*
    추적 구간.
    stations 는 추적을 시작한 뒤 열차를 처음 찾았을 때 한 번 정해서 고정하고,
    갱신마다 currentIndex 만 바뀐다. (지나간 역도 목록에 남는다)

    이름 주의: Compose 의 androidx.compose.ui.graphics.Path 와 겹치지 않게 TrackPath 로 둔다.
*/
data class TrackPath(
//    시작 역 → … → 목표 역 (양 끝 포함)
    val stations: List<String>,
//    열차가 있는 위치. 경로 밖(목표 역을 지나침, 지선 진입 등)이면 null
    val currentIndex: Int?,
) {
    val target: String get() = stations.last()

//    카드의 "x 정거장 남음". 경로 밖이면 null
    val remainingCount: Int? get() = currentIndex?.let { index -> stations.lastIndex - index }

//    진행 표시에서 지나간 역 칠하기용
    fun isPassed(index: Int): Boolean = currentIndex != null && index < currentIndex
}
