package com.choochoo.traintracker.data.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

/*
    스크린 매니저는
    코루틴을 통한 사이드 이펙트 함수를 통해서
    화면 전환을 위한 기능을 제공하는 코드입니다.
*/

enum class Tab {
    MAP, SEARCH, DETAIL
}

sealed interface NavEvent {
    data class OpenStationDetail(val stationName: String): NavEvent
}

// ViewModel로 인스턴스 형태로 앱 내부에 공유 및 저장.
class ScreenViewModel : ViewModel() {

    var curTab by mutableStateOf(Tab.MAP)
        private set

    private val _events = Channel<NavEvent>()
    val events = _events.receiveAsFlow()

    fun showMap() {
        curTab = Tab.MAP
    }

    fun showSearch() {
        curTab = Tab.SEARCH
    }

    fun showDetail(stationName: String) {
        _events.trySend(NavEvent.OpenStationDetail(stationName))
    }

}