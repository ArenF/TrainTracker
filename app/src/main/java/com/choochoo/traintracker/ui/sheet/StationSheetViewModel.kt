package com.choochoo.traintracker.ui.sheet

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.choochoo.traintracker.data.dao.FirebaseArrivalDao
import com.choochoo.traintracker.data.repository.ArrivalRepository
import com.choochoo.traintracker.ui.detail.ArrivalUiModel
import com.choochoo.traintracker.ui.source.ArrivalSource
import com.choochoo.traintracker.ui.source.RealtimeArrivalSource
import com.choochoo.traintracker.data.station.StationCatalogLoader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class StationSheetViewModel(
    application: Application,
    handle: SavedStateHandle
) : AndroidViewModel(application) {

    private val catalog = StationCatalogLoader.get(application)
    private val arrivalSource: ArrivalSource =
        RealtimeArrivalSource(ArrivalRepository(FirebaseArrivalDao()))

    private val station = MutableStateFlow(handle.get<String>(ARG_STATION).orEmpty())
    private val selectedTrainNo = MutableStateFlow<String?>(null)
    private val refreshRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val uiState: StateFlow<SheetUiState> = station.flatMapLatest { name ->
        val lineNames = catalog.stations.firstOrNull {it.stationName == name}?.lineNames.orEmpty()
        val prev = catalog.prevOf(name)
        val next = catalog.nextOf(name)
        combine(arrivalSource.observeArrivals(name, lineNames, refreshRequests), selectedTrainNo) { all, selected ->
            val towardPrev = all.filter {
                prev != null && it.updnLine == 0
            }.take(MAX_ROWS)

            val towardNext = all.filter {
                next != null && it.updnLine == 1
            }.take(MAX_ROWS)
            // 방면이 이전/다음 역과 맞지 않는 열차(지선 등)는 표시하지 않는다. 원인 확인용 로그만 남긴다.
            val shown = towardPrev.size + towardNext.size
            if (all.size > shown) {
                Log.d(TAG, "$name: 방면 불일치 ${all.size - shown}건 -> " +
                    all.filter { it !in towardPrev && it !in towardNext }
                        .joinToString { "${it.trainNo}(${it.headingTo.ifEmpty { "?" }})" })
            }

            // 갱신으로 선택한 열차가 사라지면 선택을 해제한다
            val keep = selected?.takeIf { s -> (towardPrev + towardNext).any { it.trainNo == s } }
            SheetUiState(
                stationName = name,
                lineNames = lineNames,
                prevStation = prev,
                nextStation = next,
                towardPrev = towardPrev.withSelection(keep),
                towardNext = towardNext.withSelection(keep),
                selectedTrainNo = keep,
                updatedAt = formatClock(System.currentTimeMillis()),
                isLoading = false
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SheetUiState(station.value,
        lineNames = catalog.stations
            .firstOrNull { it.stationName == station.value }
            ?. lineNames
            .orEmpty())
    )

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

    fun refresh() {
        refreshRequests.tryEmit(Unit)
    }

    companion object {
        const val ARG_STATION = "stationName"
        private const val TAG = "StationSheet"
        private const val MAX_ROWS = 3
    }
}

private fun List<ArrivalUiModel>.withSelection(trainNo: String?) =
    map { it.copy(isSelected = it.trainNo == trainNo) }
