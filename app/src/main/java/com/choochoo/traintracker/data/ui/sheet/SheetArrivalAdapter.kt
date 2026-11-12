package com.choochoo.traintracker.data.ui.sheet

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.choochoo.traintracker.data.ui.detail.ArrivalUiModel
import com.choochoo.traintracker.databinding.ItemSheetArrivalBinding

private val SheetDiff = object : DiffUtil.ItemCallback<ArrivalUiModel>() {
    override fun areItemsTheSame(old: ArrivalUiModel, new: ArrivalUiModel) = old.trainNo == new.trainNo
    override fun areContentsTheSame(old: ArrivalUiModel, new: ArrivalUiModel) = old == new
}

/** 시트 안 방면 카드의 한 줄 (행선지 / 열차번호 / 도착 시간) */
class SheetArrivalAdapter(
    private val onClick: (ArrivalUiModel) -> Unit
) : ListAdapter<ArrivalUiModel, SheetArrivalAdapter.VH>(SheetDiff) {

    class VH(val binding: ItemSheetArrivalBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemSheetArrivalBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            destination.text = item.destination
            trainNo.text = if (item.isLastTrain) "${item.trainNo} · 막차" else item.trainNo
            eta.text = item.etaText
            root.isActivated = item.isSelected
            root.setOnClickListener { onClick(item) }
        }
    }
}
