package com.choochoo.traintracker.data.ui.search

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.choochoo.traintracker.R
import com.choochoo.traintracker.data.model.StationInfo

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
    // 표시할 역 정보 목록
    private val stations = mutableListOf<StationInfo>()

    // item_search_station 레이아웃에 stationName 뷰와 lineBadges 뷰 찾
    class StationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView){
        val stationName: TextView = itemView.findViewById(R.id.stationName)
        val lineBadges: LinearLayout = itemView.findViewById(R.id.lineBadges)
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

        // 역 이름 변경
        holder.stationName.text = station.stationName

        // 환승 호선 배지 목록 초기화
        holder.lineBadges.removeAllViews()

        // 해당 역의 환승 호선 배지를 배지 뷰에 배치
        station.lineNames.forEach { lineName ->
            // 배지 동적 생성 및 배치
            val density = holder.itemView.resources.displayMetrics.density

            val badge = TextView(holder.itemView.context).apply{
                text = lineName
                textSize = 12f
                setTextColor(android.graphics.Color.WHITE)
                setPadding(
                    (8 * density).toInt(),
                    (4 * density).toInt(),
                    (8 * density).toInt(),
                    (4 * density).toInt())
                setBackgroundResource(R.drawable.bg_line_badge)
                val color = ContextCompat.getColor(context, badgeColor(lineName))
                backgroundTintList = ColorStateList.valueOf(color)
            }



            // 배지 추가
            holder.lineBadges.addView(
                badge,
                LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginStart = (4 * density).toInt()
                }
            )
        }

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

    // 각 호선 배지 색상 매치
    private fun badgeColor(lineName: String): Int = when (lineName){
        "1" -> R.color.line_1
        "2" -> R.color.line_2
        "3" -> R.color.line_3
        "4" -> R.color.line_4
        "5" -> R.color.line_5
        "6" -> R.color.line_6
        "7" -> R.color.line_7
        "8" -> R.color.line_8
        "9" -> R.color.line_9
        "경의중앙" -> R.color.line_gyeongui_jungang
        "수인분당" -> R.color.line_suin_bundang
        "신분당" -> R.color.line_shinbundang
        "공항철도" -> R.color.line_airport_railroad
        else -> android.R.color.darker_gray
    }
}
