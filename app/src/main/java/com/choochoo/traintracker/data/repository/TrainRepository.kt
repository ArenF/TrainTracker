package com.choochoo.traintracker.data.repository

import com.choochoo.traintracker.data.dao.TrainDao
import com.choochoo.traintracker.data.model.Train
//열차 정보 관리 클래스
class   TrainRepository(
    private val trainDao: TrainDao
) {

    // 열차 정보 목록 가져오기
    suspend fun getTrains(): List<Train> {
        return trainDao.getTrains()
    }

    // 열차 번호로 특정 열차 정보 가져오기
    suspend fun getTrain(trainNo: String): Train? {
        return trainDao.getTrain(trainNo)
    }

    // 열차 데이터 마지막 갱신 시각
    suspend fun getTrainUpdatedAt(): Long? = trainDao.getTrainUpdatedAt()

}