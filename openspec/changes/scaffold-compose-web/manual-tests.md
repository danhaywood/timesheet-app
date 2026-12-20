# Weekly preview checks

## Setup

Use JDK 21 and a desktop browser with Wasm GC support.
Run `./gradlew wasmJsBrowserDevelopmentRun` from `web/` and open http://127.0.0.1:8123/ at 1280 × 900.
Each reload seeds the browser's current local week.

## MT-1 Independent browser preview

- **Given** no backend or Android device is required.
- **When** opening the preview from the Gradle task.
- **Then** the sample appears without a login.
- **Result:**

## MT-2 Compare seven days

- **Given** a freshly loaded week.
- **When** inspecting the columns and palette.
- **Then** Monday through Sunday share an hourly scale, today is highlighted and Monday's Alpha runs from 09:00 to 11:00.
  The daily totals are 4h 30m, 6h, 4h 30m, 5h, 4h 30m, 1h 30m and 0h.
  The week totals 26h and the six projects have matching colours.
- **Result:**

## MT-3 Navigate weeks

- **Given** a fresh preview showing 26h.
- **When** selecting Next, Previous, Previous and Today in sequence.
- **Then** the date range moves forward seven days, returns, moves back seven days and returns to the current week.
  Totals after each step are 0h, 26h, 0h and 26h.
- **Result:**

## Coverage

MT-1, MT-2 and MT-3 cover the three weekly web timeline requirements respectively.
The IDE Browser rendered the sample but timed out during mouse dispatch.
Chrome at 1280 × 900 confirmed the four MT-3 clicks on 20 December 2026.
The weeks starting 21, 14, 7 and 14 December showed 0h, 26h, 0h and 26h respectively.
The header controls remained visible at 820 × 700.
The Gradle task was exercised directly and the IntelliJ launcher remains unverified.
