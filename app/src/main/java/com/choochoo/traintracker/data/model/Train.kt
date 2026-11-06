package com.choochoo.traintracker.data.model
//열차 위치 정보
data class Train(
    val trainNo: String,      // 열차 번호
    val statnNm: String,      // 현재 역 이름
    val updnLine: String,     // 상하행 방향
    val trainSttus: String,   // 열차 상태
    val statnTnm: String,     // 종착역 이름
    val recptnDt: String      // 데이터 수신 시간
)