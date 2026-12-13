<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:0F766E,100:5EEAD4&height=220&section=header&text=Dontscrol&fontSize=64&fontColor=ffffff&animation=fadeIn&fontAlignY=38&desc=Take%20back%20your%20scroll&descSize=20&descAlignY=58" alt="Dontscrol banner" width="100%" />

<a href="https://github.com/Praz-ctrl/DONTSCROL">
  <img src="https://readme-typing-svg.demolab.com?font=Fira+Code&weight=500&size=22&pause=1200&color=2DD4BF&center=true&vCenter=true&width=640&lines=Count+your+Reels%2C+TikToks+%26+Shorts.;Set+a+daily+limit.;Get+a+calm+nudge+at+50%25%2C+80%25%2C+100%25.;Hit+your+limit%3F+Time+to+put+the+phone+down." alt="Typing animation" />
</a>

<br/>

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-26-0F766E?style=for-the-badge)
![Status](https://img.shields.io/badge/Status-MVP-F59E0B?style=for-the-badge)
![Privacy](https://img.shields.io/badge/Data-100%25_on--device-2DD4BF?style=for-the-badge)

**A calm, privacy-first digital wellbeing app that limits short-form video, not just screen time.**

[Features](#-features) · [How it works](#-how-it-works) · [Getting started](#-getting-started) · [Roadmap](#-roadmap) · [Privacy](#-privacy)

</div>

---

## 💡 Why Dontscrol?

Short-form feeds are built for endless scrolling. Most digital wellbeing tools only limit *screen time*. Dontscrol limits the thing you actually want to cut down: **how many videos you watch**.

You pick a daily limit. Dontscrol keeps count, warns you as you get close, and shows a calm block screen when you reach it. No guilt trips, no accounts, nothing leaves your phone.

---

## ✨ Features

| | Feature | Status |
|---|---|---|
| 📊 | Estimated daily video count for Instagram, TikTok and YouTube | ✅ MVP |
| 🎯 | User-set daily limit (5 to 200, default 40) | ✅ MVP |
| 🔔 | Notifications at 50%, 80% and 100% of your limit | ✅ MVP |
| 🛑 | Calm full-screen block when the limit is reached | ✅ MVP |
| 🔄 | Automatic reset at midnight | ✅ MVP |
| 🌗 | Light and dark theme (follows the system) | ✅ MVP |
| 🧠 | Accessibility-based swipe counting (higher accuracy) | 🛠 Planned |
| 📱 | Per-app limits and weekday/weekend profiles | 🛠 Planned |
| 📈 | Insights: trends, streaks, peak scrolling hours | 🛠 Planned |
| ⏳ | Break timers and "still want to keep watching?" prompts | 🛠 Planned |
| 🔐 | PIN-protected settings and override friction | 🛠 Planned |
| 📤 | CSV / JSON export of your own data | 🛠 Planned |
| 🍎 | iOS version (Screen Time API) | 🛠 Planned |

---

## ⚙️ How it works

```mermaid
flowchart LR
    A[Foreground app<br/>detected] --> B{Monitored app?<br/>Instagram / TikTok / YouTube}
    B -- No --> A
    B -- Yes --> C[Add elapsed time<br/>to today's total]
    C --> D[Estimate videos<br/>time ÷ avg seconds per video]
    D --> E{Limit reached?}
    E -- No --> F[Warn at 50 / 80 / 100%]
    E -- Yes --> G[Show block screen<br/>and return home]
    F --> A
```

1. A foreground service reads app-switch events from Android's official `UsageStatsManager` every 2 seconds.
2. Time spent in the monitored apps is stored locally in a Room database.
3. Estimated videos = time in app ÷ average seconds per video (Instagram ≈ 25 s, TikTok ≈ 30 s, YouTube ≈ 30 s).
4. Warnings fire as you approach the limit, and a block screen appears once you reach it.

> **Honest note:** Android and iOS do not expose a "videos watched" number, and Dontscrol never scrapes or modifies other apps. Counts are **estimates** based on time in the app, so they include non-video browsing too.

---

## 🛠 Tech stack

| Layer | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Storage | Room (usage) + DataStore (settings) |
| Background | Foreground service (`specialUse`) |
| Monitoring | `UsageStatsManager` |
| Backend | None, fully local |

### Permissions

| Permission | Why |
|---|---|
| Usage access | Detect which app is currently open |
| Display over other apps | Show the block screen when the limit is reached |
| Notifications (optional) | Limit warnings |
| Foreground service | Keep counting reliably in the background |

---

## 🚀 Getting started

**Requirements:** Android Studio (Koala or newer), JDK 17, Android SDK 34, a physical Android phone (API 26+) with USB debugging enabled.

```bash
git clone https://github.com/Praz-ctrl/DONTSCROL.git
cd DONTSCROL
```

1. Open the folder in **Android Studio** and let Gradle sync.
2. In **Settings → Build Tools → Gradle**, set **Gradle JDK** to 17.
3. Plug in your phone, select it in the device dropdown and press **Run ▶**.
4. On first launch, grant **Usage access** and **Display over other apps**.
5. On Android 13+, if a toggle is greyed out: **App info → ⋮ → Allow restricted settings**.
6. To test quickly, set the limit to **5**, then use Instagram, TikTok or YouTube for a few minutes.

> 💡 Use a real phone. Emulators don't have the monitored apps.

---

## 🗂 Project structure

```text
app/src/main/java/com/dontscrol/app/
├── DontscrolApp.kt            # Application class, notification channels
├── data/
│   └── Data.kt                # Room entities/DAO, DataStore settings, monitored apps
├── monitor/
│   └── MonitorService.kt      # Foreground service: detect, count, warn, block
└── ui/
    ├── MainActivity.kt        # Onboarding, Home, Limits
    └── BlockActivity.kt       # Limit-reached screen
```

---

## 🔒 Privacy

- **100% on-device.** No account, no backend, no analytics.
- Stores only timestamps, app package names and time totals. Raw usage is deleted after 90 days.
- Never reads on-screen text, captions, messages, usernames or passwords, and never takes screenshots.
- Uses only permitted Android OS usage-access APIs and does not modify or hook Instagram, TikTok or YouTube.

---

## 🗺 Roadmap

- [x] Usage-access monitoring and estimated count
- [x] Daily limit, warnings and block screen
- [x] Home and Limits screens
- [ ] UI/UX redesign and app icon
- [ ] Per-app limits and insights dashboard
- [ ] Accessibility-based swipe counting
- [ ] Override friction, PIN mode, focus schedules
- [ ] Data export
- [ ] Battery-optimization guidance for aggressive OEMs
- [ ] iOS version using Screen Time (FamilyControls / DeviceActivity)

---

## ⚠️ Known limitations

- Time-based estimates can over-count when you browse non-video content.
- Some phone makers (Xiaomi, Oppo, Vivo, Samsung) may stop background services; disable battery optimization for Dontscrol if counting stops.
- A determined user can revoke permissions or uninstall the app. Dontscrol is a nudge tool, not a lock.

---

## 🤝 Contributing

Issues and pull requests are welcome. For larger changes, please open an issue first to discuss what you'd like to change.

---

## 👤 Author

**Praz** · B.Tech CSE (AI/ML), Symbiosis Institute of Technology, Pune
🌐 [Portfolio](https://praz-ctrl.github.io/my-portfolio/) · 💻 [GitHub](https://github.com/Praz-ctrl)

---

## 📄 License

Add a license of your choice (for example MIT) as `LICENSE` in the repo root.

<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:5EEAD4,100:0F766E&height=120&section=footer" alt="footer" width="100%" />

*Built to help you look up from the feed.* 🌿

</div>
