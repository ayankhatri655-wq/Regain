# Cadence — Focus, Study & Digital Wellbeing

**Cadence** is an Android digital wellbeing, mindful app-blocking, and student study focus app built with **Kotlin** and **Jetpack Compose (Material 3)**.

## Features

- **Screen Time & Usage Dashboard**: Live daily usage breakdown via Android `UsageStatsManager`, 7-day screen time vs. study balance chart, and daily focus goal ring.
- **Focus & Study Hub**:
  - Customizable Pomodoro (25/5), Deep Study (50/10), Exam Sprint (90/15), and custom timers backed by a reliable foreground service (`FocusTimerService`).
  - Subject/course tagging (Mathematics, Computer Science, Biology, Reading, Coding, and custom subjects).
  - Student Study Planner with tasks linked to subjects and an Exam Countdown tracker.
  - Strict Focus Mode that blocks distracting apps while a study session is active.
- **App Limits & Mindful Pause**:
  - Per-app daily time limits and instant block toggles across installed apps.
  - **Shorts & Reels Shield**: Adds mindful friction to short-form video feeds (YouTube Shorts, Instagram Reels, TikTok, Snapchat) via `FocusGuardAccessibilityService`.
  - **Mindful Pause Overlay**: Calm reality-check screen with a 5-second breathing countdown before allowing a short 5-minute snooze or returning to focus.
- **Smart Schedules & Insights**:
  - Configurable **Class / Lecture Mode**, **Deep Study Block**, and **Bedtime Wind-Down** schedules.
  - Weekly study hours, subject distribution, and focus streak tracking.

## Tech Stack

- **Language**: Kotlin 1.9.24
- **UI**: Jetpack Compose + Material 3
- **Minimum SDK**: Android 8.0 (API 26)
- **Target SDK**: Android 14 (API 34)
- **CI/CD**: GitHub Actions (`gradle assembleDebug`)

## Building

Open in Android Studio (JDK 17) or run:

```bash
gradle assembleDebug
```
