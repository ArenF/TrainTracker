package com.choochoo.traintracker.data.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.navigation.NavController

/*
    스크린 매니저는
    코루틴을 통한 사이드 이펙트 함수를 통해서
    화면 전환을 위한 기능을 제공하는 코드입니다.

    불러오는 방식은
    private val screenManager by activityViewModels()

    private fun goMap() {
        screenManager.switchTo(SCREEN.MAP)
    }
*/

enum class SCREEN {
    MAP, SEARCH, DETAIL
}

// ViewModel로 인스턴스 형태로 앱 내부에 공유 및 저장.
class ScreenMananger : ViewModel() {

    var curScreen by mutableStateOf(SCREEN.MAP)

    var navController: NavController? = null

    fun switchTo(screen: SCREEN) {
        curScreen = screen
    }

}