package com.choochoo.traintracker.data.ui.search

import androidx.lifecycle.ViewModel
import com.choochoo.traintracker.data.model.StationInfo
import com.choochoo.traintracker.data.ui.source.DummyStationSource
import com.choochoo.traintracker.data.ui.source.StationSource

class SearchViewModel : ViewModel() {

    // TODO(Phase 2): assets JSON(T2)을 읽는 StationSource 구현으로 교체
    private val source: StationSource = DummyStationSource()
    private val stations: List<StationInfo> = source.stations()

    //
    fun filter(query: String): List<StationInfo> = filterStations(stations, query)

    /** 키보드 검색 버튼용: 정확히 일치하는 역이 있을 때만 반환 */
    fun findExact(query: String): String? = stations.map { it.stationName }.firstOrNull { it == query.trim() }
}

/** 부분 일치. 앞글자가 맞는 역을 위로 올린다. 빈 입력은 빈 목록. */
fun filterStations(stations: List<StationInfo>, query: String): List<StationInfo> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    return stations.filter { it.stationName.contains(q) }.sortedBy { if (it.stationName.startsWith(q)) 0 else 1 }
}
