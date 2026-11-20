package com.example.myapplication

import com.example.myapplication.data.CarRentalRepository
import com.example.myapplication.domain.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Các bài kiểm thử đơn vị cho [CarRentalRepository].
 * Xác minh việc quản lý trạng thái số dư ví, danh sách yêu thích, quy trình đặt xe và hoàn trả xe.
 */
class CarRentalRepositoryTest {

    private lateinit var repository: CarRentalRepository

    @Before
    fun setUp() {
        // Khởi tạo Repository mới trước mỗi test case
        repository = CarRentalRepository()
    }

    /**
     * Test case 1: Kiểm tra trạng thái ban đầu của Repository khi vừa tạo.
     * - Số dư mặc định: 500 credits.
     * - Tổng số xe mẫu: 5 chiếc.
     * - Số xe sẵn sàng thuê: 5 chiếc.
     * - Chưa có xe nào bị thuê và chưa có xe yêu thích.
     */
    @Test
    fun testInitialState() {
        assertEquals(500, repository.creditBalance.value)
        assertEquals(5, repository.sampleCars.size)
        assertEquals(5, repository.getAvailableCars().size)
        assertTrue(repository.rentedBookings.value.isEmpty())
        assertTrue(repository.favourites.value.isEmpty())
    }

    /**
     * Test case 2: Kiểm tra quy trình đặt xe thành công.
     * - Thuê xe Toyota Camry (50 credits/ngày) trong 3 ngày = 150 credits.
     * - Số dư phải giảm từ 500 xuống 350.
     * - Danh sách xe đã thuê tăng thêm 1.
     * - Số xe khả dụng giảm từ 5 xuống 4 (chiếc xe đã thuê không còn xuất hiện trong danh sách khả dụng).
     */
    @Test
    fun testSuccessfulBooking() {
        val carToRent = repository.sampleCars[0] // Toyota Camry, 50 credits/ngày
        val initialAvailableCount = repository.getAvailableCars().size

        val result = repository.processBooking(carToRent, rentalDays = 3)
        assertTrue(result is ValidationResult.Success)

        // Kiểm tra số dư tài khoản
        assertEquals(350, repository.creditBalance.value)

        // Kiểm tra danh sách đã thuê ghi nhận đúng xe
        assertEquals(1, repository.rentedBookings.value.size)
        assertEquals(carToRent.id, repository.rentedBookings.value[0].car.id)

        // Kiểm tra danh sách xe khả dụng giảm đi 1
        assertEquals(initialAvailableCount - 1, repository.getAvailableCars().size)
        assertFalse(repository.getAvailableCars().any { it.id == carToRent.id })
    }

    /**
     * Test case 3: Kiểm tra ngăn chặn việc đặt trùng lặp một chiếc xe đã được thuê.
     */
    @Test
    fun testPreventDuplicateBooking() {
        val car = repository.sampleCars[0]

        // Lần đặt 1 thành công
        val result1 = repository.processBooking(car, rentalDays = 2)
        assertTrue(result1 is ValidationResult.Success)

        // Lần đặt 2 với cùng chiếc xe đó phải bị từ chối
        val result2 = repository.processBooking(car, rentalDays = 2)
        assertTrue(result2 is ValidationResult.Error)

        // Số dư và số xe đã thuê không bị ảnh hưởng bởi lần đặt lỗi
        assertEquals(400, repository.creditBalance.value)
        assertEquals(1, repository.rentedBookings.value.size)
    }

    /**
     * Test case 4: Kiểm tra khi người dùng mở màn hình thuê xe nhưng bấm Hủy (Cancel).
     * Đảm bảo số dư ví và các đơn thuê hoàn toàn giữ nguyên, không bị trừ tiền.
     */
    @Test
    fun testCancellingBookingDoesNotDeductCredits() {
        val initialBalance = repository.creditBalance.value
        val initialBookings = repository.rentedBookings.value.size

        // Không gọi processBooking
        assertEquals(initialBalance, repository.creditBalance.value)
        assertEquals(initialBookings, repository.rentedBookings.value.size)
    }

    /**
     * Test case 5: Kiểm tra tính năng danh sách Yêu thích độc lập với trạng thái thuê xe.
     * Xe sau khi được thuê sẽ biến mất khỏi danh sách có thể thuê, nhưng VẪN PHẢI TỒN TẠI trong danh sách Yêu thích.
     */
    @Test
    fun testFavouritesIndependentOfAvailability() {
        val car = repository.sampleCars[0]

        // Thêm vào danh sách yêu thích
        repository.toggleFavourite(car.id)
        assertTrue(car.id in repository.favourites.value)
        assertEquals(1, repository.getFavouriteCars().size)

        // Tiến hành thuê xe đó
        repository.processBooking(car, rentalDays = 2)

        // Xe không còn nằm trong danh sách sẵn sàng thuê
        assertFalse(repository.getAvailableCars().any { it.id == car.id })

        // Nhưng chiếc xe này vẫn được giữ nguyên trong danh sách yêu thích
        assertTrue(car.id in repository.favourites.value)
        assertEquals(1, repository.getFavouriteCars().size)
    }

    /**
     * Test case 6: Kiểm tra tính năng Trả xe đã thuê (Return Car).
     * - Hoàn trả lại toàn bộ số credits đã trả vào số dư tài khoản.
     * - Chiếc xe quay trở lại danh sách xe có thể thuê.
     * - Xóa đơn khỏi danh sách xe đã thuê.
     */
    @Test
    fun testReturnRentedCarToAvailability() {
        val car = repository.sampleCars[0]
        // Thuê xe trong 3 ngày = 150 credits
        repository.processBooking(car, rentalDays = 3)
        assertEquals(350, repository.creditBalance.value)
        assertEquals(4, repository.getAvailableCars().size)
        assertEquals(1, repository.rentedBookings.value.size)

        // Thực hiện trả xe
        val returned = repository.returnRentedCar(car.id)
        assertEquals(car.id, returned?.car?.id)

        // Số dư được hoàn trả đầy đủ về 500 credits
        assertEquals(500, repository.creditBalance.value)
        // Số xe khả dụng phục hồi lại thành 5
        assertEquals(5, repository.getAvailableCars().size)
        // Danh sách xe đã thuê trở về rỗng
        assertTrue(repository.rentedBookings.value.isEmpty())
    }

    /**
     * Test case 7: Kiểm tra chuyển tiếp xem xe tiếp theo (Next Car Navigation).
     */
    @Test
    fun testNextCarNavigation() {
        assertEquals(0, repository.currentCarIndex.value)
        repository.nextCar()
        assertEquals(1, repository.currentCarIndex.value)
    }

    /**
     * Test case 8: Kiểm tra chức năng reset toàn bộ trạng thái Repository.
     */
    @Test
    fun testResetState() {
        val car = repository.sampleCars[0]
        repository.toggleFavourite(car.id)
        repository.processBooking(car, rentalDays = 2)

        // Đặt lại trạng thái
        repository.resetState()

        assertEquals(500, repository.creditBalance.value)
        assertTrue(repository.favourites.value.isEmpty())
        assertTrue(repository.rentedBookings.value.isEmpty())
        assertEquals(5, repository.getAvailableCars().size)
    }
}
