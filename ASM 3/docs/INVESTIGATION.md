# Investigation: HTTP polling vs WebSocket push for live sensor data

## Question

What is the best way to stream heart-rate and PPG-waveform data from the ESP32 to the phone over Wi-Fi? Each option affects:

* **data freshness**: how smooth the waveform is and how quickly a beat appears;
* **network cost**: bytes and request count;
* **reliability**: lost samples, and how recovery works when Wi-Fi drops;
* **phone energy and CPU** during a 30 s measurement.

Both variants are fully built into the app (Settings → Transport). The rest of the code stays the same, so the transport is the only thing that changes between runs.

| | **A: HTTP polling** (`HttpPollingSensorSource`) | **B: WebSocket push** (`WebSocketSensorSource`) |
|---|---|---|
| Who starts each transfer | phone, every 250 ms | ESP32, every 200 ms |
| Connection | new HTTP request each poll (OkHttp keep-alive reuses TCP when it can) | one long-lived TCP connection |
| Request overhead | HTTP request and response headers on every poll | 2–6 byte frame header |
| Missed data | none: `since=seq` asks for everything new (up to 100 samples / 4 s) | pushed batch is lost if the socket drops |
| Failure detection | each poll succeeds or fails on its own; offline after 3 consecutive errors, with back-off | `onFailure` → offline at once |
| Code complexity | simple loop, easy to test with MockWebServer | `callbackFlow`, handles close and failure events |

## Hypotheses

* **H1 (freshness).** WebSocket gives lower and more even inter-update gaps (p95 ≈ 200 ms) than polling (p95 > 250 ms, because each request's round trip is added to the 250 ms delay).
* **H2 (bandwidth).** WebSocket uses fewer bytes per second, because there are no per-request HTTP headers.
* **H3 (reliability).** Polling loses **no** waveform samples when Wi-Fi briefly stutters (the `since` cursor catches up). WebSocket loses samples and needs a manual retry.
* **H4 (energy).** WebSocket uses less phone energy, because the radio is not woken up 4 times a second to send requests.

## Method

### Instrumentation already in the app

`domain/LinkMeter` records every update as it arrives. When a session completes it logs one line to logcat under the tag `PulseLink`, and the save sheet shows a short summary (screenshot below):

```
transport=WEBSOCKET duration_ms=30412 msgs=152 empty=0 errors=0 bytes=19876 bytes_per_s=654 samples=760 lost=0 gap_mean_ms=200 gap_p95_ms=231 gap_max_ms=402
```

* `gap_*`: time between consecutive updates, measured by the phone's clock (no clock sync with the ESP32 needed).
* `empty`: polls that returned no new samples (wasted requests).
* `lost`: samples the firmware produced (seen through the `seq` jump) that never reached the phone.
* `bytes`: JSON payload only. HTTP header overhead is measured separately with the Network Inspector, see below.

### Procedure

1. Use the same phone, ESP32, access point and room for every run. Phone at 50% brightness, flight mode on with Wi-Fi on, other apps closed, battery > 50%, not charging (USB debugging over **Wi-Fi** so the phone is not charging).
2. For each transport, do **5 complete 30-second sessions** with the finger kept still. Save each session.
3. Collect the results:

```powershell
adb logcat -s PulseLink
```

4. **Network.** Use Android Studio → App Inspection → *Network Inspector* for variant A, to measure the real request plus header size. For variant B use Wireshark/`tcpdump` on the AP or a laptop hotspot. Record bytes per second, both directions.
5. **CPU and energy.** Use Android Studio Profiler → *CPU* (check "System trace") and *Power Profiler* on a Pixel device (On-Device Power Rails Monitor). Record the average mW for the radio (WLAN) rail and the CPU rails during the 30 s window. If the device has no power rails, use these instead:

```powershell
adb shell dumpsys batterystats --reset
```

Then do the 5 sessions and run:

```powershell
adb shell dumpsys batterystats com.example.pulsesense
```

Compare "Wifi" and "Cpu" usage.
6. **Reliability test.** During a session, walk out of Wi-Fi range for about 3 s and come back, or switch the AP off and on. Write down whether the session continues, whether `lost` > 0, and whether the user had to press Retry.

### Results table (fill in)

| Metric (mean of 5 runs) | A: HTTP polling | B: WebSocket |
|---|---|---|
| messages / s | | |
| empty responses | | – |
| gap mean / p95 / max (ms) | | |
| payload bytes / s | | |
| total bytes / s incl. headers (Network Inspector / pcap) | | |
| lost samples (stable Wi-Fi) | | |
| lost samples (3 s drop-out) | | |
| needed manual Retry after drop-out? | | |
| WLAN rail avg mW | | |
| CPU avg % (app) | | |

### Threats to validity

* The ESP32 serves both variants from the same loop. Heavy sensor work (100 Hz I²C) can delay both, but it affects them equally.
* The phone's Wi-Fi power-save mode changes radio wake-ups. Keep the same phone and OS version for every run, and report it.
* Five runs is a small sample. Report the spread (min to max), not just the mean.
* The emulator cannot measure energy realistically, so energy numbers must come from a real phone.

## Expected trade-off and design decision

Polling is the **default** (Settings → HTTP poll) for three reasons. It is stateless, it recovers on its own after Wi-Fi drop-outs without losing waveform samples, and it is easy to test. WebSocket is offered for users who want the smoothest waveform and lower bandwidth. If the energy measurements confirm H4 by a clear margin (for example ≥ 15% lower WLAN power), the recommendation in the report should be: **switch the default to WebSocket and add automatic reconnect with a `since` resume message**, which combines the strengths of both variants.
