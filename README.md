# Regain (Personal Edition)

A clean, ad-free, subscription-free, 100% offline Android digital wellbeing & focus app inspired by Regain.

## Features
- **Screen Time Stats & Streaks**: Tracks daily app usage via `UsageStatsManager`, daily screen-time goal slider, and streak counter.
- **App Blocker & Daily Limits**: Set daily usage limits (in minutes) or always-block any installed app.
- **Reality Check Overlay**: Calm 5-second breathing pause when opening a blocked or over-limit app, with an optional 5-minute emergency unlock.
- **Shorts & Reels Blocker**: Uses `AccessibilityService` to automatically exit YouTube Shorts, Instagram Reels, and Facebook Reels.
- **Focus / Pomodoro Timer**: Foreground service timer with presets (15m / 25m / 50m / 90m), 5m breaks, and Strict Focus Blocking mode.
- **Zero Ads, Zero Subscriptions, Zero Telemetry**: Everything runs locally on your device.

## Building the APK
Every push to `main` automatically builds a debug APK via GitHub Actions (`.github/workflows/build.yml`).
1. Open the **Actions** tab in this repository.
2. Select the latest **Build Regain APK** workflow run.
3. Download the `Regain-Personal-debug-apk` artifact.
