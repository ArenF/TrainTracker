package com.choochoo.traintracker.ui.sheet

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.choochoo.traintracker.ui.detail.ArrivalUiModel
import com.choochoo.traintracker.databinding.ItemSheetArrivalBinding

private val SheetDiff = object : DiffUtil.ItemCallback<ArrivalUiModel>() {
    override fun areItemsTheSame(old: ArrivalUiModel, new: ArrivalUiModel) = old.trainNo == new.trainNo
    override fun areContentsTheSame(old: ArrivalUiModel, new: ArrivalUiModel) = old == new
}

/** 시트 안 방면 카드의 한 줄 (행선지 / 열차번호 / 도착 시간) */
class SheetArrivalAdapter(
    private val onClick: (ArrivalUiModel) -> Unit
) : ListAdapter<ArrivalUiModel, SheetArrivalAdapter.VH>(SheetDiff) {

    private var stationLineColor: Int = android.graphics.Color.GRAY

    fun setStationLineColor(color: Int) {
        if (stationLineColor == color) return
        stationLineColor = color
        notifyItemRangeChanged(0, itemCount)
    }

    class VH(val binding: ItemSheetArrivalBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemSheetArrivalBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            root.background = createRowBackground(root.resources.displayMetrics.density)
            destination.text = item.destination
            trainNo.text = if (item.isLastTrain) "${item.trainNo} · 막차" else item.trainNo
            eta.text = item.etaText
            root.isActivated = item.isSelected
            root.setOnClickListener { onClick(item) }
        }
    }

    private fun ItemSheetArrivalBinding.createRowBackground(density: Float): StateListDrawable {
        val selected = GradientDrawable().apply {
            cornerRadius = 12 * density
            setColor(ContextCompat.getColor(root.context, com.choochoo.traintracker.R.color.arrival_highlight))
            setStroke((2 * density).toInt(), stationLineColor)
        }
        val normal = GradientDrawable().apply {
            cornerRadius = 12 * density
            setColor(ContextCompat.getColor(root.context, com.choochoo.traintracker.R.color.white))
            setStroke((1 * density).toInt(), ContextCompat.getColor(root.context, com.choochoo.traintracker.R.color.sheet_border))
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_activated), selected)
            addState(intArrayOf(), normal)
        }
    }
}
