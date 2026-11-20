package com.example.myapplication

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.domain.CarRentalDomain
import com.example.myapplication.domain.ValidationResult
import com.example.myapplication.model.Car
import com.example.myapplication.ui.components.AppLocaleProvider
import com.example.myapplication.ui.components.OutlinedBadge
import com.example.myapplication.ui.components.StarRatingBar
import com.example.myapplication.ui.components.outlineBorder
import com.example.myapplication.ui.theme.AccentError
import com.example.myapplication.ui.theme.AppTextStyles
import com.example.myapplication.ui.theme.MyApplicationTheme
import kotlin.math.roundToInt

/**
 * Màn hình 2 (Activity 2): Chi Tiết Thuê Xe và Xác Nhận Đặt Chỗ (Rental Details & Booking Confirmation).
 * Chức năng và đặc điểm kỹ thuật:
 * - Nhận đối tượng xe đã chọn qua Explicit Intent dưới dạng Parcelable.
 * - Nhận số dư tài khoản người dùng, chế độ Dark/Light mode và mã ngôn ngữ hiện tại.
 * - Sử dụng widget thanh kéo Slider gốc để chọn thời gian thuê từ 1 đến 7 ngày.
 * - Tự động tính toán tổng chi phí thuê tương ứng theo thời gian thực (Dynamic Cost Calculation).
 * - Kiểm tra nghiêm ngặt các quy tắc tín dụng (tối đa 400 credits/lần và không vượt quá số dư ví).
 * - Lưu giữ trạng thái người dùng nhập (số ngày, lỗi) khi xoay màn hình nhờ rememberSaveable.
 * - Bố cục thích ứng 2 cột (Dual-Pane) ở chế độ xoay ngang (Landscape).
 * - Trả kết quả đặt xe về MainActivity thông qua Activity Result API (setResult RESULT_OK / RESULT_CANCELED).
 */
class RentalActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Nhận đối tượng Car từ Intent (xử lý tương thích theo phiên bản Android)
        val car = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_CAR, Car::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_CAR)
        }

        // 2. Nhận số dư ví, trạng thái Dark mode và ngôn ngữ được truyền sang
        val creditBalance = intent.getIntExtra(EXTRA_CREDIT_BALANCE, CarRentalDomain.INITIAL_CREDIT_BALANCE)
        val isDarkMode = intent.getBooleanExtra(EXTRA_IS_DARK_MODE, false)
        val appLanguage = intent.getStringExtra(EXTRA_LANGUAGE) ?: "en"

        // Nếu không có dữ liệu xe thì hủy và đóng Activity ngay lập tức
        if (car == null) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }

        setContent {
            // Đảm bảo ngôn ngữ và Theme đồng bộ với màn hình trước đó
            AppLocaleProvider(language = appLanguage) {
                MyApplicationTheme(darkTheme = isDarkMode) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        RentalScreen(
                            car = car,
                            creditBalance = creditBalance,
                            onSaveBooking = { days, totalCost ->
                                // Đóng gói kết quả đặt xe thành công gửi về MainActivity
                                val resultIntent = Intent().apply {
                                    putExtra(EXTRA_BOOKED_CAR_ID, car.id)
                                    putExtra(EXTRA_RENTAL_DAYS, days)
                                    putExtra(EXTRA_TOTAL_COST, totalCost)
                                }
                                setResult(RESULT_OK, resultIntent)
                                finish() // Đóng Activity và quay về màn hình chính
                            },
                            onCancel = {
                                // Người dùng hủy đặt xe -> Trả về mã RESULT_CANCELED
                                setResult(RESULT_CANCELED)
                                finish()
                            }
                        )
                    }
                }
            }
        }
    }

    // Các hằng số định danh cho Extra dữ liệu gửi/nhận qua Intent
    companion object {
        const val EXTRA_CAR = "extra_car"
        const val EXTRA_CREDIT_BALANCE = "extra_credit_balance"
        const val EXTRA_IS_DARK_MODE = "extra_is_dark_mode"
        const val EXTRA_LANGUAGE = "extra_language"
        const val EXTRA_BOOKED_CAR_ID = "extra_booked_car_id"
        const val EXTRA_RENTAL_DAYS = "extra_rental_days"
        const val EXTRA_TOTAL_COST = "extra_total_cost"
    }
}

/**
 * Toàn bộ giao diện màn hình Chi Tiết Đặt Xe (RentalScreen).
 */
@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RentalScreen(
    car: Car,
    creditBalance: Int,
    onSaveBooking: (rentalDays: Int, totalCost: Int) -> Unit,
    onCancel: () -> Unit
) {
    // Chặn sự kiện bấm nút Back hệ thống (hoặc cử chỉ vuốt về) để xử lý việc hủy bỏ an toàn
    BackHandler(onBack = onCancel)

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    // Kiểm tra xem thiết bị đang ở chế độ xoay ngang hay dọc
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Dùng rememberSaveable để lưu giữ số ngày thuê và thông điệp lỗi khi xoay màn hình
    var rentalDays by rememberSaveable { mutableIntStateOf(CarRentalDomain.MIN_RENTAL_DAYS) }
    // Tự động tính toán lại chi phí ngay khi số ngày thuê thay đổi
    val totalCost = CarRentalDomain.calculateTotalCost(car.dailyCost, rentalDays)

    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    // Hàm xử lý kiểm tra nghiệp vụ khi người dùng nhấn nút "Confirm Booking"
    val handleConfirmBooking: () -> Unit = {
        when (val validation = CarRentalDomain.validateRental(car, rentalDays, creditBalance)) {
            is ValidationResult.Success -> {
                // Kiểm tra thành công -> Xóa thông báo lỗi và gửi kết quả về
                errorMessage = null
                onSaveBooking(rentalDays, totalCost)
            }
            is ValidationResult.Error -> {
                // Kiểm tra thất bại -> Lấy câu thông báo lỗi bản địa hóa tương ứng từ strings.xml
                errorMessage = if (validation.messageResId != 0) {
                    if (validation.formatArgs.isNotEmpty()) {
                        context.getString(
                            validation.messageResId,
                            *validation.formatArgs.toTypedArray()
                        )
                    } else {
                        context.getString(validation.messageResId)
                    }
                } else {
                    validation.message
                }
            }
        }
    }

    // Các thành phần điều khiển đặt xe (Thanh kéo ngày, bảng giá, thông báo lỗi, nút bấm)
    val bookingControls: @Composable () -> Unit = {
        DurationPricingCard(
            rentalDays = rentalDays,
            onDaysChange = {
                rentalDays = it
                errorMessage = null // Xóa lỗi cũ khi người dùng kéo thay đổi ngày
            },
            creditBalance = creditBalance,
            totalCost = totalCost
        )

        // Banner thông báo lỗi màu đỏ (chỉ hiển thị khi có lỗi phát sinh)
        errorMessage?.let { error ->
            ValidationErrorBanner(error = error)
        }

        // Cặp nút hành động Hủy và Xác nhận
        RentalActionButtons(
            onCancel = onCancel,
            onConfirm = handleConfirmBooking
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.rental_details_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            letterSpacing = (-0.3).sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    // Nút mũi tên quay về (Back Button)
                    IconButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_desc),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        if (isLandscape) {
            // --- BỐ CỤC MÀN HÌNH NGANG: Chia 2 cột (Dual-Pane Layout) ---
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Cột trái: Tóm tắt thông tin chiếc xe đã chọn
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    VehicleSummaryCard(car = car, imageHeight = 140.dp)
                }

                // Cột phải: Thanh kéo Slider chọn ngày, bảng tính giá, lỗi và các nút hành động
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    bookingControls()
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        } else {
            // --- BỐ CỤC MÀN HÌNH DỌC: Cuộn dọc tuần tự một cột duy nhất ---
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                VehicleSummaryCard(car = car, imageHeight = 200.dp)
                bookingControls()
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Thẻ hiển thị tóm tắt thông tin của chiếc xe đang được chọn để thuê.
 * Tự động điều chỉnh độ cao ảnh thích ứng theo màn hình ngang/dọc qua tham số [imageHeight].
 */
@Composable
fun VehicleSummaryCard(
    car: Car,
    imageHeight: Dp,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = outlineBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Ảnh minh họa của xe
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(imageHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Image(
                    painter = painterResource(id = car.imageResId),
                    contentDescription = car.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tên xe, dòng xe và huy hiệu năm sản xuất
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = car.name,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = car.model,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedBadge {
                    Text(
                        text = "${car.year}",
                        style = AppTextStyles.BadgeLabel,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Thanh đánh giá sao
            StarRatingBar(rating = car.rating)

            Spacer(modifier = Modifier.height(12.dp))

            // Số km đã đi và giá thuê mỗi ngày
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.kms_format, car.kmsDriven),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.cost_format, car.dailyCost),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/**
 * Thẻ chọn số ngày thuê xe bằng Slider và hiển thị tổng quan số dư ví / tổng chi phí thuê.
 * Đáp ứng tiêu chí của đề bài về việc sử dụng widget thanh kéo Slider cho input không phải chữ.
 */
@Composable
fun DurationPricingCard(
    rentalDays: Int,
    onDaysChange: (Int) -> Unit,
    creditBalance: Int,
    totalCost: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = outlineBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Tiêu đề chọn thời gian và huy hiệu hiển thị số ngày hiện tại
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.rental_duration_title),
                    style = AppTextStyles.SectionTitle.copy(fontSize = 16.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = if (rentalDays == 1) {
                            stringResource(R.string.duration_day_format, 1)
                        } else {
                            stringResource(R.string.duration_days_format, rentalDays)
                        },
                        style = AppTextStyles.BadgeLabel.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Widget thanh kéo Slider gốc của Jetpack Compose để chọn từ 1 đến 7 ngày
            Slider(
                value = rentalDays.toFloat(),
                onValueChange = { onDaysChange(it.roundToInt()) }, // Làm tròn về số nguyên
                valueRange = CarRentalDomain.MIN_RENTAL_DAYS.toFloat()..CarRentalDomain.MAX_RENTAL_DAYS.toFloat(),
                // Các điểm dừng gián đoạn (discrete steps): từ 1..7 ngày có 5 nấc ở giữa
                steps = CarRentalDomain.MAX_RENTAL_DAYS - CarRentalDomain.MIN_RENTAL_DAYS - 1,
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )

            // Nhãn hiển thị 2 đầu mút của thanh kéo: 1 ngày và 7 ngày
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.slider_min_days),
                    style = AppTextStyles.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.slider_max_days),
                    style = AppTextStyles.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // Bảng đối chiếu Số dư ví và Tổng chi phí dự tính
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cột trái: Số dư tài khoản hiện tại
                Column {
                    Text(
                        text = stringResource(R.string.current_balance_label),
                        style = AppTextStyles.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.credits_suffix_format, creditBalance),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Cột phải: Tổng tiền thuê (nếu vượt quá 400 credits hoặc vượt quá số dư thì đổi sang màu đỏ cảnh báo)
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.total_cost_label),
                        style = AppTextStyles.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.credits_suffix_format, totalCost),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = if (totalCost > CarRentalDomain.MAX_RENTAL_COST || totalCost > creditBalance) {
                            AccentError // Đổi chữ màu đỏ khi vi phạm quy tắc
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }
    }
}

/**
 * Banner hiển thị thông báo lỗi khi vi phạm quy tắc thuê xe (ví dụ: vượt hạn mức, thiếu tiền).
 */
@Composable
fun ValidationErrorBanner(
    error: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        border = BorderStroke(
            width = 1.dp,
            color = AccentError.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Error",
                tint = AccentError,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = error,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp
                )
            )
        }
    }
}

/**
 * Cặp nút bấm thực hiện hành động: Hủy (Cancel) và Xác nhận thuê (Confirm Booking).
 */
@Composable
fun RentalActionButtons(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Nút Hủy (OutlinedButton)
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = outlineBorder(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Text(
                stringResource(R.string.cancel_booking),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            )
        }

        // Nút Xác nhận đặt xe (Button)
        Button(
            onClick = onConfirm,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(
                stringResource(R.string.confirm_booking),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            )
        }
    }
}
