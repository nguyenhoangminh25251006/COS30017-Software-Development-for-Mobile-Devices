# Architecture

PulseSense follows the **MVVM + Repository** pattern recommended in Android's *Guide to app architecture*. Dependencies are wired by hand in `AppContainer`, which is owned by the `PulseSenseApp` Application class. With this few classes Hilt would add build complexity without much benefit. A single `appViewModelFactory` gives every ViewModel its repositories, and tests swap these for fakes.

## System overview

```mermaid
flowchart LR
  subgraph ESP32["ESP32 DevKit V1 (firmware)"]
    S[MAX30102<br/>I²C 100 Hz] --> F[DC filter + beat detect<br/>SpO₂ ratio-of-ratios]
    F --> B[(256-sample<br/>ring buffer)]
    B --> H["HTTP :80<br/>GET /api/live?since=seq<br/>GET /api/info"]
    B --> W["WebSocket :81<br/>push every 200 ms"]
  end
  subgraph Phone["Android app"]
    HS[HttpPollingSensorSource] --> VM[MeasureViewModel]
    WS[WebSocketSensorSource] --> VM
    DS[DemoSensorSource] --> VM
    VM --> UI[MeasureFragment<br/>ring · waveform · progress]
    VM --> R[(Room<br/>sessions)]
    ENV[EnvironmentRepository] --> VM
  end
  H -- Wi-Fi LAN --> HS
  W -- Wi-Fi LAN --> WS
  OM[(Open-Meteo<br/>forecast + air-quality)] -- HTTPS --> ENV
```

## Layers

```mermaid
flowchart TB
  subgraph UI["UI layer (Fragments + XML Views + ViewBinding)"]
    Home[HomeFragment] & Measure[MeasureFragment] & History[HistoryFragment] & Detail[SessionDetailFragment] & Edit[EditSessionFragment] & Air[AirFragment] & Settings[SettingsFragment]
  end
  subgraph VM["ViewModels (LiveData out, events in)"]
    HomeVM & MeasureVM & HistoryVM & DetailVM & EditVM & AirVM & SettingsVM
  end
  subgraph Data["Data layer"]
    SessionRepo[SessionRepository<br/>RoomSessionRepository] --> Dao[SessionDao / AppDatabase]
    EnvRepo[EnvironmentRepository<br/>cache 10 min + Mutex] --> Api[ForecastApi / AirQualityApi<br/>Retrofit]
    DeviceRepo[DeviceRepository] --> Sources[SensorSource ×3<br/>OkHttp]
    SettingsRepo[SettingsRepository<br/>SharedPreferences → StateFlow]
  end
  subgraph Domain["Domain (pure Kotlin, 100% unit-tested)"]
    HeartZone & SessionStats & SessionValidator & AqiLevel & HealthAdvisor & LinkMeter
  end
  UI --> VM --> Data
  VM --> Domain
```

* **Single source of truth.** Room is the source of truth for sessions. Screens observe `Flow` queries, so a swipe-delete in History immediately updates Home's "Today" tiles and chart without any manual refresh.
* **Unidirectional data flow.** Fragments only render a `UiState` and forward user intents (`save`, `retry`, `update { }`). They never touch repositories directly.
* **Lifecycle safety.** Sensor streams are *cold* flows collected in `viewModelScope`. When the user leaves the Measure screen the HTTP loop stops or the WebSocket closes (`awaitClose`). The beat pulse animation and tone loop run inside `repeatOnLifecycle(STARTED)`, so they stop while the app is in the background.

## Concurrency map

| Work | Mechanism | Thread |
|---|---|---|
| HTTP polling every 250 ms, back-off after errors | `flow { while(true) … delay() }.flowOn(IO)` | IO |
| WebSocket push | `callbackFlow` + `trySend`, `awaitClose { socket.close() }` | OkHttp thread → collector |
| Demo PPG signal | `flow` + `delay(200)` (cheap math, no I/O) | collector (Main) |
| Weather + air quality | `coroutineScope { async {…}; async {…} }` in parallel, `Mutex` so two screens don't fetch twice | IO |
| Room queries | `Flow` from DAO (Room's executor) → `asLiveData()` | Room IO |
| History search | `combine(sessions, filter, query.debounce(250))` | Default, `flowOn` |
| UI | `LiveData` observers | Main |

## Measure state machine

```mermaid
stateDiagram-v2
  [*] --> CONNECTING
  CONNECTING --> MEASURING: first frame
  CONNECTING --> OFFLINE: 3 HTTP errors / any WS failure
  MEASURING --> MEASURING: frame (progress counts only while finger on sensor)
  MEASURING --> OFFLINE: 3 consecutive HTTP errors / WS closed
  MEASURING --> COMPLETED: 30 s of finger contact
  OFFLINE --> CONNECTING: Retry / Use demo
  COMPLETED --> [*]: Save (attach weather + AQI) / Discard
```

## Data model

`sessions` table (`SessionEntity`):

| Column | Type | Notes |
|---|---|---|
| id | Long PK autoinc | kept on Undo (re-insert with `REPLACE`) |
| startedAt, durationSec | Long, Int | |
| avgBpm, minBpm, maxBpm | Int | min/max are widened when the user edits the average |
| spo2 | Int? | estimate; null for manual entries without SpO₂ |
| activity | `ActivityTag` (TypeConverter) | Resting, Walking, Exercise, After coffee, Stressed, Waking up |
| source | `SessionSource` | SENSOR, MANUAL, DEMO |
| note | String ≤ 200 | |
| samples | `List<Int>` (TypeConverter, CSV) | ~1 bpm value per second, for the detail chart and sparkline |
| temperatureC, humidity, aqi, pm25, locationName | nullable | environment snapshot at save time |

## Sensor protocol (firmware ⇄ app)

`GET /api/live?since=<seq>` and every WebSocket message use the same JSON:

```json
{"bpm":78,"instantBpm":80,"spo2":97,"finger":true,"ir":120000,"seq":512,"hz":25,"wave":[10,-4,33]}
```

`seq` is the total number of waveform samples the firmware has produced (at 25 Hz). With polling, the app sends back the last `seq` it received, so each response only contains new samples (at most 100). `LinkMeter` uses jumps in `seq` to detect lost samples.
