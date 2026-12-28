# Tasky

Tasky is an offline Android app for planning your day, setting reminders, and tracking progress. Your data stays on your device. No account is required.

## Screenshots

Captured on a phone running Android 15. Select any screenshot to view it at full resolution (1080 × 2400).

| Tasks | Calendar | Profile |
| :---: | :---: | :---: |
| [<img src="docs/screenshot/tasks.png" width="240" alt="Today view with task search, filters, and an empty task list">](docs/screenshot/tasks.png) | [<img src="docs/screenshot/calendar.png" width="240" alt="Monthly calendar with a selected date and a legend for scheduled tasks and deadlines">](docs/screenshot/calendar.png) | [<img src="docs/screenshot/profile.png" width="240" alt="Profile with completion statistics and a yearly activity heatmap">](docs/screenshot/profile.png) |

## Themes and backgrounds

Choose from Sci-Fi, Paper, Nature, Minimal, and Japanese. Each theme includes five built-in backgrounds. Each widget can follow the app theme or use its own.

| Sci-Fi · Deep Space | Background picker | Japanese · Sakura |
| :---: | :---: | :---: |
| [<img src="docs/screenshot/settings-deep-space.png" width="240" alt="Settings in the Sci-Fi theme with the Deep Space background">](docs/screenshot/settings-deep-space.png) | [<img src="docs/screenshot/backgrounds.png" width="240" alt="Galaxy preview and the five Sci-Fi background options">](docs/screenshot/backgrounds.png) | [<img src="docs/screenshot/settings-sakura.png" width="240" alt="Settings in the Japanese theme with the Sakura background">](docs/screenshot/settings-sakura.png) |

## Features

- **Daily tasks** — Organize tasks with categories, priorities, notes, and checklists. Schedule when to work on a task separately from when it's due.
- **Recurring tasks and reminders** — Set a repeat schedule and multiple reminders. Complete a task, snooze a reminder, or reschedule directly from a notification.
- **Progress tracking** — Explore monthly and yearly heatmaps for activity, completion rate, and consistency.
- **Home screen widget** — Resize the widget to show today's tasks, a monthly calendar, or both.
- **Trash** — Restore deleted tasks and their checklists for up to 30 days.

## Run locally

Tasky uses Kotlin and Jetpack Compose, runs on Android 9 (API 28) or later, and supports English and Indonesian.

Open the project in Android Studio with Android SDK 37 installed and run the `app` module. To build a debug APK from the project root, use the Gradle wrapper.

```sh
./gradlew :app:assembleDebug
```

The debug APK is available at `app/build/outputs/apk/debug/app-debug.apk`.
