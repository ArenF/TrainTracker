package com.choochoo.traintracker.data.repository

import com.choochoo.traintracker.data.dao.TestTrainDao
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.assertEquals

class TrainRepositoryTest {

    @Test
    fun getTrainsTest() = runBlocking {

        val trainDao = TestTrainDao()
        val repository = TrainRepository(trainDao)

        val trains = repository.getTrains()

        // 열차 데이터 개수 확인
        assertEquals(2, trains.size)

        // 첫 번째 열차 정보 확인
        assertEquals("2159", trains[0].trainNo)
        assertEquals("홍대입구", trains[0].statnNm)
    }
}