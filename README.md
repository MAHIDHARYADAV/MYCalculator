# Forma Calculator

A minimalist, offline-first native Android calculator built with **Kotlin**, **Jetpack Compose**, and **Material 3**. Designed for tactile precision, clear readability, and exact decimal arithmetic with zero ads, trackers, accounts, or network dependencies.

## Features

- **Core Arithmetic**: Addition (`+`), subtraction (`−`), multiplication (`×`), and division (`÷`)
- **High-Precision Decimals**: Backed by `BigDecimal` (IEEE 754 `DECIMAL128` / 34-digit `MathContext`) to eliminate binary floating-point artifacts (e.g. `0.1 + 0.2 = 0.3`)
- **Smart Percentages**: Context-aware `%` handling (`200 + 10% = 220`, `200 − 10% = 180`, `200 × 10% = 20`, `50% = 0.5`)
- **Tactile Controls**: Sign toggle (`±`), clear all (`AC`), smart backspace (`⌫` deletes digits, clears errors, or steps out of a pending operator), chained calculations, and repeated `=`
- **Error Handling**: Safe division-by-zero (`Cannot divide by 0`) and overflow recovery
- **Formatting & Readability**: Auto-scaling tabular numerals (`Space Grotesk`), thousands grouping, live result preview before pressing `=`, scientific notation for extreme values, and long-press to copy results
- **Calculation History**: Up to 100 recent entries persisted locally offline, grouped into `Today` and `Earlier`, with tap-to-reuse, per-item delete, and clear-all confirmation
- **Adaptive Layout**: Bottom sheet history on compact portrait phones; persistent side-by-side two-pane layout on tablets and wide landscape screens
- **Themes**: Elegant obsidian dark theme (default) with an optional warm alabaster light theme, persisted locally

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Typography**: Bundled Google Fonts (`Space Grotesk` and `Plus Jakarta Sans`) in `app/src/main/res/font/`
- **State Management**: MVVM (`ViewModel` + `StateFlow` + `collectAsStateWithLifecycle`)
- **Local Storage**: Android `SharedPreferences` + `org.json` (no database or external serialization libraries)
- **Permissions / Network**: None — 100% offline, zero API keys, no cloud or AI services

## Project Structure

```text
app/src/main/java/com/forma/calculator/
├── MainActivity.kt                  # Single-activity edge-to-edge host synced with active theme
├── calculator/
│   ├── CalculatorModels.kt          # Operations, error enums, state, and history data models
│   ├── CalculatorEngine.kt          # Pure Kotlin BigDecimal state machine (decoupled from UI)
│   └── NumberFormatter.kt           # Grouping, trailing-zero stripping, and scientific formatting
├── data/
│   └── CalculatorStorage.kt         # Offline SharedPreferences persistence for history & theme
└── ui/
    ├── CalculatorViewModel.kt       # Coordinates engine actions, history, and theme state
    ├── CalculatorScreen.kt          # Adaptive compact/two-pane layout and top bar
    ├── components/
    │   ├── CalculatorDisplay.kt     # Auto-scaling display, expression line, preview, long-press copy
    │   ├── CalculatorKeypad.kt      # Rounded-rectangle 5×4 keypad with spring & haptic feedback
    │   └── HistoryPanel.kt          # Grouped history list, reuse, delete, and empty state
    └── theme/
        ├── Color.kt                 # Obsidian dark & alabaster light palettes with amber accent
        ├── Type.kt                  # Bundled font families with tabular numerals (`tnum`)
        ├── Shape.kt                 # Rounded corner tokens
        └── Theme.kt                 # Material 3 theme and extended keypad color tokens

app/src/test/java/com/forma/calculator/
├── CalculatorEngineTest.kt          # 20 unit tests covering arithmetic and edge cases
├── ExampleRobolectricTest.kt        # Context / string resource test
└── ExampleUnitTest.kt               # Basic sanity test
```

## Requirements

- **Android Studio** (supporting AGP `9.1.1` / Gradle `9.3.1` / `compileSdk 37`)
- **JDK 11+** (or Android Studio's bundled JetBrains Runtime)
- **Android SDK 37** (`minSdk 24`, `targetSdk 37`)

## Building Locally

### Android Studio
1. Open the repository root folder in Android Studio.
2. Let Gradle sync using the included wrapper (`gradle/wrapper/gradle-wrapper.properties`).
3. Select the **app** configuration and run on a device or emulator.

### Command Line

**Windows (PowerShell / Command Prompt):**
```bat
gradlew.bat :app:assembleDebug
gradlew.bat :app:testDebugUnitTest
```

**macOS / Linux:**
```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

## Signing Configuration

Signing credentials and keystore files are **never** committed to Git (excluded in `.gitignore`).

### Debug Builds
The `debugConfig` signing configuration points to `${rootDir}/debug.keystore` with the standard Android debug credentials (`android` / `androiddebugkey`).

Because `debug.keystore` is excluded from Git, after a fresh clone you can generate a local debug keystore once (or copy your existing `~/.android/debug.keystore`) if the file is not already present:

```bash
keytool -genkeypair -v \
  -keystore debug.keystore \
  -storepass android \
  -alias androiddebugkey \
  -keypass android \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"
```

On Windows, run the same `keytool` command from PowerShell or Command Prompt (using `^` or putting it on a single line).

### Release Builds
The `release` signing configuration reads credentials strictly from environment variables so private keys remain outside version control:

| Variable | Description |
| :--- | :--- |
| `KEYSTORE_PATH` | Absolute or relative path to your `.jks` / `.keystore` upload key (defaults to `${rootDir}/my-upload-key.jks`) |
| `STORE_PASSWORD` | Password for the release keystore |
| `KEY_PASSWORD` | Password for the `upload` key alias |

Example (macOS / Linux):
```bash
export KEYSTORE_PATH="/path/to/my-upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"
./gradlew :app:bundleRelease
```

Example (Windows PowerShell):
```powershell
$env:KEYSTORE_PATH="C:\path\to\my-upload-key.jks"
$env:STORE_PASSWORD="your-store-password"
$env:KEY_PASSWORD="your-key-password"
.\gradlew.bat :app:bundleRelease
```

## Running Tests

Run all local JVM and Robolectric unit tests:

```bash
# macOS / Linux
./gradlew :app:testDebugUnitTest

# Windows
gradlew.bat :app:testDebugUnitTest
```

## Privacy

Forma Calculator operates completely offline. It declares no network, storage, camera, location, or runtime permissions and collects no telemetry or personal data.
