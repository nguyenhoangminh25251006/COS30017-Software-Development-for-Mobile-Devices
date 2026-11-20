package com.example.myapplication.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Định nghĩa bảng màu (Color Palette) cho ứng dụng theo phong cách thiết kế hiện đại,
 * cao cấp ngành công nghiệp ô tô (Editorial Automotive Design).
 */

// --- Bảng màu Giao diện Sáng (Light Palette - Obsidian & Precision Platinum) ---
val BrandPrimaryLight = Color(0xFF111827)          // Màu đen than đậm / Onyx cho nút chính và điểm nhấn
val BrandOnPrimaryLight = Color(0xFFFFFFFF)        // Màu chữ/icon trên nền Primary (Trắng)
val BrandPrimaryContainerLight = Color(0xFFF3F4F6) // Màu xám nhẹ tinh tế cho khối container
val BrandOnPrimaryContainerLight = Color(0xFF111827)

val BrandSecondaryLight = Color(0xFF374151)        // Màu xám đá phiến trung tính
val BrandOnSecondaryLight = Color(0xFFFFFFFF)
val BrandSecondaryContainerLight = Color(0xFFE5E7EB)
val BrandOnSecondaryContainerLight = Color(0xFF1F2937)

val BrandBackgroundLight = Color(0xFFF8F9FA)       // Màu nền canvas trắng ngà dịu mắt
val BrandOnBackgroundLight = Color(0xFF111827)      // Màu chữ trên nền chính
val BrandSurfaceLight = Color(0xFFFFFFFF)          // Màu thẻ Card trắng tinh khôi
val BrandOnSurfaceLight = Color(0xFF111827)        // Màu chữ trên thẻ Card
val BrandSurfaceVariantLight = Color(0xFFF1F3F5)   // Màu nền các thành phần phụ (Search, chip)
val BrandOnSurfaceVariantLight = Color(0xFF6B7280) // Màu chữ phụ làm mờ (Muted neutral text)
val BrandOutlineLight = Color(0xFFE5E7EB)          // Màu viền thẻ Card và nút bấm

// --- Bảng màu Giao diện Tối (Dark Palette - True Jet Black / OLED Obsidian) ---
val BrandPrimaryDark = Color(0xFFFFFFFF)           // Màu trắng tinh khôi tương phản cao trên nền tối
val BrandOnPrimaryDark = Color(0xFF000000)         // Màu chữ đen trên nút nền trắng
val BrandPrimaryContainerDark = Color(0xFF1C1C1E) // Thẻ nâng cao tông màu xám tối chuẩn phong cách Apple
val BrandOnPrimaryContainerDark = Color(0xFFFFFFFF)

val BrandSecondaryDark = Color(0xFFE5E7EB)
val BrandOnSecondaryDark = Color(0xFF111827)
val BrandSecondaryContainerDark = Color(0xFF2C2C2E)
val BrandOnSecondaryContainerDark = Color(0xFFF3F4F6)

val BrandBackgroundDark = Color(0xFF000000)        // Màu đen tuyền tuyệt đối tiết kiệm pin trên màn hình OLED
val BrandOnBackgroundDark = Color(0xFFF9FAFB)      // Màu chữ trắng sáng trên nền đen
val BrandSurfaceDark = Color(0xFF121214)           // Màu bề mặt Card màu xám than tối
val BrandOnSurfaceDark = Color(0xFFF9FAFB)
val BrandSurfaceVariantDark = Color(0xFF1C1C1E)    // Nền cho các ô nhập và container phụ
val BrandOnSurfaceVariantDark = Color(0xFF9CA3AF)  // Màu chữ phụ màu xám mờ
val BrandOutlineDark = Color(0xFF27272A)           // Màu đường viền tối kín đáo

// --- Các màu điểm nhấn và trạng thái (Status / Accent Colors) ---
val AccentAmber = Color(0xFFEAB308)                // Màu vàng kim ấm áp cho đánh giá sao (Star rating)
val AccentFavorite = Color(0xFFEF4444)             // Màu đỏ rực rỡ cho biểu tượng thả tim yêu thích
val AccentError = Color(0xFFDC2626)                // Màu đỏ cảnh báo khi vi phạm quy tắc số dư hoặc chi phí
