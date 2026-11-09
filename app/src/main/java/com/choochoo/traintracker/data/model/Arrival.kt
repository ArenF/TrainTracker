package com.choochoo.traintracker.data.model

// 열차 도착 정보
data class Arrival(
    val subwayId: String = "",      // 지하철 노선 ID
    val statnNm: String = "",       // 역 이름
    val trainLineNm: String = "",   // 열차 운행 방향 및 종착역
    val btrainNo: String = "",      // 열차 번호
    val barvlDt: Int = 0,           // 도착 예정 시간(초)
    val arvlMsg2: String = "",      // 도착 안내 메시지
    val arvlCd: Int = 0,            // 도착 상태 코드
    val recptnDt: String = ""       // 데이터 수신 시간
){
    // 도착 예정 시간을 분과 초로 변환
    fun formatArrivalTime(): String {
        val minutes = barvlDt / 60
        val seconds = barvlDt % 60

        return "${minutes}분 ${seconds}초"
    }
}