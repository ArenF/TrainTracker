package com.choochoo.traintracker.data.model

// 실시간 열차 위치 정보
data class Train(
    val trainNo: String = "",       // 열차 번호
    val statnNm: String = "",       // 현재 역 이름
    val updnLine: Int = 0,          // 상하행 방향 코드
    val trainSttus: Int = 0,         // 열차 상태 코드
    val statnTnm: String = "",      // 종착역 이름
    val recptnDt: String = ""       // 데이터 수신 시간

) {
    // 운행방향 데이터 가공(상,하행)
    fun formatDirection(): String {
        return if (updnLine == 0) {
            "상행"
        } else {
            "하행"
        }
    }

    // 열차 상태를 글자로 바꿈
    fun formatTrainStatus(): String {
        return when (trainSttus) {
            0 -> "진입"
            1 -> "도착"
            2 -> "출발"
            3 -> "전역 출발"
            else -> "상태 확인 불가"
        }
    }
}