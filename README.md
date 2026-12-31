# CreatineApp

<p align="center">
  <img src="store-assets/feature_graphic_1024x500.png" alt="CreatineApp banner" width="100%" />
</p>

Native Android app built with **Kotlin**, **Jetpack Compose**, and **Material 3** to remind you to take your daily creatine dose, track streaks and adherence metrics, manage tub stock, and keep things fun with customizable **ES / EN** messages — completely **offline-first** with no account, ads, or tracking.

> **Version:** `1.1.3` (`versionCode = 5`) · **Package ID:** `com.creatineapp.android` · **Privacy Policy:** [creatineapp-privacy.netlify.app](https://creatineapp-privacy.netlify.app)

---

## Features

- **Smart Daily Reminders (`AlarmManager`)**
  - Exact daily alarms (with safe `setAndAllowWhileIdle()` fallback) and automatic rescheduling on boot, time/timezone change, or app update.
  - Up to **8 exact reminder times per day** (`customReminderTimes`), active weekday selector (`Mon–Sun`, `All`, `Weekdays`), quiet hours, snooze (`1–180 min`), vacation/pause mode (`1–90 days`) without breaking streaks, and smart follow-up reminders (`5–240 min`, `1–24` max).
- **One-Tap Logging Anywhere**
  - Animated progress ring on the **Home** screen with haptic feedback and undo.
  - Notification quick actions (**Taken** / **Snooze**), **Home Screen Widget**, **Quick Settings Tile**, and **App Icon Shortcuts**.
- **Full Customization**
  - Free-form inputs for grams per dose (`0.5–50.0 g`), tub size (`10–20,000 g`), low-stock threshold (`1–5,000 g`), and loading phase (`2–8` doses/day, `2–30` days, `1–12 h` interval) with automatic transition to maintenance.
  - Reactive **Theme** (`System` / `Dark` / `Light`) and **Language** (`System` / `Español` / `English`) selectors (`bundle.language.enableSplit = false`).
- **Metrics & Tub Stock Tracking**
  - Current & best streak, cumulative grams, completed days, `7d` / `30d` / all-time adherence, 8-week bar chart, interactive monthly calendar (neutral pre-install days, backfill/undo), usual intake time with smart reminder suggestion, 6 achievement badges, and tub refill history.
- **Funny Bilingual Messages (ES / EN)**
  - *Random funny*, *Gymbro*, *Sarcastic*, *Motivational*, and *Custom* modes with escalating smart-nag messages, low-stock humor, muting built-in phrases, and custom phrases.
- **Local-Only Privacy & Backups**
  - All data is stored locally in AndroidX DataStore Preferences (`creatineapp_prefs`).
  - Manual JSON backup/restore and CSV history export via Android Storage Access Framework (SAF).

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language & UI | Kotlin `2.5.0`, Jetpack Compose (BOM `2026.05.00`), Material 3 |
| Persistence | AndroidX DataStore Preferences `1.3.0` (100% local) |
| Build & Tooling | AGP `9.5.3`, Gradle `9.9.4`, R8 + resource shrinking |
| Android SDK | `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26` |
| Testing | JUnit 4 + `kotlinx-coroutines-test` (**58/58 unit tests passing**) |

---

## Project Structure

```text
app/src/main/java/com/creatineapp/android/
├── data/               # CreatineRepository (constructor-injected DataStore)
├── domain/
│   ├── model/          # Pure Kotlin models & bilingual ReminderMessages
│   └── ...             # MetricsCalculator, ReminderTimeCalculator, DateFormatting, serializers
├── notifications/      # NotificationHelper (4 channels), ReminderScheduler & receivers
├── tile/               # Quick Settings TileService
├── widget/             # Home screen AppWidgetProvider
└── ui/
    ├── components/     # Reusable free-value controls & dialogs
    ├── screens/        # Home, Metrics, Settings, Onboarding
    ├── theme/          # Material 3 Dark/Light palettes & reactive system bars
    └── Localization.kt # Runtime ES/EN switching helpers

app/src/test/           # 58 pure JVM unit tests across 8 test classes
privacy-site/           # Static privacy policy deployed to Netlify
store-assets/           # Play Store icon, feature graphic, screenshots & listing copy
```

---

## Build & Test

```powershell
# Run all unit tests (58/58)
.\gradlew.bat testDebugUnitTest --no-daemon

# Build signed release App Bundle (.aab) and APK
.\gradlew.bat testDebugUnitTest bundleRelease assembleRelease --no-daemon
```

### Release Signing

Release signing credentials are **never committed** to this repository. To sign your own release builds:

1. Generate an upload keystore (e.g., `upload-keystore.jks`).
2. Copy `keystore.properties.example` to `keystore.properties` and fill in your local keystore path, alias, and passwords.
3. Keep `upload-keystore.jks` and `keystore.properties` backed up securely outside Git (both are ignored via `.gitignore`).

---

## Legacy Branch

The earlier Expo / React Native prototype (June 2026) is preserved on the [`legacy-expo`](../../tree/legacy-expo) branch.
