package com.example.myapplication.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.AppTextStyles

/**
 * Đường viền mảnh 1dp dùng chung cho các Card, Badge và Outlined Button trên cả hai màn hình.
 * Tự động đổi màu viền theo Theme sáng/tối qua colorScheme.outlineVariant.
 */
@Composable
fun outlineBorder(): BorderStroke =
    BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

/**
 * Tiêu đề in đậm cho từng phân đoạn/mục giao diện (ví dụ: "Xe nổi bật", "Yêu thích (2)", v.v.).
 */
@Composable
fun SectionTitle(
    text: String,                      // Nội dung tiêu đề
    modifier: Modifier = Modifier,     // Modifier tùy biến layout
    fontSize: TextUnit = 18.sp         // Kích cỡ chữ, mặc định là 18.sp
) {
    Text(
        text = text,
        style = AppTextStyles.SectionTitle.copy(fontSize = fontSize),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier
    )
}

/**
 * Huy hiệu bo tròn nhỏ có viền và nền trung tính (ví dụ hiển thị "5 xe sẵn sàng", "1 / 5", "2024").
 */
@Composable
fun OutlinedBadge(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit    // Nội dung bên trong badge (thường là Text)
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = outlineBorder(),
        modifier = modifier,
        content = content
    )
}
