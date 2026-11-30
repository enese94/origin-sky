<div align="center">
  <img src="docs/assets/origin-sky-logo.png" alt="Origin Sky Logo" width="120" />
  <h1>Origin Sky</h1>
  <p><strong>An OriginOS-inspired weather app with real GPU Liquid Glass, forked from <a href="https://github.com/breezy-weather/breezy-weather">Breezy Weather</a>.</strong></p>

  <p>
    <img alt="Android API 24+" src="https://img.shields.io/badge/Android-API%2024%2B-267FF8?style=flat-square" />
    <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.4-0080C0?style=flat-square" />
    <img alt="Jetpack Compose" src="https://img.shields.io/badge/UI-Jetpack%20Compose-1352DB?style=flat-square" />
    <a href="LICENSE"><img alt="License LGPL-3.0" src="https://img.shields.io/badge/License-LGPL--3.0-0D7A7A?style=flat-square" /></a>
  </p>
</div>

> **Fork Notice:** **Origin Sky** (`io.github.enese94.originsky`) is an independent, unofficial fork of [breezy-weather/breezy-weather](https://github.com/breezy-weather/breezy-weather). It is not affiliated with, endorsed by, or maintained by the upstream Breezy Weather project. Please report issues with Origin Sky to this fork's issue tracker rather than upstream.

---

## 📸 Screenshots

<div align="center">
  <img src="docs/screenshots/01-home.webp" alt="Home screen with Liquid Glass cards" width="210" />
  <img src="docs/screenshots/02-bento.webp" alt="Bento weather metric cards" width="210" />
  <img src="docs/screenshots/03-details.webp" alt="Conditions detail sheet" width="210" />
  <img src="docs/screenshots/04-radar.webp" alt="Multi-layer weather radar map" width="210" />
  <img src="docs/screenshots/05-settings.webp" alt="OriginOS grouped glass settings" width="210" />
</div>

---

## ✨ What's New in Origin Sky

Origin Sky preserves Breezy Weather's privacy-respecting weather engine and [50+ supported weather sources](docs/SOURCES.md) while rebuilding the presentation layer around an OriginOS 7 **Space System** aesthetic:

- **Real GPU Liquid Glass & Blur Modes**
  - Powered by [`io.github.kyant0:backdrop`](https://github.com/Kyant0/AndroidLiquidGlass) with three selectable surface modes: **Liquid Glass** (lens refraction, specular highlights, vibrancy), **Frosted Glass**, and **Simple Blur**.
  - Automatic graceful fallback for Android versions below API 31.
- **OriginOS Space System Visual Overhaul**
  - Full-bleed atmospheric sky canvas with volumetric day/night weather animations.
  - Native Compose pull-to-refresh gesture with an OriginOS pill indicator, unified Bento detail cards, fullscreen detail views, and glass bottom sheets.
  - Redesigned unified hourly forecast card (with 6-hour paging options) and scaled nowcast spline chart.
  - Unified settings, city list, search preview, Space System alerts, and animated splash screen.
- **Weather Radar & Visual Sharing**
  - Multi-layer weather radar map combining OpenStreetMap base tiles with RainViewer radar and nowcast frames.
  - Visual weather postcard sharing.
- **OriginOS Widget Suite & System Surfaces**
  - Dedicated OriginOS-style widgets (Sky Window, Clock + Weather, Clock + Hourly, Large, Multi-City, AQI, UV) alongside live wallpaper, notification, and quick tile styling.

---

## 🙏 Fork Attribution

Origin Sky is built on top of **[Breezy Weather](https://github.com/breezy-weather/breezy-weather)** (which itself builds on Geometric Weather).

All weather source integrations, background sync architecture, localization infrastructure, and core data models come from the upstream Breezy Weather contributors. Changes in this repository focus on the OriginOS UI/UX redesign, Liquid Glass rendering pipeline, radar map viewer, and Origin Sky branding (`app/src/res_fork`, `io.github.enese94.originsky`).

For upstream documentation on weather sources, background updates, and privacy principles, see:
- [Supported Weather Sources](docs/SOURCES.md)
- [Privacy Policy](PRIVACY.md)
- [Background Updates](docs/UPDATES.md)

---

## 🛠️ Building from Source

### Prerequisites

- **JDK 17** or newer
- **Android SDK** (`compileSdk 37`, `targetSdk 37`, `minSdk 24`)
- No proprietary API keys are hardcoded in this repository; both flavors compile cleanly out of the box.

### Product Flavors

Origin Sky keeps Breezy Weather's two-flavor split:

| Flavor | Description | Build Command (Linux/macOS) | Build Command (Windows) |
| :--- | :--- | :--- | :--- |
| `basic` | Standard build with all supported weather sources | `./gradlew assembleBasicDebug` | `.\gradlew.bat assembleBasicDebug` |
| `freenet` | Includes only sources hosted on FOSS networks | `./gradlew assembleFreenetDebug` | `.\gradlew.bat assembleFreenetDebug` |

To build release variants:

```bash
# Standard flavor
./gradlew assembleBasicRelease

# Freenet flavor
./gradlew assembleFreenetRelease
```

### Optional Configuration (`local.properties`)

If you want to configure your local Android SDK path or personal API keys for sources that require them (e.g., OpenWeather, AccuWeather, Pirate Weather, GeoNames, AEMET, Met Office), add them to an untracked `local.properties` file at the repository root:

```properties
sdk.dir=/path/to/Android/Sdk

# Optional source API keys (never commit local.properties)
# breezy.openweather.key=...
# breezy.pirateweather.key=...
# breezy.accu.key=...
```

> **Note for fork builders:** Do **not** pass `-Pbreezy` when building fork releases. Fork contact links and update settings are configured via `app.*` properties in `gradle.properties`.

---

## 📜 License

Origin Sky is free software licensed under the **GNU Lesser General Public License v3.0 (LGPL-3.0)**. See [LICENSE](LICENSE) and [LICENSE_ADDITIONAL](LICENSE_ADDITIONAL) for the full terms.

In accordance with `LICENSE` and `LICENSE_ADDITIONAL`:
- No rights are granted to upstream trademarks, service marks, or logos.
- Modified versions must remain clearly distinguished from upstream Breezy Weather (separate `applicationId`, app name, icons, and branding).
