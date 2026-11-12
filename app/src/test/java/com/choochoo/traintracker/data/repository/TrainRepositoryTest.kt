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

    //getTrain
    @Test
    fun getTrainTest() = runBlocking {
        val trainDao = TestTrainDao()
        val repository = TrainRepository(trainDao)

        val train = repository.getTrain("2159")

        // 조회한 열차 번호 확인
        assertEquals("2159", train?.trainNo)

        // 조회한 열차 역 이름 확인
        assertEquals("홍대입구", train?.statnNm)
    }
}