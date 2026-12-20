# PICO Spatial AI Study & Focus Hub

An immersive, voice-enabled Spatial Computing learning workspace built natively for **PICO OS XR** using **Kotlin**, **Jetpack Compose**, **PICO Spatial UI SDK**, and **Google Gemini 3.5 Flash Lite**.

## Key Spatial ## Key Spatial & AI Features AI Features
- **Interactive 3D Spatial Models (`3D Lab`):** Rotate 360° and inspect 3D Quantum Atom, 3D Solar System, and 3D DNA Double Helix models with live Gemini AI explanations.
- **Context-Aware Study AI (`Ask From Notes`):** Analyzes your saved study notes to generate concise summaries and targeted exam questions.
- **3D Interactive AI Flashcards:** Generates study flashcards directly from your notes with tap-to-flip spatial cards.
- **Hands-Free Voice AI Tutor (`Text-to-Speech`):** Listen to AI explanations and study plans directly inside VR without reading long walls of text.
- **Persistent Local Storage (`SharedPreferences`):** Automatically saves your Gemini API Key and spatial study notes across sessions.
- **Spatial Pomodoro Focus Timer & 5-Day Study Planner:** Built-in 25-minute focus timer alongside structured 5-day roadmaps and 3-question MCQ quizzes.

## Architecture & Tech Stack
- **Language & UI:** Kotlin, Jetpack Compose, PICO Spatial UI Design System (`TabBar`, `ViewPoint`)
- **AI Engine:** Google Gemini 3.5 Flash Lite (`generativelanguage` REST API)
- **Voice & Storage:** Android `TextToSpeech` (TTS) & `SharedPreferences`
- **CI/CD:** Automated APK builds via GitHub Actions

## How to Test the APK
1. Download the latest `app-debug.apk` from the **GitHub Actions** artifacts (green checkmark build).
2. Install on a **PICO XR Headset** or **PICO Emulator** (`adb install app-debug.apk`).
3. Paste a free **Google Gemini API Key** at the top right (or test immediately in built-in Demo Mode).

## 🚀 Spatial V2 Advanced Features (Latest Update)
- **🧠 AI 3D Knowledge Graph & Spatial Quiz:** Generates interactive 3D mind-map nodes and live quizzes for any study topic.
- **💥 3D Explode View & Point-to-Ask AI:** Separates 3D model sub-meshes (Nucleus, Electron Shells, DNA Base Pairs) for contextual Voice AI explanations.
- **🎨 Dynamic 3D Model Generation (Tripo AI):** Text-to-3D `.glb` mesh generation pipeline directly inside the spatial workspace.
- **🎧 Mixed Reality Passthrough & Spatial Audio:** Distraction-free MR focus mode with ambient 3D soundscapes.
