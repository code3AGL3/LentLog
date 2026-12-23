# LentLog

A clean, minimal, offline-first Android app for tracking money you've lent and partial or full repayments — with no backend, no login, no cloud sync, no analytics, and no ads.

## Screenshots

<p align="center">
  <img src="docs/screenshots/home.jpg" width="250" alt="LentLog home screen" />
  <img src="docs/screenshots/ledger.jpg" width="250" alt="LentLog person ledger screen" />
  <img src="docs/screenshots/settings.jpg" width="250" alt="LentLog settings screen" />
</p>

## Features
- **Overview Dashboard**: Summary card displaying Total Pending, Total Returned, and Overdue count, paired with a search bar and segmented filter chips (**Pending**, **Overdue**, **Settled**).
- **Add & Edit Loans**: Modal bottom sheet with borrower-name autocomplete from previous entries, exact currency input, lent date picker, optional expected return date picker, optional note, and inline validation.
- **Partial & Full Repayments**: Detail screen showing running balance, repayment progress indicator, and chronological history of every return. Status automatically moves to **Settled** at zero balance and reopens to **Pending** or **Overdue** if a repayment is edited or deleted.
- **Quick Row Actions**: Three-dot (`⋮`) overflow menus on loan rows (**Record Return**, **Edit**, **Delete**) and repayment entries (**Edit**, **Delete**) with confirmation dialogs.
- **Minimal Settings**: Currency selector (`₹`, `$`, `€`, `£`, `¥`, `A$`, `C$`), Light / Dark / System theme, Material You dynamic color toggle (Android 12+), SAF JSON & CSV backup export/restore (Merge or Replace), and optional daily WorkManager due-date notifications (requests notification permission only when enabled).

## Tech Stack
- Kotlin, Jetpack Compose, Material 3 (edge-to-edge)
- MVVM (`ViewModel` + `StateFlow` + `Repository`)
- Room (SQLite) with integer minor units (`Long` paise/cents) for exact monetary math
- DataStore Preferences, WorkManager, Kotlinx Serialization
- GitHub Actions CI (`.github/workflows/build-apk.yml`) running unit tests and uploading `app-debug.apk`

## Build & Test
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
