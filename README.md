# TeXRead

**Offline-first Android LaTeX document reader and personal study vault engineered for long, zero-eyestrain reading sessions on smartphones.**

![Android Min SDK 26](https://img.shields.io/badge/Android-API%2026%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Offline First](https://img.shields.io/badge/Execution-100%25%20Offline-0F3460)
![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)

---

## Overview

Desktop `.tex` documents—especially dense A4 multi-column exam sheets, lecture summaries, and engineering formula references—are notoriously painful to pinch-and-zoom as PDFs on a phone screen.

**TeXRead** treats raw `.tex` files as structured data. It strips desktop print constraints (`multicols*`, `geometry`, `\scriptsize`, `\linespread`, `\titlespacing`, etc.) and reflows the entire document into a clean, single-column, responsive mobile reading stream rendered **100% offline** with bundled **KaTeX** and local typography.

---

## Key Features

### 1. 100% Offline Math & Mobile Reflow Engine (`LatexReflowParser`)
- **Bundled KaTeX Engine:** `katex.min.css`, `katex.min.js`, `auto-render.min.js`, and all 20 WOFF2 math fonts are packaged directly inside `app/src/main/assets/katex/`. Network loading is explicitly disabled in the reader `WebView` (`blockNetworkLoads = true`).
- **Print-Constraint Stripping:** Automatically removes desktop print macros (`\documentclass`, `\geometry`, `\begin{multicols*}{3}`, `\scriptsize`, `\linespread`, `\setlength`, `\titleformat`, `\titlespacing`, `\pagestyle`).
- **WCAG 2.1 Color Contrast Adaptation (`WcagColorAdapter`):** Extracts `\definecolor{...}{RGB|rgb|HTML|gray}{...}` declarations and dynamically lifts/softens foreground accents on dark and sepia themes so navy or crimson text stays crisp without astigmatism halation.
- **Header Banners & Callouts:** Converts `\colorbox{bg}{\parbox{...}{...}}` banners into responsive Material-style cards with right-aligned metadata chips.
- **Responsive Tables:** Parses `tabular`, `tabularx`, `longtable`, and `booktabs` (`\toprule`, `\midrule`, `\bottomrule`) into horizontally scrollable, striped HTML tables with sticky-clear headers so wide tables never trigger whole-page wobble.
- **Math Delimiter Protection:** Isolates inline (`$...$`, `\(...\)`) and display (`$$...$$`, `\[...\]`, `equation*`, `align*`, `gather*`) math prior to HTML escaping and wraps wide display formulas in localized horizontal-scroll containers.

### 2. Ergonomic Eye-Care Reading Themes & Live Typography
- **5 Curated Eye-Care Themes:**
  1. **Paper Daylight** (`#FAF9F6` / `#1C1E21` / `#0F3460`)
  2. **Warm Sepia** (`#F4ECD8` / `#2B2118` / `#8C2D19`)
  3. **Sage Eye-Rest** (`#EBF1EC` / `#1B2620` / `#2D5A43`)
  4. **Charcoal Night** (`#16181D` / `#D5D9E2` low-halation dark mode)
  5. **AMOLED Midnight** (`#000000` / `#C4C9D4` dark-room mode)
- **Live Typography Control Sheet (No DOM Reload):**
  - Font Size: `13sp – 24sp` (default `16.5sp`)
  - Line Spacing (Leading): `1.30x – 1.85x` (default `1.60x`)
  - Block & List Spacing: `Compact`, `Balanced`, `Relaxed`
  - Bundled Offline Typefaces: `Noto Sans`, `Noto Serif`, `Mono-Sans` (`JetBrains Mono`)
  - Horizontal Page Margins: `12dp`, `18dp`, `26dp`
- All preferences persist instantaneously via **Jetpack DataStore**.

### 3. Built-In Offline Study Vault & Seamless Reader
- **Room Database + Internal Vault Storage (`filesDir/vault/`):**
  - **Import `.tex` / `.ltx` / `.txt`** via Android's zero-permission Storage Access Framework (`OpenDocument`).
  - **Quick Paste Studio & In-App Source Editor:** Monospace editor with auto-suggested titles, folder assignment, live section/equation counters, and instant re-rendering.
  - **Organization:** Custom color-coded subject folders, favorites filter, full-text search across titles and equations, reading progress bars (`0–100%`), rename/move/delete, and `FileProvider` `.tex` export/share.
  - **Preloaded Starter Document:** Ships with a multi-section Mechanical Engineering LaTeX study sheet (`starter_dynamics.tex`) so every feature can be tested immediately after install.
- **Distraction-Free Navigation:**
  - Auto-hiding top/bottom reading bars on single tap (restored on tap or upward scroll).
  - Real-time highlighted **Table of Contents / Outline Drawer** synced to scroll position.
  - **In-Document Search** with match highlighting and Previous/Next stepping.
  - **Exact Scroll Position Memory** persisted per document in Room.

---

## Architecture & Project Structure

```text
app/src/main/
├── assets/
│   ├── fonts/                       # Bundled Noto Sans, Noto Serif, JetBrains Mono (.ttf)
│   ├── katex/                       # Offline KaTeX CSS, JS, auto-render, 20 WOFF2 fonts & reader_template.html
│   └── starter_dynamics.tex         # Preloaded Mechanical Engineering LaTeX sheet
└── java/com/example/
    ├── MainActivity.kt              # Edge-to-edge host, SAF import, FileProvider export
    ├── data/
    │   ├── local/                   # Room VaultDatabase, VaultDao, VaultEntities
    │   ├── prefs/                   # Jetpack DataStore ReaderPreferences
    │   └── repository/              # VaultRepository (filesDir/vault/ + Room + seeding)
    ├── domain/parser/
    │   ├── LatexReflowParser.kt     # Mobile-first LaTeX-to-HTML reflow parser
    │   └── WcagColorAdapter.kt      # WCAG 2.1 contrast & theme color adapter
    └── ui/
        ├── TexReadViewModel.kt      # MVVM state & debounced scroll persistence
        ├── editor/PasteTexSheet.kt  # Quick Paste Studio & raw .tex source editor
        ├── reader/                  # ReaderScreen (WebView + JS bridge) & TypographyControlSheet
        ├── theme/                   # ReadingThemes, Theme, Type, Color
        └── vault/                   # VaultScreen & VaultDialogs
```

---

## Verified Build Toolchain

| Component | Version |
| :--- | :--- |
| **JDK** | Temurin 21 (JDK 17+ required by AGP 9 / Gradle 9) |
| **Gradle Wrapper** | `9.3.1` |
| **Android Gradle Plugin (AGP)** | `9.1.1` |
| **Kotlin** | `2.4.21` |
| **KSP** | `2.3.14` |
| **Compile SDK** | `36.1` (`compileSdk { version = release(36) { minorApiLevel = 1 } }`) |
| **Target SDK / Min SDK** | `targetSdk = 35` / `minSdk = 26` (Android 8.0+) |
| **Build Tools** | `36.0.0` |

---

## Local Development

### Prerequisites
- Android Studio (latest supporting AGP 9.1 / SDK 36.1) or JDK 21 + Android Command-Line Tools with `platforms;android-36.1` and `build-tools;36.0.0`.

### First-Time Debug Keystore Setup
`debug.keystore` is gitignored and reconstructed from the tracked `debug.keystore.base64`:

```bash
base64 -d debug.keystore.base64 > debug.keystore
```

### Run Unit Tests
```bash
./gradlew :app:testDebugUnitTest
```

### Build Debug APK
```bash
./gradlew :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

### Build Signed Release APK Locally
Generate a release keystore (once, store it safely outside the repository):

```bash
keytool -genkeypair -v \
  -keystore texread-release.jks \
  -storetype PKCS12 \
  -keyalg RSA -keysize 2048 \
  -validity 10000 \
  -alias upload
```

Then build with environment variables:

```bash
KEYSTORE_PATH=/path/to/texread-release.jks \
STORE_PASSWORD="your-store-password" \
KEY_PASSWORD="your-key-password" \
./gradlew :app:assembleRelease --no-configuration-cache
# Output: app/build/outputs/apk/release/app-release.apk
```

---

## Publishing Releases via GitHub Actions

This repository includes `.github/workflows/android-ci-release.yml`, which automatically runs unit tests, builds both Debug and Release APKs on `ubuntu-latest` (JDK 21 + Android SDK `36.1` + Build Tools `36.0.0`), computes `SHA256SUMS.txt`, and publishes a GitHub Release.

### 1. Configure Persistent Release Signing Secrets (Recommended)
To allow users to install future APK updates over existing installs without uninstalling, configure three repository secrets under **Settings → Secrets and variables → Actions → New repository secret**:

1. Encode your release keystore (`alias: upload`) as a single-line base64 string:
   ```bash
   base64 -w 0 texread-release.jks
   # macOS: base64 -i texread-release.jks | tr -d '\n'
   ```
2. Add these secrets in GitHub:

| Secret Name | Value |
| :--- | :--- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded `.jks` keystore file (must contain key alias `upload`) |
| `RELEASE_STORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_PASSWORD` | Key password for alias `upload` |

> **Zero-config fallback:** If those secrets are not configured yet, the workflow automatically signs the release APK with a fresh ephemeral 2048-bit RSA key so CI never fails out of the box. Add the secrets before publishing production releases so upgrade signatures stay consistent.

### 2. Cut a GitHub Release
**Option A — Push a version tag (recommended):**
```bash
git tag v1.0.0
git push origin v1.0.0
```
GitHub Actions will run tests, assemble `TeXRead-v1.0.0-release.apk`, `TeXRead-v1.0.0-debug.apk`, and `SHA256SUMS.txt`, and automatically create the **TeXRead v1.0.0** GitHub Release with generated release notes.

**Option B — Manual one-click dispatch:**
Go to **Actions → Android CI & Release → Run workflow**, optionally check **Publish a GitHub Release**, enter a tag such as `v1.0.0`, and click **Run workflow**.

---

## Privacy & Offline Guarantee

- **Zero internet permissions** are declared in `AndroidManifest.xml`.
- **Zero telemetry, analytics, or cloud accounts.** All `.tex` files live solely inside the app's private internal storage (`filesDir/vault/`) and local Room SQLite database.
- The embedded `WebView` explicitly blocks network loads (`blockNetworkLoads = true`) and scopes file access strictly to bundled app assets.

---

## Third-Party Licenses & Credits

- **[KaTeX](https://katex.org/)** — MIT License (bundled offline in `app/src/main/assets/katex/`)
- **[Noto Sans & Noto Serif](https://fonts.google.com/noto)** — SIL Open Font License 1.1
- **[JetBrains Mono](https://www.jetbrains.com/lp/mono/)** — SIL Open Font License 1.1

---

## License

Released under the [MIT License](LICENSE).
