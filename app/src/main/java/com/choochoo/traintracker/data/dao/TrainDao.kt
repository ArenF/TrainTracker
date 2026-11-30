
package com.choochoo.traintracker.data.dao

import com.choochoo.traintracker.data.model.Train

interface TrainDao {

    // 전체 열차 정보 목록 가져오기
    suspend fun getTrains(): List<Train>

    // 열차 번호로 특정 열차 정보 가져오기
    suspend fun getTrain(trainNo: String): Train?

    suspend fun getTrainUpdatedAt(): Long? = null

}
