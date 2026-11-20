package com.example.myapplication.model

import androidx.annotation.StringRes
import com.example.myapplication.R

/**
 * Enum định nghĩa các tùy chọn sắp xếp danh sách xe trong danh mục.
 * [labelRes] là ID chuỗi trong file strings.xml (hỗ trợ đa ngôn ngữ) hiển thị trên Sort Chip:
 * - [RATING_DESC]: Sắp xếp theo đánh giá sao giảm dần (cao nhất xếp đầu).
 * - [YEAR_DESC]: Sắp xếp theo năm sản xuất giảm dần (mới nhất xếp đầu).
 * - [COST_ASC]: Sắp xếp theo giá thuê mỗi ngày tăng dần (rẻ nhất xếp đầu).
 */
enum class SortOption(@param:StringRes val labelRes: Int) {
    RATING_DESC(R.string.sort_rating),       // Đánh giá cao nhất
    YEAR_DESC(R.string.sort_newest),         // Xe đời mới nhất
    COST_ASC(R.string.sort_lowest_price)     // Giá thuê thấp nhất
}
