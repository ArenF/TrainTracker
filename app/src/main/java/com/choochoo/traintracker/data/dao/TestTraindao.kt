package com.choochoo.traintracker.data.dao

import com.choochoo.traintracker.data.model.Train
import com.google.android.gms.common.util.CollectionUtils.listOf

class TestTrainDao : TrainDao {

    // 임시 열차 데이터 반환
    override suspend fun getTrains(): List<Train> {
        return listOf(
            Train(
                trainNo = "2159",
                statnNm = "홍대입구",
                updnLine = "내선",
                trainSttus = "운행 중",
                statnTnm = "성수",
                recptnDt = "2026-11-04 10:00:00"
            ),
            Train(
                trainNo = "2160",
                statnNm = "합정",
                updnLine = "외선",
                trainSttus = "운행 중",
                statnTnm = "신도림",
                recptnDt = "2026-11-04 10:00:00"
            )
        )
    }
}