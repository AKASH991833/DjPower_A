# DjPower_A — Liquid Glass Media Suite

An open-source **local-first** media downloader / playlist manager and offline library with a glossy responsive interface, for Windows desktop and Android browsers running on the same device as the server. Download only material you own or have permission to save.

## Current capabilities
- **Real** metadata retrieval with yt-dlp, including video formats, FPS, codecs, and reported/estimated download size; sizes can be inaccurate when the server does not report stream length.
- Download videos and playlists, select playlist entries, and convert audio using FFmpeg.
- Live download progress, speed, ETA, SQLite download history.
- Local file library, browser file-picker playback, responsive glass themes.
- Validated YouTube URL parsing, localhost-only server, no third-party download service.

## Run on Windows

Install Python 3.11+ and FFmpeg (ensure `ffmpeg` is on PATH). Then:

```powershell
py -m venv .venv
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
python -m app
```

Visit `http://127.0.0.1:8765` if browser does not open automatically.

## Run on Linux / macOS

```bash
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
python -m app
```

## Build Windows executable

Use GitHub Actions **Build Windows** or run on Windows:

```powershell
pip install -r requirements-dev.txt
pyinstaller --noconfirm --onedir --name DjPower_A --add-data "web;web" --collect-all yt_dlp launcher.py
```

`dist/DjPower_A/DjPower_A.exe` is a portable executable. **FFmpeg must still be installed** or bundled separately; the EXE is not a complete installer.

## Android — native standalone APK (early alpha)

`android/` is a native Java Android application using the `youtubedl-android` library and FFmpeg. It can analyze individual videos, show reported format sizes, download videos or full playlists to app-specific storage, play files offline, and play audio with a notification-backed foreground service. It does **not** require a running Windows PC.

The Android interface currently uses translucent glass-style cards and a separate native video/audio player. **Android APK has not been compiled or device-tested in this environment.** It is an early alpha, not production-ready.

Run GitHub Actions **Build Android APK**, or with Android SDK + Gradle 8.9 installed:

```bash
cd android
gradle :app:assembleDebug
```

Find `android/app/build/outputs/apk/debug/app-debug.apk`. Downloads are in the app-specific external downloads directory and are removed if app data is uninstalled. API/device support and FFmpeg compatibility require physical device testing.

## Features still to implement

- Android playlist item selection, persistent foreground downloading across process death, Media3 video playback, and full MediaSession/lock screen controls.
- Windows native player with reliable background audio and video acceleration, pause/cancel download queue.
- Full installer with FFmpeg bundling, accurate per-playlist total size, automatic updates, true 10-band DSP equalizer, casting, full 8K HDR compatibility testing.

The application is **not yet an error-free production build**. 8K playback and smooth downloading depend on device codecs, hardware and upstream site availability.

## Testing

```bash
pip install -r requirements-dev.txt
pytest -q
```

## Security and rights

The service is bound to `127.0.0.1` only. Do not expose its HTTP port to your network or the public internet. The program does not bypass DRM or paid access. Comply with rights and source terms.