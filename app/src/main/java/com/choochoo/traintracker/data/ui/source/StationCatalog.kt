package com.choochoo.traintracker.data.ui.source

import android.content.Context
import org.json.JSONObject

/**
 * 역 이름 목록과 이전/다음 역.
 *
 * edges는 (앞 역 -> 뒤 역) 쌍이고, 앞쪽에 있는 노선(본선)이 우선한다.
 * 그래서 분기역(성수, 신도림)도 본선 기준의 이전/다음 역이 나온다.
 * 지선 끝 역(신설동, 까치산)은 다음 역이 null이다.
 */
class StationCatalog(names: List<String>, edges: List<Pair<String, String>>) {

    val names: List<String> = names.distinct()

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

/** assets의 노선 JSON(stationsRoute.json)을 읽어 StationCatalog를 만든다. 한 번만 읽고 재사용한다. */
object StationCatalogLoader {

    // 파일 이름이 다르면 이 값만 바꾼다.
    private const val ASSET_NAME = "stationsRoute.json"

    @Volatile
    private var cached: StationCatalog? = null

    fun get(context: Context): StationCatalog =
        cached ?: synchronized(this) {
            cached ?: load(context.applicationContext).also { cached = it }
        }

    private fun load(context: Context): StationCatalog {
        val text = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        val root = JSONObject(text)

        val nodes = root.getJSONArray("nodes")
        val idToName = HashMap<String, String>(nodes.length() * 2)
        val names = ArrayList<String>(nodes.length())
        for (i in 0 until nodes.length()) {
            val node = nodes.getJSONObject(i)
            val name = node.getString("name")
            idToName[node.getString("id")] = name
            names += name
        }

        val edges = ArrayList<Pair<String, String>>()
        val lines = root.getJSONArray("lines")
        for (i in 0 until lines.length()) {
            val lineEdges = lines.getJSONObject(i).getJSONArray("edges")
            for (k in 0 until lineEdges.length()) {
                val pair = lineEdges.getJSONArray(k)
                val a = idToName[pair.getString(0)] ?: continue
                val b = idToName[pair.getString(1)] ?: continue
                edges += a to b
            }
        }
        return StationCatalog(names, edges)
    }
}
