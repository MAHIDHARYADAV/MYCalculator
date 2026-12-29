# MYCalculator (v1.2.0)

MYCalculator is a minimalist, offline-first native Android calculator built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

- **App display name:** `Calculator`
- **Application ID / Namespace:** `com.my.calculator`
- **Version:** `1.2.0` (`versionCode = 2`)
- **Offline & private:** No internet permission, no backend, no analytics, no ads, and no API keys.

## Features

- **5-Theme Design System (10 Light/Dark Variants):**
  - **Dithering:** Monochrome halftone surface texture and crisp bordered keys.
  - **Glass:** Layered translucent surfaces, soft ambient backdrop gradients, and highlight borders (pure Compose drawing, no heavy blur passes).
  - **Nothing:** Monochrome dot-matrix backdrop, circular/pill keys, and restrained red accents.
  - **Pixel:** Rounded Material You tonal surfaces with optional Android 12+ wallpaper dynamic color.
  - **Minimal:** Distraction-free charcoal/alabaster surfaces with a warm amber accent.
- **Appearance Settings:** Choose **Device** (default on fresh install, tracks OS Dark/Light changes live), **Light**, or **Dark**, with live miniature previews for every theme.
- **Standard & Scientific Modes:** Toggle between `STD` and `SCI` (`sin`, `cos`, `tan`, inverse trig via `2nd`, `DEG`/`RAD`, `log`, `ln`, `√`, `∛`, `x²`, `xʸ`, `1/x`, `n!`, `π`, `e`, `|x|`, parentheses, and implicit multiplication) with proper operator precedence.
- **Everyday Productivity:** Live expression preview, memory strip (`MC`, `MR`, `M+`, `M−`), bounded 50-step Undo/Redo, Copy/Paste (Formatted or Raw), long-press shortcuts (`0` → `±`, `⌫` → `AC`, display → copy), and hardware keyboard support.
- **Searchable History:** Up to 100 completed Standard and Scientific calculations grouped into **Today**, **Yesterday**, and **Earlier**, with live search, `SCI` badges, tap-to-reuse **Result** or **Expression**, per-entry copy, delete with Undo snackbar, and clear-all confirmation.
- **Customizable Formatting & Feedback:** Configurable angle unit (`DEG`/`RAD`), decimal precision (`Auto` or `0–12`), thousands separator, copy format, haptic feedback, and system click sounds.
- **Hardened Local Persistence:** Async `SharedPreferences` + JSON repository (`Dispatchers.IO`) with `schemaVersion = 2`, migration from legacy `forma_calculator_prefs`, per-entry fault-tolerant parsing, safe enum fallbacks, and active session restoration.

## Architecture

- `app/src/main/java/com/my/calculator/calculator/` — Pure Kotlin `ExpressionEvaluator`, `CalculatorEngine`, `NumberFormatter`, and immutable state models (zero Android dependencies).
- `app/src/main/java/com/my/calculator/data/` — `CalculatorRepository` interface, `SharedPreferencesCalculatorRepository`, and preference models.
- `app/src/main/java/com/my/calculator/ui/` — `CalculatorViewModel` (MVVM + `StateFlow`) and adaptive `CalculatorScreen` (portrait sheets + landscape/tablet two-pane layout).
- `app/src/main/java/com/my/calculator/ui/components/` — `CalculatorDisplay`, `CalculatorKeypad`, `HistoryPanel`, and `SettingsPanel`.
- `app/src/main/java/com/my/calculator/ui/theme/` — Centralized color schemes, typography (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`), shapes, and theme decorations.

## Build & Test

```bash
# Run all local JVM & Robolectric unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

Windows users can replace `./gradlew` with `gradlew.bat`.

### Release Signing

Release builds read signing credentials from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and never store private keystores in Git.

## Requirements

- Android 7.0+ (`minSdk 24`)
- Dynamic color requires Android 12+ (`API 31+`) with the **Pixel** theme selected
- JDK 11+
