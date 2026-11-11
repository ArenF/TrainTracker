package com.choochoo.traintracker.data.ui.search

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.choochoo.traintracker.R

/**
 * 1. 자동완성 필터를 거친 역 목록을 만든다.
 * 2-1. 받아온 목록을 각 역 이름을 기획한 화면 구성에 맞게 행에 넣는다.
 * 2-2. 행 클릭시 클릭한 해당 역 이름을 onStationClick으로 전달한다.
 * 3. 각 행들을 요청받으면 RecyclerView 가 목록으로 배치하여 화면에 보여진다.
 */


// 클릭 콜백 함수를 생성자로 전달받아서 저장
class StationListAdapter (
    private val onStationClick: (String) -> Unit
): RecyclerView.Adapter<StationListAdapter.StationViewHolder>() {
            // 표시할 역 이름 목록
            private val stations = mutableListOf<String>()

    // item_search_station 레이아웃에 stationName 뷰 찾기
    class StationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView){
        val stationName: TextView = itemView.findViewById(R.id.stationName)
    }

    // ViewHolder 객체 생성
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

        holder.stationName.text = station
        holder.itemView.setOnClickListener{
            onStationClick(station)
        }
    }

    // 현재 목록의 항목 수를 반환
    override fun getItemCount(): Int = stations.size

    // 기존 stations 내용을 검색 변경점에 따라 새 목록으로 교체
    fun updateStations(newStations: List<String>){
        stations.clear()
        stations.addAll(newStations)
        notifyDataSetChanged()
    }
}
