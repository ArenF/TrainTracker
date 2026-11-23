package com.choochoo.traintracker.data.ui.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.choochoo.traintracker.data.model.StationInfo
import com.choochoo.traintracker.data.ui.source.StationCatalogLoader

class SearchViewModel(application: Application) : AndroidViewModel(application) {

    private val stations: List<StationInfo> = StationCatalogLoader.get(application).stations
    private val seoulMetroLines = (1..9).map { it.toString() } + listOf("우이신설선", "신림선")
    val lineNames: List<String> = (seoulMetroLines + stations.flatMap { it.lineNames }
        .distinct()
        .sortedWith(compareBy<String> { it.toIntOrNull() ?: Int.MAX_VALUE }.thenBy { it }))
        .distinct()

    fun filter(query: String, lineName: String? = null): List<StationInfo> =
        filterStations(stations, query, lineName)

    fun findExact(query: String, lineName: String? = null): String? =
        filter(query, lineName).firstOrNull { it.stationName == query.trim() }?.stationName
}
fun filterStations(all: List<StationInfo>, query: String, lineName: String? = null): List<StationInfo> {
    val q = query.trim()
    return all.filter { station ->
        (lineName == null || lineName in station.lineNames) &&
            (q.isEmpty() || station.stationName.contains(q))
    }.let { matches ->
        if (q.isEmpty()) matches else matches.sortedBy { if (it.stationName.startsWith(q)) 0 else 1 }
    }
}
