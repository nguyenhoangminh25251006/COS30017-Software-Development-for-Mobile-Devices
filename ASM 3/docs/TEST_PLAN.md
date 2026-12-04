# Test plan & results

Run on 2026-12-04, Pixel 9 AVD (Android 17 preview image, x86_64).

```powershell
./gradlew testDebugUnitTest
```

```powershell
./gradlew connectedDebugAndroidTest
```

| Suite | Tests | Result |
|---|---|---|
| JVM unit tests (`app/src/test`) | 61 | ✅ 61 passed |
| Instrumented tests (`app/src/androidTest`) | 9 | ✅ 9 passed |

## Strategy

The testing pyramid follows the architecture:

1. **Domain (pure Kotlin).** Every health rule and validator is a pure function, so it can be tested exhaustively at the edges of each range.
2. **Data.** Real OkHttp against `MockWebServer`; fakes for the Retrofit interfaces; an in-memory `SharedPreferences`.
3. **ViewModels.** Fake repositories and a fake `SensorSource` that the test drives frame by frame. A controllable clock lets "30 seconds" pass instantly. Uses `InstantTaskExecutorRule` + `UnconfinedTestDispatcher`.
4. **Room on a device.** An in-memory database checks the TypeConverters and SQL queries on real SQLite.
5. **UI (Espresso).** End-to-end CRUD and navigation flows with the demo sensor.

## Unit tests (61)

| Class | # | What it proves |
|---|---|---|
| `HeartZoneTest` | 4 | Tanaka max-HR, age clamping, AHA 60/100 boundaries, exercise zones scale with age |
| `SessionStatsTest` | 3 | min/avg/max; non-physiological values (0, 12, 255) ignored; empty input |
| `SessionValidatorTest` | 4 | required/numeric/range bpm 30–220, SpO₂ 70–100 optional, note ≤ 200, future timestamp rejected (1-minute tolerance) |
| `AqiLevelTest` | 1 | European AQI band edges (20/21, 60/61, 100, 150) |
| `HealthAdvisorTest` | 7 | rule priority (poor air > heat > high HR …), each advice branch, fallback with no data |
| `ActivityTagTest` | 1 | unknown enum names stored in the DB fall back safely |
| `LinkMeterTest` | 3 | gap, payload and empty-poll accounting; `seq` jump → lost samples; p95 ignores a single outlier |
| `SensorFrameParserTest` | 4 | firmware JSON parsed; missing fields default; malformed/HTML body → `null`, no crash |
| `ConvertersTest` | 2 | sample list and enum round trips, tolerant of bad CSV |
| `DeviceRepositoryTest` | 3 | address normalisation, source chosen from settings (demo overrides), `/api/info` connection test |
| `SettingsRepositoryTest` | 3 | persistence round trip incl. device-location city; corrupt coordinates fall back; default city from time zone (Asia/Ho_Chi_Minh → Hà Nội) |
| `CityTest` | 2 | nearest preset within 60 km (Cầu Giấy → Hà Nội), none far away; haversine distance Hà Nội–TP.HCM ≈ 1140 km |
| `HttpPollingSensorSourceTest` | 1 | `since` cursor advances; HTTP 500 → `Error` update |
| `DemoSensorSourceTest` | 2 | 5 samples per 200 ms batch, plausible bpm; PPG peak at systole |
| `EnvironmentRepositoryTest` | 4 | weather + air merged; 10-minute cache; changing city bypasses cache; failure keeps last snapshot |
| `MeasureViewModelTest` | 7 | CONNECTING→MEASURING; progress pauses without a finger; completes after 30 s and saves with environment snapshot; HTTP tolerates 2 errors, offline on 3rd; WS offline at once; "Use demo"; out-of-range bpm not recorded |
| `EditSessionViewModelTest` | 3 | errors hidden until the field is touched, invalid save blocked; manual create; editing a sensor session widens min/max and keeps samples |
| `HistoryGroupingTest` | 5 | day headers (Today/Yesterday/date), filter chips, search by note/tag/bpm, search matches the translated tag label, zone colour per row |
| `AirTipTest` | 2 | suggests the cleanest upcoming hour only when it is better than now |

## Instrumented tests (9)

| Class | Test | Covers |
|---|---|---|
| `SessionDaoTest` | `insertAndReadBack` | Create/Read + TypeConverters on SQLite |
| | `observeAllIsNewestFirst` | `ORDER BY`, `LIMIT`, `observeSince` |
| | `updateAndDelete` | Update + Delete |
| | `undoReinsertKeepsSameId` | swipe-delete Undo restores the same row id |
| | `deleteAllEmptiesTable` | Settings → Delete all |
| `NavigationFlowTest` | `bottomNavReachesEveryTopLevelScreen` | bottom nav wiring to all 4 tabs |
| | `addManualReadingValidatesThenAppearsInHistory` | form validation (300 bpm error, Save disabled), then Create → visible in History list |
| | `measureScreenStartsWithDemoSensor` | FAB → Measure (demo) → back |
| | `homeShortcutsThenHomeTabReturnsHome` | regression: Home shortcuts (Recent sessions →, weather card) open the tab, and the Home tab still returns Home |

## Manual test cases (real ESP32 + phone)

| # | Steps | Expected | Result |
|---|---|---|---|
| M1 | Flash firmware, join `PulseSense-Setup`, choose Wi-Fi | Serial prints IP; `/api/info` reachable in a browser | |
| M2 | Settings → enter IP → Test connection | "Connected · fw 1.0.0 · RSSI −xx dBm" | |
| M3 | Measure with finger still for 30 s (HTTP) | ring + waveform live, progress 0→100%, save sheet with weather | |
| M4 | Lift finger halfway | "Place your finger" hint, progress pauses, bpm "—" | |
| M5 | Repeat M3 with WebSocket | same as M3; `PulseLink` log line printed | |
| M6 | Unplug ESP32 during measure | HTTP: offline after ~3 failed polls; WS: offline immediately; Retry works after re-plug | |
| M7 | Wrong IP | offline card with a readable error + "Use demo" | |
| M8 | Flight mode, open Air tab | cached snapshot or error with Retry; app does not crash | |
| M9 | Rotate / dark-mode toggle during measure | session continues (ViewModel survives configuration change) | |
| M10 | TalkBack on Home and History | every icon button reads a content description; touch targets ≥ 48 dp | |
| M11 | Settings → Language → English, then Tiếng Việt | whole UI switches at once without restart loss; choice survives app restart | ✅ emulator |
| M12 | Settings → "Use my location", allow once | city becomes "<district>, <province> (current location)"; Home weather/AQI for that place | ✅ emulator (Cầu Giấy, Hà Nội) |

## Bugs found by testing

| Found by | Bug | Fix |
|---|---|---|
| `LinkMeterTest` | start time used `0` as a "not set" marker, so a clock value of 0 restarted the window and over-reported msgs/s | `-1` marker (fixed before commit 94c8894) |
| Screenshot review | Home bpm number clipped to "/ /". It was baseline-aligned to a smaller label and pushed above the card padding | anchor the number to the top, align the label to its baseline |
| Screenshot review (vi-VN locale) | "1 sessions": Vietnamese has only the `other` plural category, but the UI strings are English | explicit one/other strings |
| `HistoryGroupingTest` | expectation wrong: manual entries default to the *Resting* tag | test corrected, behaviour documented |
| Espresso run | `RootViewWithoutFocusException`: the emulator image (Android 17 preview) never removed its splash windows with host-GPU rendering. Not an app bug, since system Settings froze the same way | cold boot with `-gpu swiftshader_indirect`; all 8 instrumented tests then passed |
| User report | After a Home shortcut (Recent sessions arrow, weather card, ESP32 chip) the Home tab no longer returned Home: plain `navigate(R.id.historyFragment)` pushed the tab onto Home's back stack, and NavigationUI restored that stack on reselect | `Fragment.openTab()` selects the bottom-nav item instead; Measure → Settings pops Measure first. Espresso regression test added |
