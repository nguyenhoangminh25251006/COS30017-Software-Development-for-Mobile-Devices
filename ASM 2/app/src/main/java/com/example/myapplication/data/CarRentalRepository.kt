package com.example.myapplication.data

import com.example.myapplication.R
import com.example.myapplication.domain.CarRentalDomain
import com.example.myapplication.domain.ValidationResult
import com.example.myapplication.model.Car
import com.example.myapplication.model.RentalBooking
import com.example.myapplication.model.SortOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repository lưu trữ dữ liệu trong bộ nhớ (In-memory Repository).
 * Quản lý danh sách các xe mẫu, số dư tài khoản của người dùng, danh sách yêu thích,
 * các lượt thuê đang hoạt động, từ khóa tìm kiếm và tiêu chí sắp xếp.
 * Theo yêu cầu đề bài, ứng dụng không dùng cơ sở dữ liệu vĩnh viễn (Room/SharedPreferences).
 */
class CarRentalRepository {

    // Danh sách 5 chiếc xe mẫu với đầy đủ thông số kỹ thuật thực tế và ảnh tương ứng
    val sampleCars = listOf(
        Car(
            id = "car_001",
            name = "Toyota Camry",
            model = "Camry SE",
            year = 2022,
            rating = 4.8f,
            kmsDriven = 24500,
            dailyCost = 50,
            imageResId = R.drawable.img_toyota_camry,
            engine = "2.5L 4-Cylinder",
            seats = 5,
            color = "Celestial Silver",
            mileage = "16.55 kmpl",
            transmission = "8-speed automatic",
            fuelType = "Gasoline",
            description = "A reliable and fuel-efficient sedan designed for comfortable daily driving. Offers a smooth ride, responsive handling, driver assistance safety features, and a spacious quiet cabin perfect for city and highway trips."
        ),
        Car(
            id = "car_002",
            name = "Tesla Model 3",
            model = "Long Range Dual Motor",
            year = 2023,
            rating = 4.9f,
            kmsDriven = 12000,
            dailyCost = 75,
            imageResId = R.drawable.img_tesla_model3,
            engine = "Dual AC Motors",
            seats = 5,
            color = "Pearl Red Metallic",
            mileage = "576 km range",
            transmission = "Single-speed fixed gear",
            fuelType = "Electric (BEV)",
            description = "High-performance all-electric luxury sedan featuring instant torque, Autopilot highway assist, minimalist glass-roof interior, and ultra-low running costs with zero emissions."
        ),
        Car(
            id = "car_003",
            name = "Hyundai Tucson",
            model = "Tucson SEL",
            year = 2021,
            rating = 4.5f,
            kmsDriven = 38000,
            dailyCost = 45,
            imageResId = R.drawable.img_hyundai_tucson,
            engine = "2.5L Smartstream",
            seats = 5,
            color = "Deep Navy Metallic",
            mileage = "13.80 kmpl",
            transmission = "8-speed automatic",
            fuelType = "Gasoline",
            description = "A versatile compact SUV with bold parametric styling, generous rear cargo volume, high ground clearance, and an intuitive infotainment suite built for family weekend road trips."
        ),
        Car(
            id = "car_004",
            name = "BMW 3 Series",
            model = "330i xDrive",
            year = 2024,
            rating = 4.7f,
            kmsDriven = 8500,
            dailyCost = 90,
            imageResId = R.drawable.img_bmw_3series,
            engine = "2.0L TwinPower Turbo",
            seats = 5,
            color = "Black Sapphire Metallic",
            mileage = "14.20 kmpl",
            transmission = "8-speed Steptronic Sport",
            fuelType = "Premium Gasoline",
            description = "The benchmark sports luxury sedan with intelligent xDrive all-wheel drive, razor-sharp steering dynamics, premium Vernasca leather seats, and cutting-edge curved display."
        ),
        Car(
            id = "car_005",
            name = "Honda Civic",
            model = "Civic EX",
            year = 2020,
            rating = 4.3f,
            kmsDriven = 52000,
            dailyCost = 35,
            imageResId = R.drawable.img_honda_civic,
            engine = "1.5L Turbocharged",
            seats = 5,
            color = "Rallye Blue",
            mileage = "17.80 kmpl",
            transmission = "CVT Automatic",
            fuelType = "Gasoline",
            description = "Sporty, agile, and supremely economical compact hatchback offering exceptional fuel economy, Honda Sensing safety tech, and an ergonomic cockpit tailored for effortless urban navigation."
        )
    )

    // Quản lý số dư tài khoản của người dùng (khởi tạo 500 credits) dạng StateFlow phản ứng thời gian thực
    private val _creditBalance = MutableStateFlow(CarRentalDomain.INITIAL_CREDIT_BALANCE)
    val creditBalance: StateFlow<Int> = _creditBalance.asStateFlow()

    // Tập hợp ID của các xe được người dùng thả tim yêu thích (dạng Set để tránh trùng lặp)
    private val _favourites = MutableStateFlow<Set<String>>(emptySet())
    val favourites: StateFlow<Set<String>> = _favourites.asStateFlow()

    // Danh sách đối tượng xe yêu thích để hiển thị trực tiếp lên giao diện mục Yêu thích
    private val _favouriteCars = MutableStateFlow<List<Car>>(emptyList())
    val favouriteCars: StateFlow<List<Car>> = _favouriteCars.asStateFlow()

    // Danh sách các lượt xe đang được thuê hiện tại
    private val _rentedBookings = MutableStateFlow<List<RentalBooking>>(emptyList())
    val rentedBookings: StateFlow<List<RentalBooking>> = _rentedBookings.asStateFlow()

    // Từ khóa tìm kiếm hiện tại
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Tiêu chí sắp xếp hiện tại (mặc định: Đánh giá cao nhất xếp trước)
    private val _sortOption = MutableStateFlow(SortOption.RATING_DESC)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    // Vị trí xe đang được chọn xem trong danh sách lướt ngang
    private val _currentCarIndex = MutableStateFlow(0)
    val currentCarIndex: StateFlow<Int> = _currentCarIndex.asStateFlow()

    // Danh sách các xe đang sẵn sàng cho thuê sau khi lọc tìm kiếm và sắp xếp
    private val _availableCars = MutableStateFlow<List<Car>>(emptyList())
    val availableCars: StateFlow<List<Car>> = _availableCars.asStateFlow()

    init {
        // Khi Repository được khởi tạo, tính toán ngay danh sách xe khả dụng và xe yêu thích
        updateComputedCars()
        updateFavouriteCars()
    }

    /**
     * Tính toán lại danh sách xe khả dụng và điều chỉnh chỉ số index hiện tại
     * để không bị vượt quá giới hạn (out of bounds) của danh sách mới.
     */
    private fun updateComputedCars() {
        val available = getAvailableCars()
        _availableCars.value = available
        _currentCarIndex.value = _currentCarIndex.value.coerceIn(0, (available.size - 1).coerceAtLeast(0))
    }

    /**
     * Cập nhật danh sách đối tượng các xe nằm trong mục Yêu thích.
     */
    private fun updateFavouriteCars() {
        _favouriteCars.value = getFavouriteCars()
    }

    /**
     * Lấy danh sách các xe có thể thuê (loại trừ các xe đã thuê, áp dụng tìm kiếm và sắp xếp).
     */
    fun getAvailableCars(): List<Car> {
        val rentedIds = _rentedBookings.value.map { it.car.id }.toSet()
        return CarRentalDomain.getAvailableCars(
            allCars = sampleCars,
            rentedCarIds = rentedIds,
            searchQuery = _searchQuery.value,
            sortOption = _sortOption.value
        )
    }

    /**
     * Chuyển sang chiếc xe tiếp theo trong danh sách (quay vòng tuần hoàn).
     */
    fun nextCar() {
        val size = _availableCars.value.size
        _currentCarIndex.value = if (size == 0) 0 else (_currentCarIndex.value + 1) % size
    }

    /**
     * Đặt trực tiếp chỉ số xe đang xem (ví dụ khi người dùng vuốt trên carousel),
     * giúp đồng bộ vị trí cuộn khi màn hình xoay ngang / dọc.
     */
    fun setCurrentCarIndex(index: Int) {
        val lastIndex = _availableCars.value.lastIndex
        if (lastIndex >= 0) {
            _currentCarIndex.value = index.coerceIn(0, lastIndex)
        }
    }

    /**
     * Cập nhật từ khóa tìm kiếm xe và đưa con trỏ hiển thị xe về vị trí đầu tiên (0).
     */
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        _currentCarIndex.value = 0
        updateComputedCars()
    }

    /**
     * Thay đổi tiêu chí sắp xếp và đưa con trỏ xe về vị trí đầu tiên.
     */
    fun setSortOption(option: SortOption) {
        _sortOption.value = option
        _currentCarIndex.value = 0
        updateComputedCars()
    }

    /**
     * Bật/tắt trạng thái yêu thích (thả tim) cho một chiếc xe theo ID.
     * Nếu đã có thì xóa khỏi yêu thích, nếu chưa có thì thêm vào.
     */
    fun toggleFavourite(carId: String) {
        val current = _favourites.value
        _favourites.value = if (carId in current) current - carId else current + carId
        updateFavouriteCars()
    }

    /**
     * Lấy danh sách toàn bộ các xe yêu thích (kể cả những xe đang được thuê).
     * Theo đề bài, một chiếc xe dù đang được thuê vẫn có thể được giữ trong mục Yêu thích.
     */
    fun getFavouriteCars(): List<Car> {
        val favSet = _favourites.value
        return sampleCars.filter { it.id in favSet }
    }

    /**
     * Xử lý giao dịch thuê xe:
     * - Kiểm tra tính hợp lệ qua [CarRentalDomain.validateRental].
     * - Nếu thành công:
     *   + Trừ số dư tài khoản người dùng tương ứng với tổng chi phí.
     *   + Thêm đơn thuê mới vào danh sách xe đã thuê (_rentedBookings).
     *   + Cập nhật lại danh sách xe sẵn sàng thuê (xe này sẽ biến mất khỏi danh mục khả dụng).
     */
    fun processBooking(car: Car, rentalDays: Int): ValidationResult {
        val isAlreadyRented = _rentedBookings.value.any { it.car.id == car.id }
        val validation = CarRentalDomain.validateRental(
            car = car,
            rentalDays = rentalDays,
            currentBalance = _creditBalance.value,
            isAlreadyRented = isAlreadyRented
        )

        if (validation is ValidationResult.Success) {
            val totalCost = CarRentalDomain.calculateTotalCost(car.dailyCost, rentalDays)
            _creditBalance.value -= totalCost
            _rentedBookings.value = _rentedBookings.value + RentalBooking(car, rentalDays, totalCost)
            _currentCarIndex.value = 0 // Đưa vị trí xe xem về đầu cho danh sách xe còn lại
            updateComputedCars()
        }
        return validation
    }

    /**
     * Trả xe đã thuê (Return Car):
     * - Xóa xe khỏi danh sách xe đã thuê.
     * - Hoàn lại toàn bộ credits đã thanh toán cho xe đó vào tài khoản người dùng.
     * - Xe sẽ quay trở lại danh sách xe có thể thuê ngay lập tức.
     * Đáp ứng yêu cầu hoàn tác giao dịch đã đặt (reversal of committed booking).
     */
    fun returnRentedCar(carId: String): RentalBooking? {
        val booking = _rentedBookings.value.find { it.car.id == carId } ?: return null
        _rentedBookings.value = _rentedBookings.value - booking
        _creditBalance.value += booking.totalCost
        updateComputedCars()
        return booking
    }

    /**
     * Đặt lại toàn bộ dữ liệu Repository về trạng thái ban đầu (thường dùng trong Unit Test).
     */
    fun resetState() {
        _creditBalance.value = CarRentalDomain.INITIAL_CREDIT_BALANCE
        _favourites.value = emptySet()
        _rentedBookings.value = emptyList()
        _searchQuery.value = ""
        _sortOption.value = SortOption.RATING_DESC
        _currentCarIndex.value = 0
        updateComputedCars()
        updateFavouriteCars()
    }
}
