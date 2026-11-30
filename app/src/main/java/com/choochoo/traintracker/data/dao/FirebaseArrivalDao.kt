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
    override suspend fun getArrivals(statnNm: String, lineNames: List<String>): List<Arrival> {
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

    private companion object {
        val SUBWAY_ID_BY_LINE_NAME = mapOf(
            "1" to "1001", "2" to "1002", "3" to "1003", "4" to "1004",
            "5" to "1005", "6" to "1006", "7" to "1007", "8" to "1008",
            "9" to "1009", "경의중앙" to "1063", "수인분당" to "1075",
            "신분당" to "1077", "공항철도" to "1065"
        )
    }
}
