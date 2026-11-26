package com.choochoo.traintracker.data.model

// 열차 도착 정보
data class Arrival(
    val statnNm: String = "",  // 현재 역 이름
    val btrainNo: String = "",  // 열차 번호
    val barvlDt: Long = 0L,  // 도착 예정 시간(초)
    val arvlMsg2: String = "", // 도착 안내 메시지
    val bstatnNm: String = "", // 종착역
    val updnLine: Int = 0, // 상하행 구분
    val lstcarAt: Int = 0, // 막차 여부
    val trainLineNm: String = "", // 운행 방향 및 종착역
    val arvlCd: Int = 0 // 도착 상태 코드
)