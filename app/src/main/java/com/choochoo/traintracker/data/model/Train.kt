package com.choochoo.traintracker.data.model

// 열차 상태 종류
enum class TrainStatus {
    ENTERING,                   // 진입
    ARRIVED,                    // 도착
    DEPARTED,                   // 출발
    PREVIOUS_STATION_DEPARTED,  // 전역 출발
    UNKNOWN                     // 알 수 없는 상태
}

// 실시간 열차 위치 정보
data class Train(
    val trainNo: String = "",
    val statnNm: String = "",
    val updnLine: Int = 0,
    val trainSttus: Int = 0,
    val statnTnm: String = "",
    val recptnDt: String = ""
) {
    // 운행 방향 데이터 가공
    fun formatDirection(): String {
        return if (updnLine == 0) {
            "상행"
        } else {
            "하행"
        }
    }

    // 숫자로 된 열차 상태 코드를 enum으로 변환
    fun getTrainStatus(): TrainStatus {
        return when (trainSttus) {
            0 -> TrainStatus.ENTERING
            1 -> TrainStatus.ARRIVED
            2 -> TrainStatus.DEPARTED
            3 -> TrainStatus.PREVIOUS_STATION_DEPARTED
            else -> TrainStatus.UNKNOWN
        }
    }
}