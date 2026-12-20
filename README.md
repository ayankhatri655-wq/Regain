# Study Helper (Personal Edition)

A clean, ad-free, subscription-free, 100% offline Android digital wellbeing & study focus app.

## Features
- **Screen Time Stats & Study Streak**: Tracks daily app usage via `UsageStatsManager`, daily screen-time limit goal, and study streak counter.
- **Study Goals & 28-Day Calendar**: Add custom study subjects with daily minute targets, log study sessions, and view your 28-day study heatmap.
- **App Blocker & Daily Limits**: Set daily usage limits (in minutes), always-block apps, or mark apps as allowed in Productive Mode.
- **Productive Mode & Floating Bubble**: Draggable overlay bubble to toggle Productive Mode ON/OFF from any app.
- **Short-Form Video Guard**: Uses `AccessibilityService` to automatically exit YouTube Shorts, Instagram Reels, Facebook Reels, and Snapchat Spotlight.
- **Focus / Pomodoro Timer**: Foreground service timer with `15m` / `25m` / `50m` / `90m` presets, `5m Break`, Study Subject linking, and Strict Focus Blocking.
- **Home Screen Widget**: `StudyStreakWidgetProvider` displays your current Study Streak and today's study progress on your home screen.
- **Zero Ads, Zero Subscriptions, Zero Telemetry**: Everything runs locally on your device.

## Building the APK
Every push to `main` automatically builds a debug APK via GitHub Actions (`.github/workflows/build.yml`).
1. Open the **Actions** tab in this repository.
2. Select the latest **Build Study Helper APK** workflow run.
3. Download the `StudyHelper-debug-apk` artifact.
