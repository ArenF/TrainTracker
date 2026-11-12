package com.choochoo.traintracker.data.dao

import com.choochoo.traintracker.data.model.Train
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await
import java.util.ArrayList

// Firebase에서 실제 열차 위치 정보를 가져오는 클래스
class FirebaseTrainDao : TrainDao {

    private val database = FirebaseDatabase.getInstance().reference

    // Firebase에 저장된 전체 열차 정보 가져오기
    override suspend fun getTrains(): List<Train> {

        // Firebase에서 열차 데이터 가져오기
        val snapshot = database.child("trains").get().await()

        // 열차 정보를 저장할 목록
        val trainList = ArrayList<Train>()

        // 노선별 데이터 확인
        for (lineSnapshot in snapshot.children) {

            // 해당 노선에 속한 열차 확인
            for (trainSnapshot in lineSnapshot.children) {

                // 열차 정보 가져오기
                val train = Train(
                    trainNo = trainSnapshot.key ?: "",

                    statnNm = trainSnapshot.child("statnNm")
                        .value as? String ?: "",

                    updnLine = (trainSnapshot.child("updnLine").value as? Number)
                        ?.toInt() ?: 0,

                    trainSttus = (trainSnapshot.child("trainSttus").value as? Number)
                        ?.toInt() ?: 0,

                    statnTnm = trainSnapshot.child("statnTnm")
                        .value as? String ?: "",

                    recptnDt = trainSnapshot.child("recptnDt")
                        .value as? String ?: ""
                )

                // 열차 번호가 있는 데이터만 저장
                if (train.trainNo != "") {
                    trainList.add(train)
                }
            }
        }

        return trainList
    }

    // 열차 번호로 특정 열차 정보 가져오기(getTrain함수 추가)
    override suspend fun getTrain(trainNo: String): Train? {

        val snapshot = database.child("trains")
            .child("1002")
            .child(trainNo)
            .get()
            .await()

        if (!snapshot.exists()) {
            return null
        }

        return Train(
            trainNo = snapshot.key ?: "",
            statnNm = snapshot.child("statnNm").value as? String ?: "",
            updnLine = (snapshot.child("updnLine").value as? Number)?.toInt() ?: 0,
            trainSttus = (snapshot.child("trainSttus").value as? Number)?.toInt() ?: 0,
            statnTnm = snapshot.child("statnTnm").value as? String ?: "",
            recptnDt = snapshot.child("recptnDt").value as? String ?: ""
        )
    }
}