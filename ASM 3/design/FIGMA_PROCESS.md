# PulseSense – Quy trình thiết kế trên Figma (Assignment 3)

**File Figma:** https://www.figma.com/design/fcZC29SOjkUcA5dB3M6Y5p
(3 trang: Cover & Lo-fi · Design system · Hi-fi, User flow & XML layouts).
Phần "Android XML layouts" có **một frame cho mỗi file** trong `app/src/main/res/layout` (13 file: activity, 7 fragment/bottom sheet, 4 item RecyclerView/chip), đặt tên đúng theo tên file XML và **dựng lại theo từng lớp** từ app chạy thật, để đối chiếu mockup hi-fi với bản cài đặt.
Mỗi View là một layer tên `android:id · Class`; chữ là text Roboto sửa được, icon là vector từ `ic_*.xml`, nền shape lấy từ `bg_*.xml`. Chỉ các view vẽ bằng Canvas (gauge, ring, waveform, chart), Slider/Switch và viền TextInputLayout là ảnh.

> Xuất lại các layout theo lớp:
> 1. Cài bản **debug** (chỉ bản debug có `app/src/debug/.../LayoutExporter.kt`, bản release không có).
> 2. Mở màn hình cần xuất, rồi chạy `adb shell am broadcast -a com.example.pulsesense.EXPORT_LAYOUT -p com.example.pulsesense --es name fragment_home --es target fragment` (`target`: `fragment` | `dialog` | `activity` | `child:<parentId>:<index>` cho item RecyclerView).
> 3. Kéo kết quả về: `adb exec-out run-as com.example.pulsesense tar c files/layout_export | tar x`.
> 4. Chuyển sang SVG: `python design/export_layouts.py files/layout_export/*`, rồi kéo các file `.svg` vào Figma.
>
> Đặt mật độ màn hình mặc định (`adb shell wm density reset`) trước khi xuất, để frame rộng đúng 411 dp.
Trang 1 có thêm frame **Vision, personas, user stories & use cases**. Trang 3 đã nối **prototype bấm được** (flow "PulseSense prototype", bắt đầu từ Home, 40 hotspot): mở trang 3 → ▶ Present.

Thiết kế đi theo 4 bước, mỗi bước có frame riêng trong `figma_frames/`.
Tất cả là **SVG vector thuần**: kéo-thả vào Figma, mỗi `<g id="...">` trở thành
một layer có tên → Ungroup / Create component / Auto layout ngay được.

> Tạo lại frame: `python design/generate_frames.py` (chạy trong thư mục `ASM 3`).
> Mở nhanh tất cả: `design/figma_frames/_preview.html` trong trình duyệt.

## Cấu trúc file Figma đề xuất (4 Page)

| Page Figma | Kéo file vào | Việc cần làm trong Figma |
|---|---|---|
| **1 · Research & Lo-fi** | `00_lowfi_wireframes.svg` | Dán ảnh tham khảo "Heartbeat Tracker App" bên cạnh, ghi chú (Sticky/Comment) lý do bố cục: số BPM to nhất, thao tác chính (Measure) ở giữa thanh điều hướng, nằm trong vùng ngón cái chạm tới. |
| **2 · Design system** | `01_design_system.svg` | Chọn từng swatch → *Create color style* (`bg`, `card`, `teal`…). Text mẫu → *Create text style*. Chọn `IconButton`, `Chip-*`, `StatTile`, `ProgressButton`, `PrimaryButton`, `TextField`, `TextField-Error` → **Ctrl+Alt+K** (Create component). Gộp `Chip-Selected` + `Chip-Default` thành **Variant** (`state=selected/default`). |
| **3 · Hi-fi screens** | `10_…` → `18_…` | Kéo vào, *Frame selection* (Ctrl+Alt+G) đặt tên trùng tên file, preset **Android Large 412×892**. Thay các nhóm lặp (BottomNav, StatTile, RowCard) bằng instance của component ở Page 2. Áp dụng Auto layout cho History rows và Filter chips. |
| **4 · Prototype** | `20_user_flow.svg` (làm bản đồ) | Tab **Prototype**: nối các hotspot theo mũi tên trong user flow — On tap → Navigate to → *Smart animate 250 ms ease-out*. Bottom sheet: *Open overlay, bottom, background 60 %*. Swipe-to-delete: *On drag → 13b_history_swipe_delete*. Bấm ▶ Present để chụp video/ảnh cho user test. |

## Danh sách frame và màn hình tương ứng trong code

| Frame | Fragment / thành phần Android | Rubric |
|---|---|---|
| `10_dashboard` | `HomeFragment` – `HeartGaugeView`, `WeeklyBarChartView`, thẻ thời tiết | UI/UX, LiveData |
| `11_measure_live` | `MeasureFragment` – `PulseRingView`, `WaveformView` | Sensor qua Wi‑Fi, concurrency |
| `12_measure_save_sheet` | `SaveSessionBottomSheet` | **Create** |
| `13_history_list` | `HistoryFragment` – RecyclerView + ListAdapter/DiffUtil, header theo ngày | **Read**, RecyclerView phức tạp |
| `13b_history_swipe_delete` | `ItemTouchHelper` + Snackbar UNDO | **Delete** |
| `14_measure_offline` | trạng thái lỗi của `MeasureFragment` | Xử lý lỗi |
| `15_session_detail` | `SessionDetailFragment` | Read chi tiết |
| `16_add_edit_validation` | `EditSessionFragment` (dùng cho Add & Edit) | **Update**, validation |
| `17_air_quality` | `AirFragment` – RecyclerView ngang (row layout khác) | API ngoài |
| `18_settings` | `SettingsFragment` | Cấu hình thiết bị |

## User testing (để lấy điểm UI/UX "Excellent")

1. Trong Page 4 bấm **Share prototype**, gửi cho 3–5 bạn.
2. Giao 4 task: (a) đo nhịp tim và lưu với tag "After coffee", (b) tìm phiên đo hôm qua và sửa ghi chú, (c) xoá một phiên rồi Undo, (d) cho biết chất lượng không khí bây giờ có nên đi bộ không.
3. Ghi lại: hoàn thành? thời gian? số lần bấm nhầm? điểm SUS (10 câu).
4. Đưa thay đổi sau test vào báo cáo (ví dụ: thêm nút Undo, thêm dòng gợi ý "Keep your finger…").
