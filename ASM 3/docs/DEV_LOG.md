# Development log

Commit history: `git log -- "ASM 3"`. Each entry lists the decision, the reason for it, and any problems met along the way.

| Stage | Commit | Decisions & notes |
|---|---|---|
| 1. Research & design | `194e41a` | Studied the reference "Heartbeat Tracker" shot. Defined the personas (student checking resting HR; runner checking air before a run). Lo-fi wireframes → design system (dark glass, heart-zone colour scale, 8 dp grid) → 11 hi-fi frames → user flow. Frames come from `design/generate_frames.py` as vector SVG so they can be imported into Figma and stay identical to the Android icons. |
| 2. Firmware | `d0137fd` | ESP32 serves **both** HTTP and WebSocket, so the investigation can compare them without reflashing. WiFiManager captive portal instead of hard-coded credentials (security + marking). 25 Hz waveform is enough for a smooth PPG and keeps the JSON small. |
| 3. Scaffold | `263aee8` | XML Views + ViewBinding (no Compose, as required). Room + KSP, Navigation, Retrofit, OkHttp, coroutines. minSdk 26 for adaptive icons and `java.time`. |
| 4. Data layer | `799f906` | `SensorSource` interface with 3 implementations, so the ViewModel does not know which transport is used and the transport can be faked in tests. Open-Meteo chosen because it needs **no API key** (nothing secret in the APK) and has an air-quality endpoint. The environment is saved *with* each session so history stays accurate after the weather changes. |
| 5. Widgets | `813be07` | Custom Canvas views instead of a chart library. They match the design exactly and add no extra dependency. `PulseRingView` uses a `SweepGradient` rotated by a `ValueAnimator`. |
| 6. CRUD screens | `d31fa83` | History uses `ListAdapter` with header and row view types. Swipe-delete + Undo re-inserts the same row id (`REPLACE`). Edit validates live, but errors only show after the field is touched. |
| 7. Home / Air / Settings | `23d343a` | `HealthAdvisor` rules are ordered by risk (poor air, then heat, then high HR, …). Air tab compares PM2.5/PM10/O₃/NO₂ against WHO 2021 guideline values. |
| 8. Tests | `609fb09`, `6d01b07` | 54 unit + 8 instrumented tests at first. Two wrong expectations fixed (AQI 85 is "very poor"; manual entries are "Resting"). |
| 9. Emulator issue | `cbdd200` | App seemed stuck on the splash screen. Per-thread CPU sampling (`top -H`) showed the main thread idle, and `uiautomator dump` showed the view tree fully inflated. The Android system Settings app froze the same way, which proved the emulator image was at fault: on this Android 17 preview image, host GPU rendering never removed starting windows. A cold boot with `-gpu swiftshader_indirect` fixed it. Also forced light system-bar icons with `SystemBarStyle.dark`. |
| 10. Polish from screenshots | `3de30f3` | Clipped bpm text, locale plural bug ("1 sessions" on a Vietnamese-locale device), Material tonal button picking up the default purple, slider tick dots. |
| 11. Investigation tooling | `94c8894` | `LinkMeter` measures update gaps (mean/p95/max), payload, empty polls and lost samples (from `seq` jumps). Its unit test caught a start-time bug. |
| 12. Hardware bring-up | `14d1d34` | Installed arduino-cli, ESP32 core 4.0.0 and the 4 libraries. Firmware compiled (1.16 MB, 88% of flash), flashed to the DevKit on COM3, boots, and the `PulseSense-Setup` captive portal works. First boot: `MAX30102 NOT FOUND`. Added an I²C bus scan plus a 100 kHz fallback; the scan found **no devices**, which points to wiring or power (e.g. unsoldered module headers), not code. |
| 13. Vietnamese UI + real location | (this commit) | User is in Vietnam, but the app defaulted to Hawthorn VIC and was English-only. All user-facing text moved to resources with a full `values-vi` translation; domain code (advisor, validator, enums) returns `@StringRes`/`UiText` instead of strings, so ViewModels stay locale-free and unit-testable. In-app language switch via per-app locales (`locales_config.xml`, `autoStoreLocales`). Location uses COARSE permission and the platform `LocationManager` (no Play Services); place name from Geocoder, falling back to the nearest preset city within 60 km. Default city picked from the device time zone. Wiring fixed: MAX30102 found at 0x57; ESP32 on the LAN at a DHCP address, first real reading 81 bpm. |
| 14. XML layouts as Figma layers | (this commit) | Each XML layout had to appear in Figma as editable layers, not as screenshots. A debug-only `LayoutExporter` ContentProvider listens for a broadcast and dumps the live view tree to JSON: position in dp, background (colour, Material shape, gradient), text lines with style, icons matched to `ic_*` vectors by alpha signature, and bitmaps only for Canvas-drawn widgets. `design/export_layouts.py` turns the JSON into SVG with one `<g>` per View, which Figma imports as named layers. Problems hit: a 380-dpi density override produced 455-dp frames (fixed by resetting density during export); Figma's SVG import ignores `font-weight` (weight encoded in the layer name and applied afterwards); a button in the animating bottom sheet reported a huge line offset (exporter now centres the line when it overflows the view). |

## Time log (fill in from your own records)

| Activity | Hours |
|---|---|
| Research, reference analysis, lo-fi | |
| Design system + hi-fi frames + prototype flow | |
| Firmware + wiring + signal tuning | |
| Android data layer | |
| UI + custom views | |
| Testing | |
| Debugging | |
| Investigation runs + write-up | |
| Report + video | |
| **Total** | |
