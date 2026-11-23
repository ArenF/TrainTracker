package com.choochoo.traintracker.data.ui.source

import android.content.Context
import com.choochoo.traintracker.data.model.StationInfo
import org.json.JSONObject

/**
 * 역 이름 목록과 이전/다음 역.
 *
 * edges는 (앞 역 -> 뒤 역) 쌍이고, 앞쪽에 있는 노선(본선)이 우선한다.
 * 그래서 분기역(성수, 신도림)도 본선 기준의 이전/다음 역이 나온다.
 * 지선 끝 역(신설동, 까치산)은 다음 역이 null이다.
 */
class StationCatalog(stations: List<StationInfo>, edges: List<Pair<String, String>>) {

    val stations: List<StationInfo> = stations.distinctBy { it.stationName }
    val names: List<String> = this.stations.map { it.stationName }

    private val prev = HashMap<String, String>()
    private val next = HashMap<String, String>()

    init {
        for ((a, b) in edges) {
            if (a !in next) next[a] = b
            if (b !in prev) prev[b] = a
        }
    }

    fun prevOf(name: String): String? = prev[name]
    fun nextOf(name: String): String? = next[name]
}

/** 역 정보와 노선 경로 assets를 읽어 StationCatalog를 만들고 재사용한다. */
object StationCatalogLoader {

    private const val STATIONS_ASSET_NAME = "stations.json"
    private const val ROUTE_ASSET_NAME = "stationsRoute.json"

    @Volatile
    private var cached: StationCatalog? = null

    fun get(context: Context): StationCatalog =
        cached ?: synchronized(this) {
            cached ?: load(context.applicationContext).also { cached = it }
        }

    private fun load(context: Context): StationCatalog {
        val stationsText = context.assets.open(STATIONS_ASSET_NAME).bufferedReader().use { it.readText() }
        val stationsRoot = JSONObject(stationsText)
        val stationArray = stationsRoot.getJSONArray("stations")
        val idToName = HashMap<String, String>(stationArray.length() * 2)
        val stations = ArrayList<StationInfo>(stationArray.length())
        for (i in 0 until stationArray.length()) {
            val station = stationArray.getJSONObject(i)
            val id = station.getString("id")
            val name = station.getString("name")
            idToName[id] = name
            val lineNamesJson = station.getJSONArray("lineNames")
            val lineNames = List(lineNamesJson.length()) { index -> lineNamesJson.getString(index) }
            stations += StationInfo(name, lineNames)
        }

        val routeText = context.assets.open(ROUTE_ASSET_NAME).bufferedReader().use { it.readText() }
        val routeRoot = JSONObject(routeText)
        val edges = ArrayList<Pair<String, String>>()
        val lines = routeRoot.getJSONArray("lines")
        for (i in 0 until lines.length()) {
            val line = lines.getJSONObject(i)
            val lineEdges = line.getJSONArray("edges")
            for (k in 0 until lineEdges.length()) {
                val pair = lineEdges.getJSONArray(k)
                val a = idToName[pair.getString(0)] ?: continue
                val b = idToName[pair.getString(1)] ?: continue
                edges += a to b
            }
        }
        return StationCatalog(stations, edges)
    }
}
