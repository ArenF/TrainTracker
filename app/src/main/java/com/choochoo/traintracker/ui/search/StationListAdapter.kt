package com.choochoo.traintracker.ui.search

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import com.choochoo.traintracker.data.model.StationInfo
import com.choochoo.traintracker.ui.LineBadgeRenderer
import com.choochoo.traintracker.R


class StationListAdapter (
    private val onStationClick: (String) -> Unit
): RecyclerView.Adapter<StationListAdapter.StationViewHolder>() {
    private val stations = mutableListOf<StationInfo>()


    class StationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView){
        val stationName: TextView = itemView.findViewById(R.id.stationName)
        val lineBadges: LinearLayout = itemView.findViewById(R.id.lineBadges)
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

        // 역 이름 변경
        holder.stationName.text = station.stationName

        LineBadgeRenderer.render(holder.lineBadges, station.lineNames)

        // 행 클릭 시 클릭 콜백 함수에 역 이름 전달
        holder.itemView.setOnClickListener{
            onStationClick(station.stationName)
        }
    }

    // 현재 목록의 항목 수를 반환
    override fun getItemCount(): Int = stations.size

    // 기존 stations 내용을 검색 변경점에 따라 새 목록으로 교체
    fun updateStations(newStations: List<StationInfo>){
        stations.clear()
        stations.addAll(newStations)
        notifyDataSetChanged()
    }
}
