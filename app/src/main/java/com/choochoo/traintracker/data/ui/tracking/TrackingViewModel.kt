package com.choochoo.traintracker.data.ui.tracking

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class TrackRequest(val trainNo: String, val stationName: String)

/**
 * 시트의 추적 버튼 -> 지도(MainScreen)로 전달하는 Activity 공유 ViewModel.
 * MainScreen 이 사용하는 request / consume() 과 같은 형태다.
 */
class TrackingViewModel : ViewModel() {
    private val _request = MutableStateFlow<TrackRequest?>(null)
    val request: StateFlow<TrackRequest?> = _request

    fun track(trainNo: String, stationName: String) { _request.value = TrackRequest(trainNo, stationName) }
    fun consume() { _request.value = null }
}
