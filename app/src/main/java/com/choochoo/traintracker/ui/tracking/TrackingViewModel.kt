package com.choochoo.traintracker.ui.tracking

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.choochoo.traintracker.data.dao.FirebaseTrainDao
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.data.repository.TrainRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.collections.emptyList

data class TrackRequest(val trainNo: String, val stationName: String)

/**
 * 시트의 추적 버튼 -> 지도(MainScreen)로 전달하는 Activity 공유 ViewModel.
 * MainScreen 이 사용하는 request / consume() 과 같은 형태다.
 */
class TrackingViewModel : ViewModel() {

    private val repository = TrainRepository(FirebaseTrainDao())

    private val _trains = MutableStateFlow<List<Train>>(emptyList())
    val trains: StateFlow<List<Train>> = _trains

    private val _request = MutableStateFlow<TrackRequest?>(null)
    val request: StateFlow<TrackRequest?> = _request

    init {
        viewModelScope.launch {
            while (isActive) {
                try {
                    _trains.value = repository.getTrains()
                } catch (e: Exception) {
                    Log.e(
                        "TrackingViewModel",
                        "열차 목록 갱신 실패. 오류 목록 $e"
                    )
                }
                delay(REFRESH_MS)
            }
        }
    }


    fun track(trainNo: String, stationName: String) { _request.value = TrackRequest(trainNo, stationName) }
    fun consume() { _request.value = null }

    companion object {
        private const val REFRESH_MS: Long = 30_000L
    }
}
