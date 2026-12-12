<p align="center">
  <img src="screenshots/banner.jpg" alt="Atveyn — Dot-Matrix Offline Attendance Telemetry & Timetable OCR" width="100%" />
</p>

<div align="center">

  <h3><strong>OWN YOUR ATTENDANCE.</strong></h3>
  <sub>A precision <strong>dot-matrix attendance HUD</strong> &amp; on-device <strong>timetable OCR scanner</strong> for college students — 100% offline-first, zero ads, zero login, and built with customizable Dark &amp; Light themes.</sub>
  <br/><br/>

  <p align="center">
    <a href="https://github.com/simplyyrosan/Atveyn/releases/latest">
      <img src="https://shieldcn.dev/github/downloads/simplyyrosan/Atveyn.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=0A0B0E&labelTextColor=ffffff&color=14161D&valueColor=B5F36D&logoColor=B5F36D" alt="Downloads" />
    </a>
    <a href="https://github.com/simplyyrosan/Atveyn/stargazers">
      <img src="https://shieldcn.dev/github/stars/simplyyrosan/Atveyn.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=0A0B0E&labelTextColor=ffffff&color=14161D&valueColor=ffffff&logoColor=B5F36D" alt="Stars" />
    </a>
    <a href="https://github.com/simplyyrosan/Atveyn/releases">
      <img src="https://shieldcn.dev/badge/Android-8.0%2B-14161D.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=0A0B0E&labelTextColor=ffffff&color=14161D&valueColor=ffffff&logo=android&logoColor=B5F36D" alt="Android 8.0+" />
    </a>
    <a href="https://github.com/simplyyrosan/Atveyn/releases/latest">
      <img src="https://shieldcn.dev/github/release/simplyyrosan/Atveyn.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=0A0B0E&labelTextColor=ffffff&color=14161D&valueColor=B5F36D&logoColor=B5F36D" alt="Latest Release" />
    </a>
    <a href="https://simplyyrosan.github.io/Atveyn/">
      <img src="https://shieldcn.dev/badge/Website-atveyn-14161D.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=0A0B0E&labelTextColor=ffffff&color=14161D&valueColor=ffffff&logo=googlechrome&logoColor=B5F36D" alt="Official Website" />
    </a>
    <a href="https://github.com/simplyyrosan/Atveyn/issues">
      <img src="https://shieldcn.dev/badge/Issues-Report%20Bug-14161D.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=0A0B0E&labelTextColor=ffffff&color=14161D&valueColor=ffffff&logo=github&logoColor=ffffff" alt="Report Bug" />
    </a>
  </p>

  <p align="center">
    <a href="https://github.com/simplyyrosan/Atveyn/releases/latest/download/Atveyn.apk"><strong>Direct APK Download</strong></a> &bull;
    <a href="https://simplyyrosan.github.io/Atveyn/"><strong>Official Website</strong></a> &bull;
    <a href="https://simplyyrosan.github.io/Atveyn/#presets"><strong>Timetable Presets</strong></a> &bull;
    <a href="https://github.com/simplyyrosan/Atveyn/releases/latest"><strong>Releases &amp; Changelogs</strong></a>
  </p>

</div>

> [!NOTE]
> Atveyn supports **Android 8.0 (API 26) and newer**. All attendance records, timetables, and OCR processing stay 100% local on your device — internet is only used when checking for updates or browsing community timetable presets.

---

## `01 //` Feature Previews

<p align="center">
  <img src="screenshots/preview_dashboard.jpg" alt="Atveyn Telemetry Home & Streak HUD" width="100%" />
</p>

<p align="center">
  <img src="screenshots/preview_settings.jpg" alt="Atveyn Theme Studio & Customization" width="100%" />
</p>

<p align="center">
  <img src="screenshots/preview_analytics.jpg" alt="Atveyn Stat Table, What-If Simulator & Calendar" width="100%" />
</p>

<p align="center">
  <img src="screenshots/preview_scanner.jpg" alt="Atveyn Weekly Timetable & Subjects Overview" width="100%" />
</p>

---

## `02 //` Core Capabilities

| Module | What It Does |
| :--- | :--- |
| **Dot-Matrix Telemetry HUD** | Concentric 2-ring dot-matrix attendance gauge, **Subject Pulse Matrix**, shortage alerts, and a floating frosted-glass navbar powered by **Haze**. |
| **Streak Counter & Pause Mode** | Tracks your consecutive attended class days without breaking on Sundays or holidays, plus a **Pause** toggle to temporarily freeze counts and reminders. |
| **Theme Studio (Dark & Light)** | Switch between curated palettes like **Kalo Lime** (`#B5F36D`) and **Pulse Rose** (`#FF3B6B`) or pick your own accent color — applied uniformly across charts, badges, and UI. |
| **On-Device Timetable OCR** | Powered by **Google ML Kit Text Recognition** with bounding-box grid detection — handles merged lab slots, `11:00 AM – 12:00 NOON` vs `12:00 NOON – 1:00 PM`, and gives an editable preview before saving. |
| **Community Timetable Presets** | Share or apply timetable presets (subjects & timings only, zero personal attendance data) directly from [simplyyrosan.github.io/Atveyn](https://simplyyrosan.github.io/Atveyn/#presets). |
| **Stat Table & What-If Simulator** | Per-subject safe-skip / recovery margins (`+3 skip`, `-10 cls`) and an interactive **Attendance Simulator** to test future skips before missing a class. |
| **Timetable-Aware Calendar** | Monthly subject calendar with scheduled-day highlights, holiday exclusions, and per-day attendance status. |
| **Class-End Alarms & Updater** | Exact `AlarmManager` notifications at lecture end for one-tap **Present / Absent** marking, full **JSON Backup & Restore**, and built-in GitHub release updates. |

---

## `03 //` Installation

1. Download **[`Atveyn.apk`](https://github.com/simplyyrosan/Atveyn/releases/latest/download/Atveyn.apk)** from the **[Latest Release](https://github.com/simplyyrosan/Atveyn/releases/latest)**.
2. Open the `.apk` file on your Android device and allow installs from your browser or file manager if prompted.
3. Launch **Atveyn** and **Scan your Timetable**, import a **Community Preset**, or add your subjects manually.
4. Keep up to date inside the app via **Settings → App Updates** (with full release changelogs).

> [!TIP]
> Only install Atveyn from this repository's [GitHub Releases](https://github.com/simplyyrosan/Atveyn/releases/latest) or [simplyyrosan.github.io/Atveyn](https://simplyyrosan.github.io/Atveyn/) so your APK signature matches for seamless in-app updates.

---

## `04 //` FAQ

**Does Atveyn require an account or internet connection?**  
No. Atveyn is offline-first — all subjects, timetables, and attendance logs live in your local Room SQLite database. Internet is only used when checking for updates or fetching/uploading community timetable presets.

**Will Sundays or holidays break my attendance streak?**  
No. Your streak only breaks when you mark a class **Absent** — Sundays, holidays, and **Pause Mode** days preserve your streak.

**How accurate is the Timetable OCR Scanner?**  
It combines ML Kit text bounding boxes with grid and column alignment so merged 2–3 hour lab blocks and noon transitions (`11:00 AM – 12:00 NOON` vs `12:00 NOON – 1:00 PM`) are mapped cleanly, followed by an interactive preview where you can adjust any entry before saving.

**Can I customize attendance targets per subject?**  
Yes. Set a global target (e.g. `75%`) in **Theme & Settings**, or override targets on individual subjects.

---

## `05 //` Tech Stack & Building from Source

- **Language & UI:** Kotlin 1.9, Jetpack Compose (BOM `2024.05.00`), Material 3, Haze (`0.7.3`)
- **Architecture:** MVVM + Clean Architecture + Repository Pattern + Dagger Hilt
- **Storage & Background:** Room (`2.6.1`), DataStore Preferences, `AlarmManager`, `WorkManager`
- **On-Device ML:** Google ML Kit Text Recognition

```bash
git clone https://github.com/simplyyrosan/Atveyn.git
cd Atveyn
./gradlew testDebugUnitTest assembleDebug
```

---

## `06 //` Contributing

Bug reports, feature ideas, and pull requests are welcome. Open an issue on the [Issues page](https://github.com/simplyyrosan/Atveyn/issues) to get started.
