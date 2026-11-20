package com.example.myapplication.ui.components

import android.annotation.SuppressLint
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * Thành phần Composable cung cấp cơ chế ghi đè Locale cục bộ (App Locale Override).
 * Cho phép chuyển đổi tức thì ngôn ngữ hiển thị trong app giữa Tiếng Anh ("en") và Tiếng Việt ("vi")
 * trong thời gian thực mà không cần phải khởi động lại (restart) toàn bộ Activity.
 */
@SuppressLint("AppBundleLocaleChanges", "LocalContextConfigurationRead")
@Composable
fun AppLocaleProvider(
    language: String,                  // Mã ngôn ngữ được chọn: "en" hoặc "vi"
    content: @Composable () -> Unit    // Giao diện con bên trong sẽ thừa hưởng Locale này
) {
    val context = LocalContext.current
    val currentConfig = LocalConfiguration.current
    // Tạo đối tượng Locale tương ứng từ chuỗi mã ngôn ngữ
    val locale = remember(language) { Locale.forLanguageTag(language) }

    // Tạo bản sao cấu hình Compose Configuration với Locale mới
    val configuration = remember(locale, currentConfig) {
        val config = Configuration(currentConfig)
        config.setLocale(locale)
        config
    }

    // Tạo Android Context mới có gắn Locale mới để các hàm getString(R.string...) lấy đúng file values/ hoặc values-vi/
    val localizedContext = remember(context, locale, currentConfig) {
        val config = Configuration(currentConfig)
        config.setLocale(locale)
        context.createConfigurationContext(config)
    }

    // Tiêm các giá trị cấu hình và Context đã bản địa hóa vào cây phân cấp Compose
    CompositionLocalProvider(
        LocalConfiguration provides configuration,
        LocalContext provides localizedContext
    ) {
        content()
    }
}
