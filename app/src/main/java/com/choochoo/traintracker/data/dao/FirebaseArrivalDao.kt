package com.choochoo.traintracker.data.dao

import androidx.compose.ui.text.substring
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
        for (stationSnapshot in snapshot.children) {

            val stationName = stationSnapshot.child("statnNm")
                .value as? String ?: ""
            // 요청한 역이 아니면 건너뛰기
            if (stationName != statnNm) {
                continue
            }

            // 방향별 데이터 확인
            for (directionSnapshot in stationSnapshot.children) {

                // 열차별 데이터 확인
                for (trainSnapshot in directionSnapshot.children) {

                    val arrival = Arrival(
                        subwayId = "1002",

                        statnNm = stationName,

                        trainLineNm = trainSnapshot.child("trainLineNm").value as? String ?: "",

                        btrainNo = trainSnapshot.key ?: "",

                        barvlDt = (trainSnapshot.child("barvlDt").value as? Number)
                            ?.toInt() ?: 0,

                        arvlMsg2 = trainSnapshot.child("arvlMsg2").value as? String ?: "",

                        arvlCd = (trainSnapshot.child("arvlCd").value as? Number)?.toInt() ?: 0,

                        recptnDt = trainSnapshot.child("recptnDt").value as? String ?: ""
                    )

                    // 열차 번호가 있는 데이터만 저장
                    if (arrival.btrainNo != "") {
                        arrivalList.add(arrival)
                    }
                }
            }
        }

        return arrivalList
    }
}