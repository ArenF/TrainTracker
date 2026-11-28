package com.choochoo.traintracker.data.dao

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
        val snapshot = database.child("arrivals").get().await()

        val arrivalList = ArrayList<Arrival>()

        // 역별 데이터 확인
        for(trainSnapshot in snapshot.children) {
            val stationName = trainSnapshot.child("statnNm").value as? String ?: ""

            if(stationName != statnNm) {
                continue
            }

            val trainNo = trainSnapshot.child("trainNo").value as? String ?: ""

            if(trainNo == "") {
                continue
            }

            val updnLine = (trainSnapshot.child("updnLine").value as? Number)?.toInt() ?: 0

            val bstatnNm = trainSnapshot.child("bstatnNm").value as? String ?: ""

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

        return arrivalList
    }
}