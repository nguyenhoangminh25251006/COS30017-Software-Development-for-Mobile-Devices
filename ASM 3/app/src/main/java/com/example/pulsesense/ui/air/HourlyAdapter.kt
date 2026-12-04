package com.example.pulsesense.ui.air

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pulsesense.R
import com.example.pulsesense.data.remote.HourForecast
import com.example.pulsesense.data.remote.WeatherCode
import com.example.pulsesense.databinding.ItemHourBinding
import com.example.pulsesense.domain.AqiLevel
import com.example.pulsesense.ui.common.color
import com.example.pulsesense.ui.common.colorRes

/** RecyclerView ngang dự báo 12 giờ (layout hàng khác hoàn toàn với History). */
class HourlyAdapter : ListAdapter<HourForecast, HourlyAdapter.VH>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemHourBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position), getItem(position).isNow)

    class VH(private val b: ItemHourBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(h: HourForecast, isNow: Boolean) {
            val ctx = b.root.context
            b.root.setBackgroundResource(if (isNow) R.drawable.bg_card_selected else R.drawable.bg_card_small)
            b.txtHour.text = if (isNow) ctx.getString(R.string.hour_now) else h.hourLabel
            b.txtHour.setTextColor(ctx.color(if (isNow) R.color.ps_teal else R.color.ps_text_sub))
            val sunny = WeatherCode.isSunny(h.weatherCode)
            b.imgWeather.setImageResource(if (sunny) R.drawable.ic_sun else R.drawable.ic_cloud)
            b.imgWeather.imageTintList = ColorStateList.valueOf(ctx.color(if (sunny) R.color.zone_moderate else R.color.ps_text_sub))
            b.txtTemp.text = h.temperatureC?.let { "${it.toInt()}°" } ?: "—"
            b.txtAqi.text = h.aqi?.toString() ?: "—"
            h.aqi?.let { b.dotAqi.backgroundTintList = ColorStateList.valueOf(ctx.color(AqiLevel.of(it).colorRes())) }
            b.root.contentDescription = ctx.getString(
                R.string.cd_hour, b.txtHour.text, b.txtTemp.text, ctx.getString(WeatherCode.describe(h.weatherCode)), b.txtAqi.text,
            )
        }
    }

    object Diff : DiffUtil.ItemCallback<HourForecast>() {
        override fun areItemsTheSame(a: HourForecast, b: HourForecast) = a.hourLabel == b.hourLabel
        override fun areContentsTheSame(a: HourForecast, b: HourForecast) = a == b
    }
}
