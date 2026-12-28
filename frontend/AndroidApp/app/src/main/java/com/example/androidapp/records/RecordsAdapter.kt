package com.example.androidapp.records

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import com.example.androidapp.R
import com.example.androidapp.databinding.RowDayBinding
import com.example.androidapp.databinding.RowRecordBinding
import com.example.androidapp.databinding.RowTotalBinding
import com.example.androidapp.meals.toReadableDate

// Author: Junie
internal class RecordsAdapter(
    private val onOpen: (RecordItem.Entry) -> Unit
) : ListAdapter<RecordItem, RecordsAdapter.Row>(Differences) {

    class Row(val binding: ViewBinding) : RecyclerView.ViewHolder(binding.root)

    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is RecordItem.Day -> R.layout.row_day
        is RecordItem.Entry -> R.layout.row_record
        is RecordItem.Total -> R.layout.row_total
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Row {
        val inflater = LayoutInflater.from(parent.context)
        return Row(
            when (viewType) {
                R.layout.row_day -> RowDayBinding.inflate(inflater, parent, false)
                R.layout.row_record -> RowRecordBinding.inflate(inflater, parent, false)
                else -> RowTotalBinding.inflate(inflater, parent, false)
            }
        )
    }

    override fun onBindViewHolder(holder: Row, position: Int) {
        when (val item = getItem(position)) {
            is RecordItem.Day -> (holder.binding as RowDayBinding).day.text = item.date.toReadableDate()
            is RecordItem.Entry -> (holder.binding as RowRecordBinding).bind(item)
            is RecordItem.Total -> (holder.binding as RowTotalBinding).total.apply {
                text = item.text
                setTextColor(context.getColor(item.metric.color))
            }
        }
    }

    private fun RowRecordBinding.bind(entry: RecordItem.Entry) {
        val context = root.context
        val color = context.getColor(entry.metric.color)
        icon.setImageResource(entry.metric.icon)
        icon.imageTintList = ColorStateList.valueOf(color)
        icon.backgroundTintList =
            ColorStateList.valueOf(ColorUtils.blendARGB(context.getColor(R.color.surface), color, 0.14f))
        title.text = entry.title
        details.text = entry.details
        details.isVisible = entry.details.isNotBlank()
        photo.isVisible = entry.hasPhoto
        amount.text = entry.amount
        root.setOnClickListener { onOpen(entry) }
    }

    private object Differences : DiffUtil.ItemCallback<RecordItem>() {
        override fun areItemsTheSame(oldItem: RecordItem, newItem: RecordItem): Boolean = when (oldItem) {
            is RecordItem.Day -> oldItem == newItem
            is RecordItem.Entry ->
                newItem is RecordItem.Entry && oldItem.metric == newItem.metric && oldItem.id == newItem.id
            is RecordItem.Total ->
                newItem is RecordItem.Total && oldItem.metric == newItem.metric && oldItem.date == newItem.date
        }

        override fun areContentsTheSame(oldItem: RecordItem, newItem: RecordItem) = oldItem == newItem
    }
}