package com.example.myapplication

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Các bài kiểm thử giao diện người dùng tự động (Instrumentation UI Tests) với Compose Test Rule:
 * Xác minh hiển thị màn hình, tìm kiếm xe, điều hướng, và thả tim vào danh sách yêu thích.
 */
@RunWith(AndroidJUnit4::class)
class CarRentalUITest {

    // Quy tắc kiểm thử Compose tự động khởi chạy MainActivity
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    /**
     * Test case 1: Kiểm tra khởi chạy ứng dụng thành công:
     * - Tiêu đề "Car Rental" xuất hiện.
     * - Số dư mặc định ban đầu "500" hiển thị trên thẻ.
     * - Phân đoạn "Popular" xuất hiện.
     * - Chiếc xe đầu tiên (Toyota Camry) hiển thị đầy đủ.
     * - Nút "Rent" có mặt trên màn hình.
     */
    @Test
    fun testAppLaunch_DisplaysHeaderAndVehicleCard() {
        // Kiểm tra tiêu đề ứng dụng
        composeTestRule.onNodeWithText("Car Rental").assertIsDisplayed()

        // Kiểm tra số dư tài khoản ban đầu (500)
        composeTestRule.onNodeWithText("500").assertIsDisplayed()

        // Kiểm tra mục xe nổi bật
        composeTestRule.onNodeWithText("Popular").assertIsDisplayed()

        // Kiểm tra xe khả dụng hiển thị
        composeTestRule.onNodeWithText("Toyota Camry").assertIsDisplayed()

        // Kiểm tra nút Rent xuất hiện
        composeTestRule.onAllNodesWithText("Rent").onFirst().assertIsDisplayed()
    }

    /**
     * Test case 2: Kiểm tra chức năng lọc xe trong ô tìm kiếm.
     */
    @Test
    fun testSearch_FiltersVehicleList() {
        // Nhập từ khóa "Tesla" vào ô tìm kiếm
        composeTestRule.onNodeWithText("Search car name or model…")
            .performTextInput("Tesla")

        // Xe Tesla Model 3 phải hiển thị
        composeTestRule.onNodeWithText("Tesla Model 3").assertIsDisplayed()

        // Xe không khớp (Toyota Camry) không được hiển thị
        composeTestRule.onNodeWithText("Toyota Camry").assertDoesNotExist()
    }

    /**
     * Test case 3: Kiểm tra bấm thả tim thêm xe vào danh sách Yêu thích.
     */
    @Test
    fun testFavouriteToggle_AddsCarToFavouritesSection() {
        // Bấm vào biểu tượng trái tim của chiếc xe đầu tiên
        composeTestRule.onAllNodesWithContentDescription("Favourite").onFirst().performClick()

        // Tiêu đề mục Yêu thích được cập nhật thành "Favourites (1)"
        composeTestRule.onNodeWithText("Favourites (1)").assertIsDisplayed()
    }
}
