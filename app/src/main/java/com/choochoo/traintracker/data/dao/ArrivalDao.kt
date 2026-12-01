package com.choochoo.traintracker.data.dao

import com.choochoo.traintracker.data.model.Arrival

interface ArrivalDao {

    // 역의 열차 도착 정보 목록 가져오기
    suspend fun getArrivals(statnNm: String): List<Arrival>

//    도착 정보가 담긴 마지막 서버 시각(ms)
    suspend fun getArrivalUpdateAt(): Long? = null
}
