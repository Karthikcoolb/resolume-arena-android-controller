<p align="center">
  <img src="https://raw.githubusercontent.com/Karthikcoolb/resolume-arena-android-controller/main/assets/app-icon.png" alt="Resolume Controller" width="100" height="100" />
</p>

<h1 align="center">Resolume Controller</h1>

<p align="center">
  <strong>The open-source Android remote for Resolume Arena 7.10+</strong><br />
  Trigger clips, ride faders, and control live visuals from your pocket over REST &amp; WebSocket (<code>/api/v1</code>).
</p>

<p align="center">
  <a href="https://github.com/Karthikcoolb/resolume-arena-android-controller/releases/latest">
    <img src="https://img.shields.io/github/v/release/Karthikcoolb/resolume-arena-android-controller?style=flat-square&label=Release&color=00c853" alt="Latest Release" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="MIT License" />
  </a>
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Resolume-7.10%2B-FF6D00?style=flat-square" alt="Resolume 7.10+" />
</p>

<p align="center">
  <a href="https://github.com/Karthikcoolb/resolume-arena-android-controller/releases/latest"><strong>⬇ Download Latest APK</strong></a>
</p>

---

## Why I Built This

Resolume Arena has a great built-in API, but there was no dedicated, open-source Android app to control it comfortably on a phone. Instead of juggling a laptop or fighting awkward mobile browser layouts during a set, **Resolume Controller** gives VJs a fast, dark-themed native Jetpack Compose controller with real-time two-way WebSocket sync.

---

## Screenshots

<p align="center">
  <img src="assets/screenshots/clips.jpg" width="28%" alt="Clips Grid" />
  &nbsp;&nbsp;
  <img src="assets/screenshots/faders.jpg" width="28%" alt="Live Faders" />
  &nbsp;&nbsp;
  <img src="assets/screenshots/demo.gif" width="28%" alt="Live Demo" />
  <img src= "assets/screenshots/Screenshot_2026-12-30-16-31-47-412_com.resolume.controller-edit.jpg"
width="28%" alt="Settings" />
</p>

---

## Features

| Tab | What You Get |
| :--- | :--- |
| **Clips** | 2D Layer × Column trigger grid, live active indicators, optional thumbnails, full column triggers, and per-layer Clear (`X`), Bypass (`B`), and Solo (`S`). |
| **Faders** | Master opacity slider, `A ↔ B` crossfader, live BPM readout, and per-layer opacity faders showing the currently playing clip. |
| **Hosts** | Save and switch between local Wi-Fi, Tailscale/WireGuard VPN, and HTTPS reverse-proxy setups (with optional Bearer token auth). |
| **Settings** | 5 accent themes (`Emerald`, `Cyan`, `Amber`, `Magenta`, `Mono`), tile sizes (`Compact`, `Normal`, `Large`), grid visibility toggles, clip tap mode (`Trigger` / `Toggle`), Startup Tab, and Auto-Connect. |

### Built for Live Shows
- **Master Fader Lock** — prevents accidental bumps to your main output.
- **Confirm Before Clear All** — stops unintended mid-show blackouts.
- **Keep Screen On** — your phone stays awake while you perform.
- **Haptic Feedback** — tactile confirmation when triggering clips and columns.
- **Works Anywhere** — same-room Wi-Fi or remote control over Tailscale, WireGuard, or HTTPS.

---

## Windows Setup (Resolume Arena)

1. Open **Resolume Arena (7.10+)** on Windows.
2. Go to **Arena → Preferences → Webserver** and enable **Webserver** (default port `8080`).
3. Allow Resolume Arena / TCP port `8080` through **Windows Defender Firewall**.
4. In the app's **Hosts** tab:
   - **Same Wi-Fi**: Enter your PC's local IPv4 address (e.g. `192.168.1.50`) and port `8080`.
   - **Remote (4G/5G / other networks)**: Connect both devices via **Tailscale** or **WireGuard** and use the VPN IP (`100.x.y.z`), or point to an HTTPS reverse proxy with an optional Bearer token.

---

## Tech Stack

- **UI**: Kotlin, Jetpack Compose, Material 3 (dark studio theme)
- **Networking**: OkHttp (REST API + WebSocket `/api/v1`)
- **JSON & Persistence**: `kotlinx-serialization-json`, Jetpack DataStore Preferences
- **Images**: Coil (`SubcomposeAsyncImage`)

---

## Build & Test

Requires **Android SDK 36** and **JDK 17+**.

```bash
./gradlew testDebugUnitTest assembleDebug
```

Output APK: `app/build/outputs/apk/debug/ResolumeController.apk` (or `ResolumeController-v1.1.apk` for releases).
