package com.choochoo.traintracker.ui.search

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * 검색 화면 -> 지도 화면으로 "이 역을 골랐다"를 전달하는 Activity 공유 ViewModel.
 * 받는 쪽(MainScreen)이 처리한 뒤 consume()으로 비운다. (같은 역을 다시 골라도 다시 동작하도록)
 */
class StationSelectViewModel : ViewModel() {
    private val _selected = MutableStateFlow<String?>(null)
    val selected: StateFlow<String?> = _selected

    fun select(stationName: String) {
        _selected.value = stationName
        _focus.value = stationName
    }
    fun consume() { _selected.value = null }

    // 시트 안에서 이전/다음 역을 눌렀을 때: 시트는 그대로 두고 지도 카메라만 옮긴다
    private val _focus = MutableStateFlow<String?>(null)
    val focus: StateFlow<String?> = _focus

    fun focusOn(stationName: String) { _focus.value = stationName }
    fun consumeFocus() { _focus.value = null }
}
