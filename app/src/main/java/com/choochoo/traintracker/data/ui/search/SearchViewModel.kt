package com.choochoo.traintracker.data.ui.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.choochoo.traintracker.data.ui.source.StationCatalogLoader

class SearchViewModel(application: Application) : AndroidViewModel(application) {

    private val names: List<String> = StationCatalogLoader.get(application).names

    fun filter(query: String): List<String> = filterStations(names, query)

    fun findExact(query: String): String? = names.firstOrNull { it == query.trim() }
}
fun filterStations(all: List<String>, query: String): List<String> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    return all.filter { it.contains(q) }.sortedBy { if (it.startsWith(q)) 0 else 1 }
}
