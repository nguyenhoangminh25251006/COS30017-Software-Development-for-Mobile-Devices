package com.example.myapplication

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * MainActivity cho ứng dụng Chấm Điểm Thể Dục Dụng Cụ (Gymnastics Scoring App).
 * Quản lý tiến trình bài thi (10 động tác qua 3 vùng độ khó),
 * quy tắc tính điểm (thang điểm 0 - 20), xử lý trừ điểm lỗi (deduction),
 * bảo toàn trạng thái khi xoay màn hình (orientation change), và hỗ trợ đa ngôn ngữ.
 */
class MainActivity : AppCompatActivity() {

    companion object {
        // Tag dùng để lọc logcat trong Android Studio khi debug
        private const val TAG = "GymnasticsApp"

        // Các key định danh để lưu và phục hồi dữ liệu trong Bundle khi xoay màn hình
        private const val KEY_SCORE = "KEY_SCORE"                         // Key lưu điểm số
        private const val KEY_CURRENT_ELEMENT = "KEY_CURRENT_ELEMENT"     // Key lưu số thứ tự động tác hiện tại
        private const val KEY_DEDUCTION_TAKEN = "KEY_DEDUCTION_TAKEN"     // Key lưu trạng thái đã bị trừ điểm hay chưa

        // Các hằng số quy định luật chấm điểm của bài thi
        private const val MAX_ELEMENTS = 10     // Tối đa 10 động tác trong một bài thi
        private const val MAX_SCORE = 20        // Điểm tối đa có thể đạt được là 20 điểm
        private const val MIN_SCORE = 0         // Điểm tối thiểu không được âm (sàn là 0 điểm)
        private const val DEDUCTION_POINTS = 2  // Mỗi lần trừ điểm lỗi sẽ bị trừ đúng 2 điểm
    }

    // --- Các biến lưu trạng thái của bài thi (State Variables) ---
    private var score: Int = 0                 // Điểm tích lũy hiện tại của vận động viên
    private var currentElement: Int = 0        // Động tác hiện tại (bắt đầu từ 0, tối đa là 10)
    private var isDeductionTaken: Boolean = false // Cờ đánh dấu: true nếu đã thực hiện trừ điểm (khi đó dừng bài thi)

    // --- Khai báo các view giao diện (Views) ---
    // Sử dụng lateinit để trì hoãn việc khởi tạo cho đến khi hàm onCreate chạy
    private lateinit var tvTitle: TextView         // Tiêu đề ứng dụng
    private lateinit var tvElement: TextView       // Hiển thị số thứ tự động tác hiện tại
    private lateinit var tvZone: TextView          // Hiển thị vùng độ khó (Basic, Intermediate, Advanced)
    private lateinit var tvScore: TextView         // Hiển thị tổng điểm số hiện tại
    private lateinit var tvStatusMessage: TextView // Hiển thị thông báo trạng thái bài thi
    private lateinit var btnPerform: Button        // Nút bấm thực hiện động tác tiếp theo
    private lateinit var btnDeduction: Button      // Nút bấm ghi nhận lỗi trừ điểm (-2 điểm)
    private lateinit var btnReset: Button          // Nút bấm làm mới / bắt đầu lại bài thi từ đầu

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Kích hoạt chế độ hiển thị toàn màn hình viền-sát-viền (Edge-to-Edge)
        enableEdgeToEdge()
        // Thiết lập layout XML tương ứng cho Activity này
        setContentView(R.layout.activity_main)

        // Xử lý Window Insets để nội dung không bị tai thỏ, camera nốt ruồi hay thanh điều hướng che khuất
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 1. Ánh xạ các thành phần giao diện từ file XML vào biến code Kotlin
        initViews()

        // 2. Phục hồi trạng thái đã lưu khi xảy ra cấu hình thay đổi (ví dụ xoay ngang/dọc điện thoại)
        if (savedInstanceState != null) {
            // Lấy lại điểm số, số động tác và cờ trừ điểm từ Bundle đã lưu trước đó
            score = savedInstanceState.getInt(KEY_SCORE, 0)
            currentElement = savedInstanceState.getInt(KEY_CURRENT_ELEMENT, 0)
            isDeductionTaken = savedInstanceState.getBoolean(KEY_DEDUCTION_TAKEN, false)
            Log.d(TAG, "onCreate: Đã phục hồi trạng thái -> Điểm: $score, Động tác: $currentElement, Đã trừ điểm: $isDeductionTaken")
        } else {
            // Lần đầu mở app hoặc chưa từng lưu trạng thái
            Log.d(TAG, "onCreate: Khởi tạo trạng thái mặc định ban đầu")
        }

        // 3. Đăng ký sự kiện click cho các nút bấm
        setupClickListeners()

        // 4. Cập nhật giao diện người dùng theo trạng thái hiện tại
        updateUI()
    }

    /**
     * Hàm tự động gọi trước khi Activity bị hủy do xoay màn hình.
     * Lưu trữ lại các biến trạng thái vào outState Bundle để khôi phục lại trong onCreate.
     */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_SCORE, score)
        outState.putInt(KEY_CURRENT_ELEMENT, currentElement)
        outState.putBoolean(KEY_DEDUCTION_TAKEN, isDeductionTaken)
        Log.d(TAG, "onSaveInstanceState: Đã lưu trạng thái -> Điểm: $score, Động tác: $currentElement, Đã trừ điểm: $isDeductionTaken")
    }

    /**
     * Tìm và ánh xạ các view từ file res/layout/activity_main.xml thông qua ID
     */
    private fun initViews() {
        tvTitle = findViewById(R.id.tvTitle)
        tvElement = findViewById(R.id.tvElement)
        tvZone = findViewById(R.id.tvZone)
        tvScore = findViewById(R.id.tvScore)
        tvStatusMessage = findViewById(R.id.tvStatusMessage)
        btnPerform = findViewById(R.id.btnPerform)
        btnDeduction = findViewById(R.id.btnDeduction)
        btnReset = findViewById(R.id.btnReset)
    }

    /**
     * Gán sự kiện click listener cho 3 nút bấm tương tác chính
     */
    private fun setupClickListeners() {
        // Bấm nút "Perform": Chấm điểm động tác kế tiếp
        btnPerform.setOnClickListener {
            performNextElement()
        }

        // Bấm nút "Deduction": Ghi nhận trừ điểm lỗi
        btnDeduction.setOnClickListener {
            takeDeduction()
        }

        // Bấm nút "Reset": Đưa bài thi về điểm xuất phát
        btnReset.setOnClickListener {
            resetRoutine()
        }
    }

    /**
     * Xử lý khi vận động viên thực hiện động tác tiếp theo:
     * - Chỉ được thực hiện khi chưa hết 10 động tác và chưa bị phạt trừ điểm.
     * - Tăng điểm cộng tùy theo vùng độ khó (zone) của động tác đó:
     *   + Động tác 1 - 3 (Cơ bản - Basic): +1 điểm
     *   + Động tác 4 - 7 (Trung bình - Intermediate): +2 điểm
     *   + Động tác 8 - 10 (Nâng cao - Advanced): +3 điểm
     * - Điểm số được giới hạn tối đa không vượt quá MAX_SCORE (20).
     */
    private fun performNextElement() {
        // Kiểm tra điều kiện tiên quyết: nếu đã đủ 10 động tác hoặc đã bị trừ điểm thì không cho thực hiện tiếp
        if (currentElement >= MAX_ELEMENTS || isDeductionTaken) {
            Log.w(TAG, "performNextElement bị từ chối. Động tác: $currentElement, Đã trừ điểm: $isDeductionTaken")
            return
        }

        // Tăng số động tác lên 1
        currentElement++
        // Tính điểm cộng tương ứng với động tác hiện tại
        val pointsAdded = getPointsForElement(currentElement)
        val prevScore = score
        // Cộng dồn điểm nhưng không vượt quá 20 điểm (coerceAtMost)
        score = (score + pointsAdded).coerceAtMost(MAX_SCORE)

        Log.d(
            TAG,
            "Bấm Perform -> Động tác mới: $currentElement/$MAX_ELEMENTS, Điểm cộng: +$pointsAdded, Điểm: $prevScore -> $score"
        )

        // Cập nhật lại toàn bộ giao diện sau khi thay đổi điểm số
        updateUI()
    }

    /**
     * Xử lý khi trừ điểm lỗi (-2 điểm):
     * - Quy tắc: Chỉ được phép bấm trừ điểm sau khi đã thực hiện ít nhất 1 động tác (currentElement >= 1)
     *   và trước khi hoàn thành động tác thứ 10 (chưa kết thúc bài thi).
     * - Khi đã bị trừ điểm, isDeductionTaken = true và vận động viên KHÔNG ĐƯỢC thực hiện tiếp các động tác sau.
     * - Điểm sau khi trừ không được nhỏ hơn 0 (coerceAtLeast).
     */
    private fun takeDeduction() {
        // Kiểm tra phạm vi hợp lệ: phải nằm trong khoảng từ động tác 1 đến trước động tác 10 và chưa bị trừ trước đó
        if (currentElement !in 1 until MAX_ELEMENTS || isDeductionTaken) {
            Log.w(TAG, "takeDeduction bị từ chối. Động tác: $currentElement, Đã trừ điểm: $isDeductionTaken")
            return
        }

        val prevScore = score
        // Trừ điểm và đảm bảo điểm sàn tối thiểu là 0 (coerceAtLeast)
        score = (score - DEDUCTION_POINTS).coerceAtLeast(MIN_SCORE)
        // Đánh dấu đã bị trừ điểm để khóa nút Perform
        isDeductionTaken = true

        Log.d(
            TAG,
            "Bấm Deduction -> Điểm: $prevScore -> $score (-$DEDUCTION_POINTS), Đã khóa bài thi. Không thể biểu diễn tiếp."
        )

        // Cập nhật lại toàn bộ giao diện
        updateUI()
    }

    /**
     * Đặt lại trạng thái bài thi về ban đầu:
     * - Điểm số: 0
     * - Động tác: 0
     * - Cờ trừ điểm: false (mở khóa lại)
     */
    private fun resetRoutine() {
        Log.d(TAG, "Bấm Reset -> Đặt lại bài thi từ Động tác: $currentElement, Điểm: $score, Trừ điểm: $isDeductionTaken")

        score = 0
        currentElement = 0
        isDeductionTaken = false

        updateUI()
    }

    /**
     * Hàm thuần túy (pure function) trả về số điểm được cộng dựa trên số thứ tự động tác:
     * - Động tác 1..3: 1 điểm (Basic Zone)
     * - Động tác 4..7: 2 điểm (Intermediate Zone)
     * - Động tác 8..10: 3 điểm (Advanced Zone)
     */
    private fun getPointsForElement(element: Int): Int {
        return when (element) {
            in 1..3 -> 1
            in 4..7 -> 2
            in 8..10 -> 3
            else -> 0
        }
    }

    /**
     * Cập nhật toàn bộ các view trên giao diện:
     * 1. Hiển thị điểm số hiện tại
     * 2. Hiển thị số thứ tự động tác
     * 3. Hiển thị tên vùng độ khó và đổi màu chữ điểm số theo vùng
     * 4. Bật/tắt (enabled/disabled) các nút bấm theo đúng luật thi đấu
     * 5. Hiển thị câu thông báo trạng thái tương ứng
     */
    private fun updateUI() {
        // 1. Hiển thị điểm số hiện tại
        tvScore.text = score.toString()

        // 2. Hiển thị số thứ tự động tác hiện tại (dùng chuỗi định dạng từ strings.xml)
        tvElement.text = getString(R.string.label_element_format, currentElement)

        // 3. Lấy tên vùng độ khó và mã màu tương ứng với động tác hiện tại
        val (zoneName, colorRes) = getZoneInfo(currentElement)
        tvZone.text = getString(R.string.label_zone_format, zoneName)
        // Đổi màu sắc của chữ hiển thị điểm số theo màu của vùng độ khó
        tvScore.setTextColor(ContextCompat.getColor(this, colorRes))

        // 4. Thiết lập trạng thái kích hoạt của các nút bấm:
        // - Nút "Perform": Chỉ bật nếu chưa làm đủ 10 động tác và chưa bị trừ điểm
        // - Nút "Deduction": Chỉ bật sau khi làm xong động tác 1, trước động tác 10, và chưa từng bấm trừ điểm
        // - Nút "Reset": Luôn luôn được bật để người dùng có thể reset bất cứ lúc nào
        val canPerform = currentElement < MAX_ELEMENTS && !isDeductionTaken
        val canDeduct = currentElement in 1 until MAX_ELEMENTS && !isDeductionTaken

        btnPerform.isEnabled = canPerform
        btnDeduction.isEnabled = canDeduct
        btnReset.isEnabled = true

        // 5. Cập nhật câu thông báo trạng thái:
        // - Đã làm xong 10 động tác -> Bài thi hoàn thành (Complete)
        // - Đã bị trừ điểm -> Thông báo đã trừ điểm và bài thi dừng lại
        // - Đang thực hiện (động tác > 0) -> Đang trong tiến trình bài thi
        // - Chưa bắt đầu (động tác = 0) -> Sẵn sàng
        tvStatusMessage.text = when {
            currentElement == MAX_ELEMENTS -> getString(R.string.status_complete)
            isDeductionTaken -> getString(R.string.status_deduction_taken)
            currentElement > 0 -> getString(R.string.status_in_progress)
            else -> getString(R.string.status_ready)
        }

        Log.d(
            TAG,
            "Cập nhật UI -> Động tác: $currentElement, Điểm: $score, PerformEnabled: $canPerform, DeductEnabled: $canDeduct"
        )
    }

    /**
     * Hàm phụ trợ lấy tên vùng độ khó và tài nguyên màu (color resource) tương ứng:
     * - Động tác 1-3: Vùng Cơ bản (Basic) - Màu xanh dương
     * - Động tác 4-7: Vùng Trung bình (Intermediate) - Màu xanh lá
     * - Động tác 8-10: Vùng Nâng cao (Advanced) - Màu cam
     * - Chưa bắt đầu (0): Vùng Chưa bắt đầu (Not Started)
     */
    private fun getZoneInfo(element: Int): Pair<String, Int> {
        return when (element) {
            in 1..3 -> Pair(getString(R.string.zone_basic), R.color.zone_basic)
            in 4..7 -> Pair(getString(R.string.zone_intermediate), R.color.zone_intermediate)
            in 8..10 -> Pair(getString(R.string.zone_advanced), R.color.zone_advanced)
            else -> Pair(getString(R.string.zone_not_started), R.color.zone_basic)
        }
    }
}
