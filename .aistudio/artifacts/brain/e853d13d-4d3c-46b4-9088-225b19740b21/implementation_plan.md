# MYCalculator v1.2.0 — Codebase Audit & Implementation Plan

Upgrade the existing offline Android calculator into **MYCalculator v1.2.0** (`com.my.calculator`, display name **Calculator**) with a five-theme Light/Dark design system (10 combinations), Device/Light/Dark appearance settings, a redesigned Standard & Scientific calculator experience, memory and undo/redo controls, searchable calculation history, and hardened asynchronous local persistence—while preserving the existing MVVM architecture and offline-first privacy guarantees with zero new external dependencies.

## User Review & Critical Decisions

> [!IMPORTANT]
> The workspace currently on disk is **Forma Calculator** (`com.forma.calculator`, `v1.0`). Based on your confirmed answers, v1.2.0 will migrate the project identity to **`com.my.calculator`** with display name **`Calculator`** and version **`1.2.0` (`versionCode = 2`)**. Existing saved preference keys will be migrated automatically when upgrading so prior history is preserved.

- **Confirmed — Identity**: Migrate namespace, application ID, package declarations, and launcher label to `com.my.calculator` / **Calculator**.
- **Confirmed — Scope**: Full v1.2.0 release including 5 themes (10 Light/Dark variants), Device/Light/Dark appearance settings, redesigned home screen, Scientific mode with precedence-aware parser, enhanced searchable history, memory (`MC`/`MR`/`M+`/`M−`), undo/redo, copy/paste, formatting/feedback settings, keyboard input, and state persistence.
- **Confirmed — Persistence**: Harden existing `SharedPreferences` + `org.json` storage with asynchronous `Dispatchers.IO` execution, schema versioning, corruption resilience, and a repository interface (no Room/DataStore dependency added).
- **Recommended Default — Font Bundling**: Bundle lightweight static Google Fonts (`JetBrains Mono` for Dithering/Nothing/numeric clarity, `Space Grotesk` for geometric headings, and `Inter` or existing `Plus Jakarta Sans` for UI copy) locally via `font-util` so all 5 themes have distinct typographic character while remaining 100% offline.
- **Recommended Default — Icon Assets & Build Compatibility**: Keep `signingConfigs` untouched for build compatibility, keep `compileSdk 37` / `minSdk 24` / `targetSdk 37` / AGP `9.1.1` / Kotlin `2.4.21`, and add zero new third-party libraries.

---

## 1. Existing Codebase Audit

### 1.1 Existing Features Already Present
- Single-activity Jetpack Compose + Material 3 app with edge-to-edge inset handling.
- Pure Kotlin `BigDecimal` calculator engine supporting `+`, `−`, `×`, `÷`, decimal input guard, context-aware `%`, sign toggle `±`, `AC`, smart backspace, chained immediate evaluation, repeated `=`, live preview, thousands grouping, scientific notation for extreme values, and division-by-zero / overflow error states.
- Offline local storage saving up to 100 history entries and a binary dark/light toggle.
- Reactive MVVM state via `ViewModel` + `StateFlow` + `collectAsStateWithLifecycle`.
- Adaptive portrait modal bottom sheet / wide two-pane landscape layout with `Today` / `Earlier` history grouping, tap-to-reuse result, per-item delete, clear-all confirmation dialog, and long-press copy on the main display.
- 22 passing automated tests (20 engine unit tests, 1 Robolectric context test, 1 basic unit test).

### 1.2 Bugs & Architectural Weaknesses Identified

> [!WARNING]
> Several concrete issues were found during the full code inspection and should be fixed as part of v1.2.0:

- **Main-thread I/O & CAS retry side effects**: Storage reads run synchronously during `ViewModel` initialization, and storage writes execute directly *inside* `MutableStateFlow.update { ... }`, which can retry under contention and block the UI thread.
- **Untestable ViewModel coupling**: The `ViewModel` depends directly on Android-bound storage rather than a repository interface, preventing fast JVM unit testing of state, history, memory, and settings flows.
- **Silent history loss & missing schema versioning**: JSON deserialization swallows all exceptions and returns an empty list with no schema version or per-entry recovery. Duplicate `MAX_HISTORY_ITEMS` / `MAX_HISTORY_ENTRIES` constants live in two layers.
- **Engine edge-case bugs**:
  - Toggling sign (`±`) or pressing `%` right after an operator mutates the held left operand instead of applying cleanly to a second operand.
  - Expression formatting rounds operands to 12 digits in history/expression labels even when internal computation holds 34 digits.
  - Duplicate arithmetic logic exists between evaluation and live preview calculation.
  - Negative-zero formatting contains redundant branching and hardcodes `Locale.US` separators.
  - Pressing operators or `%` during an error state is silently ignored rather than offering predictable recovery.
- **No process-death state restoration**: Active input, expression, pending operator, and memory register live only in memory; only history and theme survive process death.
- **Binary theme limitation**: Appearance only stores `isDarkTheme: Boolean` with no `Device` (follow system) mode, and the app uses a single static theme with no user-configurable typography/surface options.
- **UI & polish defects**:
  - Clipboard label hardcodes the old app name instead of reading from string resources.
  - Compact history bottom sheet uses a fixed `520.dp` height, risking clipping in split-screen or short viewports.
  - Relative `Today` / `Earlier` history grouping caches only on entry list changes, so headers can grow stale across midnight.
  - Per-digit vertical slide animation on the primary display causes slight visual jitter during rapid entry.
  - History lacks search, per-item copy, expression reuse, and delete-undo feedback.
  - No hardware keyboard shortcuts, sound feedback option, or user-configurable decimal precision / grouping / haptic settings.
  - Unused string resources remain in `strings.xml`, and `material-icons-extended` is relatively heavy for only a handful of icons.

### 1.3 Compatibility & Dependency Assessment
- **Dependencies Added**: **None** (0 new external libraries). Optional bundled static fonts only (zero runtime network calls).
- **Dependencies Reviewed**: Existing Compose BOM (`2026.06.01`), Material 3, Lifecycle, Coroutines, JUnit, and Robolectric versions are mutually compatible with AGP `9.1.1` / Kotlin `2.4.21` / `minSdk 24` / `targetSdk 37`.
- **Android Compatibility Notes**:
  - *Dynamic Color (Pixel theme)*: Guarded behind Android 12+ (`SDK_INT >= 31`) with a curated Material You tonal fallback on API 24–30.
  - *Glass Theme*: Uses layered translucent surfaces, radial/linear ambient washes, hairline borders, and soft tonal elevation rather than heavy `RenderEffect` blur, keeping smooth 60–120 Hz performance across API 24–37 without GPU artifacts.
  - *Sound Effects*: Uses platform `AudioManager` / `View.playSoundEffect(SoundEffectConstants.CLICK)` so zero audio assets or permissions are needed.
  - *Edge-to-Edge & System Bars*: Syncs status/navigation bar icon brightness smoothly with the *resolved* Light/Dark theme (including live `Device` mode switches).
  - *Release Minification*: Keep `isMinifyEnabled = false` unless explicitly validated with ProGuard rules, or verify R8 rules thoroughly during the quality audit.
  - *Existing Data Migration*: Migrating from `com.forma.calculator` to `com.my.calculator` as an Android `applicationId` creates a distinct app install on a device (Android treats different IDs as separate apps), while the storage layer will still include backward-compatible schema migration for upgraded `forma_calculator_prefs` data inside the same sandbox.

---

## 2. Five-Theme Design System & User Experience

### 2.1 Five Themes × Light & Dark (10 Total Variants)

| Theme | Aesthetic Direction | Surface & Decoration Signature | Accent & Contrast | Typography |
| :--- | :--- | :--- | :--- | :--- |
| **Dithering** | Monochrome halftone / Komi-store editorial pixel texture | Subtle Bayer/halftone dot-pattern canvas overlays on background and function tiles, crisp square-leaning borders | Pure monochrome ink & paper; inverted high-contrast `=` key | Crisp geometric mono (`JetBrains Mono` / tabular) |
| **Glass** | Modern layered glassmorphism | Soft ambient gradient backdrop, semi-translucent tinted key cards, inner specular top-edge hairlines, delicate shadows | Cool ice-indigo / cyan-tinted luminous accent with dark/light safe text | Clean contemporary sans (`Plus Jakarta Sans` + tabular numerals) |
| **Nothing** | Nothing Phone industrial minimalism | Stark OLED black / crisp off-white canvas, subtle dot-matrix header/grid accents, pill & circular key geometry | Restrained signature red (`#D71921`) strictly for `=`, active dot, and alerts | Geometric dot/mono feel (`Space Grotesk` + `JetBrains Mono`) |
| **Pixel** | Google Pixel & Material You | Expressive generously rounded pills/containers, harmonious tonal surface containers, live Android 12+ wallpaper dynamic color option | System dynamic primary on API 31+ (or warm sage-blue tonal fallback) | Friendly geometric sans (`Plus Jakarta Sans` + `Space Grotesk`) |
| **Minimal** | Distraction-free precision utility | Flat calm surfaces, generous breathing room, razor-thin dividers, zero visual noise | Muted warm amber accent (preserving current visual restraint) | Balanced `Space Grotesk` display + `Plus Jakarta Sans` labels |

Every component—display, keypad, memory bar, dialogs, bottom sheets, history cards, settings screen, snackbars, and system bars—consumes semantic tokens strictly from the central theme system with zero hardcoded hex colors inside UI screens.

### 2.2 Key User Flows & Layout

- **Home Screen (Standard & Scientific)**:
  - Compact top bar showing brand/mode pill (`STD` / `SCI`), subtle `DEG`/`RAD` toggle chip (visible in Scientific mode or quick tap), active memory indicator (`M`), **History**, and **Settings**.
  - Auto-scaling display with horizontally scrollable expression line above, bold distinct current-input/result readout (subtle visual weight/color cue distinguishing live input from evaluated result), live preview, and quick action affordances (**Copy**, **Paste**, **Undo**, **Redo**).
  - **Standard Mode**: Clean one-handed 5×4 rounded keypad (`AC`/`C`, `()`, `%`, `÷` | `7 8 9 ×` | `4 5 6 −` | `1 2 3 +` | `0 . ⌫ =`) plus subtle toggleable/slim memory strip (`MC MR M+ M−`) and long-press shortcuts (long-press `⌫` clears all, long-press `0` toggles `±`, long-press result copies raw/formatted value).
  - **Scientific Mode**: Expands smoothly to a smartphone-friendly ergonomic scientific key matrix above the main keypad (`2nd`/`INV`, `DEG`/`RAD`, `sin`/`sin⁻¹`, `cos`/`cos⁻¹`, `tan`/`tan⁻¹`, `log`, `ln`, `√`, `∛`, `x²`, `xʸ`, `1/x`, `n!`, `π`, `e`, `|x|`, `(`, `)`, `±`, `MC`, `MR`, `M+`, `M−`)—auto-arranged with balanced side-by-side layout in landscape.
- **Appearance & Preferences Settings**:
  - Dedicated modal sheet or full adaptive sub-screen organized into four clear sections:
    1. **Appearance**: 3-way segmented selector (`Device` / `Light` / `Dark`, defaulting to **`Device`** on fresh install and reacting live to OS changes), horizontal/grid picker of the **5 themes** with live miniature swatch previews and active checkmark, and optional **Dynamic Color** toggle for Pixel theme on Android 12+.
    2. **Calculator**: Angle unit (`DEG` / `RAD`), decimal precision (`Auto`, `2`, `4`, `6`, `8`, `10`, `12`), thousands separator toggle, and copy format option (formatted vs. raw).
    3. **Feedback**: Haptic feedback toggle and click sound feedback toggle.
    4. **History & About**: Entry count, clear history (with confirmation dialog), offline privacy statement, and `Version 1.2.0`.
- **Enhanced Calculation History**:
  - Live search bar filtering expressions and results in real time.
  - Chronological newest-to-oldest grouping (`Today`, `Yesterday`, `Earlier`) evaluated against the live current date so headers never go stale at midnight.
  - Each card shows expression, formatted result, date/time, quick **Copy**, **Use Result**, **Use Expression**, and **Delete** (with an **Undo** snackbar).
  - Empty states for both *no history yet* and *no search matches*, plus clear-all confirmation dialog.

### 2.3 Motion & Accessibility
- Calm, snappy button press compression (`spring`) with zero distracting jitter on rapid digit entry.
- Smooth `animateColorAsState` / crossfade when switching themes or appearance modes immediately without restarting the activity.
- Minimum `48.dp × 48.dp` touch targets on all keys, chips, icon buttons, and row actions; complete `contentDescription` semantics for TalkBack; WCAG-compliant text contrast across all 10 theme variants; full hardware keyboard shortcuts (`0–9`, `.`, `+ - * /`, `( )`, `%`, `Enter`/`=`, `Backspace`, `Escape`, `Ctrl+C`, `Ctrl+V`, `Ctrl+Z`, `Ctrl+Y`).

---

## 3. Key Architectural Decisions & Trade-Offs

- **Decision 1 — Expression Engine Extension (Preserve Existing, Add Precedence Parser)**
  - *Chosen Approach*: Keep the existing `BigDecimal`-backed standard state/formatter contracts and extend the calculation module with a pure-Kotlin expression tokenizer + shunting-yard / AST evaluator supporting parentheses, implicit multiplication, operator precedence, constants (`π`, `e`), scientific functions, inverse trig (`DEG`/`RAD`), and guarded factorial/roots/logs.
  - *Why*: Satisfies both exact standard decimal math (`0.1 + 0.2 = 0.3`) and true scientific operator precedence (`2 + 3 × 4 = 14`, `sin(30°) = 0.5`) without throwing away tested engine code.
  - *Alternatives Considered*: Keeping immediate-execution-only logic fails scientific precedence requirements; pulling in an external math parser library violates the zero-unnecessary-dependencies goal.
- **Decision 2 — Hardened Offline `SharedPreferences` + Repository Abstraction**
  - *Chosen Approach*: Define a pure-Kotlin `CalculatorRepository` interface implemented by the hardened `SharedPreferences` storage class using `Dispatchers.IO` coroutines, `schemaVersion = 2`, per-entry resilient JSON parsing, and atomic debounced writes outside `MutableStateFlow.update`.
  - *Why*: Zero new dependencies, fast cold start, safe migration of existing records, and full JVM unit-testability of the `ViewModel`.
- **Decision 3 — Unified Design-Token Architecture (5 Themes × 2 Modes)**
  - *Chosen Approach*: One central theme specification mapping `(ThemeId, isDark, dynamicColor)` to Material 3 `ColorScheme`, `Typography`, `Shapes`, extended keypad/history/dialog tokens, and optional lightweight `Canvas` surface decoration (halftone dots for Dithering, matrix ticks for Nothing, translucent highlights for Glass).
  - *Why*: Guarantees zero bypassed hardcoded colors and makes every future theme trivial to maintain.
- **Decision 4 — Undo / Redo Snapshot Stack & Memory Register**
  - *Chosen Approach*: Bounded immutable input/expression snapshot stack (e.g., 50 steps) inside the `ViewModel` / engine session and a `BigDecimal` memory register (`MC`, `MR`, `M+`, `M−`), both serialized with active calculator state so temporary app closes restore seamlessly.

---

## 4. Technical Architecture & Data Strategy

### 4.1 System & Data Flow Diagram

```text
┌───────────────────────────────────────────────────────────────────────────┐
│                         MainActivity (Single Activity)                    │
│  Edge-to-Edge · System Bar Contrast Sync · Hardware KeyEvent Dispatch     │
└─────────────────────────────────────┬─────────────────────────────────────┘
                                      │ observes StateFlow
                                      ▼
┌───────────────────────────────────────────────────────────────────────────┐
│                      CalculatorThemeProvider (Central)                    │
│   (ThemeId × AppearanceMode[Device|Light|Dark] × DynamicColor)            │
│   Dithering · Glass · Nothing · Pixel · Minimal  (10 variants)            │
│   ColorScheme · Typography · Shapes · ExtendedTokens · SurfaceDecorators  │
└─────────────────────────────────────┬─────────────────────────────────────┘
                                      │
                                      ▼
┌───────────────────────────────────────────────────────────────────────────┐
│                          UI Layer (Jetpack Compose)                       │
│  ┌──────────────────────┐  ┌──────────────────┐  ┌─────────────────────┐  │
│  │  CalculatorScreen    │  │  HistoryPanel    │  │  SettingsSheet /    │  │
│  │  · Top Bar & Badges  │  │  · Live Search   │  │  Screen             │  │
│  │  · Display & Actions │  │  · Date Groups   │  │  · 5 Theme Previews │  │
│  │  · Std / Sci Keypad  │  │  · Reuse / Copy  │  │  · Appearance Mode  │  │
│  │  · Memory Strip      │  │  · Delete + Undo │  │  · Format/Precision │  │
│  │  · Adaptive 2-Pane   │  │  · Empty States  │  │  · Haptic / Sound   │  │
│  └──────────────────────┘  └──────────────────┘  └─────────────────────┘  │
└─────────────────────────────────────┬─────────────────────────────────────┘
                                      │ intents / events
                                      ▼
┌───────────────────────────────────────────────────────────────────────────┐
│                      CalculatorViewModel (MVVM)                           │
│  UI StateFlow · Undo/Redo Stack · Memory Register · Feedback Dispatcher   │
│  Filter/Search Flow · Delete-Undo Buffer · Debounced Async Saves          │
└───────────────────┬───────────────────────────────────────┬───────────────┘
                    │ pure Kotlin calls                     │ Dispatchers.IO
                    ▼                                       ▼
┌───────────────────────────────────────┐ ┌─────────────────────────────────┐
│     Calculation Engine (Pure Kotlin)  │ │   CalculatorRepository (Iface)  │
│  · Legacy Standard ops (preserved)    │ │   Hardened SharedPreferences    │
│  · Expression Tokenizer & Parser      │ │   · Schema v2 + v1 Migration    │
│  · Scientific Math (DEG/RAD, BigDec)  │ │   · Per-Entry Fault Tolerance   │
│  · Customizable NumberFormatter       │ │   · Saved Active Session State  │
└───────────────────────────────────────┘ └─────────────────────────────────┘
```

### 4.2 Planned Module Changes (High-Level)
- **Modified Modules**:
  - Build/Manifest/Resources: Migrate `namespace`, `applicationId`, package folders, theme name, and launcher label to `com.my.calculator` / **Calculator**; bump `versionCode = 2`, `versionName = "1.2.0"`; organize and clean unused strings; keep `signingConfigs` intact.
  - Calculation Layer: Extend models with scientific operations, angle mode, memory state, undo/redo snapshots, formatting options, and calculator mode (`STANDARD` / `SCIENTIFIC`); extend engine and formatter while fixing all identified operand/precision/error-state bugs and removing duplicated preview math.
  - Persistence Layer: Refactor storage behind a repository interface with `Dispatchers.IO` execution, schema versioning (`v2`), backward-compatible key migration, fault-tolerant JSON parsing, and persisted preferences + active session state.
  - ViewModel & MainActivity: Decouple from Android `Context`, remove I/O from `StateFlow.update`, wire settings/history search/undo-delete/memory/copy-paste/keyboard events, sync system bars to resolved appearance mode (supporting live `Device` mode switches), and dispatch optional haptic/click-sound feedback.
  - Theme & UI Components: Expand theme system into the 5-theme × Light/Dark architecture; enhance display (copy/paste, undo/redo, reduced digit jitter, active input vs. result distinction); expand keypad (parentheses, scientific keys, `2nd`/`INV`, memory strip, long-press shortcuts, responsive landscape layout); upgrade history (search, copy, reuse expression or result, midnight-safe date grouping, delete-undo, flexible height).
- **New Conceptual Modules**:
  - Scientific expression parser & math evaluator module (pure Kotlin, zero Android imports).
  - Theme catalog, palette definitions, and lightweight decorative surface modifiers (halftone dots, dot-matrix accents, glass highlights).
  - Appearance & Preferences Settings UI with live miniature theme preview cards.
  - Repository interface + in-memory fake for comprehensive JVM unit testing.
  - Expanded unit test suites covering scientific math & precedence, number formatting preferences, memory/undo/redo, repository schema migration & corruption recovery, and ViewModel state transitions.

### 4.3 Interactive State Mapping
- **Theme / Appearance Switch**: Updates `ThemePreferences` -> immediately resolves `isDark = when (mode) { DEVICE -> isSystemInDarkTheme(); LIGHT -> false; DARK -> true }` -> swaps tokens + system bar icons live without restart -> saves asynchronously on `Dispatchers.IO`.
- **Standard & Scientific Entry**: Keypress or hardware `KeyEvent` -> validates token (preventing duplicate decimals or accidental repeated binary operators) -> pushes snapshot to Undo stack (clears Redo) -> evaluates live preview via unified evaluator -> updates display -> debounced session save.
- **Evaluate (`=`)**: Evaluates full expression with precedence -> handles domain/divide-by-zero/overflow safely with clear error banner -> stores completed entry in history (newest first, capped at 100) -> marks result state distinctly -> persists history asynchronously.
- **History Search / Actions**: Query filters entries in memory cleanly -> tap result or expression loads cleanly into engine -> copy writes raw or formatted string to clipboard with snackbar -> delete removes entry with temporary **Undo** snackbar restoring original position if tapped.
- **Memory Actions**: `M+` / `M−` add/subtract the current evaluated value (or previewed result); `MR` inserts memory value into expression/input; `MC` clears memory to zero and hides the `M` indicator badge.

---

## 5. Verification & Quality Audit Plan

1. **Automated Unit Tests**: Expand and run all unit tests covering Standard arithmetic, Scientific functions (`sin`/`cos`/`tan`/`asin`/`acos`/`atan` in both `DEG` and `RAD`, `log`, `ln`, `√`, `∛`, `x²`, `xʸ`, `1/x`, `n!`, `π`, `e`, `|x|`), operator precedence & implicit multiplication, invalid domain/divide-by-zero/overflow edge cases, percentage/sign/backspace fixes, formatting options, memory operations, undo/redo, schema migration & corrupt JSON resilience, and ViewModel flows.
2. **Manual / Static Audit Checklist**:
   - All 5 themes × Light & Dark (10 combinations) verified for contrast, zero hardcoded bypassed colors, and visual fidelity across display, keypad, dialogs, history, and settings.
   - `Device` mode defaults on fresh install and follows live system changes; `Light` and `Dark` lock explicitly; all preferences and history persist across restarts.
   - Accessibility (`48.dp` minimum touch targets, TalkBack labels), responsive portrait/landscape/split-screen layouts, zero unnecessary permissions or dependencies.
   - Full Gradle debug build (`compile_applet`) and unit test suite execution reported with exact actual pass/fail counts and known limitations (including no direct emulator/ADB access in this environment).
