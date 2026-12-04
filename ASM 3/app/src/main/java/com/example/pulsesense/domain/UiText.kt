package com.example.pulsesense.domain

import android.content.Context
import androidx.annotation.StringRes

/**
 * Văn bản đa ngôn ngữ (Tiếng Việt / English). Tầng domain chỉ chọn *resource
 * nào* và *tham số gì*; việc dịch ra chuỗi do UI làm qua [Context] tại thời
 * điểm hiển thị → đổi ngôn ngữ trong Settings là đổi ngay, và unit test so
 * sánh được resource id thay vì câu chữ.
 */
data class UiText(
    @StringRes val res: Int,
    val args: List<Any> = emptyList(),
    /** Viết thường khi chèn vào giữa câu ("Air quality is poor", "không khí kém"). */
    val lowercase: Boolean = false,
) {
    constructor(@StringRes res: Int, vararg args: Any) : this(res, args.toList())

    fun inSentence() = copy(lowercase = true)

    fun resolve(context: Context): String {
        val text = context.getString(res, *args.map { if (it is UiText) it.resolve(context) else it }.toTypedArray())
        return if (lowercase) text.lowercase(context.resources.configuration.locales[0]) else text
    }
}
