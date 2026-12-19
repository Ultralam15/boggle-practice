# Boggle Practice

A standalone, 100% offline Android app (Kotlin + Jetpack Compose) for practicing Boggle across `4×4`, `5×5`, and `6×6` boards with zero special permissions.

## Features
- **Board sizes & dice:** `4×4`, `5×5`, and `6×6` using standard English `Qu`-only dice, deterministic shareable board seeds, and a quality filter that avoids low-word boards.
- **Flexible round timers:** Quick chips for **`60s`**, **`90s`**, **`120s`**, and **`180s`**, plus a **`0:30`–`10:00` slider in `15s` increments** and optional **Untimed** mode.
- **Multi-round sessions:** Play `1`, `3`, or `5` rounds with an optional 3-2-1 start countdown (letters stay hidden during countdown and pause) and a 2-second swipe grace window at `0:00`.
- **Responsive swipe & animations:**
  - Circular inner hitboxes for clean diagonal swiping on `4×4`, `5×5`, and `6×6`, plus backtracking and an optional tap-to-spell mode.
  - Independent per-tile and per-letter spring pop/tilt animations, live pink-to-cyan swipe trail, ripple rings, ascending pentatonic pop sounds, and haptic feedback.
  - Animated diagonal warning stripes around the screen edges during the final 10 seconds.
- **Practice controls:** Default minimum word length **`4`** (`3` and `5` selectable), optional **Classic** vs. **Long+** scoring, mid-round 90° rotate CW/CCW, always-visible top-right words-found counter, and opt-in practice aids (OFF by default: total words possible, length breakdown remaining, 3-step progressive hints).
- **Review & stats:**
  - Post-round **Missed / Found / 6+ / All** scrollable filter chips, score-vs-max % progress bar, length breakdown, numbered swipe-path viewer for every word, and **Retry Board**.
  - Local persistence for **Personal Bests**, **overall & per-board-size WPM**, **all-time Longest Words Ever Found**, and reopenable past rounds.
- **Solver:** Compact CSR Trie + DFS backtracking solver using the bundled `ENABLE1` US English dictionary (172,727 words).

## Build & Run
Requires JDK 17/21 and Android SDK 36.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```
