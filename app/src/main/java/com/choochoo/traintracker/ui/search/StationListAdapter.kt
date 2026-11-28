package com.choochoo.traintracker.ui.search

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import com.choochoo.traintracker.data.model.StationInfo
import com.choochoo.traintracker.ui.LineBadgeRenderer
import com.choochoo.traintracker.R

class StationListAdapter (
    private val onStationClick: (String) -> Unit,
    private val onFavoriteClick: (String) -> Unit
): RecyclerView.Adapter<StationListAdapter.StationViewHolder>() {
    private val stations = mutableListOf<StationInfo>()
    private var favoriteStations: List<String> = emptyList()


    class StationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView){
        val stationName: TextView =
            itemView.findViewById(R.id.stationName)
        val lineBadges: LinearLayout =
            itemView.findViewById(R.id.lineBadges)
        val favoriteButton: ImageButton  =
            itemView.findViewById(R.id.favoriteStationButton)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): StationViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.item_search_station, parent, false)

        return StationViewHolder(itemView)
    }

    override fun onBindViewHolder(
        holder: StationViewHolder,
        position: Int
    ) {
        val station = stations[position]

        holder.stationName.text = station.stationName

        LineBadgeRenderer.render(holder.lineBadges, station.lineNames)

        holder.itemView.setOnClickListener{
            onStationClick(station.stationName)
        }

        holder.favoriteButton.setImageResource(
            if (station.stationName in favoriteStations) {
                R.drawable.ic_star_filled
            } else {
                R.drawable.ic_star_outline
            }
        )

        holder.favoriteButton.setOnClickListener {
            onFavoriteClick(station.stationName)
        }
    }

    override fun getItemCount(): Int = stations.size

    fun updateStations(newStations: List<StationInfo>){
        stations.clear()
        stations.addAll(newStations)
        notifyDataSetChanged()
    }

    fun updateFavorites(favorites: List<String>) {
        favoriteStations = favorites
        notifyDataSetChanged()
    }
}
