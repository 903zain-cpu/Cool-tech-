# Cool Tech — Home Appliance Repair & Maintenance

A complete offline-first native Android business management application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room Database**, **MVVM**, **Navigation Compose**, and **Android PDF/Print APIs**.

- **Application ID:** `pk.cooltech.app`
- **Minimum SDK:** API 26 (Android 8.0)
- **Currency:** Pakistani Rupees (PKR / `Rs.`)
- **Design System:** Design 1 — Professional Blue (`#1565C0`, `#0D47A1`, `#EAF3FC`, `#F7F9FC`)

## Features

- **Dashboard** — Live KPIs from local Room records (Today's Sales, Cash Received, Today's Expenses, Today's Est. Profit, Customers, Pending/Completed Jobs, Unpaid Bills), Income vs Expenses chart, 6 Quick Actions, Recent Jobs, and Recent Transactions.
- **Services & Categories** — 9 default appliance categories (add, rename, delete with confirmation) plus unlimited custom services with manual PKR pricing, estimated costs, search, filtering, and active/inactive toggles. No hardcoded service prices.
- **Customer Management** — Full customer directory, search by name/phone, profile with spending/balance totals, linked Jobs, Invoices, and Payment history.
- **Job Management** — Auto-numbered jobs with multiple services and spare parts, technician assignment, status workflow (`Pending`, `Scheduled`, `In Progress`, `Completed`, `Cancelled`), charges, discount, balance, and one-tap invoice creation.
- **Invoices & Billing** — Auto-calculated totals (`Subtotal + Labour + Parts + Additional − Discount`), partial/full payment recording, payment status badges (`Unpaid`, `Partially Paid`, `Paid`), **real PDF generation** (`PdfDocument`), **PdfRenderer preview**, Android Share Sheet (`FileProvider`), and `PrintManager` printing.
- **Expenses** — Track Spare Parts, Tools, Transport, Electricity, Rent, Staff Payments, and Other Expenses with optional job linking (prevents double-counting in profit reports).
- **Accurate Reports & Profit** — Date filters (`Today`, `Yesterday`, `This Week`, `This Month`, `Last Month`, `This Year`, `Custom`), clearly separating invoiced sales from cash received, avoiding double-counting of linked job expenses, and exporting reports as PDF or CSV.
- **Backup & Restore** — Versioned JSON backup (`formatVersion = 1`) via Android Storage Access Framework with validation and overwrite confirmation, plus CSV exports for Customers, Jobs, Invoices, and Expenses.
- **Business Profile & Settings** — Configure business name, tagline, logo (zero-permission Photo Picker), phone, WhatsApp, address, invoice footer, currency symbol, document prefixes, and PDF appearance toggles.

## Project Structure

- `app/src/main/java/com/example/database/` — Room entities, DAOs, and `CoolTechDatabase`
- `app/src/main/java/com/example/models/` — Domain enums, relations, and summary models
- `app/src/main/java/com/example/repositories/` — `CoolTechRepository` with transactional integrity
- `app/src/main/java/com/example/viewmodels/` — Shared `CoolTechViewModel` with reactive `StateFlow`s
- `app/src/main/java/com/example/navigation/` — Navigation Compose route definitions
- `app/src/main/java/com/example/ui/theme/` — Professional Blue Material 3 theme & Plus Jakarta Sans typography
- `app/src/main/java/com/example/ui/components/` — Reusable top bar, bottom bar, cards, badges, dialogs, charts
- `app/src/main/java/com/example/ui/screens/` — All 29 application screens
- `app/src/main/java/com/example/pdf/` — `InvoicePdfGenerator` and `ReportPdfGenerator`
- `app/src/main/java/com/example/backup/` — `BackupManager` (versioned JSON + CSV exporters)
- `app/src/main/java/com/example/utilities/` — Currency/date formatters, date range bounds, and `FinancialCalculator`

## Backup Format (v1)

Exported JSON backups use `appId = "pk.cooltech.app"` and `formatVersion = 1` with sections for `settings`, `categories`, `services`, `customers`, `jobs`, `jobItems`, `invoices`, `invoiceItems`, `payments`, and `expenses`. Restore uses `opt*` defaults for forward compatibility and validates required sections before replacing device records.

## Build & Install

### Android Studio
1. Open the project folder in Android Studio.
2. Sync Gradle.
3. Run on an Android 8.0+ (API 26+) device or emulator, or choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

### Command Line
```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

The installable APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

### GitHub Actions
Push to `main` or manually dispatch **Android Build** under the repository's **Actions** tab to automatically test, compile, and download `cool-tech-debug-apk`.
