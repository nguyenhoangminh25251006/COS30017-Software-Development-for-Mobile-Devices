package com.example.myapplication.ui

import androidx.lifecycle.ViewModel
import com.example.myapplication.R
import com.example.myapplication.data.CarRentalRepository
import com.example.myapplication.domain.CarRentalDomain
import com.example.myapplication.domain.ValidationResult
import com.example.myapplication.model.Car
import com.example.myapplication.model.RentalBooking
import com.example.myapplication.model.SortOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Data class mô tả thông báo Toast có hỗ trợ bản địa hóa (đa ngôn ngữ).
 * [resId] là ID tài nguyên chuỗi trong strings.xml.
 * [formatArgs] là danh sách các tham số động được chèn vào chuỗi định dạng (vd: số tiền, số ngày).
 */
data class LocalizedToastMessage(
    val resId: Int,
    val formatArgs: List<Any> = emptyList()
)

/**
 * ViewModel trung tâm quản lý toàn bộ trạng thái UI (State Management) của ứng dụng Thuê Xe:
 * - Tồn tại qua các vòng đời Activity (kể cả khi xoay màn hình).
 * - Kết nối trực tiếp với [CarRentalRepository] để phát ra các dòng dữ liệu (StateFlow).
 * - Quản lý chế độ hiển thị Sáng/Tối (Dark/Light Mode).
 * - Quản lý ngôn ngữ hiển thị (Tiếng Anh "en" / Tiếng Việt "vi").
 * - Xử lý thông báo Toast khi hoàn tất hoặc hủy thao tác.
 */
class CarRentalViewModel(
    private val repository: CarRentalRepository = CarRentalRepository()
) : ViewModel() {

    // --- Các luồng dữ liệu (StateFlow) chuyển tiếp từ Repository lên UI ---
    val creditBalance: StateFlow<Int> = repository.creditBalance              // Số dư tài khoản hiện tại
    val favourites: StateFlow<Set<String>> = repository.favourites            // Tập hợp ID xe yêu thích
    val favouriteCars: StateFlow<List<Car>> = repository.favouriteCars        // Danh sách đối tượng xe yêu thích
    val rentedBookings: StateFlow<List<RentalBooking>> = repository.rentedBookings // Danh sách xe đã thuê
    val searchQuery: StateFlow<String> = repository.searchQuery               // Từ khóa tìm kiếm
    val sortOption: StateFlow<SortOption> = repository.sortOption             // Tùy chọn sắp xếp hiện tại
    val currentCarIndex: StateFlow<Int> = repository.currentCarIndex          // Vị trí xe đang xem trên carousel
    val availableCars: StateFlow<List<Car>> = repository.availableCars        // Danh sách xe sẵn sàng thuê

    // --- Trạng thái giao diện UI cục bộ ---
    // Chế độ nền Tối (Dark mode): mặc định là false (Light mode)
    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // Ngôn ngữ ứng dụng: mặc định là "en" (English), có thể chuyển đổi sang "vi" (Vietnamese)
    private val _appLanguage = MutableStateFlow("en")
    val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    // Thông báo Toast cần hiển thị lên màn hình
    private val _localizedToast = MutableStateFlow<LocalizedToastMessage?>(null)
    val localizedToast: StateFlow<LocalizedToastMessage?> = _localizedToast.asStateFlow()

    /**
     * Đảo chiều chế độ Sáng / Tối
     */
    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    /**
     * Thiết lập mã ngôn ngữ cho app (chỉ chấp nhận "en" hoặc "vi")
     */
    fun setAppLanguage(lang: String) {
        if (lang == "en" || lang == "vi") {
            _appLanguage.value = lang
        }
    }

    /**
     * Chuyển đổi nhanh qua lại giữa Tiếng Anh và Tiếng Việt
     */
    fun toggleAppLanguage() {
        _appLanguage.value = if (_appLanguage.value == "vi") "en" else "vi"
    }

    // Các hàm chuyển tiếp thao tác của người dùng xuống Repository
    fun setSearchQuery(query: String) = repository.setSearchQuery(query)
    fun setSortOption(option: SortOption) = repository.setSortOption(option)
    fun toggleFavourite(carId: String) = repository.toggleFavourite(carId)
    fun setCurrentCarIndex(index: Int) = repository.setCurrentCarIndex(index)

    /**
     * Xử lý kết quả trả về từ RentalActivity sau khi người dùng bấm xác nhận thuê:
     * - Tìm xe tương ứng theo ID.
     * - Tiến hành đặt xe thông qua Repository.
     * - Nếu thành công, kích hoạt Toast thông báo hoàn tất thuê xe.
     */
    fun processBookingResult(carId: String, rentalDays: Int) {
        val car = repository.sampleCars.find { it.id == carId } ?: return
        if (repository.processBooking(car, rentalDays) is ValidationResult.Success) {
            val totalCost = CarRentalDomain.calculateTotalCost(car.dailyCost, rentalDays)
            _localizedToast.value = LocalizedToastMessage(
                resId = R.string.booking_successful,
                formatArgs = listOf(totalCost, rentalDays)
            )
        }
    }

    /**
     * Trả xe đã thuê và kích hoạt thông báo hoàn lại tiền thành công
     */
    fun returnRentedCar(carId: String) {
        val booking = repository.returnRentedCar(carId) ?: return
        _localizedToast.value = LocalizedToastMessage(
            resId = R.string.vehicle_returned,
            formatArgs = listOf(booking.car.name)
        )
    }

    /**
     * Kích hoạt thông báo khi người dùng hủy bỏ quy trình thuê xe (quay lại màn hình chính)
     */
    fun notifyBookingCancelled() {
        _localizedToast.value = LocalizedToastMessage(resId = R.string.booking_cancelled)
    }

    /**
     * Xóa thông báo Toast sau khi đã hiển thị để tránh lặp lại
     */
    fun clearToast() {
        _localizedToast.value = null
    }
}
