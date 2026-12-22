# Regain (Personal Edition)

A clean, ad-free, subscription-free, 100% offline Android digital wellbeing, app blocker, and study focus app inspired by Regain.

## Features
- **Rega AI Coach (Offline)**: Includes 732 built-in mindful coach messages (`assets/AICoach.db`) tailored by time of day.
- **Screen Time & Unlock Tracking**: Live daily app usage via `UsageStatsManager`, daily screen-time goal ring, phone unlock counter, and 7-day usage breakdown.
- **App Limits & Blocker**: Set per-app daily limits, always-block distracting apps, or whitelist productive apps.
- **Productive Mode & Floating Bubble**: Draggable overlay bubble to toggle Productive Mode ON/OFF from any app.
- **Short-Form Video Guard**: `AccessibilityService` that automatically exits YouTube Shorts, Instagram Reels, Facebook Reels, and Snapchat Spotlight.
- **Focus / Pomodoro Timer & Schedules**: Foreground timer (`15m` / `25m` / `50m` / `90m` / `5m Break`), Strict Mode lock, custom Focus Schedules, and Bedtime Zen Mode.
- **Study Goals, Streaks & 28-Day Heatmap**: Track study subjects, log focus sessions, maintain your streak, and view a 28-day study heatmap.
- **Home Screen Widget**: `RegainStreakWidgetProvider` shows your streak, today's focus minutes, and screen time on your home screen.

## Building the APK
Every push to `main` automatically builds a debug APK via GitHub Actions (`.github/workflows/build.yml`).
1. Open the **Actions** tab in this repository.
2. Select the latest **Build Regain APK** workflow run.
3. Download the `Regain-debug-apk` artifact.
