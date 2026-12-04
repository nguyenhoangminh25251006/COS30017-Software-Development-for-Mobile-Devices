package com.example.pulsesense.ui.history

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.pulsesense.R

/**
 * Vuốt trái để xoá (Figma 13b_history_swipe_delete). Vẽ nền đỏ + icon thùng rác
 * phía sau hàng; tiêu đề ngày không vuốt được.
 */
class SwipeToDeleteCallback(
    private val onSwiped: (position: Int) -> Unit,
) : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {

    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4C0519.toInt() }
    private val rect = RectF()

    override fun getSwipeDirs(rv: RecyclerView, vh: RecyclerView.ViewHolder): Int =
        if (vh.itemViewType == HistoryAdapter.TYPE_ROW) super.getSwipeDirs(rv, vh) else 0

    override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder) = false

    override fun onSwiped(vh: RecyclerView.ViewHolder, direction: Int) = onSwiped(vh.bindingAdapterPosition)

    override fun onChildDraw(
        c: Canvas, rv: RecyclerView, vh: RecyclerView.ViewHolder,
        dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean,
    ) {
        val item = vh.itemView
        if (dX < 0) {
            val d = item.resources.displayMetrics.density
            rect.set(item.left.toFloat(), item.top.toFloat() + 4 * d, item.right.toFloat(), item.bottom.toFloat() - 4 * d)
            c.drawRoundRect(rect, 22 * d, 22 * d, bg)
            ContextCompat.getDrawable(item.context, R.drawable.ic_delete)?.apply {
                setTint(ContextCompat.getColor(item.context, R.color.zone_peak))
                val size = (24 * d).toInt()
                val left = item.right - (32 * d).toInt() - size
                val top = item.top + (item.height - size) / 2
                setBounds(left, top, left + size, top + size)
                draw(c)
            }
        }
        super.onChildDraw(c, rv, vh, dX, dY, actionState, isCurrentlyActive)
    }
}
