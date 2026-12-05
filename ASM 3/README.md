# PulseSense: Keeping Track (COS30017 Assignment 3)

PulseSense is an Android app (Kotlin, XML Views, **no Jetpack Compose**). It records heart-rate sessions streamed over Wi-Fi from an **ESP32 DevKit V1 + MAX30102** pulse-oximeter. Each session is stored together with the **weather and air quality** at the time of measurement (Open-Meteo APIs). The app then gives heart-aware advice, for example "air is poor, prefer indoor exercise".

| Home | Measure (live) | Save | History | Detail | Air | Settings |
|---|---|---|---|---|---|---|
| ![](docs/screenshots/01_home.png) | ![](docs/screenshots/02_measure_live.png) | ![](docs/screenshots/03_measure_save_sheet.png) | ![](docs/screenshots/05_history.png) | ![](docs/screenshots/06_session_detail.png) | ![](docs/screenshots/07_air.png) | ![](docs/screenshots/08_settings.png) |

## Rubric coverage

| Requirement | Where |
|---|---|
| Design process (Figma) | [Figma file](https://www.figma.com/design/fcZC29SOjkUcA5dB3M6Y5p) (clickable prototype on page 3), vision, personas, 18 user stories, 8 use cases, use-case and activity diagrams in [docs/DESIGN.md](docs/DESIGN.md), [design/FIGMA_PROCESS.md](design/FIGMA_PROCESS.md), frames in `design/figma_frames/` (lo-fi → design system → hi-fi → user flow) |
| Multi-fragment app, Navigation component | `MainActivity` + 7 fragment destinations in `res/navigation/nav_graph.xml` (+ `SaveSessionBottomSheet` dialog fragment), bottom nav + centre Measure FAB |
| CRUD | **C**reate: measure + save sheet, manual "Add reading". **R**ead: Home, History, Detail. **U**pdate: Edit screen. **D**elete: swipe with Undo, Detail delete dialog, "Delete all" |
| Persistence: Room | `data/local/` (entity, DAO with `Flow` queries, TypeConverters, exported schema in `app/schemas/`) |
| Complex RecyclerView | `HistoryAdapter`: `ListAdapter` + DiffUtil, 2 view types (day header / session row with mini sparkline), filter chips, debounced search, ItemTouchHelper swipe-to-delete + Snackbar Undo. Horizontal hourly forecast list in Air |
| ViewModel + LiveData | One ViewModel per screen; state exposed as `LiveData` (`asLiveData()` from `Flow`), one-shot `Event<T>` |
| Concurrency | Coroutines on `Dispatchers.IO`, `callbackFlow` (WebSocket), `combine` + `debounce` (History), parallel `async` weather + air calls with `Mutex`-guarded cache, `repeatOnLifecycle` |
| Networking / APIs | ESP32 HTTP (`/api/live`, `/api/info`) + WebSocket (port 81) via OkHttp. Open-Meteo Forecast + Air-Quality via Retrofit/Gson (no key) |
| Custom views | `PulseRingView`, `WaveformView`, `GaugeView`, `BarChartView`, `LineChartView` (Canvas) |
| Testing | 61 JVM unit tests + 9 instrumented tests (Room DAO, Espresso UI flows). See [docs/TEST_PLAN.md](docs/TEST_PLAN.md) |
| Investigation | HTTP polling vs WebSocket push. See [docs/INVESTIGATION.md](docs/INVESTIGATION.md); built-in `LinkMeter` logs to `PulseLink` |
| Localisation & location | Vietnamese + English UI (`values-vi/`), in-app language switch (per-app locales, `AppCompatDelegate.setApplicationLocales`), domain text as `UiText` resources so ViewModels stay locale-free. Weather/air by device location (COARSE only, platform `LocationManager` + Geocoder), Vietnam-first city presets, default city chosen from the time zone |
| Robustness | Offline state with Retry / Demo sensor, input validation, HTTP back-off, sensor/finger detection, environment cache |

## Hardware

| MAX30102 | ESP32 DevKit V1 |
|---|---|
| VIN | 3V3 |
| GND | GND |
| SDA | GPIO21 |
| SCL | GPIO22 |
| INT | GPIO19 (optional, unused by firmware) |

### Flash the firmware

The sketch is `firmware/pulsesense_esp32/pulsesense_esp32.ino`. It needs the ESP32 Arduino core and these libraries: *SparkFun MAX3010x*, *WiFiManager* (tzapu), *WebSockets* (Links2004) and *ArduinoJson* 7.

```powershell
arduino-cli compile --fqbn esp32:esp32:esp32 --upload -p COM3 firmware/pulsesense_esp32
```

1. On first boot the ESP32 opens a Wi-Fi access point called **`PulseSense-Setup`**. Connect to it with your phone, pick your home Wi-Fi and enter its password. The credentials are stored on the ESP32, so nothing is hard-coded in the source.
2. Open the serial monitor at 115200 baud. It prints the IP address, e.g. `http://192.168.1.50`. The device is also advertised as `pulsesense.local` over mDNS, but many Android phones cannot resolve `.local` names, so typing the IP is the reliable option.
3. In the app go to **Settings → Device address**, enter the IP, then tap **Test connection**.

There is no hardware? Turn on **Settings → Demo sensor**. It generates a synthetic PPG signal at 25 Hz.

## Build & run

Requirements: Android Studio (bundled JBR), Android SDK 37. Minimum supported device: SDK 26.

```powershell
./gradlew assembleDebug
```

```powershell
./gradlew testDebugUnitTest
```

```powershell
./gradlew connectedDebugAndroidTest
```

The phone and the ESP32 must be on the **same Wi-Fi network**. Cleartext HTTP is only allowed because the sensor runs on the LAN; open-meteo.com is pinned to HTTPS in `network_security_config.xml`.

## Project structure

```
app/src/main/java/com/example/pulsesense/
  domain/            pure Kotlin rules: HeartZone (Tanaka), SessionStats, SessionValidator, AqiLevel, HealthAdvisor, LinkMeter
  data/local/        Room: SessionEntity, SessionDao, Converters, AppDatabase
  data/remote/       Retrofit Open-Meteo APIs + DTOs, City presets
  data/sensor/       SensorSource interface; HTTP polling, WebSocket, Demo implementations; JSON parser
  data/repository/   Session / Environment / Device / Settings repositories
  ui/                home, measure, history, detail, edit, air, settings, widget (custom views), common
firmware/            ESP32 Arduino sketch
design/              Figma frames generator + process write-up
docs/                architecture, test plan, investigation, dev log, GenAI disclosure, screenshots
```

More docs: [Architecture](docs/ARCHITECTURE.md) · [Test plan](docs/TEST_PLAN.md) · [Investigation](docs/INVESTIGATION.md) · [Development log](docs/DEV_LOG.md) · [GenAI disclosure](docs/GENAI_DISCLOSURE.md)

Weather & air data come from [Open-Meteo.com](https://open-meteo.com/) (CC BY 4.0). PulseSense is a student project and **not a medical device**.
