# Design: vision, users, stories, use cases

Figma file: https://www.figma.com/design/fcZC29SOjkUcA5dB3M6Y5p. The clickable prototype starts at **Home** on page 3 (press ▶ Present).

## 1. Vision

> **PulseSense lets you check your heart rate in 30 seconds with a sensor next to you, and tells you whether the air outside makes it a good moment to move.**

A heart-rate number on its own says little. PulseSense saves each reading with its context: the activity, an optional note, and the weather and air quality at that moment. This lets the user see patterns, such as "my resting HR is higher after coffee" or "AQI was poor the evening my run felt hard".

### What makes it a *mobile* app

| Mobile property | How PulseSense uses it |
|---|---|
| Always with you, used in short moments | A complete session takes 30 s. The main action (Measure) is the centre button of the bottom bar, in the thumb zone. |
| Talks to nearby hardware | Reads an ESP32 + MAX30102 over the local Wi-Fi (HTTP polling or WebSocket). No cloud account is needed. |
| Knows where you are | Uses COARSE location (≈ city level) for local weather and air quality. Exact GPS is not needed and is not stored. |
| Small screen, glanceable | One big number per screen, colour-coded heart zones and AQI bands, plain-language advice instead of raw data. |
| Unreliable connectivity | Offline state with Retry / Demo, a cached environment snapshot, and readings that are always saved locally in Room. |
| Constrained battery/CPU | The sensor stream is collected only while Measure is open. The ViewModel keeps it alive across rotation, so there is no reconnect. |

## 2. Users (personas)

| | **Linh, 20, student** | **Minh, 24, recreational runner** |
|---|---|---|
| Goal | Track resting heart rate across study weeks; notice the effect of coffee, stress and sleep | Decide whether to run outside today and at what intensity |
| Context | At a desk, sensor plugged in next to the laptop | At home before a run, phone in hand |
| Frustrations | Smartwatch apps hide data behind subscriptions; she does not own a watch | AQI apps and HR apps are separate; he has to combine them himself |
| Needs | Quick measurement, tags, notes, history with search | Current AQI + forecast, HR zones based on age, simple advice |

## 3. User stories

Priority: **M** = must, **S** = should, **C** = could. Each story maps to a screen and to the test that checks it.

| ID | As a… | I want to… | so that… | Pri | Screen | Verified by |
|---|---|---|---|---|---|---|
| US1 | user | measure my heart rate for 30 s with the sensor | I get a reliable average, not one noisy beat | M | Measure | `MeasureViewModelTest.completes after 30 s…` |
| US2 | user | see a live pulse ring and waveform while measuring | I know the sensor is reading me | S | Measure | manual M3 |
| US3 | user | be told when my finger slips off, with the timer paused | a bad reading is not saved | M | Measure | `progress pauses while finger is lifted` |
| US4 | user | tag a session (resting, after coffee…) and add a note | I can find patterns later | M | Save sheet | `creates manual reading`, Espresso add flow |
| US5 | user | have the weather and AQI saved with each reading | I can see the context later | S | Save sheet, Detail | `…saves with environment snapshot` |
| US6 | user | browse sessions grouped by day | I can see my history at a glance | M | History | `groups by day with headers` |
| US7 | user | filter by tag and search notes | I can find specific sessions quickly | S | History | `filters by chip`, `search matches…` |
| US8 | user | open a session and see its chart and context | I understand one reading in depth | M | Detail | Espresso, manual |
| US9 | user | edit a session's value, tag or note | I can correct mistakes | M | Edit | `editing a sensor session keeps samples…` |
| US10 | user | delete a session and undo it | I cannot lose data by accident | M | History, Detail | `SessionDaoTest.undoReinsertKeepsSameId` |
| US11 | user | add a reading taken on another device | my history is complete | S | Edit | `addManualReadingValidatesThenAppearsInHistory` |
| US12 | runner | see current AQI, pollutants and the next 12 hours | I can pick the cleanest time to run | M | Air | `AirTipTest` |
| US13 | user | get one plain-language tip combining HR and air | I do not have to interpret numbers | S | Home, Air | `HealthAdvisorTest` (7 cases) |
| US14 | user | set my age | heart zones match my max HR | S | Settings | `HeartZoneTest` |
| US15 | user | connect to my ESP32 and test the link | I know setup worked before measuring | M | Settings | `DeviceRepositoryTest` |
| US16 | user | use my phone's location | weather is for where I am, not a default city | S | Settings | manual M12, `CityTest` |
| US17 | Vietnamese user | use the app in Vietnamese or English | I can read every label comfortably | S | Settings | manual M11 |
| US18 | user without hardware | try the app with a demo sensor | I can explore it before buying parts | C | Settings, Measure | `use demo sensor enables demo mode…` |

## 4. Use cases

### Use case diagram

```mermaid
flowchart LR
    U(("👤 User"))
    S(("📟 ESP32 +<br/>MAX30102"))
    A(("☁️ Open-Meteo<br/>API"))
    L(("📍 Device<br/>location"))
    subgraph PulseSense
        UC1([UC1 Measure heart rate])
        UC2([UC2 Save session with tag & note])
        UC3([UC3 Browse / filter / search history])
        UC4([UC4 View session detail])
        UC5([UC5 Edit or add a reading])
        UC6([UC6 Delete session with Undo])
        UC7([UC7 Check air quality & advice])
        UC8([UC8 Configure device, profile, city, language])
    end
    U --- UC1 & UC3 & UC4 & UC5 & UC6 & UC7 & UC8
    UC1 -. include .-> UC2
    UC2 -. include .-> UC7
    S --- UC1
    A --- UC7
    L --- UC8
```

### Use case descriptions

**UC1 – Measure heart rate** (primary actor: User; secondary: ESP32)
- *Pre:* the device address is set or demo mode is on.
- *Main flow:*
  1. The user taps the centre Measure button.
  2. The app connects using the chosen transport.
  3. The user places a finger on the sensor; the ring, bpm and waveform update live.
  4. The progress pill fills over 30 s of finger contact.
  5. The save sheet opens (UC2).
- *Alternatives:*
  - 3a. The finger is lifted: progress pauses and a hint is shown.
  - 2a. There is no connection: HTTP tolerates 2 failed polls and goes offline on the 3rd, WebSocket goes offline immediately. The offline card offers Retry, Use demo and Settings.
- *Post:* the measured samples are held in the ViewModel. They survive rotation.

**UC2 – Save session** (User)
- *Main flow:*
  1. The sheet shows avg/min/max/SpO₂ and the current weather/AQI.
  2. The user picks an activity chip and optionally types a note (≤ 200 characters).
  3. The user taps Save. The session is inserted into Room and the app opens Detail.
- *Alternative:* 3a. The user taps Discard. Nothing is stored.

**UC3 – Browse history** (User)
- *Main flow:*
  1. The user opens History. Sessions are grouped under day headers, newest first.
  2. The user taps a filter chip and/or types in search (debounced 250 ms). The list updates with a diff animation.

**UC4 – View detail**: from History or Home, the user sees the chart of the samples, the stats, the environment snapshot and the note. Edit and Delete are available.

**UC5 – Edit / add reading** (User)
- *Main flow:*
  1. The user opens the form (Edit from Detail, or + in History).
  2. Fields validate as the user types. An error is shown only after the field has been touched.
  3. Save is enabled only when the form is valid.
  4. The app updates or inserts the session and returns.
- *Alternative:* 2a. The bpm is out of the 30–220 range: an inline error is shown and Save stays disabled.

**UC6 – Delete with Undo** (User)
- *Main flow:*
  1. The user swipes a row left (or uses Delete on Detail with a confirmation dialog).
  2. The row is removed and a Snackbar shows UNDO.
  3. Tapping UNDO re-inserts the session with the same id.

**UC7 – Check air quality** (User; secondary: Open-Meteo)
- *Main flow:*
  1. The user opens the Air tab.
  2. The app shows the European AQI gauge, the 4 pollutants against WHO 2021 limits, and a 12-hour forecast.
  3. A tip names the cleanest upcoming hour.
- *Alternative:* there is no network. The last cached snapshot is shown, or an error with Retry.

**UC8 – Configure** (User; secondary: Location)
- The user sets the ESP32 address and tests it, and chooses HTTP or WebSocket, demo mode and age.
- For the city, the user picks a preset or uses "My location": a COARSE permission prompt, then reverse geocoding.
- The user can switch the language between System, Tiếng Việt and English.
- "Delete all" asks for confirmation.

## 5. Activity diagrams

### Measure and save (UC1 + UC2)

```mermaid
flowchart TD
    A([Tap Measure]) --> B{Demo mode?}
    B -- yes --> C[Start DemoSensorSource]
    B -- no --> D[Connect HTTP poll / WebSocket]
    D --> E{Frame received?}
    E -- error --> F{HTTP and fewer than 3 errors?}
    F -- yes --> D
    F -- no --> G[Show offline card]
    G --> H{User choice}
    H -- Retry --> D
    H -- Use demo --> C
    H -- Back --> Z([Home])
    C --> I
    E -- yes --> I{Finger on sensor?}
    I -- no --> J[Pause progress, show hint] --> E
    I -- yes --> K[Record bpm 30–220, update ring + waveform]
    K --> L{30 s of contact?}
    L -- no --> E
    L -- yes --> M[Open save sheet with stats + weather/AQI]
    M --> N{Save or Discard?}
    N -- Discard --> Z
    N -- Save --> O[(Insert into Room)] --> P([Session detail])
```

### Edit / add reading with validation (UC5)

```mermaid
flowchart TD
    A([Open form]) --> B{sessionId = -1?}
    B -- yes --> C[Empty form, now as timestamp]
    B -- no --> D[Load session from Room]
    C & D --> E[User edits a field]
    E --> F[SessionValidator.validate]
    F --> G{Field touched and invalid?}
    G -- yes --> H[Show inline error]
    G -- no --> I[Clear error]
    H & I --> J{Whole form valid?}
    J -- no --> K[Save disabled] --> E
    J -- yes --> L[Save enabled]
    L --> M([Tap Save]) --> N{New?}
    N -- yes --> O[(Insert)]
    N -- no --> P[(Update, widen min/max)]
    O & P --> Q([Back to previous screen])
```

### Delete with undo (UC6)

```mermaid
flowchart LR
    A([Swipe row left]) --> B[(Delete from Room)] --> C[Snackbar: Session deleted · UNDO]
    C -->|UNDO within timeout| D[(Re-insert same id)] --> E([Row returns in place])
    C -->|timeout| F([Deletion kept])
```

## 6. Prototype and user testing

- **Clickable prototype** (Figma page 3, flow "PulseSense prototype"):
  - The bottom bar works on every top-level screen.
  - Measure → Save sheet → Detail; History row → Detail → Edit.
  - Dragging the second History row shows swipe-to-delete, then UNDO.
  - Home weather card → Air.
  - Tapping the "Live" status on Measure shows the offline state (Retry / Use demo).
  - 40 hotspots in total.
- **User testing:** the protocol is in [design/FIGMA_PROCESS.md](../design/FIGMA_PROCESS.md#user-testing-để-lấy-điểm-uiux-excellent). It uses 4 tasks, time and errors per task, and the SUS questionnaire. *Results must be collected with real participants and added here.*

| Participant | Task a | Task b | Task c | Task d | SUS | Notes |
|---|---|---|---|---|---|---|
| P1 | | | | | | |
| P2 | | | | | | |
| P3 | | | | | | |
