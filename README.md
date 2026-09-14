# 🇧🇭 Bahrain Speed Camera Detector & Radar

<p align="center">
  <img src="BahrainSpeedCamera/app/src/main/res/drawable/app_logo.png" width="140" height="140" alt="Bahrain Speed Camera Logo" style="border-radius: 24px;" />
</p>

<p align="center">
  <b>Real-Time GPS Speed Radar & Voice Alert System for the Kingdom of Bahrain</b><br>
  <i>Featuring all 235 fixed and mobile speed cameras across Bahrain with multilingual voice warnings, live map view, and in-app self-updates.</i>
</p>

---

## 📱 Features

- **📍 235 Speed Cameras Preloaded**: Complete database of all fixed and mobile speed cameras across the Kingdom of Bahrain (Manama, Muharraq, Riffa, Sitra, King Fahd Causeway, Sheikh Isa bin Salman Hwy, etc.) extracted and mapped with exact coordinates and speed limits.
- **🗣️ Multilingual Voice Audio Alerts**:
  1. **English** (*"Warning! Speed camera approaching in 150 meters, speed limit 100!"*)
  2. **العربية (Arabic)** (*"انتبه! كاميرا سرعة بعد 150 متر، السرعة المحددة 100 كيلومتر في الساعة!"*)
  3. **हिन्दी (Hindi)** (*"सावधान! 150 मीटर में स्पीड कैमरा है, गति सीमा 100 किलोमीटर प्रति घंटा!"*)
- **🎯 Directional Bearing Cone Filter**: Pure mathematical Haversine and forward cone calculation (85° cone) ensures alerts only trigger when you are actually approaching the camera in your direction of travel.
- **⚙️ Customizable Proximity & Interval Alerts**:
  - **Start Distance**: Choose when announcements begin (300m, 500m, 600m, 800m, 1000m).
  - **Repetition Intervals**: Step-by-step distance countdowns (Every 50m, 75m, 100m, 150m).
- **🗺️ Interactive Bahrain Map & List View**:
  - High-performance Leaflet.js interactive map showing all 235 camera pins with speed limit badges.
  - Tap any camera to view road name, governorate, speed limit, and simulate approach.
- **🏎️ Tactical HUD & 360° Radar Sweep**:
  - Digital HUD gauge showing live GPS speed, speed limit warning ring, and overspeed alerts.
  - Real-time 360° radar sweep displaying nearby cameras relative to your vehicle's heading.
- **🔄 In-App Self-Updater**:
  - Connects directly to GitHub Releases API.
  - Automatically notifies users on startup when a new release is available.
  - Downloads and triggers installation directly within the app without leaving to a browser.

---

## 🚀 Download & Install

Download the latest ready-to-use APK from the [Releases](https://github.com/NB6RULES/Bahrain-Speed-Camera/releases/latest) page:

1. Download **BahrainSpeedCamera.apk**.
2. Open the file on your Android phone and tap **Install** (allow unknown sources if prompted).
3. Grant Location and Notification permissions to start real-time radar tracking.

---

## 🛠️ Tech Stack & Architecture

- **Language**: Kotlin 2.0+
- **UI Framework**: Jetpack Compose + Material 3 Dark Theme
- **Architecture**: MVVM with Kotlin Coroutines & StateFlow
- **Location Services**: Android Location API + Foreground Service for background tracking
- **Maps**: Hardware-accelerated WebView with Leaflet.js & OpenStreetMap
- **Audio & Haptics**: Android TextToSpeech (TTS), SoundPool audio tones, Vibrator API
- **Updater**: GitHub REST API v3 + Android PackageInstaller / FileProvider

---

## 📄 License
Open source and built for driver safety across the Kingdom of Bahrain.
