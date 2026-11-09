package com.choochoo.traintracker.data.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.choochoo.traintracker.data.ui.detail.DetailUiState
import com.choochoo.traintracker.data.ui.source.ArrivalSource
import com.choochoo.traintracker.data.ui.source.DummyArrivalSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.collections.filter

class DetailViewModel(handle: SavedStateHandle) : ViewModel() {

    val stationName: String = handle.get<String>(ARG_STATION).orEmpty()

    // TODO(Phase 2): ArrivalRepository(역할 2)를 감싼 어댑터로 교체 (이 한 줄만 바꾸면 됨)
    private val source: ArrivalSource = DummyArrivalSource()

    private val selectedLine = MutableStateFlow(0)
    private val selectedTrainNo = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DetailUiState> = combine(
        source.observeArrivals(stationName), selectedLine, selectedTrainNo
    ) { all, line, selected ->
        val list = all.filter { it.updnLine == line }
            .map { it.copy(isSelected = it.trainNo == selected) }
        DetailUiState(
            stationName = stationName,
            selectedLine = line,
            arrivals = list,
            // 갱신으로 선택한 열차가 목록에서 사라지면 선택 해제로 본다
            selectedTrainNo = selected?.takeIf { s -> list.any { it.trainNo == s } },
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState(stationName))

    fun selectLine(line: Int) {
        if (selectedLine.value == line) return
        selectedLine.value = line
        selectedTrainNo.value = null   // 방향을 바꾸면 선택 초기화
    }

    /** 한 번에 한 열차만 선택. 같은 열차를 다시 누르면 선택 해제 */
    fun toggleTrain(trainNo: String) {
        selectedTrainNo.value = if (selectedTrainNo.value == trainNo) null else trainNo
    }

    companion object {
        const val ARG_STATION = "stationName"
    }
}
