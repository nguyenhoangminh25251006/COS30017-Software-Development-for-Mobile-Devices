package com.example.myapplication

import com.example.myapplication.ui.CarRentalViewModel
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Các bài kiểm thử đơn vị cho [CarRentalViewModel].
 * Xác minh tính năng chuyển đổi ngôn ngữ (Tiếng Anh / Tiếng Việt), quản lý chỉ số xe xem, và các giới hạn.
 */
class CarRentalViewModelTest {

    private lateinit var viewModel: CarRentalViewModel

    @Before
    fun setUp() {
        viewModel = CarRentalViewModel()
    }

    /**
     * Test case 1: Ngôn ngữ mặc định khi vừa khởi động là Tiếng Anh ("en").
     */
    @Test
    fun testDefaultLanguageIsEnglish() {
        assertEquals("en", viewModel.appLanguage.value)
    }

    /**
     * Test case 2: Chuyển đổi ngôn ngữ sang Tiếng Việt ("vi").
     */
    @Test
    fun testSwitchToVietnamese() {
        viewModel.setAppLanguage("vi")
        assertEquals("vi", viewModel.appLanguage.value)
    }

    /**
     * Test case 3: Bật/tắt đảo chiều ngôn ngữ liên tục (en -> vi -> en).
     */
    @Test
    fun testToggleLanguage() {
        assertEquals("en", viewModel.appLanguage.value)
        viewModel.toggleAppLanguage()
        assertEquals("vi", viewModel.appLanguage.value)
        viewModel.toggleAppLanguage()
        assertEquals("en", viewModel.appLanguage.value)
    }

    /**
     * Test case 4: Bỏ qua các mã ngôn ngữ không hợp lệ (chỉ hỗ trợ "en" và "vi").
     */
    @Test
    fun testIgnoreInvalidLanguageCode() {
        viewModel.setAppLanguage("fr") // Thử truyền tiếng Pháp
        assertEquals("en", viewModel.appLanguage.value) // Vẫn giữ nguyên là "en"
    }

    /**
     * Test case 5: Kiểm tra việc đặt chỉ số xe đang xem và lấy đúng xe tương ứng.
     */
    @Test
    fun testSetCurrentCarIndexPersistsState() {
        assertEquals(0, viewModel.currentCarIndex.value)
        viewModel.setCurrentCarIndex(2)
        assertEquals(2, viewModel.currentCarIndex.value)
        val car = viewModel.availableCars.value[viewModel.currentCarIndex.value]
        assertEquals(viewModel.availableCars.value[2].id, car.id)
    }

    /**
     * Test case 6: Đảm bảo chỉ số xe được gò ép nằm trong giới hạn hợp lệ (coerceIn).
     */
    @Test
    fun testSetCurrentCarIndexCoercesBounds() {
        // Đặt chỉ số vượt quá số lượng xe -> Tự động co về phần tử cuối cùng
        viewModel.setCurrentCarIndex(999)
        val maxIndex = viewModel.availableCars.value.size - 1
        assertEquals(maxIndex, viewModel.currentCarIndex.value)

        // Đặt chỉ số âm -> Tự động co về 0
        viewModel.setCurrentCarIndex(-5)
        assertEquals(0, viewModel.currentCarIndex.value)
    }
}
