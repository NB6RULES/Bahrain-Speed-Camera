# Bahrain Speed Camera

<p align="center">
  <img src="BahrainSpeedCamera/app/src/main/res/drawable/app_logo.png" width="140" alt="Bahrain Speed Camera logo" />
</p>

An Android app that warns you, out loud, before the 235 speed cameras in Bahrain.

<p align="center">
  <a href="https://github.com/NB6RULES/Bahrain-Speed-Camera/releases/latest/download/BahrainSpeedCamera.apk">
    <img src="download_button.png" width="380" alt="Download the APK" />
  </a>
  <br>
  <img src="https://img.shields.io/github/v/release/NB6RULES/Bahrain-Speed-Camera?label=latest%20release" alt="Latest release" />
</p>

## Install

1. Open the button above on your phone and download the APK. Needs Android 7 or later.
2. Open the file and tap **Install**. If Android asks, allow installs from your browser.
3. Open the app and allow precise location and notifications.

To let it update itself, open Settings, App updates, and tap **Allow installs** once.

## What it does

- Speaks the distance and speed limit in English, Arabic or Hindi, and says "slow down" when you're over the limit.
- Warns only for cameras ahead of you that watch your side of the road. Settings can turn the side-of-road check off.
- Keeps working with the screen off or another app open. Swipe the app away, or tap Stop in its notification, to end it.
- Shows nearby cameras on a radar, and every camera on a map and in a searchable list.
- Has a test drive, so you can hear the alerts at home.
- Tells you about new versions. On Android 12 and later it can install them by itself when you're not using it.

Camera locations and limits are stored in the app and can go out of date. Always follow the signs on the road.

## Build and release

Open `BahrainSpeedCamera/` in Android Studio, or run `./gradlew assembleRelease` there with Java 17.

To release, raise `appVersionCode` and `appVersionName` in `app/build.gradle.kts`, write `CHANGELOG.md`, and push to `main`.
GitHub Actions builds it, runs the tests, drives it past a camera on an emulator, and publishes the release. Installed apps pick it up from there.

Camera directions come from the end of each code: `X177-E` is the eastbound camera.
