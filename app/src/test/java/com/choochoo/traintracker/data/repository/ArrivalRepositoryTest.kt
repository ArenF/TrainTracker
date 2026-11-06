package com.choochoo.traintracker.data.repository

import com.choochoo.traintracker.data.dao.TestArrivalDao
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.assertEquals

class ArrivalRepositoryTest {

    @Test
    fun getArrivalsTest() = runBlocking {

        val arrivalDao = TestArrivalDao()
        val repository = ArrivalRepository(arrivalDao)

        val arrivals = repository.getArrivals("홍대입구")

        assertEquals(2, arrivals.size)
        assertEquals("홍대입구", arrivals[0].statnNm)
        assertEquals("2159", arrivals[0].btrainNo)
    }
}