package com.choochoo.traintracker.data.dao

import com.choochoo.traintracker.data.model.Arrival

class TestArrivalDao : ArrivalDao {

    // 임시 도착 정보 반환
    override suspend fun getArrivals(statnNm: String): List<Arrival> {

        val arrivalList = java.util.ArrayList<Arrival>()

        arrivalList.add(
            Arrival(
                subwayId = "1002",
                statnNm = statnNm,
                trainLineNm = "성수행",
                btrainNo = "2159",
                barvlDt = 120,
                arvlMsg2 = "전역 출발",
                arvlCd = 5,
                recptnDt = "2026-11-04 10:00:00"
            )
        )

        arrivalList.add(
            Arrival(
                subwayId = "1002",
                statnNm = statnNm,
                trainLineNm = "신도림행",
                btrainNo = "2160",
                barvlDt = 240,
                arvlMsg2 = "전역 도착",
                arvlCd = 4,
                recptnDt = "2026-11-04 10:00:00"
            )
        )

        return arrivalList
    }
}