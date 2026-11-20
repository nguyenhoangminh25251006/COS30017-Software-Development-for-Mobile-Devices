package com.example.myapplication.model

import android.os.Build
import android.os.Parcel
import android.os.Parcelable

/**
 * Data class đại diện cho một đơn đặt thuê xe (Booking) đã hoàn tất hoặc đang hoạt động.
 * Cũng kế thừa [Parcelable] để có thể truyền dữ liệu đặt xe giữa các màn hình nếu cần.
 */
data class RentalBooking(
    val car: Car,           // Chiếc xe được thuê (chứa đầy đủ thông tin của xe)
    val rentalDays: Int,    // Số ngày đăng ký thuê (từ 1 đến 7 ngày)
    val totalCost: Int      // Tổng chi phí thuê tương ứng (rentalDays * car.dailyCost)
) : Parcelable {

    override fun describeContents(): Int = 0

    /**
     * Ghi đối tượng vào Parcel.
     * Lưu ý đối tượng Car là con bên trong cũng được ghi bằng writeParcelable.
     */
    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeParcelable(car, flags)
        dest.writeInt(rentalDays)
        dest.writeInt(totalCost)
    }

    /**
     * Khôi phục đối tượng RentalBooking từ Parcel.
     * Xử lý tương thích cho cả Android 13 (Tiramisu - API 33) trở lên với type-safe readParcelable,
     * và các phiên bản Android cũ hơn.
     */
    companion object CREATOR : Parcelable.Creator<RentalBooking> {
        override fun createFromParcel(parcel: Parcel): RentalBooking {
            val car = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Cách đọc type-safe mới từ Android 13 trở lên
                parcel.readParcelable(Car::class.java.classLoader, Car::class.java)
            } else {
                // Cách đọc cũ trên các bản Android trước Android 13
                @Suppress("DEPRECATION")
                parcel.readParcelable(Car::class.java.classLoader)
            } ?: Car("", "", "", 0, 0f, 0, 0, 0) // Giá trị dự phòng nếu null

            return RentalBooking(
                car = car,
                rentalDays = parcel.readInt(),
                totalCost = parcel.readInt()
            )
        }

        override fun newArray(size: Int): Array<RentalBooking?> {
            return arrayOfNulls(size)
        }
    }
}
