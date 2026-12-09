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

## Android native app (prototype)

A native Android project is included under `android/`. It uses the Android yt-dlp wrapper and FFmpeg to download directly **on the phone**, and an Android service for audio playback with media notifications. It offers a glossy Java UI, reported/estimated per-stream video sizes, audio conversion, playlist modes, local library, and offline player. Use GitHub Actions **Build Android APK** or build with JDK 17, Android SDK 35, and Gradle 8.10.2:

```bash
cd android
gradle assembleDebug
```

**Limitations:** The debug APK has not been verified on a physical Android device. Video stream size may exclude audio, and 8K/HDR playback is not guaranteed. Android's VideoView may not decode every format. This is not yet a stable app-store release.

## Features still to implement

- Reliable Android background downloading, Android Media3 video decoding and full media-session controls.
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
