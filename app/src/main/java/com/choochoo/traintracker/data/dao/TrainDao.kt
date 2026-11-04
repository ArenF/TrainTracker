package com.choochoo.traintracker.data.dao

import com.choochoo.traintracker.data.model.Train

interface TrainDao {

    // 열차 정보 목록 가져오기
    suspend fun getTrains(): List<Train>
}