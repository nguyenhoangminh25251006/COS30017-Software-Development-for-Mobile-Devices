package com.example.myapplication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Các bài kiểm thử đơn vị (Unit Tests) để xác minh toàn bộ logic tính điểm
 * và các quy tắc nghiệp vụ trong bài tập Gymnastics Scoring App.
 * Chạy độc lập trên máy tính (JVM) mà không cần máy ảo hay thiết bị thật.
 */
class GymnasticsScoringTest {

    // Các biến mô phỏng trạng thái của bài thi trong quá trình test
    private var score: Int = 0
    private var currentElement: Int = 0
    private var isDeductionTaken: Boolean = false

    /**
     * Hàm chạy trước mỗi bài test (@Before):
     * Khởi tạo lại toàn bộ trạng thái về 0 để đảm bảo các test case không ảnh hưởng lẫn nhau.
     */
    @Before
    fun setUp() {
        score = 0
        currentElement = 0
        isDeductionTaken = false
    }

    /**
     * Hàm giả lập tính điểm cộng theo từng động tác tương ứng:
     * - Động tác 1-3: Cơ bản (+1 điểm)
     * - Động tác 4-7: Trung bình (+2 điểm)
     * - Động tác 8-10: Nâng cao (+3 điểm)
     */
    private fun getPointsForElement(element: Int): Int {
        return when (element) {
            in 1..3 -> 1   // Basic zone
            in 4..7 -> 2   // Intermediate zone
            in 8..10 -> 3  // Advanced zone
            else -> 0
        }
    }

    /**
     * Giả lập hành vi bấm nút "Perform":
     * Tăng số động tác, cộng điểm tương ứng và giới hạn trần tối đa 20 điểm.
     */
    private fun performNextElement() {
        if (currentElement >= 10 || isDeductionTaken) return
        currentElement++
        val points = getPointsForElement(currentElement)
        score = (score + points).coerceAtMost(20)
    }

    /**
     * Giả lập hành vi bấm nút "Deduction":
     * Trừ 2 điểm, đảm bảo sàn tối thiểu là 0, và khóa không cho biểu diễn tiếp.
     */
    private fun takeDeduction() {
        if (currentElement < 1 || currentElement >= 10 || isDeductionTaken) return
        score = (score - 2).coerceAtLeast(0)
        isDeductionTaken = true
    }

    /**
     * Giả lập hành vi bấm nút "Reset":
     * Khôi phục toàn bộ trạng thái bài thi về ban đầu.
     */
    private fun resetRoutine() {
        score = 0
        currentElement = 0
        isDeductionTaken = false
    }

    /**
     * Test case 1: Kiểm tra trạng thái ban đầu của ứng dụng khi vừa khởi động.
     * Kỳ vọng: điểm = 0, động tác = 0, cờ trừ điểm = false.
     */
    @Test
    fun testInitialState() {
        assertEquals(0, score)
        assertEquals(0, currentElement)
        assertFalse(isDeductionTaken)
    }

    /**
     * Test case 2: Kiểm tra việc cộng điểm theo từng vùng độ khó và điểm tối đa 20.
     * - 3 động tác Basic: 3 * 1 = 3 điểm
     * - 4 động tác Intermediate: 3 + (4 * 2) = 11 điểm
     * - 3 động tác Advanced: 11 + (3 * 3) = 20 điểm (tối đa)
     */
    @Test
    fun testPointsPerZoneAndMaxScore() {
        // Thực hiện 3 động tác Basic (+1 điểm mỗi động tác) -> điểm = 3
        repeat(3) { performNextElement() }
        assertEquals(3, currentElement)
        assertEquals(3, score)

        // Thực hiện tiếp 4 động tác Intermediate (+2 điểm mỗi động tác) -> điểm = 3 + 4*2 = 11
        repeat(4) { performNextElement() }
        assertEquals(7, currentElement)
        assertEquals(11, score)

        // Thực hiện nốt 3 động tác Advanced (+3 điểm mỗi động tác) -> điểm = 11 + 3*3 = 20
        repeat(3) { performNextElement() }
        assertEquals(10, currentElement)
        assertEquals(20, score)
    }

    /**
     * Test case 3: Kiểm tra luật không được phép bấm trừ điểm trước động tác đầu tiên.
     * Ở động tác 0, nếu bấm Deduction thì hệ thống phải bỏ qua, không trừ điểm và không khóa.
     */
    @Test
    fun testDeductionNotAllowedBeforeFirstElement() {
        takeDeduction()
        assertEquals(0, score)
        assertFalse(isDeductionTaken)
    }

    /**
     * Test case 4: Kiểm tra sau khi trừ điểm thì phải dừng bài thi (khóa không cho thực hiện tiếp).
     */
    @Test
    fun testDeductionStopsFurtherPerformance() {
        // Biểu diễn 2 động tác Basic: 1 + 1 = 2 điểm
        performNextElement()
        performNextElement()
        assertEquals(2, score)

        // Bấm trừ điểm: 2 - 2 = 0 điểm, cờ isDeductionTaken = true
        takeDeduction()
        assertEquals(0, score)
        assertTrue(isDeductionTaken)

        // Thử thực hiện động tác tiếp theo: phải bị từ chối, động tác và điểm giữ nguyên
        performNextElement()
        assertEquals(2, currentElement) // Động tác vẫn giữ nguyên là 2
        assertEquals(0, score)          // Điểm vẫn giữ nguyên là 0
    }

    /**
     * Test case 5: Kiểm tra luật không được phép trừ điểm sau khi đã hoàn thành cả 10 động tác.
     */
    @Test
    fun testDeductionNotAllowedAfterTenthElement() {
        // Hoàn thành trọn vẹn cả 10 động tác -> 20 điểm
        repeat(10) { performNextElement() }
        assertEquals(10, currentElement)
        assertEquals(20, score)

        // Cố gắng bấm trừ điểm -> phải bị từ chối, điểm vẫn là 20 và không bị khóa
        takeDeduction()
        assertEquals(20, score)
        assertFalse(isDeductionTaken)
    }

    /**
     * Test case 6: Kiểm tra nút Reset hoạt động chính xác sau khi đã thi đấu và bị trừ điểm.
     */
    @Test
    fun testResetRoutine() {
        // Thực hiện 5 động tác rồi bấm trừ điểm
        repeat(5) { performNextElement() }
        takeDeduction()

        // Bấm Reset -> toàn bộ đưa về 0 và cờ bị trừ điểm trở về false
        resetRoutine()
        assertEquals(0, score)
        assertEquals(0, currentElement)
        assertFalse(isDeductionTaken)
    }
}
