package com.choochoo.traintracker.data.repository

import com.choochoo.traintracker.data.dao.ArrivalDao
import com.choochoo.traintracker.data.model.Arrival
//도착 정보 관리 클래스
class ArrivalRepository(
    private val arrivalDao: ArrivalDao
) {

    // 역 이름으로 도착 정보 가져오기
    suspend fun getArrivals(statnNm: String, lineNames: List<String>): List<Arrival> {
        //검색할 역이름(예: 홍대입구, 건대입구 등등)
        return arrivalDao.getArrivals(statnNm, lineNames)
    }

    suspend fun getArrivalUpdatedAt(): Long? {
        return arrivalDao.getArrivalUpdateAt()
    }
}
