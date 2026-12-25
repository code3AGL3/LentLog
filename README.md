# LentLog

A clean, minimal, offline-first Android app for tracking money you've lent and borrowed — along with partial or full repayments — with no backend, no login, no cloud sync, no analytics, and no ads.

## Download

Get the latest signed APK from [GitHub Releases](https://github.com/code3AGL3/LentLog/releases) (current version: **`v0.1.8`**).

- You can also track releases and receive update alerts directly in **Obtainium** using this repository URL.
- **Upgrading:** Signed releases use the same package name (`com.lentlog.app`) and signing key so updates install in place. Exporting a quick JSON backup from **Settings** before updating is still recommended.
## Screenshots

| ![LentLog Home](docs/screenshots/01-home.png) | ![LentLog Person Ledger](docs/screenshots/02-ledger.png) | ![LentLog Add Entry](docs/screenshots/03-add-entry.png) | ![LentLog Settings](docs/screenshots/05-settings.png) | ![LentLog PDF Statement](docs/screenshots/04-pdf-statement.png) |
| :---: | :---: | :---: | :---: | :---: |
| **Home Dashboard**<br><sub>Net balance & filters</sub> | **Person Ledger**<br><sub>Stacked cards & summary</sub> | **Quick Entry**<br><sub>Lent / Borrowed & due dates</sub> | **Privacy & Settings**<br><sub>App lock & number format</sub> | **PDF Export**<br><sub>Offline A4 statements</sub> |

## Features

- **Two-Way Tracking (`I Lent` / `I Borrowed`)**: Track both money owed to you and money you owe others under a single net balance per person, with direction filters (**All**, **I Lent**, **I Borrowed**) and status filters (**Pending**, **Overdue**, **Settled**).
- **Overview Dashboard & Smart Search**: Net balance summary card showing **To receive**, **To pay**, and **Overdue** count, paired with search across **names, remarks, and amounts** (ignores currency symbols and commas, and displays a subtle match hint when matched by remark or amount).
- **Add & Edit Entries**: Modal bottom sheet with direction selector (`I Lent` / `I Borrowed`, locked once repayments are attached), name autocomplete from previous entries, exact currency input, loan date picker, optional due date picker with quick chips (**+7d**, **+15d**, **+30d**, **+1 month**, **Clear**), optional remark, and inline validation.
- **Person Ledger & Stacked Entry Cards**: Readable, equal-height stacked entry cards (no clipping on large amounts, full due dates, or long remarks), a distinct **SUMMARY** card that keeps mixed `Lent` and `Borrowed` totals separate above the net balance, running balance and progress indicator, direction-scoped **Record return** (specific entry or oldest-first auto-split), and chronological repayment history. Status automatically moves to **Settled** at zero balance and reopens to **Pending** or **Overdue** if a repayment is edited or deleted.
- **Offline PDF Statements, Reminders & Text Summaries**: Generate clean A4 **PDF statements** per person completely offline (**Share PDF statement** or **Save PDF copy**), share plain-text balance summaries, or send editable **polite reminder templates** (**Friendly**, **Short**, **Formal**) right from the person ledger balance card with Copy and Share actions.
- **Quick Actions**: Three-dot (`⋮`) overflow menus on entry cards and repayment entries (**Edit**, **Delete**) with confirmation dialogs.
- **Security & Privacy**: Optional **Biometric / Device PIN App Lock** (**Immediately**, **1 min**, or **5 min** auto-lock) that preserves your exact open screen and scroll position after unlocking, plus a **Hide in Recents** toggle in **Settings → Security** that hides balances in Recent Apps while keeping normal and long screenshots clear (Android 13+ uses `setRecentsScreenshotEnabled`; older versions fall back to an opaque overlay).
- **Backup & Restore**: SAF **JSON** and **CSV** export/restore with atomic transactions and a **Restore Preview** dialog before overwriting local data. Older backups from `v0.1.0` and `v0.1.1` restore directly (legacy entries import as **I Lent**). CSV exports keep raw ungrouped numbers for clean spreadsheet compatibility.
- **Settings, Appearance, Number Formatting & Reminders**: Currency selector (`₹`, `$`, `€`, `£`, `¥`, `A$`, `C$`), **Number format toggle** (**Auto**, **Indian** `1,00,000`, **International** `100,000`) applied live across screens, text summaries, PDF statements, and notifications, **System / Light / Dark / AMOLED** themes with bordered high-contrast cards, a shared **7-swatch accent color picker**, Material You dynamic color toggle (Android 12+), and optional daily WorkManager due-date notifications.
- **What's New & Offline Error Logs**: One-time **What's New** sheet after each app update plus full version history in **Settings**, and a local-only **Error logs** viewer (capped at 15 entries with copy, share, and clear — never stores names, remarks, amounts, or backup contents).

## Privacy & Permissions

- **Zero `INTERNET` permission** — LentLog cannot send data anywhere.
- **Local biometric permission only** (`USE_BIOMETRIC`) when using optional App Lock.
- **Notification permission** is requested only when you enable due-date reminders.

## Tech Stack

- Kotlin, Jetpack Compose, Material 3 (edge-to-edge), Navigation Compose (`targetSdk = 36`)
- MVVM (`ViewModel` + `StateFlow` + `Repository`)
- Room (SQLite) with explicit non-destructive migrations and integer minor units (`Long` paise/cents) for exact monetary math
- DataStore Preferences, WorkManager, Kotlinx Serialization
- AndroidX Biometric (`1.1.0`), AndroidX Fragment (`1.9.2`), native `PdfDocument` + `FileProvider`
- GitHub Actions CI (`.github/workflows/build-apk.yml`) running unit tests, building & signature-verifying debug APKs (`LentLog-debug-apk`), and publishing signed release APKs on `v*` tags

## Build & Test

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Debug builds install side by side with the release app as **LentLog Test** (`com.lentlog.app.test`) with `TEST`-badged icons and logos from `app/src/debug/res/`, keeping live data separate.

## License

Licensed under the [MIT License](LICENSE). Copyright (c) 2026 `code3AGL3`.

