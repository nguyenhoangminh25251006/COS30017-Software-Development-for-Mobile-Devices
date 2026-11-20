package com.example.myapplication.domain

import androidx.annotation.StringRes
import com.example.myapplication.R
import com.example.myapplication.model.Car
import com.example.myapplication.model.SortOption

/**
 * Lớp trừu tượng kín (Sealed Class) định nghĩa kết quả kiểm tra tính hợp lệ của việc thuê xe:
 * - [Success]: Yêu cầu thuê xe hoàn toàn hợp lệ, thỏa mãn mọi điều kiện kinh doanh.
 * - [Error]: Vi phạm một trong các quy tắc (chứa thông điệp lỗi, ID tài nguyên chuỗi để đa ngôn ngữ và tham số).
 */
sealed class ValidationResult {
    object Success : ValidationResult()
    data class Error(
        val message: String,
        @param:StringRes val messageResId: Int = 0,
        val formatArgs: List<Any> = emptyList()
    ) : ValidationResult()
}

/**
 * Tầng logic nghiệp vụ thuần túy (Domain Layer) của ứng dụng Thuê Xe:
 * - Tính toán chi phí thuê xe linh hoạt.
 * - Kiểm tra (Validate) các ràng buộc kinh doanh nghiêm ngặt.
 * - Tìm kiếm xe theo tên/model (không phân biệt hoa thường).
 * - Sắp xếp danh sách xe mà không làm biến đổi (mutate) tập dữ liệu gốc.
 * Tách biệt hoàn toàn khỏi Android Framework và giao diện UI để dễ dàng viết Unit Test độc lập.
 */
object CarRentalDomain {

    // Số dư tài khoản khởi tạo mặc định ban đầu cho người dùng (500 credits)
    const val INITIAL_CREDIT_BALANCE = 500

    // Giới hạn chi phí tối đa cho một lượt thuê xe đơn lẻ (400 credits)
    const val MAX_RENTAL_COST = 400

    // Số ngày thuê tối thiểu được phép (1 ngày)
    const val MIN_RENTAL_DAYS = 1

    // Số ngày thuê tối đa được phép (7 ngày)
    const val MAX_RENTAL_DAYS = 7

    /**
     * Tính tổng chi phí thuê xe tự động theo công thức:
     * Tổng chi phí = Giá thuê mỗi ngày (dailyCost) * Số ngày thuê (rentalDays)
     */
    fun calculateTotalCost(dailyCost: Int, rentalDays: Int): Int {
        return dailyCost * rentalDays
    }

    /**
     * Kiểm tra các quy tắc nghiệp vụ khi người dùng đặt thuê xe:
     * 1. Xe chưa từng được thuê (không trùng lặp với xe đang trong danh sách đã thuê).
     * 2. Thời gian thuê phải nằm trong khoảng từ 1 đến 7 ngày.
     * 3. Tổng chi phí một lượt thuê không được vượt quá hạn mức tối đa là 400 credits.
     * 4. Tổng chi phí không được vượt quá số dư tài khoản hiện có của người dùng.
     *
     * Trả về [ValidationResult.Success] nếu thỏa mãn toàn bộ, ngược lại trả về [ValidationResult.Error].
     */
    fun validateRental(
        car: Car,
        rentalDays: Int,
        currentBalance: Int,
        isAlreadyRented: Boolean = false
    ): ValidationResult {
        // Quy tắc 1: Xe này đã được thuê chưa?
        if (isAlreadyRented) {
            return ValidationResult.Error(
                message = "This vehicle has already been rented.",
                messageResId = R.string.error_already_rented
            )
        }

        // Quy tắc 2: Số ngày thuê có nằm trong phạm vi 1 đến 7 ngày không?
        if (rentalDays < MIN_RENTAL_DAYS || rentalDays > MAX_RENTAL_DAYS) {
            return ValidationResult.Error(
                message = "Rental duration must be between $MIN_RENTAL_DAYS and $MAX_RENTAL_DAYS days.",
                messageResId = R.string.error_duration
            )
        }

        // Tính tổng chi phí để kiểm tra quy tắc 3 và 4
        val totalCost = calculateTotalCost(car.dailyCost, rentalDays)

        // Quy tắc 3: Chi phí có vượt quá giới hạn 400 credits cho một lần thuê không?
        if (totalCost > MAX_RENTAL_COST) {
            return ValidationResult.Error(
                message = "Individual rental cost ($totalCost credits) exceeds the $MAX_RENTAL_COST credit limit.",
                messageResId = R.string.error_max_cost,
                formatArgs = listOf(totalCost)
            )
        }

        // Quy tắc 4: Số dư tài khoản hiện tại có đủ để thanh toán không?
        if (totalCost > currentBalance) {
            return ValidationResult.Error(
                message = "Insufficient credit balance ($currentBalance credits available, $totalCost credits required).",
                messageResId = R.string.error_balance,
                formatArgs = listOf(currentBalance, totalCost)
            )
        }

        // Vượt qua tất cả kiểm tra -> Hợp lệ
        return ValidationResult.Success
    }

    /**
     * Tìm kiếm xe theo từ khóa người dùng nhập:
     * - Cắt bỏ khoảng trắng thừa ở hai đầu (trim).
     * - Nếu chuỗi rỗng thì trả về nguyên vẹn danh sách ban đầu.
     * - Kiểm tra xem tên xe (name) HOẶC phiên bản (model) có chứa từ khóa hay không (không phân biệt hoa/thường).
     */
    fun searchCars(cars: List<Car>, query: String): List<Car> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return cars.toList()
        return cars.filter { car ->
            car.name.contains(trimmed, ignoreCase = true) ||
                    car.model.contains(trimmed, ignoreCase = true)
        }
    }

    /**
     * Sắp xếp danh sách xe theo tùy chọn [SortOption]:
     * - [SortOption.RATING_DESC]: Đánh giá sao từ cao xuống thấp.
     * - [SortOption.YEAR_DESC]: Năm sản xuất từ mới đến cũ.
     * - [SortOption.COST_ASC]: Giá thuê từ thấp đến cao.
     * Hàm này trả về một danh sách mới, không thay đổi thứ tự của danh sách truyền vào.
     */
    fun sortCars(cars: List<Car>, sortOption: SortOption): List<Car> {
        return when (sortOption) {
            SortOption.RATING_DESC -> cars.sortedByDescending { it.rating }
            SortOption.YEAR_DESC -> cars.sortedByDescending { it.year }
            SortOption.COST_ASC -> cars.sortedBy { it.dailyCost }
        }
    }

    /**
     * Lấy danh sách các xe sẵn sàng cho thuê:
     * 1. Lọc bỏ những chiếc xe đã được thuê (có id nằm trong rentedCarIds).
     * 2. Áp dụng bộ lọc tìm kiếm theo từ khóa.
     * 3. Áp dụng bộ sắp xếp theo tiêu chí đã chọn.
     */
    fun getAvailableCars(
        allCars: List<Car>,
        rentedCarIds: Set<String>,
        searchQuery: String,
        sortOption: SortOption
    ): List<Car> {
        val available = allCars.filterNot { it.id in rentedCarIds }
        val searched = searchCars(available, searchQuery)
        return sortCars(searched, sortOption)
    }
}
