# PICO Spatial AI Study Hub

An interactive Spatial UI learning & productivity workspace built for **PICO 4 / PICO 4 Ultra** using the **PICO Spatial UI SDK** and **Jetpack Compose**.

## Key Features (3 Spatial Tabs)
1. **Voice AI Hub (`Tab 1`):**
   - **Gemini 2.5 Flash AI Tutor:** Ask study questions and get instant spatial answers (with built-in Demo Mode fallback).
   - **Voice TTS Integration:** Listen to AI explanations hands-free with `Listen` and `Stop` controls.
   - **5-Day Study Plan & Quick Notes:** Structured daily learning roadmap with instant note pinning.
2. **AI Quiz & Practice (`Tab 2`):**
   - Interactive Spatial UI multiple-choice quiz with instant answer validation and `Listen` voice question playback.
3. **Progress & Notes (`Tab 3`):**
   - Real-time study progress tracker showing attempted questions, total saved notes, and one-tap note management.

## Tech Stack
- **Language:** Kotlin (Jetpack Compose)
- **SDK:** PICO Spatial UI SDK (`com.pico.spatial.ui`) & Android Text-To-Speech (TTS)
- **AI Engine:** Google Gemini 2.5 Flash API
- **Build System:** Gradle & GitHub Actions CI/CD

## How to Test
1. Download the latest `app-debug` artifact from the **[GitHub Actions Builds](https://github.com/actions)**.
2. Install the APK on a **PICO 4 / PICO 4 Ultra** headset or load it into the **PICO Emulator** via ADB (`adb install app-debug.apk`).
3. Launch **PICO Spatial AI Study Hub** and use the bottom navigation bar to switch between **Voice AI Hub**, **AI Quiz & Practice**, and **Progress & Notes**.

## Quick Links for Judges
- **Download Latest Pre-Built APK:** https://github.com/actions
- **Source Code Repository:** https://github.com
