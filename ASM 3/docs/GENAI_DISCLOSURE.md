# Generative AI disclosure

Swinburne requires students to acknowledge any use of generative AI. Edit this page so it reflects **your own** use before you submit. Keep anything you wrote or changed yourself clearly attributed to you.

| Item | Detail |
|---|---|
| Tool | Claude (Anthropic), used through Claude Code in the Claude desktop app |
| Period | December 2026 |
| Used for | Project scaffolding, first drafts of Kotlin/XML/Arduino code, SVG frame generator for the Figma import, unit/instrumented test drafts, emulator debugging, first drafts of these docs |
| Not used for | Final report wording and reflection, user testing, investigation measurements (must be run on real hardware), and the choice of topic and requirements |

## Main prompts (summarised)

1. "Build a phone app that reads heart-rate data from a sensor over Wi-Fi (ESP32 + MAX30102). Aim for HD: follow the reference UI image, start with a clear Figma design process, call health-related APIs such as weather and air quality, meet the assignment requirements, no Jetpack Compose." *(original prompt in Vietnamese)*
2. "I've plugged in the ESP32 and the sensor. Download whatever is needed yourself." *(original prompt in Vietnamese)*
3. "I'm in Vietnam, why is the weather for Australia, and where is the Vietnamese/English UI?" *(original prompt in Vietnamese)*

## How the output was checked

* Every feature was built and run on an emulator; screenshots are in `docs/screenshots/`.
* 61 unit tests + 9 instrumented tests pass. Several AI-written expectations were wrong and were corrected after checking them against the spec, e.g. the AQI 85 band and the default tag of manual entries.
* Bugs found by reviewing the running app rather than trusting the generated code: clipped heart-rate text, locale plural bug, default purple button colour, a start-time bug in `LinkMeter`.
* Health thresholds checked against primary sources:
  * Tanaka et al. 2001 (max HR = 208 − 0.7 × age);
  * American Heart Association (resting HR 60–100 bpm);
  * WHO 2021 air-quality guidelines;
  * European Environment Agency (European AQI bands).

## Student reflection (write your own)

* What I understood and could explain without the tool: …
* What I changed or rejected from the AI output, and why: …
* What I learned: …
