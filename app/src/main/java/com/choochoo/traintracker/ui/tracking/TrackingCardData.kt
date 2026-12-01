package com.choochoo.traintracker.ui.tracking

import com.choochoo.traintracker.data.model.TrainStatus
import java.time.LocalDateTime

data class TrackingCardData(
    val trainNo: String,
    val destination: String,
    val targetStation: String,
    val updnLine: Int?,
    val currentStation: String?,
    val trainStatus: TrainStatus?,
//    추적 구간 (고정 경로 + 현재 위치). 아직 경로를 못 정했으면 null
    val path: TrackPath?,
//    leftSeconds는 지속적으로 바꿀 디스플레이 시간값.
    val leftSeconds: Long?,
//    leftSecondsAt은 leftSeconds의 초 기준, 없으면 null로 침.
    val leftSecondsAt: Long?,
    val receivedAt: LocalDateTime?,
    val isStale: Boolean,
) {
    val isLost get() = currentStation == null

//    목표 역에 들어오는 중이거나 서 있음
    val isArrived get() = currentStation == targetStation &&
        (trainStatus == TrainStatus.ARRIVED || trainStatus == TrainStatus.ENTERING)

//    목표 역을 이미 출발함 (추적 종료를 권한다)
    val isPassed get() = currentStation == targetStation && trainStatus == TrainStatus.DEPARTED

//    목표 역까지 남은 역 수 (현재 역 제외). 경로를 모르거나 경로 밖이면 null
    val remainingStationCount: Int? get() = path?.remainingCount
}