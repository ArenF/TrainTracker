package com.choochoo.traintracker.data.ui.tracking

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** 추적 요청: 어떤 열차를, 어느 역 시트에서 골랐는지 */
data class TrackRequest(
    val trainNo: String,
    val stationName: String
)

/**
 * 추적 모드 요청을 화면 사이에 전달하는 Activity 범위 ViewModel.
 *
 * 하단 시트(XML Fragment)에서 track()을 부르면,
 * 지도 화면(Compose MainScreen)이 request를 받아 지도 탭으로 돌아가 해당 위치로 확대한다.
 * 처리한 뒤에는 consume()으로 비워서 같은 요청이 다시 실행되지 않게 한다.
 *
 * TODO: 실데이터 연동 후 열차 위치가 갱신될 때마다 따라가는 실제 트래킹으로 확장
 */
class TrackingViewModel : ViewModel() {

    private val _request = MutableStateFlow<TrackRequest?>(null)
    val request: StateFlow<TrackRequest?> = _request

    fun track(trainNo: String, stationName: String) {
        _request.value = TrackRequest(trainNo, stationName)
    }

    fun consume() {
        _request.value = null
    }
}
