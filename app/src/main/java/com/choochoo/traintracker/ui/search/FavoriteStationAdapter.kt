package com.choochoo.traintracker.ui.search

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.choochoo.traintracker.R

class FavoriteStationAdapter(
    private val onStationClick: (String) -> Unit
) : RecyclerView.Adapter<FavoriteStationAdapter.StationViewHolder>() {

    private val favoriteStations = mutableListOf<String>()

    class StationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val favoriteStationName: TextView = itemView.findViewById(R.id.favoriteStationName)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): StationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_favorite_station, parent, false)
        return StationViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: StationViewHolder,
        position: Int
    ) {
        val favoriteStation = favoriteStations[position]
        holder.favoriteStationName.text = favoriteStation
        holder.itemView.setOnClickListener {
            onStationClick(favoriteStation)
        }
    }

    override fun getItemCount(): Int {
        return favoriteStations.size
    }

    fun updateFavoriteStations(newFavoriteStations: List<String>) {
        favoriteStations.clear()
        favoriteStations.addAll(newFavoriteStations)
        notifyDataSetChanged()
    }
}
