# PTZ App

A native Android application for monitoring and controlling PTZ (Pan-Tilt-Zoom) IP cameras using the [ONVIF](https://www.onvif.org/) protocol.

---

## Features

- **Live RTSP video streaming** via ExoPlayer/Media3
- **ONVIF camera discovery** — retrieves the stream URI automatically from the camera's media service
- **Gesture-based PTZ control** directly on the video feed:
  - Single-finger drag → pan & tilt
  - Two-finger pinch → zoom in/out
- **Camera management** — add, select and remove cameras; list persists across app restarts
- Landscape-locked UI with a fixed left camera sidebar and a top toolbar
- Dark surveillance-grade color theme

---

## Requirements

| Requirement | Value |
|---|---|
| Android min SDK | 24 (Android 7.0) |
| Android target SDK | 36 |
| Build tool | AGP 9.1.0 |
| Language | Kotlin 2.2.10 |
| Camera firmware | ONVIF Profile S compatible |
| Network | Camera and device on the same LAN |

---

## Architecture

```
br.com.leobasilio.ptzapp/
├── MainActivity.kt          # Entry point; hosts the Compose content
├── MainViewModel.kt         # UI state, camera selection, PTZ command dispatch
│
├── data/
│   ├── Camera.kt            # Data class (id, label, ip)
│   └── CameraRepository.kt  # SharedPreferences + Gson persistence
│
├── onvif/
│   └── OnvifClient.kt       # ONVIF SOAP client (stream URI, PTZ control)
│
└── ui/
    ├── MainScreen.kt        # Root composable — sidebar + toolbar + player
    ├── CameraSidebar.kt     # Left panel: camera list + add button
    ├── RtspPlayerView.kt    # ExoPlayer composable + gesture handling
    ├── AddCameraDialog.kt   # Dialog: label + IP input
    └── theme/
        ├── Color.kt         # App color palette
        ├── Theme.kt         # Forced dark Material3 theme
        └── Type.kt          # Typography
```

**Pattern:** single-Activity, MVVM with Jetpack Compose UI and `StateFlow`-driven state.

---

## Key Libraries

| Library | Version | Purpose |
|---|---|---|
| [Media3 ExoPlayer](https://developer.android.com/media/media3) | 1.4.1 | RTSP video playback |
| [Media3 ExoPlayer RTSP](https://developer.android.com/media/media3) | 1.4.1 | RTSP protocol support |
| [OkHttp](https://square.github.io/okhttp/) | 4.12.0 | ONVIF SOAP HTTP requests |
| [Gson](https://github.com/google/gson) | 2.11.0 | Camera list serialization |
| Jetpack Compose + Material3 | BOM 2024.09.00 | Declarative UI |
| lifecycle-viewmodel-compose | 2.8.7 | ViewModel integration |

---

## ONVIF Integration

Camera communication uses **SOAP over HTTP** with **WS-Security** digest authentication.

### Authentication

Credentials are hardcoded as `admin` / `admin`. The password is transmitted as a digest computed per the WS-UsernameToken Profile specification:

```
PasswordDigest = Base64( SHA-1( nonce_bytes + created_bytes + password_bytes ) )
```

A 16-byte random nonce and a UTC ISO-8601 timestamp are generated for every request.

### Stream URI resolution flow

```
selectCamera(ip)
    └─ GetProfiles  →  extract first profile token
    └─ GetStreamUri →  parse rtsp:// URI from response
    └─ inject credentials into URI if absent
    └─ fallback: rtsp://admin:admin@{ip}:554  (if ONVIF unreachable)
```

ONVIF requests are sent to `http://{ip}/onvif/media_service` (default port 80).
PTZ commands (`ContinuousMove` / `Stop`) are sent to `http://{ip}/onvif/ptz_service`.

### PTZ control

`ContinuousMove` and `Stop` stubs in `OnvifClient` are fully wired to gesture events. All velocity values are in the range `[-1.0, 1.0]` as required by ONVIF.

---

## Gesture Controls

Gestures are handled directly on the video feed in `RtspPlayerView`.

### Pan & Tilt — single-finger drag

The offset of the finger from its touch-down point maps linearly to a velocity:

| Drag distance | Velocity |
|---|---|
| 0 dp | 0.0 (stopped) |
| 75 dp | 0.5 (half speed) |
| ≥ 150 dp | 1.0 (full speed) |

- Horizontal axis → pan (right = +1)
- Vertical axis → tilt (up = +1; screen Y is inverted)

### Zoom — two-finger pinch

The scale factor change per event is multiplied by a sensitivity constant (15×) and clamped to `[-1, 1]`:

```
zoomVelocity = clamp( (scaleFactor - 1) × 15, -1, 1 )
```

- Spreading fingers → zoom in (+)
- Pinching fingers → zoom out (−)

### Stop

All movement stops when all fingers are lifted. A dead zone of ±0.05 on each axis prevents redundant SOAP calls for imperceptible input changes.

---

## Camera Management

Cameras are stored in `SharedPreferences` (key `ptz_cameras`) as a JSON array, so the list survives app restarts.

Each camera entry contains:

| Field | Type | Description |
|---|---|---|
| `id` | String (UUID) | Unique identifier |
| `label` | String | Display name shown in the sidebar |
| `ip` | String | IPv4 address of the camera |

### Add a camera
Tap **Adicionar Câmera** at the bottom of the left sidebar. Enter a label and the camera's IP address. The camera button appears immediately in the sidebar.

### Select a camera
Tap any camera in the sidebar. The app fetches the RTSP URI via ONVIF and starts streaming.

### Remove a camera
With a camera selected, tap the **delete icon** (🗑) in the top toolbar. A confirmation dialog appears. On confirmation, the camera is removed and the view returns to the unselected state.

---

## Network & Security

The app communicates over **plain HTTP and RTSP** (no TLS), which is standard for local-network ONVIF cameras. `network_security_config.xml` explicitly permits cleartext traffic for this reason.

The `INTERNET` permission is declared in `AndroidManifest.xml`.

> **Note:** Do not expose the device or cameras to untrusted networks. Credentials are hardcoded and transmitted in plaintext over the local network.

---

## Building

1. Open the project in **Android Studio Meerkat** (or newer).
2. Ensure the Android SDK platform for API 36 is installed.
3. Connect a device or start an emulator (API 24+).
4. Run the `app` configuration.

> The app requires a real device or an emulator with network access to a physical ONVIF camera for full functionality. RTSP playback does not work on the standard Android emulator without a network bridge.

---

## Planned / Future Work

- [ ] PTZ preset positions (save / recall via ONVIF)
- [ ] ONVIF WS-Discovery for automatic camera detection on the LAN
- [ ] Per-camera username and password configuration
- [ ] Snapshot capture from the live feed
- [ ] Multi-camera grid view
- [ ] Configurable RTSP stream path fallback list
