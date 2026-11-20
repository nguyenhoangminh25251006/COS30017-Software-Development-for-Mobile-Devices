package com.example.myapplication.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Cấu hình hệ thống kiểu chữ Material 3 Typography.
 * Ở đây ghi đè kiểu chữ bodyLarge, các kiểu khác kế thừa mặc định từ Material 3.
 */
val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    )
)

/**
 * Các kiểu chữ tùy chỉnh tái sử dụng xuyên suốt cả hai Activity của ứng dụng,
 * đảm bảo tính nhất quán về kích cỡ, độ đậm và khoảng cách chữ.
 * Màu sắc không gắn cứng ở đây mà tự động thích ứng với bảng màu Sáng/Tối.
 */
object AppTextStyles {
    /** Kiểu chữ cho tiêu đề phân đoạn: "Xe nổi bật", "Yêu thích (n)", "Thời gian thuê xe", v.v. */
    val SectionTitle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp
    )

    /** Kiểu chữ bên trong các huy hiệu bo tròn nhỏ: "5 xe sẵn sàng", năm sản xuất "2024", bộ đếm ngày. */
    val BadgeLabel = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )

    /** Kiểu chữ phụ/chú thích nhỏ: thông số xe, nhãn thanh kéo slider, nhãn số dư tài khoản. */
    val Caption = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )
}
