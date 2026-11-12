package com.choochoo.traintracker.data.ui.sheet

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.choochoo.traintracker.data.ui.detail.ArrivalUiModel
import com.choochoo.traintracker.data.ui.source.ArrivalSource
import com.choochoo.traintracker.data.ui.source.DummyArrivalSource
import com.choochoo.traintracker.data.ui.source.DummyStationSource
import com.choochoo.traintracker.data.ui.source.StationSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class StationSheetViewModel(handle: SavedStateHandle) : ViewModel() {

    // TODO(Phase 2): 실제 Repository 어댑터 / assets JSON 구현으로 교체 (이 두 줄만 바꾸면 된다)
    private val arrivalSource: ArrivalSource = DummyArrivalSource()
    private val stationSource: StationSource = DummyStationSource()

    private val allStations = stationSource.stations().map { it.stationName }
    private val station = MutableStateFlow(handle.get<String>(ARG_STATION).orEmpty())
    private val selectedTrainNo = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SheetUiState> = station.flatMapLatest { name ->
        combine(arrivalSource.observeArrivals(name), selectedTrainNo) { all, selected ->
            val inner = all.filter { it.updnLine == 0 }.take(MAX_ROWS)
            val outer = all.filter { it.updnLine == 1 }.take(MAX_ROWS)
            // 갱신으로 선택한 열차가 사라지면 선택을 해제한다
            val keep = selected?.takeIf { s -> (inner + outer).any { it.trainNo == s } }
            val neighbors = neighborsOf(allStations, name)
            SheetUiState(
                stationName = name,
                prevStation = neighbors?.first,
                nextStation = neighbors?.second,
                inner = inner.withSelection(keep),
                outer = outer.withSelection(keep),
                selectedTrainNo = keep,
                updatedAt = formatClock(System.currentTimeMillis()),
                isLoading = false
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SheetUiState(station.value))

    /** 이전/다음 역을 누르면 시트 안에서 역을 바꾼다. 선택은 초기화한다. */
    fun changeStation(name: String) {
        if (station.value == name) return
        selectedTrainNo.value = null
        station.value = name
    }

    /** 한 번에 한 열차만 선택. 같은 열차를 다시 누르면 해제 */
    fun toggleTrain(trainNo: String) {
        selectedTrainNo.value = if (selectedTrainNo.value == trainNo) null else trainNo
    }

    companion object {
        const val ARG_STATION = "stationName"
        private const val MAX_ROWS = 3
    }
}

private fun List<ArrivalUiModel>.withSelection(trainNo: String?) =
    map { it.copy(isSelected = it.trainNo == trainNo) }
