package com.choochoo.traintracker.data.dao

import com.choochoo.traintracker.data.model.Arrival

interface ArrivalDao {

    // 역의 열차 도착 정보 목록 가져오기
    suspend fun getArrivals(statnNm: String, lineNames: List<String>): List<Arrival>
}
