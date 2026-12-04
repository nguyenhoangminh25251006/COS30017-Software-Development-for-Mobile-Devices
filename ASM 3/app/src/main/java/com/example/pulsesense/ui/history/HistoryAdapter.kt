package com.example.pulsesense.ui.history

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pulsesense.R
import com.example.pulsesense.databinding.ItemHistoryHeaderBinding
import com.example.pulsesense.databinding.ItemSessionBinding
import com.example.pulsesense.domain.SessionSource
import com.example.pulsesense.ui.common.Formatters
import com.example.pulsesense.ui.common.color
import com.example.pulsesense.ui.common.colorRes

/**
 * ListAdapter + DiffUtil: chỉ cập nhật những hàng thay đổi (có animation sẵn)
 * thay vì notifyDataSetChanged(). Hai view type: tiêu đề ngày và thẻ phiên đo.
 */
class HistoryAdapter(
    private val onClick: (HistoryItem.Row) -> Unit,
) : ListAdapter<HistoryItem, RecyclerView.ViewHolder>(Diff) {

    override fun getItemViewType(position: Int) = when (getItem(position)) {
        is HistoryItem.Header -> TYPE_HEADER
        is HistoryItem.Row -> TYPE_ROW
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) HeaderVH(ItemHistoryHeaderBinding.inflate(inflater, parent, false))
        else RowVH(ItemSessionBinding.inflate(inflater, parent, false))
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is HistoryItem.Header -> (holder as HeaderVH).bind(item)
            is HistoryItem.Row -> (holder as RowVH).bind(item)
        }
    }

    class HeaderVH(private val b: ItemHistoryHeaderBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: HistoryItem.Header) { b.txtHeader.text = Formatters.dayHeader(b.root.context, item.dayStart) }
    }

    inner class RowVH(private val b: ItemSessionBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: HistoryItem.Row) {
            val s = item.session
            val ctx = b.root.context
            val zoneColor = ctx.color(item.zone.colorRes())
            b.imgHeart.imageTintList = ColorStateList.valueOf(zoneColor)
            b.iconBg.backgroundTintList = ColorStateList.valueOf(zoneColor).withAlpha(46)
            b.txtBpm.text = s.avgBpm.toString()
            b.chipTag.setText(s.activity.labelRes)
            b.chipTag.setTextColor(zoneColor)
            b.chipTag.chipStrokeColor = ColorStateList.valueOf(zoneColor)
            val meta = buildList {
                add(ctx.getString(item.zone.labelRes))
                add(Formatters.time(s.startedAt))
                s.spo2?.let { add("SpO₂ $it%") }
                add(ctx.getString(s.source.labelRes))
            }.joinToString(" · ")
            b.txtMeta.text = meta
            b.spark.compact = true
            b.spark.lineColor = zoneColor
            b.spark.setValues(if (s.source == SessionSource.MANUAL) emptyList() else s.samples)
            b.root.contentDescription = ctx.getString(
                R.string.cd_session_row, s.avgBpm, ctx.getString(s.activity.labelRes), Formatters.dateTime(s.startedAt),
            )
            b.root.setOnClickListener { onClick(item) }
        }
    }

    object Diff : DiffUtil.ItemCallback<HistoryItem>() {
        override fun areItemsTheSame(old: HistoryItem, new: HistoryItem) = old.key == new.key
        override fun areContentsTheSame(old: HistoryItem, new: HistoryItem) = old == new
    }

    companion object {
        const val TYPE_HEADER = 0
        const val TYPE_ROW = 1
    }
}
