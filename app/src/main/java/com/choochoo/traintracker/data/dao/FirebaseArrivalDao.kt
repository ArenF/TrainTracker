package com.choochoo.traintracker.data.dao

import com.choochoo.traintracker.data.model.normalizeStationName
import com.choochoo.traintracker.data.model.Arrival
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await
import java.util.ArrayList

// Firebase에서 실제 열차 도착 정보를 가져오는 클래스
class FirebaseArrivalDao : ArrivalDao {

    private val database = FirebaseDatabase.getInstance().reference

    // 역 이름으로 도착 정보 가져오기
    override suspend fun getArrivals(statnNm: String): List<Arrival> {

        // Firebase에서 도착 데이터 가져오기
        val snapshot = database.child("arrivals").child(LINE_2).get().await()

        val arrivalList = ArrayList<Arrival>()
        val subwayIds = lineNames.mapNotNull(SUBWAY_ID_BY_LINE_NAME::get).distinct()

        // 역에 해당하는 호선 노드만 읽는다: arrivals/{subwayId}/{index}
        for (subwayId in subwayIds) {
            val snapshot = database.child("arrivals").child(subwayId).get().await()
            for (trainSnapshot in snapshot.children) {
                val stationName = trainSnapshot.child("statnNm").value as? String ?: ""

                if (stationName != statnNm) continue

                val trainNo = trainSnapshot.child("trainNo").value as? String ?: ""

                if (trainNo.isBlank()) continue

                val rawBstatnNm = trainSnapshot.child("bstatnNm").value as? String ?: ""
                val serverUpdnLine = (trainSnapshot.child("updnLine").value as? Number)?.toInt() ?: 0

                // 지선은 상행/하행이라 시트 방향과 반대 -> 종착역으로 다시 정한다 (0: 이전 역 방면, 1: 다음 역 방면)
                val updnLine = when (rawBstatnNm) {
                    "신설동", "까치산" -> 1
                    "성수지선", "신도림지선" -> 0
                    else -> serverUpdnLine
                }

                val bstatnNm = normalizeStationName(rawBstatnNm)

                val trainLineNm = if (bstatnNm != "") {
                    "${bstatnNm}행"
                } else {
                    ""
                }

                val arrival = Arrival(
                    statnNm = stationName,
                    btrainNo = trainNo,
                    barvlDt = (trainSnapshot.child("barvlDt").value as? Number)?.toLong() ?: 0L,
                    arvlMsg2 = trainSnapshot.child("arvlMsg2").value as? String ?: "",
                    bstatnNm = bstatnNm,
                    updnLine = updnLine,
                    lstcarAt = (trainSnapshot.child("lstcarAt").value as? Number)?.toInt() ?: 0,
                    trainLineNm = trainLineNm,
                    arvlCd = 0
                )

                arrivalList.add(arrival)
            }
        }

        return arrivalList
    }

//    도착 정보 마지막 저장 시각
    override suspend fun getArrivalUpdateAt(): Long? {
        val snapshot = database.child("metadata").child("arrivalUpdatedAt").get().await()
        return (snapshot.value as? Number)?.toLong()
    }

    companion object {
        private const val LINE_2: String = "1002"
    }
}
