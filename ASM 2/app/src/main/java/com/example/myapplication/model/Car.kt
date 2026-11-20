package com.example.myapplication.model

import android.os.Parcel
import android.os.Parcelable

/**
 * Data class đại diện cho một chiếc xe trong danh mục xe cho thuê (Car Rental Catalogue).
 * Triển khai interface [Parcelable] để có thể truyền toàn bộ đối tượng xe giữa các Activity
 * thông qua Intent một cách nhanh chóng và tối ưu hiệu năng trên Android.
 */
data class Car(
    val id: String,              // Mã định danh duy nhất của xe (vd: "car_001")
    val name: String,            // Tên thương mại đầy đủ của xe (vd: "Toyota Camry")
    val model: String,           // Phiên bản cụ thể của dòng xe (vd: "Camry SE")
    val year: Int,               // Năm sản xuất (vd: 2022)
    val rating: Float,           // Đánh giá sao từ khách hàng (thang điểm 1.0 đến 5.0)
    val kmsDriven: Int,          // Số km đã lăn bánh (odometer reading)
    val dailyCost: Int,          // Giá thuê mỗi ngày (tính theo đơn vị credits)
    val imageResId: Int,         // ID tài nguyên ảnh trong res/drawable (vd: R.drawable.img_toyota_camry)
    val engine: String = "V-4 engine",           // Thông số động cơ xe
    val seats: Int = 5,                          // Số lượng chỗ ngồi
    val color: String = "Metallic",              // Màu sơn xe
    val mileage: String = "16.5 kmpl",           // Mức tiêu thụ nhiên liệu trung bình
    val transmission: String = "8-speed automatic", // Loại hộp số (tự động, sàn, v.v.)
    val fuelType: String = "Gasoline",           // Loại nhiên liệu sử dụng (Xăng, Điện, Hybrid)
    val description: String = "A reliable and fuel-efficient vehicle designed for comfortable daily driving and city travel, offering smooth handling and modern safety features." // Mô tả chi tiết xe
) : Parcelable {

    /**
     * Mô tả các loại đối tượng đặc biệt có trong Parcelable (thường trả về 0 nếu không có File Descriptor).
     */
    override fun describeContents(): Int = 0

    /**
     * Ghi từng trường dữ liệu của đối tượng vào Parcel theo thứ tự để đóng gói gửi qua Intent.
     */
    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(name)
        dest.writeString(model)
        dest.writeInt(year)
        dest.writeFloat(rating)
        dest.writeInt(kmsDriven)
        dest.writeInt(dailyCost)
        dest.writeInt(imageResId)
        dest.writeString(engine)
        dest.writeInt(seats)
        dest.writeString(color)
        dest.writeString(mileage)
        dest.writeString(transmission)
        dest.writeString(fuelType)
        dest.writeString(description)
    }

    /**
     * Đối tượng CREATOR dùng để giải mã (deserialize) Parcel thành đối tượng Car.
     * Thứ tự đọc các trường PHẢI CHÍNH XÁC đúng như thứ tự ghi trong writeToParcel.
     */
    companion object CREATOR : Parcelable.Creator<Car> {
        override fun createFromParcel(parcel: Parcel): Car {
            return Car(
                id = parcel.readString() ?: "",
                name = parcel.readString() ?: "",
                model = parcel.readString() ?: "",
                year = parcel.readInt(),
                rating = parcel.readFloat(),
                kmsDriven = parcel.readInt(),
                dailyCost = parcel.readInt(),
                imageResId = parcel.readInt(),
                engine = parcel.readString() ?: "V-4 engine",
                seats = parcel.readInt(),
                color = parcel.readString() ?: "Metallic",
                mileage = parcel.readString() ?: "16.5 kmpl",
                transmission = parcel.readString() ?: "8-speed automatic",
                fuelType = parcel.readString() ?: "Gasoline",
                description = parcel.readString() ?: ""
            )
        }

        override fun newArray(size: Int): Array<Car?> {
            return arrayOfNulls(size)
        }
    }
}
