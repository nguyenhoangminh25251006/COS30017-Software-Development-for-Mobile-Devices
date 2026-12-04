package com.example.pulsesense.ui.common

import android.content.Context
import androidx.annotation.ColorRes
import androidx.annotation.IdRes
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pulsesense.AppContainer
import com.example.pulsesense.PulseSenseApp
import com.example.pulsesense.R
import com.example.pulsesense.domain.AqiLevel
import com.example.pulsesense.domain.HeartZone
import com.example.pulsesense.domain.UiText
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Tạo ViewModelProvider.Factory lấy dependency từ [AppContainer]:
 *   private val vm: HomeViewModel by viewModels { appViewModelFactory { HomeViewModel(it.sessionRepository) } }
 */
inline fun <reified VM : ViewModel> appViewModelFactory(
    crossinline create: CreationExtras.(AppContainer) -> VM,
): ViewModelProvider.Factory = viewModelFactory {
    initializer { create((this[APPLICATION_KEY] as PulseSenseApp).container) }
}

/**
 * Chuyển sang một tab cấp cao (Home/History/Air/Settings) giống hệt khi bấm bottom nav.
 * Không dùng navigate(R.id.xxxFragment) trực tiếp: nó đẩy tab đó lên back stack của tab
 * hiện tại, rồi khi bấm Home, NavigationUI khôi phục lại đúng stack đó → kẹt, không về Home được.
 */
fun Fragment.openTab(@IdRes destinationId: Int) {
    requireActivity().findViewById<BottomNavigationView>(R.id.bottom_nav).selectedItemId = destinationId
}

/** Argument có kiểu cho các destination nhận `sessionId` (thay cho bundleOf không an toàn kiểu). */
fun sessionArgs(id: Long): android.os.Bundle = android.os.Bundle().apply { putLong(ARG_SESSION_ID, id) }

const val ARG_SESSION_ID = "sessionId"

val Fragment.container: AppContainer get() = (requireActivity().application as PulseSenseApp).container

/**
 * Bọc giá trị chỉ được xử lý một lần (snackbar, điều hướng) để LiveData không
 * phát lại sự kiện cũ sau khi xoay màn hình.
 */
class Event<out T>(private val content: T) {
    private var handled = false
    fun consume(): T? = if (handled) null else content.also { handled = true }
}

@ColorRes
fun HeartZone.colorRes(): Int = when (this) {
    HeartZone.LOW -> R.color.zone_low
    HeartZone.NORMAL -> R.color.zone_normal
    HeartZone.LIGHT -> R.color.zone_light
    HeartZone.MODERATE -> R.color.zone_moderate
    HeartZone.HARD -> R.color.zone_hard
    HeartZone.PEAK -> R.color.zone_peak
}

@ColorRes
fun AqiLevel.colorRes(): Int = when (this) {
    AqiLevel.GOOD -> R.color.zone_normal
    AqiLevel.FAIR -> R.color.zone_light
    AqiLevel.MODERATE -> R.color.zone_moderate
    AqiLevel.POOR -> R.color.zone_hard
    AqiLevel.VERY_POOR -> R.color.zone_peak
    AqiLevel.EXTREMELY_POOR -> R.color.aqi_extreme
}

fun Context.color(@ColorRes id: Int) = ContextCompat.getColor(this, id)

fun Context.text(t: UiText): String = t.resolve(this)

object Formatters {
    private fun fmt(pattern: String) = SimpleDateFormat(pattern, Locale.getDefault())

    fun time(ts: Long): String = fmt("HH:mm").format(Date(ts))
    fun date(ts: Long): String = fmt("dd MMM yyyy").format(Date(ts))
    fun dateTime(ts: Long): String = fmt("EEE d MMM · HH:mm").format(Date(ts))

    /** Số ngày lịch giữa [ts] và [now] (0 = hôm nay) – logic thuần, test được. */
    fun daysAgo(ts: Long, now: Long = System.currentTimeMillis()): Long = (startOfDay(now) - startOfDay(ts)) / DAY_MS

    /** "Hôm nay" / "Hôm qua" / "T2, 7 thg 12" – tiêu đề nhóm trong History. */
    fun dayHeader(context: Context, ts: Long, now: Long = System.currentTimeMillis()): String =
        when (daysAgo(ts, now)) {
            0L -> context.getString(R.string.day_today)
            1L -> context.getString(R.string.day_yesterday)
            else -> fmt("EEE d MMM").format(Date(ts))
        }

    fun relative(context: Context, ts: Long, now: Long = System.currentTimeMillis()): String {
        val mins = (now - ts) / 60_000
        return when {
            mins < 1 -> context.getString(R.string.rel_now)
            mins < 60 -> context.getString(R.string.rel_min, mins)
            mins < 24 * 60 -> context.getString(R.string.rel_hour, mins / 60)
            else -> context.getString(R.string.rel_day, mins / (24 * 60))
        }
    }

    fun startOfDay(ts: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ts
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    const val DAY_MS = 24 * 60 * 60 * 1000L
}
