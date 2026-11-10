package com.choochoo.traintracker.data.ui.detail

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.choochoo.traintracker.databinding.ItemArrivalBinding
import com.choochoo.traintracker.data.ui.detail.ArrivalUiModel

private val ArrivalDiff = object : DiffUtil.ItemCallback<ArrivalUiModel>() {
    override fun areItemsTheSame(old: ArrivalUiModel, new: ArrivalUiModel) = old.trainNo == new.trainNo
    override fun areContentsTheSame(old: ArrivalUiModel, new: ArrivalUiModel) = old == new
}

class ArrivalAdapter(
    private val onClick: (ArrivalUiModel) -> Unit
) : ListAdapter<ArrivalUiModel, ArrivalAdapter.VH>(ArrivalDiff) {

    class VH(val binding: ItemArrivalBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemArrivalBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            trainNo.text = item.trainNo
            destination.text = item.destination
            eta.text = item.etaText
            lastBadge.isVisible = item.isLastTrain
            root.isActivated = item.isSelected   // bg_arrival_item 선택 상태
            root.setOnClickListener { onClick(item) }
        }
    }
}
