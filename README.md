# ClaimMate

**A free, offline-first native Android app to store bills, track warranties & return deadlines, manage expected refunds, log maintenance, and prepare follow-up drafts — with zero accounts, ads, subscriptions, or cloud sync.**

Built with **Kotlin**, **Jetpack Compose**, **Dynamic Material 3**, **Hilt**, **Room**, **DataStore**, **WorkManager**, and **bundled on-device ML Kit OCR**.

---

## Screenshots

| Onboarding | Home Dashboard | Products |
| :---: | :---: | :---: |
| <img src="docs/screenshots/onboarding.png" width="240" alt="ClaimMate Onboarding" /> | <img src="docs/screenshots/home_dashboard.png" width="240" alt="ClaimMate Home Dashboard" /> | <img src="docs/screenshots/products.png" width="240" alt="ClaimMate Products" /> |

| Claims & Refunds | Settings & Theme Studio | Dark Mode & Floating Dock |
| :---: | :---: | :---: |
| <img src="docs/screenshots/claims_refunds.png" width="240" alt="ClaimMate Claims and Refunds" /> | <img src="docs/screenshots/settings_theme.png" width="240" alt="ClaimMate Settings Theme Studio" /> | <img src="docs/screenshots/dark_dock.png" width="240" alt="ClaimMate Dark Mode Floating Dock" /> |

> Screenshots above are rendered directly from the app's Jetpack Compose previews using the fallback ClaimMate Emerald palette. On Android 12+, the app automatically adapts to your wallpaper colors via **Dynamic Material 3** (toggleable in **Settings → Theme Studio**).

---

## What Is ClaimMate For?

Consumers often lose money after buying products or services because invoices are scattered, warranty dates are forgotten, return windows slip by, or promised refunds stall without follow-up.

**ClaimMate** keeps everything in one calm, private on-device vault:

- **Store Bills & Receipts:** Save product details manually or attach photos/PDFs via the Photo Picker, file picker, camera, or Android's Share Sheet (`ACTION_SEND`).
- **On-Device OCR:** Extract candidate store names, dates, invoice numbers, order IDs, and totals locally with bundled **ML Kit Text Recognition** — no images or invoices ever leave your device. You always review and confirm values before saving.
- **Duplicate Warning:** SHA-256 hashing flags matching files without silently blocking legitimate saves.
- **Confirmed Warranties:** Track multiple coverages per product (manufacturer, extended, seller) with calendar-accurate month-end/leap-day calculation and inclusive expiry status (`Active`, `Expiring soon`, `Expired`, `Upcoming`, `Unknown`).
- **Return Deadlines:** Follow a structured return lifecycle (`Eligible → Requested → Pickup Scheduled → Returned → Completed`, or `Cancelled`/`Rejected`) with derived `Missed deadline` warnings and one-tap **Create linked refund** after completion.
- **Manual Refund Tracker:** Track standalone or linked refunds in exact integer minor units (`Long`), record partial receipts, reverse entries, reject overpayments, group totals strictly per ISO currency, and automatically cancel redundant reminders when resolved.
- **Offline Follow-Up & Complaint Drafts:** Generate editable neutral email/message templates offline with clear placeholders for missing details. Share via your chosen email/messaging app only when you tap **Email** or **Share**.
- **Maintenance & Service History:** Schedule one-time or recurring upkeep with calendar arithmetic (`Days`, `Months`, `Years`), log completed services, and keep history attached to the product.
- **Privacy-Safe Local Reminders:** Deferrable WorkManager reminders (`30/7/1` days before warranty expiry, `3/1` days before return deadlines, refund expected date + overdue follow-up, maintenance due date) with generic lock-screen wording that hides sensitive amounts and invoice names.
- **Full Data Control:** Export all records (documented JSON + attachments) to a ZIP archive via Android's Storage Access Framework, or permanently delete all local data, files, preferences, and scheduled reminders.

---

## Non-Negotiable Principles

- **100% Free:** No payment gateway, in-app purchases, subscriptions, paywalls, or billing libraries.
- **Offline-First & Private:** No account creation, login, backend server, cloud sync, ads, analytics, or paid AI APIs.
- **Manual Recordkeeping:** Refund tracking never connects to your bank or moves money; statuses update only from your confirmed entries.
- **Least Permissions:** Uses system pickers, on-demand camera permission only when scanning, and on-demand `POST_NOTIFICATIONS` permission only when enabling reminders. Cloud auto-backup is disabled (`allowBackup="false"` with explicit exclusions for DB, files, and prefs).

---

## Step-by-Step Usage Guide

1. **First Launch:** Swipe through the 3 onboarding slides (*Keep your bills*, *Never miss a deadline*, *Track your refunds*) or tap **Skip**.
2. **Add a Purchase:** Tap the **`+`** orb beside the floating bottom dock (or **Add purchase** on Home/Products).
   - Optionally tap **Photo**, **PDF**, or **Scan** to attach an invoice and run local OCR, or enter details manually.
   - Confirm optional **warranty expiry** and **return deadline** dates, then tap **Save purchase**.
3. **Manage Warranties, Returns & Files:** Open any product in **Products** to add multiple warranty coverages, attach/share/remove invoices, advance return status, or unlink/delete records safely.
4. **Track a Refund:** Open the **Claims** tab (or tap **Track refund** on Home), add expected amount, currency, merchant, and optional promised date. As payments arrive, tap **Record receipt** after personally verifying them.
5. **Send a Follow-Up:** Tap **Follow-up** from a product or refund to generate an offline template, attach relevant invoices, edit the text, and open your email/share app explicitly.
6. **Schedule Maintenance:** Open **Maintenance** from Home or a product to create recurring or one-time service reminders and log completed service history.
7. **Customize & Back Up Locally:** Use **Settings** to switch System/Light/Dark, toggle **Dynamic Color**, choose default currency, pick your preferred reminder time, **Export all data (ZIP)**, or **Delete all local data**.
8. **Share Directly Into ClaimMate:** From any gallery or PDF viewer, tap **Share → ClaimMate** to stage the document directly into the Add Purchase review screen.

---

## Architecture & Module Layout

ClaimMate follows **MVVM + Clean Architecture** with strict unidirectional dependencies:

```text
app/                         # Application, Hilt root, MainActivity, NavHost, Share Intent
core/
  common/                    # Pure Kotlin AppClock, AppDispatchers, AppResult, Money
  model/                     # Framework-free domain models (12 entities + preferences)
  designsystem/              # Dynamic M3 theme, floating dock, expressive UI components
  database/                  # Room v1 database, DAOs, converters, exported schemas
  platform/                  # PrivateFileStorage, PdfRenderer, ML Kit OCR, WorkManager
domain/                      # Repository/service contracts & pure domain use cases
data/                        # Room/DataStore repositories, mappers, ZIP export, Hilt DI
feature/
  onboarding/                # 3-page onboarding flow
  dashboard/                 # Reactive summary, attention list & bento quick actions
  purchases/                 # Search, filters, Add/Edit + OCR, Detail, warranties & returns
  refunds/                   # Multi-currency refund ledger, receipts & reversals
  claims/                    # Offline complaint draft templates & follow-up logger
  maintenance/               # Recurring schedules & service history
  settings/                  # Theme Studio, reminders, currency, export & delete all
docs/screenshots/            # README preview screenshots
```

Feature modules depend only on `:domain`, `:core:model`, `:core:common`, and `:core:designsystem` — never on `:data` or sibling features.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language & UI | Kotlin `2.4.10`, Jetpack Compose, Material 3 (Dynamic Color) |
| Architecture | MVVM + Clean Architecture (15 Gradle modules) |
| DI | Hilt `2.61` + KSP `2.3.16` |
| Persistence | Room `2.8.5` (schema exported) + Jetpack DataStore `1.3.0` |
| Navigation | Navigation Compose `2.10.2` (Kotlin Serialization typed routes) |
| Background Work | WorkManager `2.12.0` + `HiltWorker` |
| On-Device OCR | Bundled ML Kit Text Recognition `16.0.1` + Android `PdfRenderer` |
| Build & SDK | AGP `9.5.3`, Gradle `9.6.0`, Java 11, Core Library Desugaring (`minSdk 24`, `compileSdk 37`, `targetSdk 37`) |

---

## Getting Started (Build & Run)

### Prerequisites
- **Android Studio** (compatible with AGP `9.5.3` / Gradle `9.6.0`)
- **Android SDK 37** installed
- **JDK 11+** (bundled Android Studio JBR works)
- A physical Android device or emulator (API 24+; API 31+ for wallpaper Dynamic Color)

### 1. Clone the repository
```bash
git clone <your-repo-url>
cd ClaimMate
```

### 2. Run in Android Studio
1. Open the `ClaimMate` folder in Android Studio.
2. Wait for Gradle sync to finish.
3. Select the **`app`** run configuration and your target device/emulator.
4. Click **Run (`⌃R` on macOS / `Shift+F10` on Windows/Linux)**.

### 3. Build & Test via CLI
```bash
# Assemble debug APK
./gradlew :app:assembleDebug

# Run all JVM unit tests (includes domain rules matrix)
./gradlew testDebugUnitTest :core:common:test :core:model:test :domain:test

# Run Android Lint on :app
./gradlew :app:lintDebug

# Build minified release APK (R8 enabled)
./gradlew :app:assembleRelease

# Run instrumented tests on a connected device/emulator
./gradlew :app:connectedDebugAndroidTest :core:database:connectedDebugAndroidTest
```

### 4. Verify No Billing / Ads / Backend SDKs
```bash
./gradlew :app:dependencies --configuration releaseRuntimeClasspath | grep -iE 'billing|stripe|razorpay|ads|admob|analytics|play-services-auth'
```

---
