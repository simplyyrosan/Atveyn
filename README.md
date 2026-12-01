<p align="center">
  <img src="screenshots/banner.jpg" alt="Atveyn — Smart Offline Attendance Tracker & Timetable OCR Scanner" width="100%" />
</p>

<div align="center">

  <sub>What is <strong>Atveyn</strong>? It's a sleek, 100% offline-first Android attendance tracker &amp; timetable OCR scanner built for college students — zero ads, zero login, and complete privacy.</sub>
  <br/><br/>

  <p align="center">
    <a href="https://github.com/simplyyrosan/Atveyn/releases/latest">
      <img src="https://shieldcn.dev/github/downloads/simplyyrosan/Atveyn.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=10121A&labelTextColor=ffffff&color=1C1E2B&valueColor=ffffff&logoColor=10B981" alt="Downloads" />
    </a>
    <a href="https://github.com/simplyyrosan/Atveyn/stargazers">
      <img src="https://shieldcn.dev/github/stars/simplyyrosan/Atveyn.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=10121A&labelTextColor=ffffff&color=1C1E2B&valueColor=ffffff&logoColor=F59E0B" alt="Stars" />
    </a>
    <a href="https://github.com/simplyyrosan/Atveyn/releases">
      <img src="https://shieldcn.dev/badge/Android-8.0%2B-1C1E2B.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=10121A&labelTextColor=ffffff&color=1C1E2B&valueColor=ffffff&logo=android&logoColor=10B981" alt="Android 8.0+" />
    </a>
    <a href="https://github.com/simplyyrosan/Atveyn/releases/latest">
      <img src="https://shieldcn.dev/github/release/simplyyrosan/Atveyn.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=10121A&labelTextColor=ffffff&color=1C1E2B&valueColor=ffffff&logoColor=8B5CF6" alt="Latest Release" />
    </a>
    <a href="https://simplyyrosan.github.io/Atveyn/">
      <img src="https://shieldcn.dev/badge/Website-atveyn-1C1E2B.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=10121A&labelTextColor=ffffff&color=1C1E2B&valueColor=ffffff&logo=googlechrome&logoColor=7059FE" alt="Official Website" />
    </a>
    <a href="https://github.com/simplyyrosan/Atveyn/issues">
      <img src="https://shieldcn.dev/badge/Issues-Report%20Bug-1C1E2B.svg?mode=dark&radius=999&font=geist&split=true&height=28&fontSize=13&labelColor=10121A&labelTextColor=ffffff&color=1C1E2B&valueColor=ffffff&logo=github&logoColor=ffffff" alt="Report Bug" />
    </a>
  </p>

  <p align="center">
    <a href="https://github.com/simplyyrosan/Atveyn/releases/latest/download/Atveyn.apk"><strong>🚀 Direct APK Download</strong></a> &bull;
    <a href="https://simplyyrosan.github.io/Atveyn/"><strong>🌐 Official Website</strong></a> &bull;
    <a href="https://github.com/simplyyrosan/Atveyn/releases/latest"><strong>📦 All Releases &amp; Changelogs</strong></a>
  </p>

</div>

> [!NOTE]
> Atveyn officially supports **Android 8.0 (API 26) and newer**. Everything runs 100% locally on your device — no internet required except when checking for updates.

---

## 📥 How to Install

1. On your Android phone, tap **[Direct APK Download (`Atveyn.apk`)](https://github.com/simplyyrosan/Atveyn/releases/latest/download/Atveyn.apk)** or open the **[Latest Release](https://github.com/simplyyrosan/Atveyn/releases/latest)**.
2. Open the downloaded `.apk` file. If prompted, allow installs from your browser or file manager.
3. Launch **Atveyn** and either **Scan your Timetable** (photo/PDF) or add your subjects manually.
4. Future updates are effortless — check **Settings → App Updates** inside Atveyn to download and install new releases directly.

> [!TIP]
> Only download Atveyn from this repository's official [GitHub Releases](https://github.com/simplyyrosan/Atveyn/releases/latest) or [simplyyrosan.github.io/Atveyn](https://simplyyrosan.github.io/Atveyn/) so your APK signature stays verified for seamless in-app updates.

---

## ✨ Feature Previews

<p align="center">
  <img src="screenshots/preview_dashboard.jpg" alt="Atveyn Dashboard Quick Look" width="100%" />
</p>

<p align="center">
  <img src="screenshots/preview_scanner.jpg" alt="Atveyn OCR Scanner Quick Look" width="100%" />
</p>

<p align="center">
  <img src="screenshots/preview_analytics.jpg" alt="Atveyn Analytics and Simulator Quick Look" width="100%" />
</p>

<p align="center">
  <img src="screenshots/preview_settings.jpg" alt="Atveyn Settings and Auto-Updater Quick Look" width="100%" />
</p>

---

## ⚡ Core Capabilities

- **📸 On-Device Timetable OCR Scanner:** Powered by **Google ML Kit Text Recognition** — extracts subjects, weekdays, merged 2–3 hour lab blocks, and accurately distinguishes `11:00 AM – 12:00 NOON` from `12:00 NOON – 1:00 PM` with an editable preview before saving.
- **🧮 Safe Bunk & Recovery Calculator:** Instantly shows how many classes you can safely skip while staying above your target (e.g., 75%), or how many consecutive classes you need to attend to recover.
- **🔮 What-If Attendance Simulator:** Test hypothetical scenarios (*"What if I attend the next 3 classes and miss 1?"*) before skipping a lecture.
- **🗓️ Timetable-Aware Calendar & Holidays:** Visual month grid with timetable day dimming and holiday exclusions so cancelled classes never hurt your percentage.
- **⏰ Class-End Alarms & One-Tap Marking:** Exact `AlarmManager` reminders fire right when a lecture ends so you can mark **Present / Absent** straight from your notification tray.
- **🔄 Built-In GitHub Auto-Updater & JSON Backup:** Check for new releases, view changelogs, install updates, and export/restore your entire attendance database as JSON.

---

## ❓ FAQ

**Q: Does Atveyn require an account or internet connection?**  
A: No. Atveyn is 100% offline-first. All timetables, subjects, and attendance logs stay in your local Room SQLite database. Internet is only used when you manually check for app updates on GitHub.

**Q: How accurate is the Timetable OCR Scanner?**  
A: It uses bounding-box grid detection alongside ML Kit OCR so merged laboratory columns and `12:00 NOON` vs `12:00 PM` slots are mapped accurately — and you always get an interactive review screen to tweak anything before saving.

**Q: Can I customize attendance targets per subject?**  
A: Yes. Set a global default (such as 75%) in Settings, or customize individual subject thresholds.

---

## 🛠️ Tech Stack & Building from Source

- **Language & UI:** Kotlin 1.9, Jetpack Compose, Material Design 3
- **Architecture:** MVVM + Clean Architecture + Repository Pattern + Dagger Hilt
- **Storage & Background:** Room (SQLite), DataStore Preferences, AlarmManager, WorkManager
- **On-Device ML:** Google ML Kit Text Recognition

```bash
git clone https://github.com/simplyyrosan/Atveyn.git
cd Atveyn
./gradlew testDebugUnitTest assembleDebug
```

---

## 🤝 Contributing

Contributions, bug reports, and feature requests are always welcome! Check the [Issues page](https://github.com/simplyyrosan/Atveyn/issues) to get started.
