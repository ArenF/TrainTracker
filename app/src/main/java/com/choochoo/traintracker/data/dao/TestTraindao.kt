package com.choochoo.traintracker.data.dao

import com.choochoo.traintracker.data.model.Train

class TestTrainDao : TrainDao {

    // 임시 열차 데이터 반환
    override suspend fun getTrains(): List<Train> {
        // 코틀린 표준 listOf() 사용
        val trainList = java.util.ArrayList<Train>()

        trainList.add(
            Train(
                trainNo = "2159",
                statnNm = "홍대입구",
                updnLine = 0,
                trainSttus = 1,
                statnTnm = "성수",
                recptnDt = "2026-11-04 10:00:00"
            )
        )

        trainList.add(
            Train(
                trainNo = "2160",
                statnNm = "합정",
                updnLine = 1,
                trainSttus = 1,
                statnTnm = "신도림",
                recptnDt = "2026-11-04 10:00:00"
            )
        )

        return trainList
    }

    // 열차 번호로 특정 열차 정보 가져오기
    override suspend fun getTrain(trainNo: String): Train? {

        // 전체 열차 목록에서 번호가 일치하는 열차 찾기
        val trainList = getTrains()

        for (train in trainList) {
            if (train.trainNo == trainNo) {
                return train
            }
        }

        // 일치하는 열차가 없으면 null 반환
        return null
    }
}