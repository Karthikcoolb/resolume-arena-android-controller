# Resolume Arena Android Controller

An Android Jetpack Compose remote controller for **Resolume Arena (7.10+)** using its built-in **REST API & WebSocket** (`/api/v1`). Works over local Wi-Fi as well as remote connections (Tailscale, WireGuard, or HTTPS reverse proxies).

## Features
- **Clips Grid**: Trigger clips and columns with live active indicators, optional live clip thumbnails, sticky layer controls (`X` Clear, `B` Bypass, `S` Solo), and a 2-row Master Opacity + `CLEAR ALL` bar.
- **Faders Mixer**: Dedicated mixer view showing the currently playing clip per layer, Layer Opacity sliders, Bypass/Solo/Clear controls, Master Opacity, Crossfader (`A ↔ B`), and BPM readout.
- **Hosts Manager**: Save and switch between multiple host profiles (e.g., Local Wi-Fi, Tailscale/VPN, or HTTPS reverse proxy with optional Bearer token).
- **Settings & About**: Configure Clip Thumbnails, Hide Empty Layers, Clip Tile Size (`Compact` / `Normal` / `Large`), Keep Screen On, Confirm Before Clear All, and Haptic Feedback.

## Windows Resolume Arena Setup
1. Open **Resolume Arena (7.10+)** on Windows.
2. Go to **Arena → Preferences → Webserver** and enable **Webserver** (default port `8080`).
3. Allow Resolume Arena / TCP port `8080` in **Windows Defender Firewall**.
4. In the Android app's **Hosts** tab:
   - **Same Wi-Fi**: Enter your Windows PC's local IPv4 address (e.g. `192.168.1.50`) and port `8080`.
   - **Any Connection (4G/5G/Remote)**: Use Tailscale/WireGuard on both Windows and Android and enter the Tailscale IP (`100.x.y.z`), or an HTTPS reverse proxy URL.

## Building
```bash
./gradlew testDebugUnitTest assembleDebug
```
