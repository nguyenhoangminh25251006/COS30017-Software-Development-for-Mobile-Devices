package com.example.myapplication

import com.example.myapplication.domain.CarRentalDomain
import com.example.myapplication.domain.ValidationResult
import com.example.myapplication.model.Car
import com.example.myapplication.model.SortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Các bài kiểm thử đơn vị (Unit Tests) cho tầng logic nghiệp vụ thuần túy [CarRentalDomain].
 * Kiểm tra các tính toán chi phí, điều kiện biên ngày thuê, hạn mức chi phí, số dư và sắp xếp.
 */
class CarRentalDomainTest {

    // Đối tượng xe mẫu giá trung bình (50 credits/ngày)
    private val testCar = Car(
        id = "test_01",
        name = "Toyota Camry",
        model = "Camry SE",
        year = 2022,
        rating = 4.8f,
        kmsDriven = 20000,
        dailyCost = 50,
        imageResId = 0
    )

    // Đối tượng xe mẫu hạng sang giá cao (90 credits/ngày)
    private val premiumCar = Car(
        id = "test_02",
        name = "BMW 3 Series",
        model = "330i xDrive",
        year = 2024,
        rating = 4.7f,
        kmsDriven = 5000,
        dailyCost = 90,
        imageResId = 0
    )

    // Danh sách 5 xe mẫu dùng để test tìm kiếm và sắp xếp
    private val sampleCars = listOf(
        Car("c1", "Toyota Camry", "SE", 2022, 4.8f, 20000, 50, 0),
        Car("c2", "Tesla Model 3", "Long Range", 2023, 4.9f, 10000, 75, 0),
        Car("c3", "Hyundai Tucson", "SEL", 2021, 4.5f, 30000, 45, 0),
        Car("c4", "BMW 3 Series", "330i", 2024, 4.7f, 5000, 90, 0),
        Car("c5", "Honda Civic", "EX", 2020, 4.3f, 50000, 35, 0)
    )

    /**
     * Test case 1: Kiểm tra công thức tính tổng chi phí thuê xe (dailyCost * rentalDays).
     */
    @Test
    fun testTotalCostCalculation() {
        assertEquals(50, CarRentalDomain.calculateTotalCost(dailyCost = 50, rentalDays = 1))
        assertEquals(350, CarRentalDomain.calculateTotalCost(dailyCost = 50, rentalDays = 7))
        assertEquals(630, CarRentalDomain.calculateTotalCost(dailyCost = 90, rentalDays = 7))
    }

    /**
     * Test case 2: Kiểm tra các giá trị biên hợp lệ của số ngày thuê (1 ngày và 7 ngày).
     */
    @Test
    fun testRentalDurationBoundaries_Valid() {
        // Biên tối thiểu: 1 ngày -> Hợp lệ
        val result1 = CarRentalDomain.validateRental(testCar, rentalDays = 1, currentBalance = 500)
        assertTrue(result1 is ValidationResult.Success)

        // Biên tối đa: 7 ngày (50 * 7 = 350 <= 400 và <= 500) -> Hợp lệ
        val result7 = CarRentalDomain.validateRental(testCar, rentalDays = 7, currentBalance = 500)
        assertTrue(result7 is ValidationResult.Success)
    }

    /**
     * Test case 3: Kiểm tra các giá trị biên không hợp lệ của số ngày thuê (0 ngày và 8 ngày).
     */
    @Test
    fun testRentalDurationBoundaries_Invalid() {
        // Giá trị 0 ngày (< 1 ngày) -> Báo lỗi
        val result0 = CarRentalDomain.validateRental(testCar, rentalDays = 0, currentBalance = 500)
        assertTrue(result0 is ValidationResult.Error)

        // Giá trị 8 ngày (> 7 ngày) -> Báo lỗi
        val result8 = CarRentalDomain.validateRental(testCar, rentalDays = 8, currentBalance = 500)
        assertTrue(result8 is ValidationResult.Error)
    }

    /**
     * Test case 4: Kiểm tra trường hợp tổng chi phí đạt đúng ngưỡng trần 400 credits.
     * Xe 80 credits/ngày thuê trong 5 ngày = 400 credits -> Vẫn hợp lệ.
     */
    @Test
    fun testRentalCostExact400Credits() {
        val car80 = testCar.copy(dailyCost = 80)
        val result = CarRentalDomain.validateRental(car80, rentalDays = 5, currentBalance = 500)
        assertTrue(result is ValidationResult.Success)
    }

    /**
     * Test case 5: Kiểm tra khi chi phí vượt quá giới hạn 400 credits cho một lượt thuê.
     * Xe 90 credits/ngày thuê trong 5 ngày = 450 credits (> 400 credits) -> Báo lỗi.
     */
    @Test
    fun testRentalCostExceeds400Credits() {
        val result = CarRentalDomain.validateRental(premiumCar, rentalDays = 5, currentBalance = 500)
        assertTrue(result is ValidationResult.Error)
        val error = result as ValidationResult.Error
        assertTrue(error.message.contains("400 credit limit"))
    }

    /**
     * Test case 6: Kiểm tra kiểm tra số dư ví khi đủ tiền thanh toán.
     * 50 credits * 4 ngày = 200 credits <= số dư 250 credits -> Hợp lệ.
     */
    @Test
    fun testCreditBalanceCheck_Sufficient() {
        val result = CarRentalDomain.validateRental(testCar, rentalDays = 4, currentBalance = 250)
        assertTrue(result is ValidationResult.Success)
    }

    /**
     * Test case 7: Kiểm tra kiểm tra số dư ví khi không đủ tiền thanh toán.
     * 50 credits * 4 ngày = 200 credits > số dư 150 credits -> Báo lỗi thiếu số dư.
     */
    @Test
    fun testCreditBalanceCheck_Insufficient() {
        val result = CarRentalDomain.validateRental(testCar, rentalDays = 4, currentBalance = 150)
        assertTrue(result is ValidationResult.Error)
        val error = result as ValidationResult.Error
        assertTrue(error.message.contains("Insufficient credit balance"))
    }

    /**
     * Test case 8: Kiểm tra từ chối thuê nếu chiếc xe đó đã được thuê trước đó.
     */
    @Test
    fun testAlreadyRentedCarValidation() {
        val result = CarRentalDomain.validateRental(
            car = testCar,
            rentalDays = 2,
            currentBalance = 500,
            isAlreadyRented = true
        )
        assertTrue(result is ValidationResult.Error)
    }

    /**
     * Test case 9: Kiểm tra sắp xếp theo đánh giá sao giảm dần (cao nhất xếp đầu).
     */
    @Test
    fun testSorting_RatingDesc() {
        val sorted = CarRentalDomain.sortCars(sampleCars, SortOption.RATING_DESC)
        assertEquals("Tesla Model 3", sorted[0].name) // 4.9 sao
        assertEquals("Toyota Camry", sorted[1].name)  // 4.8 sao
        assertEquals("BMW 3 Series", sorted[2].name)  // 4.7 sao
        assertEquals("Hyundai Tucson", sorted[3].name)// 4.5 sao
        assertEquals("Honda Civic", sorted[4].name)   // 4.3 sao
    }

    /**
     * Test case 10: Kiểm tra sắp xếp theo năm sản xuất giảm dần (mới nhất xếp đầu).
     */
    @Test
    fun testSorting_YearDesc() {
        val sorted = CarRentalDomain.sortCars(sampleCars, SortOption.YEAR_DESC)
        assertEquals(2024, sorted[0].year) // BMW 2024
        assertEquals(2023, sorted[1].year) // Tesla 2023
        assertEquals(2022, sorted[2].year) // Toyota 2022
        assertEquals(2021, sorted[3].year) // Hyundai 2021
        assertEquals(2020, sorted[4].year) // Honda 2020
    }

    /**
     * Test case 11: Kiểm tra sắp xếp theo giá thuê mỗi ngày tăng dần (thấp nhất xếp đầu).
     */
    @Test
    fun testSorting_CostAsc() {
        val sorted = CarRentalDomain.sortCars(sampleCars, SortOption.COST_ASC)
        assertEquals(35, sorted[0].dailyCost) // Honda (35)
        assertEquals(45, sorted[1].dailyCost) // Hyundai (45)
        assertEquals(50, sorted[2].dailyCost) // Toyota (50)
        assertEquals(75, sorted[3].dailyCost) // Tesla (75)
        assertEquals(90, sorted[4].dailyCost) // BMW (90)
    }

    /**
     * Test case 12: Đảm bảo thao tác sắp xếp không làm biến đổi danh sách gốc (Immutability).
     */
    @Test
    fun testSortingPreservesCanonicalDataset() {
        val originalList = sampleCars.toList()
        CarRentalDomain.sortCars(sampleCars, SortOption.COST_ASC)
        // Danh sách gốc truyền vào không bị thay đổi thứ tự
        assertEquals(originalList, sampleCars)
    }

    /**
     * Test case 13: Kiểm tra tính năng tìm kiếm xe theo tên và dòng xe (không phân biệt chữ hoa/thường).
     */
    @Test
    fun testSearchByNameAndModel() {
        // Tìm theo tên "Toyota"
        val searchToyota = CarRentalDomain.searchCars(sampleCars, "Toyota")
        assertEquals(1, searchToyota.size)
        assertEquals("Toyota Camry", searchToyota[0].name)

        // Tìm theo model "Long Range"
        val searchModel = CarRentalDomain.searchCars(sampleCars, "Long Range")
        assertEquals(1, searchModel.size)
        assertEquals("Tesla Model 3", searchModel[0].name)

        // Tìm kiếm không phân biệt chữ hoa thường ("bmw")
        val searchCaseInsensitive = CarRentalDomain.searchCars(sampleCars, "bmw")
        assertEquals(1, searchCaseInsensitive.size)
        assertEquals("BMW 3 Series", searchCaseInsensitive[0].name)

        // Tìm từ khóa không khớp bất kỳ xe nào -> Danh sách kết quả rỗng
        val searchNoMatch = CarRentalDomain.searchCars(sampleCars, "Ferrari")
        assertTrue(searchNoMatch.isEmpty())
    }
}
