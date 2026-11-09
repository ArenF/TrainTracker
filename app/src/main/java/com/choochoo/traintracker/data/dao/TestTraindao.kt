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
}