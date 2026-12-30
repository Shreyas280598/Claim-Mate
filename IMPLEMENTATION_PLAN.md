# LifeClaim (ClaimMate) — Android Implementation Plan

**Platform:** Android (Native Kotlin + Jetpack Compose)  
**Specification:** `LIFECLAIM_SPEC.md` (v1.0, free, offline-first MVP)  
**Existing Project Preserved:** `ClaimMate` (`com.three.tech.claimmate`)

---

## 1. Non-Negotiable Scope & Guardrails

- Free, offline-first MVP only: no payment gateways, billing libraries, subscriptions, ads, analytics, auth/login, cloud sync, backend APIs, or paid AI services.
- All OCR runs on-device (ML Kit bundled text recognition in Phase 3); complaint drafts use local templates (Phase 6).
- Refund tracking is manual recordkeeping only; no automatic bank verification or money movement.
- Money is stored in integer minor units (`Long`) with ISO currency codes (`Currency` fraction digits); never aggregate across distinct currencies.
- Calendar dates (`LocalDate` / ISO `YYYY-MM-DD`) for deadlines and purchase dates; UTC `Instant` for `createdAt`/`updatedAt`.
- No mock/fake data in production builds; preview/test fixtures are isolated to `@Preview` and test sources.
- No sensitive invoice contents or PII logged.

---

## 2. Architecture & Module Dependency Graph

MVVM + Clean Architecture with strict dependency boundaries:

```mermaid
flowchart TD
    APP[":app (Application, Hilt root, MainActivity, NavHost)"] --> FEAT
    APP --> DATA[":data (Repository impls, DataStore, mappers, DI)"]
    APP --> DB[":core:database (Room DB, entities, DAOs, migrations)"]
    APP --> PLAT[":core:platform (Clock, Storage, WorkManager, OCR, PDF, Export)"]

    subgraph FEAT ["Feature Modules (:feature:*)"]
        F_ONB[":feature:onboarding"]
        F_DASH[":feature:dashboard"]
        F_PUR[":feature:purchases"]
        F_REF[":feature:refunds"]
        F_CLM[":feature:claims"]
        F_MNT[":feature:maintenance"]
        F_SET[":feature:settings"]
    end

    FEAT --> DS[":core:designsystem (Material 3 Theme, reusable components)"]
    FEAT --> DOM[":domain (Repository & service contracts, use cases)"]
    FEAT --> MOD[":core:model (Pure Kotlin domain models)"]
    FEAT --> COM[":core:common (AppClock, AppResult, Dispatchers, Money utils)"]

    DATA --> DOM
    DATA --> MOD
    DATA --> COM
    DATA --> DB
    DATA --> PLAT

    DOM --> MOD
    DOM --> COM
    MOD --> COM

    DB --> MOD
    DB --> COM
    PLAT --> DOM
    PLAT --> MOD
    PLAT --> COM
```

### Key Architectural Decisions

1. **Preserve existing package & minSdk**: Keep `applicationId = "com.three.tech.claimmate"` and `minSdk = 24` with core library desugaring (`desugar_jdk_libs`) for `java.time` APIs (can bump to `minSdk = 26` if owner prefers).
2. **AGP 9.5.3 + Built-in Kotlin + KSP + Hilt**: Use AGP 9 built-in Kotlin for Android modules, `org.jetbrains.kotlin.jvm` for pure JVM modules (`:core:common`, `:core:model`, `:domain`), KSP for Room & Hilt, and `androidx.navigation:navigation-compose` with Kotlin Serialization typed routes.
3. **Room Schema & Backup Rules**: Enable Room schema export (`exportSchema = true`) for explicit migration testing. Exclude private attachments and local database from cloud auto-backup in `backup_rules.xml` and `data_extraction_rules.xml` so backups are never represented as silent cloud sync.
4. **Localization**: All user-facing strings live in Android string resources (`strings.xml`), with no raw exception messages displayed in UI.

---

## 3. Phased Execution Plan

### Phase 1 — Foundation (Current)
- Set up Gradle multi-module layout (`:app`, `:core:common`, `:core:model`, `:core:designsystem`, `:core:database`, `:core:platform`, `:domain`, `:data`, `:feature:*`).
- Configure Hilt DI, Kotlin Serialization typed Navigation Compose routes, core library desugaring, and test dependencies (`junit`, `kotlinx-coroutines-test`, `room-testing`).
- Implement `AppClock`, `AppDispatchers`, `AppResult`, `Money` minor-unit helpers, and full framework-free domain models.
- Implement Material 3 LifeClaim theme (`#125C49` emerald primary, `#DFF3E7` pale mint, `#E5A23C` warning amber, `#D94A4A` error red, dark mode) and core reusable UI components.
- Implement Room `ClaimMateDatabase` (v1) entities, type converters, indexes, unique constraints, and base DAOs + DataStore `SettingsRepository`.
- Wire `ClaimMateApplication`, `MainActivity`, 4-tab bottom navigation (`Home`, `Products`, `Claims`, `Settings`), and Onboarding route check.
- **Verification**: `assembleDebug`, `lint`, unit tests across modules, architecture documented.

### Phase 2 — Purchases (F01 Baseline, F02 Manual, F03)
- Onboarding 3-page flow ("Keep your bills", "Never miss a deadline", "Track your refunds") with persisted completion.
- Reactive Home baseline (product counts, empty state CTA, recent purchases).
- Manual Add/Edit Purchase form with field validation, currency defaults, and idempotent save.
- Products list with search (name, retailer, model, order/invoice ref), category/status filters, archive/restore, and safe deletion.
- **Verification**: Domain/repository/ViewModel unit tests + Room persistence tests.

### Phase 3 — Documents & On-Device OCR (F02 Documents)
- System Photo Picker, SAF document/PDF picker, on-demand camera capture into private staging directory.
- Safe relative path persistence, MIME/size validation, SHA-256 content hash duplicate detection.
- Bundled ML Kit on-device text recognition + PDF text/page rendering with cancellation and fallback to manual entry.
- Multi-item invoice review UI with original document preview, attachment viewer/share sheet, and unreferenced file cleanup.

### Phase 4 — Warranties & Returns (F04, F05, Local Notifications)
- Multiple warranty coverages per purchase, inclusive expiry/leap-day/month-end arithmetic, derived statuses (`UNKNOWN`, `UPCOMING`, `ACTIVE`, `EXPIRING_SOON`, `EXPIRED`).
- Return eligibility and state machine (`ELIGIBLE` -> `REQUESTED` -> `PICKUP_SCHEDULED` -> `RETURNED` -> `COMPLETED` / `CANCELLED` / `REJECTED`, plus derived `MISSED_DEADLINE`).
- WorkManager-based `ReminderScheduler`, notification channels, on-demand `POST_NOTIFICATIONS` permission flow, deterministic rule reconciliation, and deep-linking (including stale record handling).

### Phase 5 — Refund Tracker (F06 — Primary Feature)
- Standalone and purchase/return-linked refunds.
- Separate `RefundReceipt` entries, outstanding calculation (`expected - sum(non-reversed receipts)`), overpayment rejection, partial/full state derivation, rejection/cancellation with confirmation.
- Derived overdue detection, Home multi-currency grouped totals, follow-up reminders, and automatic cancellation of redundant reminders upon resolution.

### Phase 6 — Claims & Maintenance (F07, F08)
- Offline complaint and follow-up draft generator with issue categories, placeholders for missing data, editable content, attachment selection, native email/share intent, and manual follow-up logging.
- Service & maintenance schedules with calendar-accurate monthly/yearly recurrence, completion history, and idempotent save/complete handling.

### Phase 7 — Settings, Export & Hardening (F09 + Matrix)
- Theme (System/Light/Dark), default currency, preferred reminder time, notification permission status & OS settings shortcut.
- User-initiated JSON export + ZIP attachment export with privacy warning; confirmed Delete All Data cleaning DB, files, DataStore, and WorkManager jobs.
- Accessibility (TalkBack, dynamic font scaling, tap targets), process death/state restoration, Room migration tests, release build & dependency audit.

### Phase 8 — Optional Native Sharing (F10, If Approved)
- Android Share Intent (`ACTION_SEND` for supported image/PDF) routed through staged validation into the Add Purchase review workflow.
