# MiniSideHustle

An offline Android business tracker built by Gemini-Hydrogen in Google AI Studio with Kotlin and Jetpack Compose for small business.

## Features

- **Dashboard**: Track daily, 7-day, 30-day, and all-time sales, logged expenses, and net profit (`Sales - Logged Expenses`).
- **Quick Sale & Change Helper**: Record inventory or custom sales with direct numeric quantity entry, quick-pick presets (`1`, `5`, `10`, `12`, `20`, or `All`), and an optional Cash Received calculator for instant change calculation.
- **Expense Logging**: Fast manual receipt logging with quick-fill category tags (`Ingredients`, `Packaging`, `Delivery Fee`, `Ice / Gas`, `Booth Fee`).
- **Inventory & Cost-per-Unit Pricing Guide**: Unified stock update sheet (`Add Stock`, `Remove`, or `Set Count`) with quick presets, live count previews, low-stock push alerts, and a batch recipe pricing calculator with an optional toggle to log new batches or restocks directly as expenses.
- **Trends & Analytics**: Interactive 7-day and 4-week sales vs. expenses / net profit charts, best-selling products ranking, and category expense breakdown.
- **Offline Reports**: Generate and share PDF summaries and CSV spreadsheets offline.
- **Themes & Onboarding**: Animated boot splash, 4-step Get Started tutorial, and 4 themes (`Warm Cream` default, `Matcha Oat`, `Berry Latte`, and `Midnight Espresso`).

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Local Persistence**: Room (SQLite) + Jetpack DataStore Preferences
- **Exports & Notifications**: Android `PdfDocument`, RFC-4180 CSV via `FileProvider`, `NotificationCompat`

## Getting Started

1. Open the project in Android Studio (Meerkat or newer) with JDK 11+.
2. Sync Gradle and run the `app` configuration on an emulator or Android device (API 24+).
3. Run unit tests locally with:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
