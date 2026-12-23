# <img src="docs/icon.png" width="38" align="absmiddle" alt="OpenScaleApp Icon" /> OpenScaleApp

[![GitHub Release](https://img.shields.io/github/v/release/shlyahten/OpenScaleApp?color=0284c7)](https://github.com/shlyahten/OpenScaleApp/releases/latest)
[![Download APK](https://img.shields.io/badge/Download-APK%20(v2.1.2)-16a34a?logo=android)](https://github.com/shlyahten/OpenScaleApp/releases/download/v2.1.2/OpenScaleApp-v2.1.2.apk)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)

**OpenScaleApp** is a modern, privacy-first, open-source Android application for Bluetooth Low Energy (BLE) smart body fat scales powered by the **Chipsea / OKOK protocol**.

📥 **[Download Latest APK (v2.1.2)](https://github.com/shlyahten/OpenScaleApp/releases/download/v2.1.2/OpenScaleApp-v2.1.2.apk)**

---

## 📱 Screenshots

### Light Mode
<div align="center">

| 1. Ready to Weigh | 2. Active Scanning | 3. Locked Metrics & Highlights | 4. History & Search | 5. Profile & Settings |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/01_dashboard_ready.png" width="180" alt="Ready to Weigh" /> | <img src="docs/screenshots/02_dashboard_scanning.png" width="180" alt="Active Scanning" /> | <img src="docs/screenshots/03_dashboard_metrics.png" width="180" alt="Locked Metrics" /> | <img src="docs/screenshots/04_history_screen.png" width="180" alt="History Screen" /> | <img src="docs/screenshots/05_settings_profile.png" width="180" alt="Profile and Settings" /> |

</div>

### Dark Mode
<div align="center">

| 6. Dashboard (Dark) | 7. Measurement Details (Dark) | 8. Appearance & Settings (Dark) |
|:---:|:---:|:---:|
| <img src="docs/screenshots/06_dark_dashboard.png" width="220" alt="Dashboard Dark" /> | <img src="docs/screenshots/07_dark_record_detail.png" width="220" alt="Measurement Details Dark" /> | <img src="docs/screenshots/08_dark_settings.png" width="220" alt="Settings Dark" /> |

</div>

---

## 🌟 Key Features

* **⚡ Smart 1-Tap Weigh-In**:
  * On-demand 30-second Bluetooth scanning with visual countdown progress.
  * **Automatic scan termination**: stops scanning immediately when the weight stabilizes and bioimpedance is acquired (or 2.5s fallback for non-conductive footwear), drastically reducing battery drain.
* **🧬 17 Full Body Composition Metrics**:
  * **Primary**: Body Mass Index (BMI), Obesity Degree
  * **Fat Tissue**: Body Fat %, Fat Mass (kg), Visceral Fat Index, Weight Without Fat / Lean Mass (kg)
  * **Muscle & Bone**: Skeletal Muscle %, Skeletal Muscle Mass (kg), Muscle %, Muscle Mass (kg), Bone Mass (kg)
  * **Hydration & Metabolism**: Body Water %, Water Mass (kg), Protein %, Basal Metabolic Rate (BMR in kcal), Metabolic Body Age
  * **Bioimpedance**: Contact detection & alternating resistance (Impedance $Z$ in $\Omega$)
* **📈 History & Record Browsing**:
  * Automatically archives completed weigh-ins with precise timestamp.
  * Click any historical weigh-in to display all 17 metrics from that session on the main dashboard.
  * Individual record deletion and bulk history clear with confirmation.
* **🎨 Material Design 3 Expressive & Dynamic Color**:
  * Built with `MaterialExpressiveTheme` + `MotionScheme.expressive()`, asymmetric & grouped shapes, tabular numerals (`tnum`), `ContainedLoadingIndicator`, `LinearWavyProgressIndicator`, and `HorizontalUncontainedCarousel`.
  * Supports **Dynamic Color (Material You)** on Android 12+ plus custom **Light**, **Dark**, and **System** themes with high-contrast status pills.
* **🌐 Bilingual Support (English & Russian)**:
  * Default English strings (`values/strings.xml`) and full Russian translation (`values-ru/strings.xml`).
  * In-app runtime language switcher (System / English / Русский).
* **🔒 Privacy & Offline First**:
  * No external servers, no analytics, no ads, no cloud accounts.
  * All BLE parsing and bioelectrical impedance formulas run 100% locally on your device.

---

## 🛠️ Architecture & Tech Stack

* **UI**: 100% [Jetpack Compose](https://developer.android.com/jetpack/compose) with **Material Design 3 Expressive** (`compose-bom:2026.11.01`, `material3:1.5.0`)
* **Language**: [Kotlin](https://kotlinlang.org/) `2.3.20` (JVM 17), AGP `9.1.0`, Gradle `9.3.1`
* **Architecture**: Clean Architecture + MVVM / UDF
  * `domain`: Pure `@Immutable` models, repository interfaces, `BodyCompositionCalculator` & `CalculateWeightDeltaUseCase`
  * `data`: `ChipseaScaleParser`, `BleScaleScanner` (typed `BleScanError`), `kotlinx.serialization` DTOs, and **Jetpack DataStore** repositories with automatic `SharedPreferencesMigration` from v1.0
  * `di`: **Hilt** (`2.61` + KSP `2.3.6`) singleton modules & `@ApplicationScope`
  * `ui`: Type-safe `@Serializable` **Navigation Compose** (`2.10.2`), `SharedTransitionLayout`, `Dashboard`, `History`, `RecordDetail`, and `Settings` screens
* **Asynchronous & State**: Kotlin Coroutines, `StateFlow`, `collectAsStateWithLifecycle()`, `kotlinx.collections.immutable`
* **Testing**: 43 JUnit unit tests (BLE parser, peer-reviewed BIA body composition equations, normal ranges & conservation invariants, DataStore/JSON v1.0 migration, weight delta, Dashboard & Settings ViewModels) + Compose UI test.

---

## 🧮 Body Composition Algorithms

Starting in **v2.1.0**, OpenScaleApp replaces proprietary Chipsea/OKOK polynomials and hardcoded status labels with **peer-reviewed 50 kHz BIA equations**, 4-compartment conservation bounds, and dynamic sex-/age-adjusted clinical thresholds:

* **Standard Weight & BMI**: WHO adult midpoint `BMI = 22.0 kg/m²` (WHO 2000; Peterson et al. 2016)
* **Fat-Free Mass (FFM), Body Fat % & TBW**: **Sun et al. (2003)** 4C-calibrated equations with standing foot-to-foot → wrist-ankle geometry calibration (`R_eff = clamp(0.80·Z, 250, min(1100, 6.5·H)) Ω`), `FM + FFM = W` conservation, **Gallagher et al. (2000)** & **McCarthy et al. (2006)** BF% thresholds, and **Watson et al. (1980)** / **Chumlea et al. (2001)** TBW% norms
* **Skeletal Muscle Mass (SMM)**: **Janssen et al. (2000)** MRI-validated equation bounded to `[0, SLM]`; NHANES III sarcopenia cutoffs (**Janssen et al. 2002**)
* **Bone Mineral Content (BMC), Soft Lean Mass (SLM) & Protein %**: 4C molecular model (**Wang et al. 1999**; **Brožek et al. 1963**; **Heymsfield et al. 2015**): `BMC = 0.056·FFM`, `SLM = FFM − BMC`, `Protein = 0.932·FFM − TBW`, with height-normalized SLMI cutoffs (**Schutz et al. 2002**; **ESPEN Cederholm et al. 2015**)
* **Basal Metabolic Rate (BMR)**: **Katch-McArdle (1996) / Cunningham (1980)** evaluated against a ±10% band (**Frankenfield et al. 2005**) relative to **Mifflin-St Jeor (1990)** (`≥ 18 y`) or **Schofield / WHO (1985)** (`10–17 y`)
* **Derived Proxies (`visceralFat`, `bodyAge`)**: Documented screening/translational proxies calculated for adults (`≥ 18 y`) only and returned as `null` below 18 years

> **Note:** Chipsea/OKOK scales report 50 kHz foot-to-foot impedance magnitude `|Z|` without phase angle/reactance, while Sun et al. (2003) and Janssen et al. (2000) were calibrated on supine wrist-ankle measurements. Results are intended for personal trend tracking rather than clinical diagnosis.

📄 Full equations, threshold tables, invariants, limitations, and citations: **[docs/ALGORITHMS.md](docs/ALGORITHMS.md)**

---

## 📡 Protocol Details (Chipsea / OKOK BLE Scales)

Chipsea / OKOK BLE scales broadcast a **15-byte** measurement frame inside BLE Manufacturer Specific Data (AD type `0xFF`), either starting directly with protocol byte `0xC0` or preceded by a 2-byte Company ID (including cases where Android interprets `[0xC0, Sequence]` as a little-endian 16-bit Company ID):

| Byte Offset | Field | Description |
|---|---|---|
| `[0]` | Protocol ID | Fixed frame header `0xC0` |
| `[1]` | Sequence | Rolling measurement packet counter (`0..255`) |
| `[2..3]` | Weight | Raw 16-bit big-endian unsigned integer, scaled by precision flags (`1`, `/ 10`, or `/ 100`) |
| `[4..5]` | Impedance $Z$ | Raw 16-bit big-endian bioelectrical resistance divided by `10` in Ohms ($\Omega$, e.g., `0x1770` = `600.0 Ω`) |
| `[6..7]` | Product ID | 16-bit big-endian scale hardware/model identifier (e.g., `0x0A11`) |
| `[8]` | Properties / Flags | Bit `0`: stabilized (`1` = locked, `0` = measuring)<br>Bits `1..2`: decimal precision (`1` = `×1`, `2` = `/100`, else `/10`)<br>Bits `3..4`: unit (`0` = `kg`, `1` = `jin`, `2` = `lb`, `3` = `st`)<br>Bit `5`: device type (`1` = Body Fat Scale, `0` = Standard Scale) |
| `[9..14]` | MAC Address | 6-byte scale MAC address (falls back to `ScanResult.device.address` if all zeros) |

---

## 🚀 Building & Installing

### Prerequisites
* Android Studio Ladybug / Meerkat or Android SDK command-line tools
* JDK 17
* Android device running Android 7.0 (API 24) or higher with Bluetooth Low Energy support

### Build from Terminal
```bash
# Clone the repository
git clone https://github.com/shlyahten/OpenScaleApp.git
cd OpenScaleApp

# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Install on connected device via ADB
./gradlew installDebug
```

The compiled APK will be located at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## 📄 License

Licensed under the [Apache License, Version 2.0](LICENSE).
