<p align="center">
  <img src="https://raw.githubusercontent.com/Karthikcoolb/resolume-arena-android-controller/main/assets/app-icon.png" alt="Resolume Controller App Icon" width="120" height="120" />
</p>

<h1 align="center">Resolume Arena Android Controller</h1>

<p align="center">
  A modern Android Jetpack Compose remote controller for <strong>Resolume Arena (7.10+)</strong> using its built-in <strong>REST API & WebSocket</strong> (<code>/api/v1</code>).<br/>
  Works on your local Wi-Fi as well as over any remote connection (Tailscale, WireGuard, or HTTPS reverse proxy).
</p>

- **APK Download**: [Latest Release on GitHub Releases](https://github.com/Karthikcoolb/resolume-arena-android-controller/releases/latest)
- **App Icon URL**: `https://raw.githubusercontent.com/Karthikcoolb/resolume-arena-android-controller/main/assets/app-icon.png`

---

## Features

### 1. Clips Grid (`Clips`)
- Synchronized 2D **Layer × Column** clip trigger grid with live active indicators and optional clip thumbnails.
- Column header buttons to trigger entire columns at once.
- Sticky layer headers with `X` (Clear Layer), `B` (Bypass), `S` (Solo), and live layer opacity percentage.
- 2-row Master control bar with a full-width **Master Opacity** slider, live playing clip counter (`X Playing` / `Idle`), thumbnail toggle, refresh, and **Clear All** (with optional confirmation dialog).

### 2. Live Mixer (`Faders`)
- **Master Output** card with Master Opacity slider, Crossfader (`A ↔ B`), BPM readout, and **Clear All** button.
- Per-layer mixer cards showing the **currently playing clip name**, smooth Layer Opacity slider, **Bypass (B)**, **Solo (S)**, and **Clear** controls.

### 3. Host Connection Manager (`Hosts`)
- Save, edit, delete, and switch between multiple host profiles (e.g., **Windows PC (Local Wi-Fi)**, **Tailscale / Remote**, or **HTTPS Reverse Proxy** with optional Bearer token).
- Built-in **Windows Resolume Arena Setup** guide right inside the app.

### 4. Configurable Settings & About (`Settings`)
- **Grid & Display**:
  - `Show Clip Thumbnails` — toggle live clip thumbnail loading.
  - `Hide Empty Layers` — hide layers that have no loaded clips for a cleaner mobile layout.
  - `Clip Tile Size` — switch between `Compact`, `Normal`, and `Large` tiles.
- **Performance & Safety**:
  - `Keep Screen On` — prevents the phone from sleeping during live shows.
  - `Confirm Before Clear All` — prevents accidental blackouts.
  - `Haptic Feedback` — subtle vibration when triggering clips or columns.
- **About**: App version (`v1.0`), protocol details, and developer info (**Karthik / Karthikcoolb**).

---

## Windows Resolume Arena Setup

1. Open **Resolume Arena (7.10+)** on your Windows PC.
2. Go to **Arena → Preferences → Webserver** and enable **Webserver** (default port `8080`).
3. Allow Resolume Arena / TCP port `8080` through **Windows Defender Firewall**.
4. In the Android app's **Hosts** tab:
   - **Same Wi-Fi**: Enter your Windows PC's local IPv4 address (e.g., `192.168.1.50`) and port `8080`.
   - **Any Connection (4G / 5G / Remote)**: Connect both Windows and Android to **Tailscale** or **WireGuard** and enter the VPN IP (`100.x.y.z`), or point to an HTTPS reverse proxy URL (`443`) with an optional Bearer token.

---

## Tech Stack & Project Structure

- **Language / UI**: Kotlin, Jetpack Compose, Material 3 (dark VJ studio theme)
- **Networking**: OkHttp (REST API + WebSocket `/api/v1` two-way sync)
- **Serialization**: `kotlinx-serialization-json` (handles Resolume `#` index tokens, flexible clip states, and parameter updates)
- **Images & Persistence**: Coil (`SubcomposeAsyncImage`), Jetpack DataStore Preferences

```text
app/src/main/kotlin/com/resolume/controller/
├── MainActivity.kt                  # 4-tab navigation (Clips, Faders, Hosts, Settings) & Keep Screen On
├── data/
│   ├── local/HostProfileStore.kt    # DataStore persistence for host profiles & app settings
│   ├── model/ResolumeModels.kt      # Composition, Layer, Column, Clip, HostProfile, AppSettings
│   └── network/
│       ├── ResolumeApiClient.kt     # OkHttp REST + WebSocket client
│       └── ResolumeJsonParser.kt    # Composition & WebSocket JSON parser
└── ui/
    ├── ResolumeViewModel.kt         # StateFlow, optimistic triggers, two-way WebSocket sync
    ├── screens/
    │   ├── ClipGridScreen.kt        # 2D clip/column grid & master bar
    │   ├── FadersScreen.kt          # Master, crossfader & layer faders
    │   ├── ConnectionScreen.kt      # Host profiles & Windows setup guide
    │   └── SettingsScreen.kt        # Configurable settings & About section
    └── theme/                       # Dark VJ studio Material 3 color scheme
```

---

## Build & Test

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
